package net.spectre.client.offline;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** External CI driver only: real launcher, local profile, saved world and process restart. */
public final class LauncherSmokeClient implements ClientModInitializer {
    private static final String WORLD = "nova-launcher-disposable";
    private static final BlockPos BLOCK = new BlockPos(4, -58, 4);
    private final long started = System.nanoTime();
    private String phase;
    private int step, ticks;
    private CompletableFuture<Void> serverCheck;

    @Override public void onInitializeClient() {
        try {
            if (!Boolean.getBoolean("unknownnova.launcherSmoke")) throw new IllegalStateException("Test-only launcher harness");
            // Isolated-pack create uses a real data-only override seed. No production module changes.
            Path phaseFile = Files.exists(Path.of("launcher-game-phase.txt"))
                ? Path.of("launcher-game-phase.txt") : Path.of("config/launcher-game-phase.txt");
            phase = Files.readString(phaseFile).strip();
            if (!phase.equals("create") && !phase.equals("restore")) throw new IllegalStateException("Invalid phase");
            var loader = FabricLoader.getInstance();
            if (loader.isDevelopmentEnvironment()) throw new IllegalStateException("Not a production session");
            Path expected = Path.of(System.getProperty("unknownnova.expectedJar")).toRealPath();
            var paths = loader.getModContainer("unknown-nova").orElseThrow().getOrigin().getPaths();
            if (paths.size() != 1 || !paths.getFirst().toRealPath().equals(expected)) throw new IllegalStateException("Wrong Nova origin");
            String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(expected)));
            if (!digest.equals(System.getProperty("unknownnova.expectedSha256"))) throw new IllegalStateException("Changed Nova jar");
            // Evidence from the running JVM, not a configured path or PATH lookup.
            JsonObject java = new JsonObject();
            java.addProperty("phase", phase);
            java.addProperty("java_feature", Runtime.version().feature());
            java.addProperty("java_runtime_version", Runtime.version().toString());
            java.addProperty("java_home", Path.of(System.getProperty("java.home")).toRealPath().toString());
            java.addProperty("java_executable", Path.of(ProcessHandle.current().info().command().orElseThrow()).toRealPath().toString());
            Files.writeString(Path.of("launcher-java-" + phase + ".json"), new Gson().toJson(java));
            ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        } catch (Exception error) { throw new IllegalStateException("Launcher smoke initialization", error); }
    }

    private void tick(Minecraft mc) {
        try {
            if (System.nanoTime() - started > 240_000_000_000L) throw new IllegalStateException("Launcher world timeout: " + phase + "/" + step);
            if (mc.gui.overlay() != null) return;
            if (step == 0) {
                if (mc.gui.screen() instanceof AccessibilityOnboardingScreen) { mc.gui.setScreen(new TitleScreen()); return; }
                if (!(mc.gui.screen() instanceof TitleScreen) || ++ticks < 40) return;
                mc.options.pauseOnLostFocus = false;
                mc.options.renderDistance().set(3);
                mc.options.simulationDistance().set(5);
                step = 1; ticks = 0;
                if (phase.equals("create")) {
                    if (Files.exists(Path.of("saves", WORLD))) throw new IllegalStateException("Refusing existing world");
                    mc.createWorldOpenFlows().createFreshLevel(WORLD,
                            new LevelSettings("Nova launcher disposable", GameType.CREATIVE,
                                    LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT),
                            new WorldOptions(2612262L, false, false),
                            registry -> registry.lookupOrThrow(Registries.WORLD_PRESET)
                                    .getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.gui.screen());
                } else {
                    if (!Files.isRegularFile(Path.of("saves", WORLD, "level.dat"))) throw new IllegalStateException("Missing saved world");
                    mc.createWorldOpenFlows().openWorld(WORLD, () -> { throw new IllegalStateException("World open cancelled"); });
                }
                return;
            }
            if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
            UUID expected = UUID.nameUUIDFromBytes("OfflinePlayer:Local_Nova".getBytes(StandardCharsets.UTF_8));
            if (!mc.player.getUUID().equals(expected)) throw new IllegalStateException("Wrong offline profile UUID");
            if (step == 1 && ++ticks >= 40) {
                var server = mc.getSingleplayerServer();
                serverCheck = new CompletableFuture<>();
                server.execute(() -> {
                    try {
                        var level = server.getLevel(Level.OVERWORLD);
                        if (phase.equals("create")) level.setBlock(BLOCK, Blocks.GOLD_BLOCK.defaultBlockState(), 3);
                        if (!level.getBlockState(BLOCK).is(Blocks.GOLD_BLOCK)) throw new IllegalStateException("World block did not survive restart");
                        serverCheck.complete(null);
                    } catch (Throwable error) { serverCheck.completeExceptionally(error); }
                });
                step = 2; ticks = 0;
            }
            if (step == 2 && serverCheck.isDone() && ++ticks > 40) {
                serverCheck.join();
                Files.writeString(Path.of("launcher-world-" + phase + "-pass.txt"),
                        "PASS production Nova via real native launcher; profile=Local_Nova; uuid=" + expected
                        + "; phase=" + phase + "; server gold block verified\n");
                System.out.println("LAUNCHER_WORLD_SMOKE: PASS " + phase);
                step = 3; mc.stop();
            }
        } catch (Throwable error) {
            error.printStackTrace();
            try { Files.writeString(Path.of("launcher-world-error.txt"), error.toString()); } catch (Exception ignored) { }
            System.exit(3);
        }
    }
}
