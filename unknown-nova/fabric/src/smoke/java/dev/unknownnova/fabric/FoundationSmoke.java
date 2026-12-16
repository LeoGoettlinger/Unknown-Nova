package dev.unknownnova.fabric;

import dev.unknownnova.core.ModuleRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.components.EditBox;

/** Opt-in CI-only client, excluded from default sources/JAR. No world, accounts or donor modules.
 * Proves real startup + actual screen extraction + programmatic search roundtrip only.
 * Does not claim physical keyboard, visual correctness, world lifecycle or release acceptance.
 */
public final class FoundationSmoke implements ClientModInitializer {
    private int ticks, frames;
    private ModuleRegistry modules;
    private NovaScreen screen;
    private EditBox search;
    private boolean done;
    private String stage = "waiting-for-initial-screen";
    @Override public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (done) return;
            try {
                ticks++;
                if (ticks > 1200) throw new IllegalStateException("Foundation smoke tick deadline");
                if (ticks > 40 && client.gui.screen() != null && (screen == null || client.gui.screen() != screen)) {
                    // Initial resource loading can replace a previously opened screen with
                    // vanilla onboarding. Reopen only in this disposable test instance.
                    // Each new screen gets its own fresh extraction count and listener.
                    stage = "opening-nova-screen";
                    if (modules == null) modules = new ModuleRegistry();
                    frames = 0;
                    if (!modules.definitions().isEmpty()) throw new IllegalStateException("Unexpected default modules");
                    screen = new NovaScreen(modules);
                    client.gui.setScreen(screen);
                    stage = "locating-search";
                    search = screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
                    search.setValue("größe kamera");
                    stage = "waiting-for-30-extracted-frames";
                    ScreenEvents.afterExtract(screen).register((s, graphics, x, y, delta) -> frames++);
                }
                if (screen != null && frames >= 30 && client.gui.screen() == screen) {
                    stage = "checking-search-roundtrip";
                    if (!search.getValue().equals("größe kamera")) throw new IllegalStateException("Search value not retained");
                    search.setValue("");
                    modules.close();
                    done = true;
                    System.out.println("UNKNOWN_NOVA_FOUNDATION_SMOKE_PASS: real client startup, native screen extracted 30 frames, programmatic search roundtrip, zero donor modules; no world/physical keyboard/release acceptance");
                    client.stop();
                }
            } catch (Exception failure) {
                done = true;
                if (modules != null) modules.close();
                System.err.println("UNKNOWN_NOVA_FOUNDATION_SMOKE_FAIL: " + failure.getClass().getSimpleName()
                        + " stage=" + stage + " ticks=" + ticks + " frames=" + frames
                        + " screen=" + (client.gui.screen() == null ? "none" : client.gui.screen().getClass().getSimpleName()));
                client.stop();
            }
        });
    }
}
