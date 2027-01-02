package net.spectre.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.FloatBuffer;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLMouse;

/** Real SDL queries; never interpret an SDL_Window pointer as a GLFWwindow. */
public final class SdlInput {
    public static final int KEY_ENTER = 257, KEY_KP_ENTER = 335, KEY_R = 82,
        KEY_PAGE_UP = 266, KEY_PAGE_DOWN = 267, KEY_ESCAPE = 256, PRESS = 1;
    private SdlInput() {}
    public static boolean keyDown(int legacyKey) {
        int scan = LegacyKeys.scancode(legacyKey);
        return scan >= 0 && SDLKeyboard.SDL_GetKeyboardFocus() == Minecraft.getInstance().getWindow().handle() && InputConstants.isKeyDown(scan);
    }
    public static boolean mouseDown(long window, int legacyButton) {
        return nativeMouseDown(window, LegacyKeys.mouseButton(legacyButton));
    }
    /** Minecraft's own mouse KeyMappings already contain SDL's one-based button ID. */
    public static boolean nativeMouseDown(long window, int button) {
        return button >= 1 && button <= 8 && SDLMouse.SDL_GetMouseFocus() == window
            && (SDLMouse.SDL_GetMouseState((FloatBuffer) null, null) & (1 << (button - 1))) != 0;
    }
    public static String keyName(int legacyKey) {
        int scan = LegacyKeys.scancode(legacyKey);
        return scan < 0 ? null : SDLKeyboard.SDL_GetScancodeName(scan);
    }
}
