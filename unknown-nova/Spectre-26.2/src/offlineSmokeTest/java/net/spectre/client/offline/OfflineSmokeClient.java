package net.spectre.client.offline;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import net.fabricmc.loader.api.FabricLoader;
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

/** Disposable synthetic session, NOT an account/authentication test. External driver in production mode. */
public final class OfflineSmokeClient implements ClientModInitializer {
    private final long started = System.nanoTime();
    private int phase;
    private int ticks;
    private AirJumpGameChecks movement;
    private AntiAfkGameChecks antiAfk;
    private FastClimbGameChecks fastClimb;
    private AntiVoidGameChecks antiVoid;
    private AutoRespawnGameChecks autoRespawn;
    private ProgressHudGameChecks progressHud;
    private TimeChangerGameChecks timeChanger;
    private PrecipitationGameChecks precipitation;
    private FullbrightGameChecks fullbright;
    private ZoomScrollGameChecks zoomScroll;
    private String provenance = "development session";

    @Override public void onInitializeClient() {
        if (!Boolean.getBoolean("unknownnova.offlineSmoke")) {
            throw new IllegalStateException("Offline smoke harness is not distributable");
        }
        if (Boolean.getBoolean("unknownnova.productionSmoke")) verifyProductionOrigin();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void verifyProductionOrigin() {
        try {
            var loader = FabricLoader.getInstance();
            if (loader.isDevelopmentEnvironment()) throw new IllegalStateException("Development mode leaked into production test");
            Path expected = Path.of(System.getProperty("unknownnova.expectedJar")).toRealPath();
            var nova = loader.getModContainer("unknown-nova").orElseThrow();
            var paths = nova.getOrigin().getPaths();
            if (paths.size() != 1 || !paths.getFirst().toRealPath().equals(expected)) {
                throw new IllegalStateException("Nova not loaded from expected production jar: " + paths);
            }
            var harness = loader.getModContainer("unknown-nova-offline-harness").orElseThrow();
            if (harness.getOrigin().getPaths().contains(expected)) {
                throw new IllegalStateException("Test driver must be outside the production jar");
            }
            String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(expected)));
            if (!digest.equals(System.getProperty("unknownnova.expectedSha256"))) {
                throw new IllegalStateException("Production jar digest changed before initialization");
            }
            provenance = "production jar=" + expected.getFileName() + "; SHA-256=" + digest + "; fabric.development=false; external driver";
            System.out.println("OFFLINE_SMOKE: " + provenance);
        } catch (Exception failure) {
            throw new IllegalStateException("Production provenance check failed", failure);
        }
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
                // Xvfb has no desktop window manager. Keep the disposable
                // physics fixture ticking; this is not a focus-loss test.
                mc.options.pauseOnLostFocus = false;
                mc.options.renderDistance().set(4);
                mc.options.simulationDistance().set(5);
                phase = 1; ticks = 0;
                mc.createWorldOpenFlows().createFreshLevel("nova-offline-disposable",
                        new LevelSettings("Nova offline disposable", GameType.CREATIVE,
                                LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT),
                        new WorldOptions(2612262L, false, false),
                        registry -> registry.lookupOrThrow(Registries.WORLD_PRESET)
                                .getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.gui.screen());
                return;
            }
            if (mc.level == null || mc.player == null) return;
            if (phase == 5) {
                if (!movement.tick()) return;
                checkBrowserUnused();
                Files.writeString(Path.of("air-jump-game-pass.txt"),
                        "PASS: live LocalPlayer public-event matrix and natural client-physics takeoff, extra jump, landing and mouse rearm.\n" + provenance + "\n");
                antiAfk = new AntiAfkGameChecks(mc); phase = 6; return;
            }
            if (phase == 6) {
                if (!antiAfk.tick()) return;
                checkBrowserUnused();
                Files.writeString(Path.of("anti-afk-game-pass.txt"),
                        "PASS: controlled Anti AFK spin/guard/timer fixtures plus one real registered PRE tick.\n" + provenance + "\n");
                fastClimb = new FastClimbGameChecks(mc); phase = 7; return;
            }
            if (phase == 7) {
                if (!fastClimb.tick()) return;
                checkBrowserUnused();
                Files.writeString(Path.of("fast-climb-game-pass.txt"),
                        "PASS: server-built ladder fixture, controlled climb/Speed timer matrix and isolated real timer-mixin probe.\n" + provenance + "\n");
                antiVoid = new AntiVoidGameChecks(mc); phase = 8; return;
            }
            if (phase == 8) {
                if (!antiVoid.tick()) return;
                checkBrowserUnused();
                Files.writeString(Path.of("anti-void-game-pass.txt"),
                        "PASS: controlled Anti Void jump range/guard/lifecycle matrix and natural fall/impulse at the world minimum.\n" + provenance + "\n");
                autoRespawn = new AutoRespawnGameChecks(mc); phase = 9; return;
            }
            if (phase == 9) {
                if (!autoRespawn.tick()) return;
                checkBrowserUnused();
                Files.writeString(Path.of("auto-respawn-game-pass.txt"),
                        "PASS: two actual server deaths/respawns, delay boundaries, screen/disable cancellation and request counting.\n" + provenance + "\n");
                progressHud = new ProgressHudGameChecks(mc); phase = 10; return;
            }
            if (phase == 10) {
                if (!progressHud.tick()) return;
                checkBrowserUnused();
                Files.writeString(Path.of("progress-hud-game-pass.txt"),
                        "PASS: registered local Progress HUD/actions, monotonic countdown/pause and real ImGui geometry probe, not visual certification.\n" + provenance + "\n");
                timeChanger = new TimeChangerGameChecks(mc); phase = 11; return;
            }
            if (phase == 11) {
                if (!timeChanger.tick()) return;
                checkBrowserUnused();
                Files.writeString(Path.of("time-changer-game-pass.txt"),
                        "PASS: registered Time Changer clock projection, presets/live passthrough, incoming time updates, disable without rewind and read-only server clock samples.\n" + provenance + "\n");
                precipitation = new PrecipitationGameChecks(mc); phase = 12; return;
            }
            if (phase == 12) {
                if (!precipitation.tick()) return;
                checkBrowserUnused();
                Files.writeString(Path.of("precipitation-game-pass.txt"),
                        "PASS: actual precipitation render extraction modes/strength/type/No Render priority and unchanged logical client/server weather; not pixel certification.\n" + provenance + "\n");
                fullbright = new FullbrightGameChecks(mc); phase = 13; return;
            }
            if (phase == 13) {
                if (!fullbright.tick()) return;
                checkBrowserUnused();
                Files.writeString(Path.of("fullbright-game-pass.txt"),
                        "PASS: actual lightmap extraction Custom/Donut/release uploads/Xray priority, unchanged saved gamma and no potion effects; not pixel certification.\n" + provenance + "\n");
                zoomScroll = new ZoomScrollGameChecks(mc); phase = 14; return;
            }
            if (phase == 14) {
                if (!zoomScroll.tick()) return;
                checkBrowserUnused();
                Files.writeString(Path.of("zoom-scroll-game-pass.txt"),
                        "PASS: synthetic registered GLFW Zoom wheel route, Legacy/Scaled/sensitivity/guards/hotbar release and actual Custom FOV composition; not physical input/pixel certification.\n" + provenance + "\n");
                Files.writeString(Path.of("offline-smoke-pass.txt"),
                        "PASS: network-isolated title, local world, workspace, passive player, Air Jump, Anti AFK, Fast Climb, Anti Void, Auto Respawn, Progress HUD, Time Changer, precipitation, Fullbright and Zoom scroll scenarios; browser unused.\n" + provenance + "\n");
                System.out.println("OFFLINE_SMOKE: PASS"); phase = 15; mc.stop(); return;
            }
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
                    movement = new AirJumpGameChecks(mc); phase = 5;
                }
                default -> { }
            }
        } catch (Throwable failure) {
            if (zoomScroll != null) {
                try { zoomScroll.close(); } catch (Throwable cleanup) { failure.addSuppressed(cleanup); }
            }
            if (fullbright != null) {
                try { fullbright.close(); } catch (Throwable cleanup) { failure.addSuppressed(cleanup); }
            }
            if (precipitation != null) {
                try { precipitation.close(); } catch (Throwable cleanup) { failure.addSuppressed(cleanup); }
            }
            if (timeChanger != null) {
                try { timeChanger.close(); } catch (Throwable cleanup) { failure.addSuppressed(cleanup); }
            }
            if (progressHud != null) {
                try { progressHud.close(); } catch (Throwable cleanup) { failure.addSuppressed(cleanup); }
            }
            if (autoRespawn != null) {
                try { autoRespawn.close(); } catch (Throwable cleanup) { failure.addSuppressed(cleanup); }
            }
            if (antiVoid != null) {
                try { antiVoid.close(); } catch (Throwable cleanup) { failure.addSuppressed(cleanup); }
            }
            if (fastClimb != null) {
                try { fastClimb.close(); } catch (Throwable cleanup) { failure.addSuppressed(cleanup); }
            }
            if (antiAfk != null) {
                try { antiAfk.close(); } catch (Throwable cleanup) { failure.addSuppressed(cleanup); }
            }
            if (movement != null) {
                try { movement.close(); } catch (Throwable cleanup) { failure.addSuppressed(cleanup); }
            }
            failure.printStackTrace();
            System.err.println("OFFLINE_SMOKE: FAIL phase " + phase);
            // Opt-in harness only; ensure Gradle/CI cannot report a clean game exit as success.
            System.exit(1);
        }
    }
}
