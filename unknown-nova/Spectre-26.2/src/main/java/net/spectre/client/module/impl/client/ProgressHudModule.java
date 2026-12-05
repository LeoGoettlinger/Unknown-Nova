/* Countdown and milestone concept adapted from Donut Client ProgressBarHud/ProgressTimers.
 * Copyright (c) 2026 Donut Client contributors. MIT; see LICENSE_donut.
 * Uses Nova's existing ImGui HUD and settings instead of Donut's shaders. */
package net.spectre.client.module.impl.client;

import imgui.ImDrawList;
import imgui.ImGui;
import java.util.List;
import net.spectre.client.chat.ModuleChat;
import net.spectre.client.config.NovaPaths;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.spectre.client.event.Stage;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.gui.GuiPalette;
import net.spectre.client.gui.progress.ProgressCountdown;
import net.spectre.client.gui.progress.ProgressHudLayout;
import net.spectre.client.gui.progress.ProgressSnapshotStore;
import net.spectre.client.module.ClientModule;
import net.spectre.client.module.HudOverlayProvider;
import net.spectre.client.module.ModuleCategory;
import net.spectre.client.module.setting.ActionSetting;
import net.spectre.client.module.setting.NumberSetting;

public final class ProgressHudModule extends ClientModule implements HudOverlayProvider {
    private final ProgressCountdown[] timers = {
            new ProgressCountdown(System::nanoTime, 3600), new ProgressCountdown(System::nanoTime, 3600), new ProgressCountdown(System::nanoTime, 3600)
    };
    private final NumberSetting stages = addSetting("completed-stages", new NumberSetting("Completed stages", 0, 0, 3).step(1));
    private final NumberSetting bases = addSetting("bases-found", new NumberSetting("Bases found (manual)", 0, 0, 999999).step(1));
    private final NumberSetting scale = addSetting("scale", new NumberSetting("Scale", 1, .5F, 2).step(.05F));
    private final NumberSetting x = addSetting("x", new NumberSetting("X position", .5F, 0, 1));
    private final NumberSetting y = addSetting("y", new NumberSetting("Y position", .12F, 0, 1));
    private final NumberSetting duration1 = addSetting("duration-1", new NumberSetting("Overworld seconds", 3600, 1, 359999).step(1));
    private final NumberSetting duration2 = addSetting("duration-2", new NumberSetting("Nether seconds", 3600, 1, 359999).step(1));
    private final NumberSetting duration3 = addSetting("duration-3", new NumberSetting("End seconds", 3600, 1, 359999).step(1));
    private ProgressSnapshotStore snapshots;
    private String snapshotStatus = "No snapshot action yet.";
    private ClientLevel world;
    private LocalPlayer player;

    public ProgressHudModule() {
        super("progress-hud", "Progress HUD", "Local Donut-inspired milestones and three manually controlled real-time countdowns.", ModuleCategory.DONUT);
        duration1.onChange(() -> timers[0].setDuration(duration1.getInt()));
        duration2.onChange(() -> timers[1].setDuration(duration2.getInt()));
        duration3.onChange(() -> timers[2].setDuration(duration3.getInt()));
        addSetting("start-1", new ActionSetting("Start / resume Overworld", () -> start(0)));
        addSetting("pause-1", new ActionSetting("Pause Overworld", timers[0]::pause));
        addSetting("reset-1", new ActionSetting("Reset Overworld", timers[0]::reset));
        addSetting("start-2", new ActionSetting("Start / resume Nether", () -> start(1)));
        addSetting("pause-2", new ActionSetting("Pause Nether", timers[1]::pause));
        addSetting("reset-2", new ActionSetting("Reset Nether", timers[1]::reset));
        addSetting("start-3", new ActionSetting("Start / resume End", () -> start(2)));
        addSetting("pause-3", new ActionSetting("Pause End", timers[2]::pause));
        addSetting("reset-3", new ActionSetting("Reset End", timers[2]::reset));
        addSetting("edit-position", new ActionSetting("Edit HUD position", () -> {
            var mc = Minecraft.getInstance();
            mc.gui.setScreen(new net.spectre.client.gui.ProgressHudEditorScreen(mc.gui.screen(), this));
        }));
        addSetting("save-timers", new ActionSetting("Save timer snapshot (local)", this::saveTimers));
        addSetting("restore-timers", new ActionSetting("Restore timer snapshot (paused)", this::restoreTimers));
    }

    @Override protected void onEnable() { observeSession(); on(TickEvent.TYPE, Stage.POST, event -> observeSession()); }
    @Override protected void onDisable() { pauseAll(); world = null; player = null; }
    private void pauseAll() { for (var timer : timers) timer.pause(); }
    private void observeSession() {
        var mc = Minecraft.getInstance();
        if (world != mc.level || player != mc.player) { pauseAll(); world = mc.level; player = mc.player; }
        if (world == null || player == null) pauseAll();
    }
    private void start(int index) {
        if (!isEnabled()) return;
        observeSession();
        if (world != null && player != null) timers[index].start();
    }
    private ProgressSnapshotStore snapshotStore() {
        if (snapshots == null) snapshots = new ProgressSnapshotStore(NovaPaths.config().resolve("progress-timers.json"));
        return snapshots;
    }
    private void saveTimers() {
        var state = new ProgressSnapshotStore.Snapshot(List.of(
                new ProgressSnapshotStore.Timer(duration1.getInt(), timers[0].remainingMillis()),
                new ProgressSnapshotStore.Timer(duration2.getInt(), timers[1].remainingMillis()),
                new ProgressSnapshotStore.Timer(duration3.getInt(), timers[2].remainingMillis())));
        boolean saved = snapshotStore().save(state);
        snapshotStatus = saved ? "Timer snapshot saved locally. Restore will leave all timers paused."
                : "Snapshot not saved. " + snapshotStore().warning();
        ModuleChat.send(this, snapshotStatus); // Local client chat only, never a server message.
    }
    private void restoreTimers() {
        var loaded = snapshotStore().load();
        if (loaded.isEmpty()) {
            snapshotStatus = snapshotStore().warning() == null ? "No timer snapshot saved yet; timers unchanged."
                    : "Snapshot not restored. " + snapshotStore().warning();
        } else {
            // The complete file/schema/bounds are validated before changing any timer.
            var state = loaded.orElseThrow();
            pauseAll();
            duration1.set(state.timers().get(0).durationSeconds());
            duration2.set(state.timers().get(1).durationSeconds());
            duration3.set(state.timers().get(2).durationSeconds());
            for (int i = 0; i < 3; i++) timers[i].restoreRemaining(state.timers().get(i).remainingMillis());
            snapshotStatus = "Timer snapshot restored. All timers are paused; use Start to resume.";
        }
        ModuleChat.send(this, snapshotStatus);
    }
    public String snapshotStatus() { return snapshotStatus; }

    public long remainingMillis(int index) { return timers[index].remainingMillis(); }
    public boolean isRunning(int index) { return timers[index].isRunning(); }
    @Override public boolean isHudOverlayEnabled() { return isEnabled(); }

    @Override public void renderHudOverlay(ImDrawList dl, float width, float height) {
        var mc = Minecraft.getInstance();
        if (!isEnabled() || mc.player == null || mc.level == null || mc.gui.hud.isHidden()) return;
        renderEditorPreview(dl, width, height);
    }
    public ProgressHudLayout.Bounds editorBounds(float width, float height) {
        return ProgressHudLayout.fit(width, height, scale.get(), x.get(), y.get());
    }
    public float editorX() { return x.get(); }
    public float editorY() { return y.get(); }
    public void setEditorPosition(float nextX, float nextY) { x.set(nextX); y.set(nextY); }

    /** Rendering only: no enable/start/load/save side effects. */
    public void renderEditorPreview(ImDrawList dl, float width, float height) {
        var b = editorBounds(width, height);
        float s = b.scale();
        if (s <= 0) return;
        dl.pushClipRect(b.x(), b.y(), b.x() + b.width(), b.y() + b.height(), true);
        try {
            dl.addRectFilled(b.x(), b.y(), b.x() + b.width(), b.y() + b.height(), GuiPalette.abgr(0xE51A1D26), 8 * s);
            String[] names = {"Overworld", "Nether", "End"};
            int[] colors = {0xFF9AE6B2, 0xFFFF987F, 0xFFC3ADFF};
            for (int i = 0; i < 3; i++) {
                float left = b.x() + (12 + i * 110) * s;
                int color = GuiPalette.abgr(colors[i]);
                text(dl, left, b.y() + 10 * s, s, color, (i < stages.getInt() ? "[+] " : "[ ] ") + names[i]);
                long remaining = timers[i].remainingMillis();
                text(dl, left, b.y() + 36 * s, s, remaining == 0 ? GuiPalette.abgr(0xFFFF9A9F) : color, timers[i].formattedTime());
                text(dl, left, b.y() + 57 * s, s * .8F, GuiPalette.abgr(0xFFBBC3D0), remaining == 0 ? "Expired" : timers[i].isRunning() ? "Running" : "Paused");
                dl.addRectFilled(left, b.y() + 80 * s, left + 98 * s, b.y() + 85 * s, GuiPalette.abgr(0xFF383E4A), 2 * s);
                dl.addRectFilled(left, b.y() + 80 * s, left + 98 * s * timers[i].fraction(), b.y() + 85 * s, color, 2 * s);
            }
            text(dl, b.x() + 12 * s, b.y() + 98 * s, s, GuiPalette.abgr(0xFFE9ECF3), "Bases found (manual): " + bases.getInt());
        } finally { dl.popClipRect(); }
    }
    private static void text(ImDrawList dl, float x, float y, float scale, int color, String text) {
        dl.addText(ImGui.getFont(), Math.max(1, Math.round(13 * scale)), x, y, color, text);
    }
}
