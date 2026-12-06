package net.spectre.client.offline;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.spectre.client.module.ClientModule;
import net.spectre.client.module.ModuleRegistry;
import net.spectre.client.module.impl.misc.FreecamModule;
import net.spectre.client.module.impl.render.CustomFovModule;
import net.spectre.client.module.impl.render.ZoomModule;
import net.spectre.client.module.setting.BooleanSetting;
import net.spectre.client.module.setting.ModeSetting;
import net.spectre.client.module.setting.NumberSetting;
import org.lwjgl.glfw.GLFW;

/** Synthetic registered GLFW wheel route and actual Camera FOV hook; not physical hardware. */
final class ZoomScrollGameChecks implements AutoCloseable {
    @FunctionalInterface private interface Check { void run() throws Exception; }
    private final Minecraft mc;
    private final ZoomModule zoom;
    private final CustomFovModule custom;
    private final NumberSetting factor, smoothing, sensitivity, customFov;
    private final ModeSetting response;
    private final BooleanSetting scroll, cinematic;
    private final float oldFactor, oldSmoothing, oldSensitivity, oldCustom;
    private final String oldResponse;
    private final boolean oldScroll, oldCinematic, oldFocus, oldSmoothCamera;
    private final double oldMouseSensitivity;
    private final int oldSlot;
    private final Deque<Check> checks = new ArrayDeque<>();
    private Method fovMethod;
    private int ticks;
    private boolean closed;

    ZoomScrollGameChecks(Minecraft mc) {
        this.mc = mc;
        zoom = ModuleRegistry.get(ZoomModule.class); custom = ModuleRegistry.get(CustomFovModule.class);
        require(mc.level != null && mc.player != null && mc.gui.screen() == null && mc.gui.overlay() == null, "loaded fixture");
        require(zoom != null && custom != null && !zoom.isEnabled() && !custom.isEnabled() && FreecamModule.active == null, "inactive fixture");
        factor = number(zoom, "zoom"); smoothing = number(zoom, "smoothness"); sensitivity = number(zoom, "scroll-sensitivity");
        customFov = number(custom, "fov"); response = (ModeSetting) zoom.settings().stream().filter(s -> s.id().equals("scroll-response")).findFirst().orElseThrow();
        scroll = bool(zoom, "scroll"); cinematic = bool(zoom, "cinematic");
        oldFactor = factor.get(); oldSmoothing = smoothing.get(); oldSensitivity = sensitivity.get(); oldCustom = customFov.get();
        oldResponse = response.get(); oldScroll = scroll.get(); oldCinematic = cinematic.get();
        oldFocus = mc.isWindowActive(); oldSmoothCamera = mc.options.smoothCamera; oldMouseSensitivity = mc.options.sensitivity().get();
        oldSlot = mc.player.getInventory().getSelectedSlot();
    }
    boolean tick() throws Exception {
        require(++ticks < 100, "timeout");
        if (ticks == 1) { setup(); return false; }
        if (!checks.isEmpty()) { checks.removeFirst().run(); return false; }
        require(mc.options.smoothCamera == oldSmoothCamera && mc.options.sensitivity().get() == oldMouseSensitivity, "scroll path wrote camera preferences");
        close();
        System.out.println("ZOOM_SCROLL_GAME: PASS synthetic registered GLFW wheel Legacy/Scaled/fractional/sensitivity/zero/bounds/screen/focus, actual Camera Custom FOV composition and vanilla hotbar release; not physical input/pixel certification");
        return true;
    }
    private void setup() throws Exception {
        require(response.is("Legacy") && sensitivity.get() == 1 && !sensitivity.isVisible(), "defaults/visibility");
        focus(true); smoothing.set(0); cinematic.set(false); factor.set(4); customFov.set(110); custom.setEnabled(true); zoom.setEnabled(true);
        var methods = Arrays.stream(Camera.class.getDeclaredMethods()).filter(m -> m.getName().equals("calculateFov")).toList();
        require(methods.size() == 1, "Camera calculateFov methods: " + Arrays.toString(Camera.class.getDeclaredMethods()));
        fovMethod = methods.getFirst(); fovMethod.setAccessible(true);
        near(fov(), 110 / 4F, "initial actual FOV composition");
        wheel(() -> {}, .25, 4.8F, false, "legacy fractional event is whole step");
        wheel(() -> { zoom.setEnabled(false); zoom.setEnabled(true); response.set("Scaled"); require(sensitivity.isVisible(), "scaled visibility"); }, .5, (float)(4 * Math.sqrt(1.2)), false, "scaled half delta");
        wheel(() -> {}, .5, 4.8F, false, "two half deltas");
        wheel(() -> sensitivity.set(2), 1, 6.912F, false, "sensitivity two");
        wheel(() -> sensitivity.set(0), 1, 6.912F, true, "zero releases vanilla hotbar");
        wheel(() -> { sensitivity.set(1); scroll.set(false); require(!response.isVisible() && !sensitivity.isVisible(), "scroll controls hidden"); }, 1, 6.912F, true, "scroll option off");
        wheel(() -> scroll.set(true), 100, 50, false, "upper bound");
        wheel(() -> {}, 1, 50, false, "upper bound stays owned");
        wheel(() -> {}, -100, 1.1F, false, "lower bound");
        wheel(() -> {}, -1, 1.1F, false, "lower bound stays owned");
        checks.add(() -> {
            mc.gui.setScreen(new Screen(Component.literal("Zoom scroll test")) {});
            require(!ZoomModule.scroll(1), "direct screen guard");
            nativeWheel(1);
        });
        checks.add(() -> { near(fov(), 110 / 1.1F, "screen wheel did not change target"); mc.gui.setScreen(null); });
        checks.add(() -> { focus(false); require(!ZoomModule.scroll(1), "unfocused direct guard"); nativeWheel(1); });
        checks.add(() -> { near(fov(), 110 / 1.1F, "unfocused wheel did not change target"); focus(true); mc.gui.setScreen(null); });
        wheel(() -> zoom.setEnabled(false), 1, 1, true, "disable releases zoom/hotbar");
        wheel(() -> zoom.setEnabled(true), 1, 4.8F, false, "reenable starts configured target");
        checks.add(() -> { zoom.setEnabled(false); near(fov(), 110, "custom remains after zoom release"); custom.setEnabled(false); });
    }
    private void wheel(Check setup, double amount, float target, boolean passThrough, String label) {
        checks.add(() -> { setup.run(); mc.player.getInventory().setSelectedSlot(4); nativeWheel(amount); });
        checks.add(() -> {
            near(fov(), 110 / target, label);
            boolean changed = mc.player.getInventory().getSelectedSlot() != 4;
            require(changed == passThrough, label + " hotbar ownership: " + mc.player.getInventory().getSelectedSlot());
        });
    }
    private float fov() throws Exception {
        Object[] args = new Object[fovMethod.getParameterCount()];
        for (int i = 0; i < args.length; i++) {
            Class<?> type = fovMethod.getParameterTypes()[i];
            if (type == float.class) args[i] = .5F;
            else if (type == boolean.class) args[i] = true;
            else throw new AssertionError("ZOOM_SCROLL_GAME: unsupported FOV argument " + fovMethod);
        }
        return ((Number) fovMethod.invoke(mc.gameRenderer.mainCamera(), args)).floatValue();
    }
    private void nativeWheel(double amount) {
        long handle = mc.getWindow().handle(); var callback = GLFW.glfwSetScrollCallback(handle, null);
        require(callback != null, "registered wheel callback");
        GLFW.glfwSetScrollCallback(handle, callback);
        callback.invoke(handle, 0, amount); // Game/ImGui-owned callback: never free it.
    }
    private void focus(boolean active) {
        long handle = mc.getWindow().handle(); var callback = GLFW.glfwSetWindowFocusCallback(handle, null);
        require(callback != null, "registered focus callback");
        try { callback.invoke(handle, active); } finally { GLFW.glfwSetWindowFocusCallback(handle, callback); }
        require(mc.isWindowActive() == active, "focus state");
    }
    private static NumberSetting number(ClientModule module, String id) { return (NumberSetting) module.settings().stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow(); }
    private static BooleanSetting bool(ClientModule module, String id) { return (BooleanSetting) module.settings().stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow(); }
    private static void near(float actual, float expected, String label) { require(Float.isFinite(actual) && Math.abs(actual - expected) < .003F, label + ": " + actual + " != " + expected); }
    private static void require(boolean condition, String label) { if (!condition) throw new AssertionError("ZOOM_SCROLL_GAME: " + label); }
    @Override public void close() {
        if (closed) return; closed = true;
        mc.gui.setScreen(null); zoom.setEnabled(false); custom.setEnabled(false);
        // Clear the existing smoothing tail before restoring the original smoothness.
        ZoomModule.fov(110);
        factor.set(oldFactor); smoothing.set(oldSmoothing); sensitivity.set(oldSensitivity); customFov.set(oldCustom);
        response.set(oldResponse); scroll.set(oldScroll); cinematic.set(oldCinematic);
        mc.player.getInventory().setSelectedSlot(oldSlot); focus(oldFocus);
    }
}
