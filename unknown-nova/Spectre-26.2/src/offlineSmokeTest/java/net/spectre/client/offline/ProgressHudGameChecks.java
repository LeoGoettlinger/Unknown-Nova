package net.spectre.client.offline;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import imgui.ImGui;
import net.minecraft.client.Minecraft;
import net.spectre.client.gui.ImGuiScreen;
import net.spectre.client.imgui.ImGuiManager;
import net.spectre.client.module.HudOverlayProvider;
import net.spectre.client.module.ModuleRegistry;
import net.spectre.client.module.impl.client.ProgressHudModule;
import net.spectre.client.module.setting.ActionSetting;
import net.spectre.client.module.setting.NumberSetting;

/** Registered module/actions, actual monotonic wait and draw-command probe in a real ImGui frame. */
final class ProgressHudGameChecks implements AutoCloseable {
    private final Minecraft mc;
    private final ProgressHudModule module;
    private final Map<NumberSetting, Float> original = new HashMap<>();
    private Runnable previousOverlay;
    private BooleanSupplier previousWork;
    private boolean installed, drawn, closed;
    private int phase, ticks;
    private long started, paused;

    ProgressHudGameChecks(Minecraft mc) {
        this.mc = mc; module = ModuleRegistry.get(ProgressHudModule.class);
        require(module != null && !module.isEnabled() && mc.player != null && mc.gui.screen() == null, "fixture / inactive registry module");
        require(ModuleRegistry.instancesOf(HudOverlayProvider.class).contains(module), "HUD provider not in shared registry");
        for (var setting : module.settings()) if (setting instanceof NumberSetting number) original.put(number, number.get());
    }

    boolean tick() throws Exception {
        require(++ticks < 120, "timeout phase " + phase);
        switch (phase) {
            case 0 -> {
                for (int i = 0; i < 3; i++) require(!module.isRunning(i) && module.remainingMillis(i) == 3600000, "fresh timers must be paused/full");
                action("start-1"); require(!module.isRunning(0), "disabled Start ran");
                number("duration-1").set(30); number("duration-2").set(40); number("duration-3").set(50);
                number("completed-stages").set(2); number("bases-found").set(42);
                module.setEnabled(true);
                for (int i = 1; i <= 3; i++) { action("start-" + i); require(module.isRunning(i - 1), "Start action"); action("pause-" + i); require(!module.isRunning(i - 1), "Pause action"); action("reset-" + i); }
                action("start-1"); started = System.nanoTime(); phase = 1;
            }
            case 1 -> {
                if (System.nanoTime() - started < 200_000_000L) return false;
                require(module.remainingMillis(0) < 30000 && module.isRunning(0), "real monotonic countdown did not advance");
                require(module.remainingMillis(1) == 40000 && module.remainingMillis(2) == 50000, "independent paused timers advanced");
                action("reset-1"); require(module.remainingMillis(0) == 30000 && !module.isRunning(0), "Reset action");
                action("start-3"); module.setEnabled(false); paused = module.remainingMillis(2);
                module.renderHudOverlay(null, 1920, 1080); // Disabled guard must not access a draw list.
                started = System.nanoTime(); phase = 2;
            }
            case 2 -> {
                if (System.nanoTime() - started < 200_000_000L) return false;
                require(module.remainingMillis(2) == paused && !module.isRunning(2), "disable failed to capture/pause");
                module.setEnabled(true); require(!module.isRunning(2), "reenable resumed without user action");
                action("start-3"); number("duration-3").set(1);
                require(module.remainingMillis(2) == 1000 && !module.isRunning(2), "duration edit failed to reset/pause");
                // Retain and chain the existing callback. This external driver does not add production telemetry.
                var manager = ImGuiManager.getInstance();
                var renderer = ImGuiManager.class.getDeclaredField("overlayRenderer"); renderer.setAccessible(true);
                var work = ImGuiManager.class.getDeclaredField("overlayHasWork"); work.setAccessible(true);
                previousOverlay = (Runnable) renderer.get(manager); previousWork = (BooleanSupplier) work.get(manager);
                installed = true;
                manager.setOverlayRenderer(() -> {
                    if (previousOverlay != null) previousOverlay.run();
                    if (drawn) return;
                    var dl = ImGui.getBackgroundDrawList(); int before = dl.getVtxCurrentIdx();
                    module.renderHudOverlay(dl, ImGui.getIO().getDisplaySizeX(), ImGui.getIO().getDisplaySizeY());
                    require(dl.getVtxCurrentIdx() != before, "enabled HUD emitted no geometry in actual ImGui frame");
                    drawn = true;
                }, () -> true);
                mc.gui.setScreen(new ImGuiScreen()); phase = 3;
            }
            case 3 -> {
                if (!drawn) return false;
                close();
                System.out.println("PROGRESS_HUD_GAME: PASS registry/actions, real countdown, disable/edit pause and actual ImGui draw-command probe (not visual certification)");
                return true;
            }
            default -> throw new AssertionError("Unexpected progress HUD phase");
        }
        return false;
    }
    private NumberSetting number(String id) { return (NumberSetting) module.settings().stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow(); }
    private void action(String id) { ((ActionSetting) module.settings().stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow()).run(); }
    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError("PROGRESS_HUD_GAME: " + message); }
    @Override public void close() {
        if (closed) return; closed = true;
        if (installed) { ImGuiManager.getInstance().setOverlayRenderer(previousOverlay, previousWork); installed = false; }
        module.setEnabled(false);
        if (mc.gui.screen() != null) mc.gui.setScreen(null);
        for (var entry : original.entrySet()) entry.getKey().set(entry.getValue());
    }
}
