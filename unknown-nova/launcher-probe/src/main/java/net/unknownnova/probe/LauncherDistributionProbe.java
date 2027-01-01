// Test-only launcher/world probe. AGPL-3.0-only; see the repository LICENSE.
package net.unknownnova.probe;

import com.google.gson.Gson;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.clock.WorldClocks;
import net.spectre.client.module.impl.render.TimeChangerModule;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.spectre.client.SpectreClientMod;
import net.spectre.client.gui.ImGuiScreen;
import net.spectre.client.imgui.ImGuiManager;
import net.spectre.client.module.ModuleRegistry;
import net.spectre.client.util.seedscan.SeedWorldgen;

/** Separate companion against the unmodified current Spectre JAR, never production output.
 * Uses Fabric simulated client/server control, not physical input or real provider accounts.
 */
public final class LauncherDistributionProbe implements FabricClientGameTest {
    private int checks;
    private void require(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
    private static String property(String name) {
        String value = System.getProperty("nova.probe." + name);
        if (value == null || value.isBlank()) throw new AssertionError("Missing probe property: " + name);
        return value;
    }
    private void gui(ClientGameTestContext context, String name) {
        int before = context.computeOnClient(client -> ImGuiManager.getInstance().frameCount());
        context.setScreen(ImGuiScreen::new);
        context.waitForScreen(ImGuiScreen.class);
        context.waitFor(client -> ImGuiManager.getInstance().frameCount() > before + 2);
        context.takeScreenshot(name);
        context.setScreen(() -> null);
        context.waitTicks(3);
    }
    private Map<String, Object> terrain(ClientGameTestContext context) {
        // Run only after an actual integrated world has loaded the vanilla static tags.
        // Do not synthesize/bind/replace tags merely to make prediction initialization pass.
        return context.computeOnClient(client -> {
            boolean stoneTag = Blocks.STONE.defaultBlockState().is(BlockTags.STONE_ORE_REPLACEABLES);
            boolean deepTag = Blocks.DEEPSLATE.defaultBlockState().is(BlockTags.DEEPSLATE_ORE_REPLACEABLES);
            require(stoneTag && deepTag, "Vanilla ore tags must already be loaded by the world");
            SeedWorldgen generator = SeedWorldgen.create(2611262L);
            require(!generator.specs().isEmpty(), "Actual vanilla ore specifications were not derived");
            var first = generator.generateTerrain(-1, 0);
            var repeated = generator.generateTerrain(-1, 0);
            int nonAir = 0;
            BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();
            for (int y = SeedWorldgen.MIN_Y; y <= SeedWorldgen.MAX_Y; y++) {
                for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    position.set(-16 + x, y, z);
                    var state = first.getBlockState(position);
                    require(state == repeated.getBlockState(position), "Repeated same-seed terrain differs at " + position);
                    if (!state.isAir()) nonAir++;
                }
            }
            require(nonAir > 1000, "Actual terrain pipeline produced an empty/trivial chunk");
            require(generator.biomeAt(-8, 64, 8) != null, "Actual biome lookup failed");
            require(Blocks.STONE.defaultBlockState().is(BlockTags.STONE_ORE_REPLACEABLES) == stoneTag
                    && Blocks.DEEPSLATE.defaultBlockState().is(BlockTags.DEEPSLATE_ORE_REPLACEABLES) == deepTag,
                    "Predictor changed live world's vanilla ore tags");
            return Map.<String, Object>of("real_registry_bootstrap", true, "repeated_chunk_deterministic", true,
                    "non_air_blocks", nonAir, "ore_specifications", generator.specs().size(),
                    "sample_live_ore_tags_unchanged", true, "full_vanilla_generation_parity", false);
        });
    }
    private Map<String, Object> displayClock(ClientGameTestContext context, String target) {
        if (!target.equals("26.3")) return Map.of("applicable", false);
        // Exact26.3 API exercised through reflection so the SAME test companion source
        // still compiles for26.2. Only private fields of NEW disposable instances are seeded;
        // never write to the live client's or integrated server's synchronized clock.
        return context.computeOnClient(client -> {
            var module = (TimeChangerModule) ModuleRegistry.resolve("time-changer");
            require(module != null, "Time Changer not registered");
            boolean previouslyEnabled = module.isEnabled();
            try {
                module.setEnabled(false);
                var managerClass = Class.forName("net.minecraft.client.ClientClockManager");
                var instanceClass = Class.forName("net.minecraft.client.ClientClockManager$ClientClockInstance");
                var manager = managerClass.getConstructor().newInstance();
                var holder = client.level.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(WorldClocks.OVERWORLD);
                var getInstance = managerClass.getMethod("getInstance", Holder.class);
                var overworld = getInstance.invoke(manager, holder);
                var other = getInstance.invoke(manager, Holder.direct(holder.value()));
                require(overworld != other, "Distinct clock holders unexpectedly share an instance");
                var ticks = instanceClass.getDeclaredField("totalTicks");
                var partial = instanceClass.getDeclaredField("partialTick");
                var rate = instanceClass.getDeclaredField("rate");
                ticks.setAccessible(true); partial.setAccessible(true); rate.setAccessible(true);
                long originalTicks = module.forcedDayTime() + 12345;
                ticks.setLong(overworld, originalTicks); ticks.setLong(other, originalTicks + 6789);
                partial.setFloat(overworld, 0.25F); rate.setFloat(overworld, 0.5F);
                var totalTicks = instanceClass.getMethod("totalTicks");
                require(((Long)totalTicks.invoke(overworld)) == originalTicks, "Disabled display changes raw ticks");
                module.setEnabled(true);
                require(TimeChangerModule.active == module, "Time Changer failed activation");
                require(((Long)totalTicks.invoke(overworld)) == module.forcedDayTime(), "Overworld display override absent");
                require(((Long)totalTicks.invoke(other)) == originalTicks + 6789, "Display override leaked to another clock");
                require(getInstance.invoke(manager, holder) == overworld, "Display adapter replaced clock identity");
                require(ticks.getLong(overworld) == originalTicks, "Display adapter mutated synchronized ticks");
                require(((Float)instanceClass.getMethod("partialTick").invoke(overworld)) == 0.25F
                        && ((Float)instanceClass.getMethod("rate").invoke(overworld)) == 0.5F,
                        "Display adapter changed partial ticks or rate");
                module.setEnabled(false);
                require(TimeChangerModule.active == null && ((Long)totalTicks.invoke(overworld)) == originalTicks,
                        "Disabling Time Changer did not restore raw clock reads");
                return Map.<String, Object>of("applicable", true, "isolated_client_instances", true,
                        "overworld_only", true, "enabled_override", true, "disabled_passthrough", true,
                        "identity_preserved", true, "synchronized_fields_unchanged", true,
                        "partial_tick_and_rate_unchanged", true, "live_server_clock_tested", false);
            } catch (ReflectiveOperationException error) {
                throw new AssertionError("Exact26.3 display clock probe failed", error);
            } finally {
                module.setEnabled(previouslyEnabled);
            }
        });
    }
    @Override public void runTest(ClientGameTestContext context) {
        try {
            var loader = FabricLoader.getInstance();
            String phase = property("phase"), target = property("minecraft");
            require(phase.equals("distribution-create") || phase.equals("distribution-restart"), "Invalid phase");
            require(target.equals("26.2") || target.equals("26.3"), "Invalid exact target");
            var mod = loader.getModContainer("spectre").orElseThrow();
            Path expected = Path.of(property("client")).toRealPath();
            require(mod.getOrigin().getPaths().size() == 1
                    && mod.getOrigin().getPaths().getFirst().toRealPath().equals(expected), "Wrong loaded Spectre JAR");
            require(Path.of(SpectreClientMod.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(expected),
                    "Spectre entrypoint code source differs from managed JAR");
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(expected)));
            require(hash.equals(property("sha256")), "Loaded production JAR hash mismatch");
            require(loader.getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString().equals(target), "Wrong actual game");
            require(loader.getModContainer("fabricloader").orElseThrow().getMetadata().getVersion().getFriendlyString().equals(property("loader")), "Wrong actual loader");
            require(Runtime.version().feature() == 25, "Wrong actual Java major");
            Path java = Path.of(System.getProperty("java.home")).toRealPath();
            require(java.startsWith(loader.getGameDir().toRealPath().getParent().getParent().resolve("minecraft-cache/runtimes").toRealPath()),
                    "Not the launcher's managed runtime");
            // Diagnostic only: retain the actual screen's accessible disconnect reason
            // before Fabric's repeated world-loading messages can obscure it. No bypass.
            var disconnectReported = new AtomicBoolean();
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (client.gui.screen() instanceof DisconnectedScreen screen && disconnectReported.compareAndSet(false, true)) {
                    org.slf4j.LoggerFactory.getLogger("Nova launcher probe").error(
                            "NOVA_PROBE_DISCONNECT_REASON: {}", screen.getNarrationMessage().getString());
                }
            });
            context.waitForScreen(TitleScreen.class);
            context.runOnClient(client -> {
                require(ModuleRegistry.all().size() >= 114, "Current module registry incomplete");
                require(ModuleRegistry.resolve("sound-detector") != null, "Current Donut integration missing");
            });
            gui(context, "nova-spectre-title-gui");
            Map<String, Object> terrainEvidence, clockEvidence;
            try (var world = context.worldBuilder().create()) {
                context.waitFor(client -> client.level != null && client.player != null && client.gui.screen() == null);
                context.waitTicks(10);
                world.getServer().runCommand("gamemode survival @a");
                context.waitFor(client -> !client.player.isCreative() && !client.player.isSpectator() && client.player.isAlive());
                context.takeScreenshot("nova-spectre-world-hud");
                gui(context, "nova-spectre-world-gui");
                clockEvidence = displayClock(context, target);
                terrainEvidence = terrain(context);
            }
            var evidence = new LinkedHashMap<String, Object>();
            evidence.put("phase", phase); evidence.put("minecraft", target); evidence.put("fabric_loader", property("loader"));
            evidence.put("client_sha256", hash); evidence.put("client_path", expected.toString());
            evidence.put("manifest_sha256", property("manifest")); evidence.put("java_major", Runtime.version().feature());
            evidence.put("java_home", java.toString()); evidence.put("world_pass", true);
            evidence.put("display_clock", clockEvidence);
            evidence.put("spectre_gui_rendered", true); evidence.put("checks", checks); evidence.put("terrain", terrainEvidence);
            evidence.put("scope", "Unmodified Spectre via real native launcher IPC, managed JVM and disposable integrated world; simulated GUI/software rendering, not physical input, full ore parity, Microsoft/proxy/browser/signature acceptance");
            Files.writeString(loader.getGameDir().resolve(phase + ".json"), new Gson().toJson(evidence), StandardOpenOption.CREATE_NEW);
            System.out.println("NOVA_SPECTRE_LAUNCHER_WORLD_PASS: " + phase + " " + target + " " + hash);
        } catch (Throwable failure) {
            throw new AssertionError("Current Spectre launcher-to-world probe failed", failure);
        }
    }
}
