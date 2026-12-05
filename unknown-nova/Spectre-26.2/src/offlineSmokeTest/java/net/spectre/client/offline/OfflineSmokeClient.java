package net.spectre.client.offline;

import java.nio.file.Files;
import java.nio.file.Path;
import net.dimaskama.mcef.impl.MCEFApiImpl;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.spectre.client.gui.ImGuiScreen;
import net.spectre.client.media.MediaPlayer;
import net.spectre.client.media.MediaScreen;
import net.spectre.client.module.ModuleRegistry;

/** Disposable, unauthenticated development session, NOT an account/authentication test. */
public final class OfflineSmokeClient implements ClientModInitializer {
    private final long started = System.nanoTime();
    private int phase;
    private int ticks;

    @Override public void onInitializeClient() {
        if (!Boolean.getBoolean("unknownnova.offlineSmoke")) {
            throw new IllegalStateException("Offline smoke harness is not distributable");
        }
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void checkBrowserUnused() {
        if (MediaPlayer.wasRuntimeRequested() || MCEFApiImpl.getInitialization() != null
                || Files.exists(Path.of("config/unknown-nova/media/runtime"))) {
            throw new IllegalStateException("Browser initialized without explicit online navigation");
        }
    }

    private void tick(Minecraft mc) {
        try {
            if (System.nanoTime() - started > 240_000_000_000L) {
                throw new IllegalStateException("Offline smoke timeout in phase " + phase);
            }
            checkBrowserUnused();
            if (mc.gui.overlay() != null) return;
            if (phase == 0) {
                if (mc.gui.screen() instanceof AccessibilityOnboardingScreen) {
                    mc.gui.setScreen(new TitleScreen());
                    return;
                }
                if (!(mc.gui.screen() instanceof TitleScreen) || ++ticks < 60) return;
                if (ModuleRegistry.all().isEmpty()) throw new IllegalStateException("No modules");
                System.out.println("OFFLINE_SMOKE: title reached; registry populated");
                mc.options.renderDistance().set(4);
                mc.options.simulationDistance().set(5);
                phase = 1; ticks = 0;
                mc.createWorldOpenFlows().createFreshLevel("nova-offline-disposable",
                        new LevelSettings("Nova offline disposable", GameType.CREATIVE,
                                LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT),
                        new WorldOptions(2612262L, false, false),
                        registry -> registry.lookupOrThrow(Registries.WORLD_PRESET)
                                .getOrThrow(WorldPresets.NORMAL).value().createWorldDimensions(), mc.gui.screen());
                return;
            }
            if (mc.level == null || mc.player == null) return;
            if (++ticks < 80) return;
            ticks = 0;
            switch (phase) {
                case 1 -> {
                    System.out.println("OFFLINE_SMOKE: local world reached");
                    mc.gui.setScreen(new ImGuiScreen()); phase = 2;
                }
                case 2 -> {
                    if (!(mc.gui.screen() instanceof ImGuiScreen)) throw new IllegalStateException("Workspace missing");
                    MediaPlayer.open(); phase = 3;
                }
                case 3 -> {
                    if (!(mc.gui.screen() instanceof MediaScreen)) throw new IllegalStateException("Player missing");
                    // No Go / provider click: opening and closing must remain offline-safe.
                    mc.gui.setScreen(null); phase = 4;
                }
                case 4 -> {
                    checkBrowserUnused();
                    Files.writeString(Path.of("offline-smoke-pass.txt"),
                            "PASS: network-isolated dev session reached title, local world, workspace and passive player; no browser initialization requested.\n");
                    System.out.println("OFFLINE_SMOKE: PASS"); phase = 5; mc.stop();
                }
                default -> { }
            }
        } catch (Throwable failure) {
            failure.printStackTrace();
            System.err.println("OFFLINE_SMOKE: FAIL phase " + phase);
            // Opt-in harness only; ensure Gradle/CI cannot report a clean game exit as success.
            System.exit(1);
        }
    }
}
