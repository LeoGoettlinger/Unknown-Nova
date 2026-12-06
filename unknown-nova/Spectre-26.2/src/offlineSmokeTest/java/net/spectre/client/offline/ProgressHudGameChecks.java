package net.spectre.client.offline;

import java.util.HashMap;
import java.nio.file.Files;
import net.spectre.client.config.NovaPaths;
import net.spectre.client.gui.progress.ProgressSnapshotStore;
import java.util.Map;
import java.util.function.BooleanSupplier;
import imgui.ImGui;
import net.minecraft.client.Minecraft;
import net.spectre.client.gui.ImGuiScreen;
import net.spectre.client.gui.HudRenderer;
import net.spectre.client.gui.ProgressHudEditorScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.gui.components.Button;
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
    private ProgressEditorGameChecks editorInput;
    private Runnable previousOverlay;
    private BooleanSupplier previousWork;
    private boolean installed, drawn, editorDrawn, closed;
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
                var snapshotFile = NovaPaths.config().resolve("progress-timers.json");
                require(!Files.exists(snapshotFile), "snapshot fixture must start fresh");
                require(module.isRunning(0), "save fixture expected running timer");
                action("save-timers");
                var saved = new ProgressSnapshotStore(snapshotFile).load().orElseThrow();
                require(module.isRunning(0) && saved.timers().get(0).remainingMillis() < 30000, "save should capture without pausing live timer");
                var fresh = new ProgressHudModule();
                require(!fresh.isEnabled() && fresh.remainingMillis(0) == 3600000, "fresh module must not auto-load/start");
                ((ActionSetting) fresh.settings().stream().filter(s -> s.id().equals("restore-timers")).findFirst().orElseThrow()).run();
                require(!fresh.isEnabled(), "restore enabled a fresh module");
                for (int i = 0; i < 3; i++) require(!fresh.isRunning(i) && fresh.remainingMillis(i) == saved.timers().get(i).remainingMillis(), "fresh module paused disk restore");
                number("duration-1").set(60); action("restore-timers");
                require(number("duration-1").getInt() == 30 && module.remainingMillis(0) == saved.timers().get(0).remainingMillis() && !module.isRunning(0), "restore must restore duration and exact paused remaining time");
                // An out-of-band edit must refuse BOTH cached restore and later overwrite.
                String external = Files.readString(snapshotFile) + " "; Files.writeString(snapshotFile, external);
                long beforeRefusal = module.remainingMillis(0); action("restore-timers"); action("save-timers");
                require(module.snapshotStatus().startsWith("Snapshot not saved") && module.remainingMillis(0) == beforeRefusal
                        && Files.readString(snapshotFile).equals(external), "external snapshot edit was not preserved");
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
                checkEditorInput();
                managerEditorProbe();
                phase = 4;
            }
            case 4 -> {
                if (!editorDrawn) return false;
                var editor = (ProgressHudEditorScreen) mc.gui.screen();
                require(editor.keyPressed(new KeyEvent(256, 0, 0)), "Escape was not handled");
                require(mc.gui.screen() instanceof ImGuiScreen, "editor did not restore parent");
                require(!module.isEnabled(), "editor close enabled module");
                action("edit-position");
                editorInput = new ProgressEditorGameChecks(mc, module); phase = 5;
            }
            case 5 -> {
                if (!editorInput.tick()) return false;
                close();
                System.out.println("PROGRESS_HUD_GAME: PASS registry/actions, real countdown, disk snapshot/fresh paused restore/external edit refusal, disable/edit pause, editor synthetic Screen/registered GLFW key/focus/native-resize checks and actual ImGui HUD/editor draw-command probes (not visual certification)");
                return true;
            }
            default -> throw new AssertionError("Unexpected progress HUD phase");
        }
        return false;
    }
    private void checkEditorInput() throws Exception {
        module.setEnabled(false);
        long[] remaining = {module.remainingMillis(0), module.remainingMillis(1), module.remainingMillis(2)};
        action("edit-position");
        require(mc.gui.screen() instanceof ProgressHudEditorScreen, "registered editor action did not open screen");
        var editor = (ProgressHudEditorScreen) mc.gui.screen();
        var active = ImGuiManager.class.getDeclaredField("activeRenderer"); active.setAccessible(true);
        require(active.get(ImGuiManager.getInstance()) == null, "editor would swallow vanilla key input");
        require(HudRenderer.getInstance().hasWork(), "disabled editor preview not scheduled");
        float w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        module.setEditorPosition(.5F, .5F);
        var before = module.editorBounds(w, h);
        require(editor.keyPressed(new KeyEvent(262, 0, 0)), "right arrow not consumed");
        near(module.editorBounds(w, h).x(), before.x() + 1, "one physical pixel arrow");
        editor.keyPressed(new KeyEvent(264, 0, 1));
        near(module.editorBounds(w, h).y(), before.y() + 10, "ten physical pixel Shift arrow");
        // Continuous normalized coordinates must survive normal setting serialization, not snap to 1%.
        var fresh = new ProgressHudModule();
        var freshX = (NumberSetting) fresh.settings().stream().filter(n -> n.id().equals("x")).findFirst().orElseThrow();
        freshX.deserialize(number("x").serialize());
        near(fresh.editorBounds(w, h).x(), module.editorBounds(w, h).x(), "serialized sub-percent position");
        var b = module.editorBounds(w, h);
        double gx = (b.x() + b.width() / 2) / w * editor.width;
        double gy = (b.y() + b.height() / 2) / h * editor.height;
        var press = new MouseButtonEvent(gx, gy, new MouseButtonInfo(0, 0));
        require(editor.mouseClicked(press, false), "panel did not grab");
        var move = new MouseButtonEvent(gx + 20 / w * editor.width, gy + 10 / h * editor.height, press.buttonInfo());
        require(editor.mouseDragged(move, 20 / w * editor.width, 10 / h * editor.height), "drag not consumed");
        near(module.editorBounds(w, h).x(), b.x() + 20, "drag X / grab offset / GUI conversion");
        near(module.editorBounds(w, h).y(), b.y() + 10, "drag Y / grab offset / GUI conversion");
        editor.mouseReleased(move);
        float released = module.editorX();
        editor.mouseDragged(press, -20, -10);
        near(module.editorX(), released, "release must stop dragging");
        ((Button) editor.children().stream().filter(child -> child instanceof Button button
                && button.getMessage().getString().equals("Reset position")).findFirst().orElseThrow()).onPress(new KeyEvent(257, 0, 0));
        near(module.editorX(), .5F, "Reset X"); near(module.editorY(), .12F, "Reset Y");
        for (int i = 0; i < 3; i++) require(!module.isRunning(i) && module.remainingMillis(i) == remaining[i], "editor altered paused timer");
        require(!module.isEnabled(), "editor enabled module");
    }
    private void managerEditorProbe() {
        ImGuiManager.getInstance().setOverlayRenderer(() -> {
            if (previousOverlay != null) previousOverlay.run();
            if (editorDrawn) return;
            require(mc.gui.screen() instanceof ProgressHudEditorScreen, "preview screen lost");
            var dl = ImGui.getBackgroundDrawList(); int before = dl.getVtxCurrentIdx();
            HudRenderer.getInstance().render();
            require(dl.getVtxCurrentIdx() != before, "normal renderer emitted no disabled-editor geometry");
            editorDrawn = true;
        }, () -> true);
    }
    private static void near(float a, float b, String message) { require(Math.abs(a - b) < .002F, message + ": " + a + " != " + b); }
    private NumberSetting number(String id) { return (NumberSetting) module.settings().stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow(); }
    private void action(String id) { ((ActionSetting) module.settings().stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow()).run(); }
    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError("PROGRESS_HUD_GAME: " + message); }
    @Override public void close() {
        if (closed) return; closed = true;
        if (editorInput != null) editorInput.close();
        if (installed) { ImGuiManager.getInstance().setOverlayRenderer(previousOverlay, previousWork); installed = false; }
        module.setEnabled(false);
        if (mc.gui.screen() != null) mc.gui.setScreen(null);
        for (var entry : original.entrySet()) entry.getKey().set(entry.getValue());
    }
}
