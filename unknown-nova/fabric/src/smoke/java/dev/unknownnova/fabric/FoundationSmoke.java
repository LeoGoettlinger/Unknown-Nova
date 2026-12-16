package dev.unknownnova.fabric;

import dev.unknownnova.core.ModuleRegistry;
import dev.unknownnova.core.features.timers.ProgressTimerModule;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;

/** CI-only isolated module/GUI instance; actual Minecraft + native screens, no world.
 * Does not prove in-world HUD, command input, physical keyboard, profiles or release acceptance.
 */
public final class FoundationSmoke implements ClientModInitializer {
    private int ticks, frames, phase;
    private ModuleRegistry modules;
    private ProgressTimerModule timers;
    private Screen screen;
    private EditBox search;
    private boolean done;
    private String stage = "waiting-for-initial-screen";
    @Override public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (done) return;
            try {
                ticks++;
                if (ticks > 1200) throw new IllegalStateException("Smoke tick deadline");
                if (ticks > 40 && client.gui.screen() != null && (screen == null || client.gui.screen() != screen)) {
                    stage = "opening-module-search";
                    if (modules == null) {
                        modules = new ModuleRegistry(); timers = new ProgressTimerModule(); modules.register(timers);
                        if (timers.active() || timers.timers().running(0)) throw new IllegalStateException("Unexpected automatic activation");
                    }
                    phase = 0; frames = 0;
                    screen = new NovaScreen(modules, timers); client.gui.setScreen(screen);
                    search = screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
                    search.setValue("progress timers");
                    ScreenEvents.afterExtract(screen).register((s, graphics, x, y, delta) -> frames++);
                }
                if (screen != null && frames >= 30 && client.gui.screen() == screen) {
                    if (phase == 0) {
                        stage = "timer-module-lifecycle-and-settings-screen";
                        if (!search.getValue().equals("progress timers")) throw new IllegalStateException("Search roundtrip");
                        modules.enable(ProgressTimerModule.ID);
                        timers.timers().setDurationSeconds(0,2); timers.start(0);
                        if (!timers.timers().running(0)) throw new IllegalStateException("Timer did not start");
                        timers.timers().pauseAll();
                        if (timers.timers().running(0)) throw new IllegalStateException("Timer did not pause");
                        screen = new TimerScreen(modules,timers); client.gui.setScreen(screen);
                        if (screen.children().stream().filter(EditBox.class::isInstance).count() != 3) throw new IllegalStateException("Expected three duration inputs");
                        frames = 0; phase = 1;
                        ScreenEvents.afterExtract(screen).register((s, graphics, x, y, delta) -> frames++);
                    } else {
                        modules.disable(ProgressTimerModule.ID);
                        if (timers.active() || timers.timers().running(0)) throw new IllegalStateException("Disable did not stop timer");
                        modules.close(); done = true;
                        System.out.println("UNKNOWN_NOVA_FOUNDATION_SMOKE_PASS: real startup, module search and timer settings each extracted 30 frames, isolated timer start/pause/disable; no world/HUD/physical keyboard/release acceptance");
                        client.stop();
                    }
                }
            } catch (Exception failure) {
                done = true;
                if (modules != null) modules.close();
                System.err.println("UNKNOWN_NOVA_FOUNDATION_SMOKE_FAIL: " + failure.getClass().getSimpleName() + " stage=" + stage + " ticks=" + ticks + " frames=" + frames);
                client.stop();
            }
        });
    }
}
