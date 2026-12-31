package net.spectre.client.imgui;

import com.mojang.blaze3d.platform.Window;
import imgui.ImGui;
import imgui.ImGuiIO;
import imgui.callback.ImStrConsumer;
import imgui.callback.ImStrSupplier;
import imgui.flag.ImGuiBackendFlags;
import imgui.flag.ImGuiConfigFlags;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiMouseCursor;
import java.util.Arrays;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.spectre.client.input.LegacyKeys;
import org.lwjgl.sdl.SDL_Event;
import org.lwjgl.system.MemoryStack;
import static org.lwjgl.sdl.SDLClipboard.*;
import static org.lwjgl.sdl.SDLEvents.*;
import static org.lwjgl.sdl.SDLKeyboard.*;
import static org.lwjgl.sdl.SDLMouse.*;
import static org.lwjgl.sdl.SDLVideo.*;

/** Single-window SDL3 platform backend for the pinned imgui-java 1.90.0 API.
 * Owns no event pump: MixinSdlEvents forwards events in Minecraft's polling order.
 * ImGui coordinates remain framebuffer pixels, preserving Spectre's existing layout.
 * See INPUT-PORT.md for upstream API references and remaining acceptance gates. */
final class SdlPlatform {
    private final BooleanSupplier active;
    private final boolean[] captured = new boolean[512];
    private final long[] cursors = new long[9];
    private long window;
    private int windowId;
    private long lastFrame;
    private boolean ownsTextInput, ownsCursor;
    private long previousCursor;
    private boolean previousCursorVisible;

    SdlPlatform(BooleanSupplier active) { this.active = active; }

    void init(long handle) {
        window = handle;
        windowId = SDL_GetWindowID(window);
        if (windowId == 0) throw new IllegalStateException("Nova SDL window is not valid");
        ImGuiIO io = ImGui.getIO();
        io.setBackendPlatformName("nova_sdl3_imgui190");
        // No platform viewports, gamepad, or mouse-warp flags without implementations.
        io.addBackendFlags(ImGuiBackendFlags.HasMouseCursors);
        int[] shapes = {SDL_SYSTEM_CURSOR_DEFAULT, SDL_SYSTEM_CURSOR_TEXT, SDL_SYSTEM_CURSOR_MOVE,
            SDL_SYSTEM_CURSOR_NS_RESIZE, SDL_SYSTEM_CURSOR_EW_RESIZE, SDL_SYSTEM_CURSOR_NESW_RESIZE,
            SDL_SYSTEM_CURSOR_NWSE_RESIZE, SDL_SYSTEM_CURSOR_POINTER, SDL_SYSTEM_CURSOR_NOT_ALLOWED};
        for (int i = 0; i < shapes.length; i++) cursors[i] = SDL_CreateSystemCursor(shapes[i]);
        io.setGetClipboardTextFn(new ImStrSupplier() {
            @Override public String get() { String text = SDL_GetClipboardText(); return text == null ? "" : text; }
        });
        io.setSetClipboardTextFn(new ImStrConsumer() {
            @Override public void accept(String text) { if (text != null) SDL_SetClipboardText(text); }
        });
        io.addFocusEvent(SDL_GetKeyboardFocus() == window);
        lastFrame = System.nanoTime();
    }

    /** True only for key/text events captured by the active GUI (including matching releases). */
    boolean processEvent(SDL_Event event) {
        if (window == 0) return false;
        ImGuiIO io = ImGui.getIO();
        int type = event.type();
        switch (type) {
            case SDL_EVENT_KEY_DOWN, SDL_EVENT_KEY_UP -> {
                var key = event.key();
                if (key.windowID() != windowId) return false;
                int scan = key.scancode();
                if (scan < 0 || scan >= captured.length) return false;
                boolean down = type == SDL_EVENT_KEY_DOWN;
                int mods = LegacyKeys.modifiers(key.mod());
                int legacy = LegacyKeys.legacy(scan);
                boolean feed = down ? active.getAsBoolean() && !(scan == 43 && (mods & 2) != 0) : captured[scan];
                if (!feed) return false;
                captured[scan] = down;
                io.addKeyEvent(ImGuiKey.ModCtrl, (mods & 2) != 0);
                io.addKeyEvent(ImGuiKey.ModShift, (mods & 1) != 0);
                io.addKeyEvent(ImGuiKey.ModAlt, (mods & 4) != 0);
                io.addKeyEvent(ImGuiKey.ModSuper, (mods & 8) != 0);
                int imguiKey = keyFor(legacy);
                // Text uses UTF-8 SDL_TEXTINPUT, not keycode-to-character synthesis.
                if (imguiKey != ImGuiKey.None && !key.repeat()) {
                    io.addKeyEvent(imguiKey, down);
                    io.setKeyEventNativeData(imguiKey, legacy, scan);
                }
                return true;
            }
            case SDL_EVENT_TEXT_INPUT -> {
                if (event.text().windowID() != windowId || !active.getAsBoolean()) return false;
                String text = event.text().textString();
                if (text != null) io.addInputCharactersUTF8(text);
                return true;
            }
            case SDL_EVENT_MOUSE_MOTION -> {
                if (event.motion().windowID() == windowId) cursor(event.motion().x(), event.motion().y());
            }
            case SDL_EVENT_MOUSE_BUTTON_DOWN, SDL_EVENT_MOUSE_BUTTON_UP -> {
                if (event.button().windowID() != windowId) return false;
                int button = LegacyKeys.legacyMouseButton(Byte.toUnsignedInt(event.button().button()));
                if (button >= 0 && button < 5) io.addMouseButtonEvent(button, type == SDL_EVENT_MOUSE_BUTTON_DOWN);
            }
            case SDL_EVENT_MOUSE_WHEEL -> {
                if (event.wheel().windowID() == windowId) {
                    // SDL horizontal positive is right; ImGui's horizontal convention is left.
                    float direction = event.wheel().direction() == SDL_MOUSEWHEEL_FLIPPED ? -1 : 1;
                    io.addMouseWheelEvent(-event.wheel().x() * direction, event.wheel().y() * direction);
                }
            }
            case SDL_EVENT_WINDOW_FOCUS_GAINED, SDL_EVENT_WINDOW_FOCUS_LOST -> {
                if (event.window().windowID() != windowId) return false;
                boolean focused = type == SDL_EVENT_WINDOW_FOCUS_GAINED;
                io.addFocusEvent(focused);
                if (!focused) {
                    Arrays.fill(captured, false);
                    io.addMousePosEvent(-Float.MAX_VALUE, -Float.MAX_VALUE);
                    restoreOwnedState();
                }
            }
            case SDL_EVENT_WINDOW_MOUSE_LEAVE -> {
                if (event.window().windowID() == windowId) io.addMousePosEvent(-Float.MAX_VALUE, -Float.MAX_VALUE);
            }
            default -> { }
        }
        return false;
    }

    void newFrame() {
        long now = System.nanoTime();
        ImGuiIO io = ImGui.getIO();
        io.setDeltaTime(Math.max(0.000001f, (now - lastFrame) / 1_000_000_000f));
        lastFrame = now;
        boolean focused = SDL_GetKeyboardFocus() == window;
        boolean interacting = active.getAsBoolean() && focused;
        if (focused && SDL_GetMouseFocus() == window) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                var x = stack.mallocFloat(1); var y = stack.mallocFloat(1);
                SDL_GetMouseState(x, y);
                cursor(x.get(0), y.get(0));
            }
        }
        if (interacting && io.getWantTextInput()) {
            if (!SDL_TextInputActive(window)) ownsTextInput = SDL_StartTextInput(window);
        } else if (ownsTextInput) {
            SDL_StopTextInput(window);
            ownsTextInput = false;
        }
        if (interacting && !io.hasConfigFlags(ImGuiConfigFlags.NoMouseCursorChange)) {
            if (!ownsCursor) {
                previousCursor = SDL_GetCursor();
                previousCursorVisible = SDL_CursorVisible();
                ownsCursor = true;
            }
            int cursor = ImGui.getMouseCursor();
            if (cursor == ImGuiMouseCursor.None || io.getMouseDrawCursor()) SDL_HideCursor();
            else {
                int index = cursor >= 0 && cursor < cursors.length ? cursor : 0;
                long shape = cursors[index] != 0 ? cursors[index] : cursors[0];
                if (shape != 0) SDL_SetCursor(shape);
                SDL_ShowCursor();
            }
        } else restoreCursor();
    }

    private void cursor(double x, double y) {
        Window w = Minecraft.getInstance().getWindow();
        float sx = w.getScreenWidth() > 0 ? (float) w.getWidth() / w.getScreenWidth() : 1;
        float sy = w.getScreenHeight() > 0 ? (float) w.getHeight() / w.getScreenHeight() : 1;
        ImGui.getIO().addMousePosEvent((float) x * sx, (float) y * sy);
    }
    void restoreOwnedState() {
        if (ownsTextInput) { SDL_StopTextInput(window); ownsTextInput = false; }
        restoreCursor();
    }
    private void restoreCursor() {
        if (!ownsCursor) return;
        if (previousCursor != 0) SDL_SetCursor(previousCursor);
        if (previousCursorVisible) SDL_ShowCursor(); else SDL_HideCursor();
        ownsCursor = false;
    }
    void shutdown() {
        restoreOwnedState();
        for (long cursor : cursors) if (cursor != 0) SDL_DestroyCursor(cursor);
        Arrays.fill(cursors, 0); Arrays.fill(captured, false);
        window = 0; windowId = 0;
        ImGui.getIO().removeBackendFlags(ImGuiBackendFlags.HasMouseCursors);
        ImGui.getIO().setBackendPlatformName(null);
    }

    // Named-key values are from imgui-java 1.90.0 (not the newer SDL backend's 1.92 API).
    private static int keyFor(int key) {
        if (key >= 65 && key <= 90) return ImGuiKey.A + key - 65;
        if (key >= 48 && key <= 57) return ImGuiKey._0 + key - 48;
        if (key >= 290 && key <= 313) return ImGuiKey.F1 + key - 290;
        if (key >= 320 && key <= 329) return ImGuiKey.Keypad0 + key - 320;
        return switch (key) {
            case 32 -> ImGuiKey.Space; case 39 -> ImGuiKey.Apostrophe;
            case 44 -> ImGuiKey.Comma; case 45 -> ImGuiKey.Minus; case 46 -> ImGuiKey.Period;
            case 47 -> ImGuiKey.Slash; case 59 -> ImGuiKey.Semicolon; case 61 -> ImGuiKey.Equal;
            case 91 -> ImGuiKey.LeftBracket; case 92 -> ImGuiKey.Backslash;
            case 93 -> ImGuiKey.RightBracket; case 96 -> ImGuiKey.GraveAccent;
            case 256 -> ImGuiKey.Escape; case 257 -> ImGuiKey.Enter; case 258 -> ImGuiKey.Tab;
            case 259 -> ImGuiKey.Backspace; case 260 -> ImGuiKey.Insert; case 261 -> ImGuiKey.Delete;
            case 262 -> ImGuiKey.RightArrow; case 263 -> ImGuiKey.LeftArrow;
            case 264 -> ImGuiKey.DownArrow; case 265 -> ImGuiKey.UpArrow;
            case 266 -> ImGuiKey.PageUp; case 267 -> ImGuiKey.PageDown;
            case 268 -> ImGuiKey.Home; case 269 -> ImGuiKey.End;
            case 280 -> ImGuiKey.CapsLock; case 281 -> ImGuiKey.ScrollLock; case 282 -> ImGuiKey.NumLock;
            case 283 -> ImGuiKey.PrintScreen; case 284 -> ImGuiKey.Pause;
            case 330 -> ImGuiKey.KeypadDecimal; case 331 -> ImGuiKey.KeypadDivide;
            case 332 -> ImGuiKey.KeypadMultiply; case 333 -> ImGuiKey.KeypadSubtract;
            case 334 -> ImGuiKey.KeypadAdd; case 335 -> ImGuiKey.KeypadEnter; case 336 -> ImGuiKey.KeypadEqual;
            case 340 -> ImGuiKey.LeftShift; case 341 -> ImGuiKey.LeftCtrl;
            case 342 -> ImGuiKey.LeftAlt; case 343 -> ImGuiKey.LeftSuper;
            case 344 -> ImGuiKey.RightShift; case 345 -> ImGuiKey.RightCtrl;
            case 346 -> ImGuiKey.RightAlt; case 347 -> ImGuiKey.RightSuper; case 348 -> ImGuiKey.Menu;
            default -> ImGuiKey.None;
        };
    }
}
