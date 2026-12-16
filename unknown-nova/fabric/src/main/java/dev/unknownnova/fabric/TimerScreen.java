package dev.unknownnova.fabric;

import dev.unknownnova.core.ModuleRegistry;
import dev.unknownnova.core.features.timers.CountdownDuration;
import dev.unknownnova.core.features.timers.CountdownTimers;
import dev.unknownnova.core.features.timers.ProgressTimerModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Own native controls. No Donut/Spectre workspace, assets or widgets copied. */
final class TimerScreen extends Screen {
    private final ModuleRegistry modules;
    private final ProgressTimerModule feature;
    private final Screen back;
    private final String[] drafts = new String[CountdownTimers.COUNT];
    private Button toggle;
    private String notice = "Dauer ändern pausiert und setzt nur den gewählten Timer zurück.";
    TimerScreen(ModuleRegistry modules, ProgressTimerModule feature) {
        this(modules,feature,null);
    }
    TimerScreen(ModuleRegistry modules, ProgressTimerModule feature, Screen back) {
        super(Component.literal("Unknown Nova · Progress Timers")); this.modules = modules; this.feature = feature; this.back = back;
        for (int i = 0; i < drafts.length; i++) drafts[i] = CountdownDuration.format(feature.timers().durationSeconds(i));
    }
    @Override protected void init() {
        int x = Math.max(8, (width - 304) / 2);
        toggle = addRenderableWidget(Button.builder(Component.empty(), b -> {
            if (modules.state(ProgressTimerModule.ID) == ModuleRegistry.State.FAULTED) { modules.resetFault(ProgressTimerModule.ID); notice = "Fehler zurückgesetzt. Erneut bewusst einschalten."; }
            else if (feature.active()) modules.disable(ProgressTimerModule.ID); else modules.enable(ProgressTimerModule.ID);
            label();
        }).bounds(x, 35, 200, 20).build());
        label();
        addRenderableWidget(Button.builder(Component.literal("Fortschritt"),b->minecraft.gui.setScreen(new ProgressScreen(this,feature))).bounds(x+204,35,96,20).build());
        for (int i = 0; i < CountdownTimers.COUNT; i++) {
            final int index = i; int y = 76 + i * 42;
            EditBox duration = addRenderableWidget(new EditBox(font, x, y, 78, 20, Component.literal("Timer " + (i + 1) + " Dauer HH:MM:SS")));
            duration.setMaxLength(8); duration.setValue(drafts[i]); duration.setResponder(v -> drafts[index] = v);
            addRenderableWidget(Button.builder(Component.literal("Setzen"), b -> {
                var parsed = CountdownDuration.parse(duration.getValue());
                if (parsed.isEmpty()) { notice = "Ungültige Dauer: HH:MM:SS, 00:00:01 bis 99:59:59."; return; }
                feature.timers().setDurationSeconds(index, parsed.getAsInt());
                duration.setValue(CountdownDuration.format(parsed.getAsInt())); notice = "Timer " + (index + 1) + " pausiert und zurückgesetzt.";
            }).bounds(x + 82, y, 52, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Start/Pause"), b -> {
                if (feature.timers().running(index)) feature.timers().pause(index);
                else if (feature.active()) feature.start(index);
                else notice = "Zuerst das Modul bewusst einschalten; kein automatischer Start.";
            }).bounds(x + 138, y, 96, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Reset"), b -> feature.timers().reset(index)).bounds(x + 238, y, 62, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Zurück"), b -> onClose()).bounds(x, height - 32, 90, 20).build());
    }
    private void label() { toggle.setMessage(Component.literal("Progress Timers · " + modules.state(ProgressTimerModule.ID))); }
    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0xcc0e0d15);
        NovaTheme.rounded(graphics,6,6,width-12,height-12,8,NovaTheme.PANEL);
        int x = Math.max(8, (width - 304) / 2);
        graphics.text(font, "UNKNOWN NOVA · PROGRESS TIMERS", x, 15, NovaTheme.TEXT);
        for (int i = 0; i < CountdownTimers.COUNT; i++) graphics.text(font, "Timer " + (i + 1) + " · " + feature.timers().formatted(i) + (feature.timers().running(i) ? " · läuft" : " · pausiert"), x, 64 + i * 42, NovaTheme.MUTED);
        graphics.text(font, font.plainSubstrByWidth(notice, Math.max(1, width - 16)), 8, height - 47, NovaTheme.MUTED);
        NovaTheme.prepare(children());
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        NovaTheme.buttons(graphics,font,children());
    }
    @Override public void onClose(){minecraft.gui.setScreen(back!=null?back:new NovaScreen(modules,feature));}
    @Override public boolean isPauseScreen() { return false; }
}
