package net.spectre.client.offline;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.spectre.client.gui.ImGuiScreen;
import net.spectre.client.gui.ProgressHudEditorScreen;
import net.spectre.client.module.impl.client.ProgressHudModule;
import net.spectre.client.module.setting.ActionSetting;
import org.lwjgl.glfw.GLFW;

/** Synthetic registered GLFW callbacks, plus a real native window resize; not physical-device input. */
final class ProgressEditorGameChecks implements AutoCloseable {
    private final Minecraft mc;
    private final ProgressHudModule module;
    private final ProgressHudEditorScreen editor;
    private final boolean oldFocus;
    private final int oldWidth, oldHeight, targetWidth, targetHeight;
    private final long[] paused;
    private float beforeX, beforeY;
    private int phase, ticks;
    private boolean closed;

    ProgressEditorGameChecks(Minecraft mc, ProgressHudModule module) {
        this.mc = mc; this.module = module;
        require(mc.gui.screen() instanceof ProgressHudEditorScreen && !module.isEnabled(), "disabled editor fixture");
        editor = (ProgressHudEditorScreen) mc.gui.screen();
        oldFocus = mc.isWindowActive();
        int[] w = new int[1], h = new int[1];
        GLFW.glfwGetWindowSize(mc.getWindow().handle(), w, h);
        oldWidth = w[0]; oldHeight = h[0];
        require(oldWidth >= 800 && oldHeight >= 500 && GLFW.glfwGetWindowMonitor(mc.getWindow().handle()) == 0, "windowed CI fixture size");
        targetWidth = oldWidth - 80; targetHeight = oldHeight - 40;
        paused = new long[]{module.remainingMillis(0), module.remainingMillis(1), module.remainingMillis(2)};
    }

    boolean tick() {
        require(++ticks < 120, "timeout phase " + phase);
        require(!module.isEnabled(), "input enabled module");
        for (int i = 0; i < 3; i++) require(!module.isRunning(i) && module.remainingMillis(i) == paused[i], "input changed paused timer " + i);
        switch (phase) {
            case 0 -> {
                focus(true); module.setEditorPosition(.5F, .5F);
                var b = module.editorBounds(pixelWidth(), pixelHeight()); beforeX = b.x(); beforeY = b.y();
                key(GLFW.GLFW_KEY_RIGHT, 0); phase = 1;
            }
            case 1 -> {
                sameEditor(); near(module.editorBounds(pixelWidth(), pixelHeight()).x(), beforeX + 1, "registered GLFW right route");
                near(module.editorBounds(pixelWidth(), pixelHeight()).y(), beforeY, "right must not change Y");
                key(GLFW.GLFW_KEY_DOWN, GLFW.GLFW_MOD_SHIFT); phase = 2;
            }
            case 2 -> {
                near(module.editorBounds(pixelWidth(), pixelHeight()).y(), beforeY + 10, "registered GLFW Shift route");
                beginDrag(); beforeX = module.editorX(); beforeY = module.editorY();
                focus(false); phase = 3;
            }
            case 3 -> {
                sameEditor(); require(!mc.isWindowActive(), "lost focus not retained until next client tick");
                // Minecraft's normal Screen tick must already have cancelled the held drag.
                require(!editor.isDragging(), "observed focus loss retained vanilla drag state");
                var move = mouseAtCenter(20, 10);
                require(!editor.mouseDragged(move, 20, 10), "inactive drag was consumed");
                require(!editor.mouseClicked(move, false), "inactive click was accepted");
                near(module.editorX(), beforeX, "inactive X"); near(module.editorY(), beforeY, "inactive Y");
                focus(true);
                editor.mouseDragged(mouseAtCenter(40, 20), 40, 20);
                near(module.editorX(), beforeX, "stale drag resumed after refocus");
                near(module.editorY(), beforeY, "stale Y drag resumed after refocus");
                beginDrag();
                GLFW.glfwSetWindowSize(mc.getWindow().handle(), targetWidth, targetHeight); phase = 4;
            }
            case 4 -> {
                if (!windowSize(targetWidth, targetHeight)) return false;
                sameEditor();
                require(editor.width == mc.getWindow().getGuiScaledWidth() && editor.height == mc.getWindow().getGuiScaledHeight(), "Screen did not resize with native window");
                require(!editor.isDragging(), "native resize retained vanilla drag state");
                editor.mouseDragged(mouseAtCenter(30, 20), 30, 20);
                near(module.editorX(), beforeX, "resize retained stale X grab"); near(module.editorY(), beforeY, "resize retained stale Y grab");
                beginDrag(); editor.mouseReleased(mouseAtCenter(0, 0));
                GLFW.glfwSetWindowSize(mc.getWindow().handle(), oldWidth, oldHeight); phase = 5;
            }
            case 5 -> {
                if (!windowSize(oldWidth, oldHeight)) return false;
                sameEditor();
                require(editor.width == mc.getWindow().getGuiScaledWidth() && editor.height == mc.getWindow().getGuiScaledHeight(), "Screen not restored after native resize");
                module.setEditorPosition(.7F, .6F);
                editor.setFocused(null); key(GLFW.GLFW_KEY_TAB, 0); phase = 6;
            }
            case 6 -> {
                require(editor.getFocused() == button("Reset position"), "GLFW Tab did not focus Reset");
                key(GLFW.GLFW_KEY_ENTER, 0); phase = 7;
            }
            case 7 -> {
                sameEditor(); near(module.editorX(), .5F, "GLFW Enter Reset X"); near(module.editorY(), .12F, "GLFW Enter Reset Y");
                key(GLFW.GLFW_KEY_TAB, 0); phase = 8;
            }
            case 8 -> {
                require(editor.getFocused() == button("Done"), "GLFW Tab did not focus Done");
                key(GLFW.GLFW_KEY_ENTER, 0); phase = 9;
            }
            case 9 -> {
                require(mc.gui.screen() instanceof ImGuiScreen, "GLFW Enter Done did not restore parent");
                ((ActionSetting) module.settings().stream().filter(s -> s.id().equals("edit-position")).findFirst().orElseThrow()).run();
                require(mc.gui.screen() instanceof ProgressHudEditorScreen, "second editor open failed");
                key(GLFW.GLFW_KEY_ESCAPE, 0); phase = 10;
            }
            case 10 -> {
                require(mc.gui.screen() instanceof ImGuiScreen, "GLFW Escape did not restore parent");
                close();
                System.out.println("PROGRESS_EDITOR_INPUT: PASS synthetic registered GLFW arrow/Shift/Tab/Enter/Escape route, observed focus-loss drag cancellation and native window resize/restore; not physical input or visual certification");
                return true;
            }
            default -> throw new AssertionError("Unexpected editor input phase " + phase);
        }
        return false;
    }
    private float pixelWidth() { return mc.getWindow().getWidth(); }
    private float pixelHeight() { return mc.getWindow().getHeight(); }
    private void sameEditor() { require(mc.gui.screen() == editor, "editor unexpectedly replaced"); }
    private boolean windowSize(int width, int height) {
        int[] w = new int[1], h = new int[1]; GLFW.glfwGetWindowSize(mc.getWindow().handle(), w, h);
        return w[0] == width && h[0] == height && mc.getWindow().getWidth() == width && mc.getWindow().getHeight() == height;
    }
    private MouseButtonEvent mouseAtCenter(float dx, float dy) {
        var b = module.editorBounds(pixelWidth(), pixelHeight());
        return new MouseButtonEvent((b.x() + b.width() / 2 + dx) / pixelWidth() * editor.width,
                (b.y() + b.height() / 2 + dy) / pixelHeight() * editor.height, new MouseButtonInfo(0, 0));
    }
    private void beginDrag() { require(editor.mouseClicked(mouseAtCenter(0, 0), false) && editor.isDragging(), "drag fixture did not grab"); }
    private Button button(String title) {
        return (Button) editor.children().stream().filter(c -> c instanceof Button b && b.getMessage().getString().equals(title)).findFirst().orElseThrow();
    }
    private void key(int key, int mods) {
        long handle = mc.getWindow().handle(); var callback = GLFW.glfwSetKeyCallback(handle, null);
        require(callback != null, "registered GLFW key callback missing");
        // Restore registration before invocation: Screen transitions must see the normal callback chain.
        GLFW.glfwSetKeyCallback(handle, callback);
        try { callback.invoke(handle, key, 0, GLFW.GLFW_PRESS, mods); }
        finally { callback.invoke(handle, key, 0, GLFW.GLFW_RELEASE, mods); }
        // Never free a callback owned by the game/ImGui backend.
    }
    private void focus(boolean active) {
        long handle = mc.getWindow().handle(); var callback = GLFW.glfwSetWindowFocusCallback(handle, null);
        require(callback != null, "registered GLFW focus callback missing");
        try { callback.invoke(handle, active); } finally { GLFW.glfwSetWindowFocusCallback(handle, callback); }
        require(mc.isWindowActive() == active, "focus callback state");
    }
    private static void near(float actual, float expected, String label) { require(Float.isFinite(actual) && Math.abs(actual - expected) < .002F, label + ": " + actual + " != " + expected); }
    private static void require(boolean value, String label) { if (!value) throw new AssertionError("PROGRESS_EDITOR_INPUT: " + label); }
    @Override public void close() {
        if (closed) return; closed = true;
        if (!windowSize(oldWidth, oldHeight)) GLFW.glfwSetWindowSize(mc.getWindow().handle(), oldWidth, oldHeight);
        focus(oldFocus);
    }
}
