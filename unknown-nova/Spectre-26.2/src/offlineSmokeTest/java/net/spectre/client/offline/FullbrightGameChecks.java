package net.spectre.client.offline;

import java.lang.reflect.Constructor;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.spectre.client.module.ModuleRegistry;
import net.spectre.client.module.impl.render.FullbrightModule;
import net.spectre.client.module.impl.render.NoRenderModule;
import net.spectre.client.module.impl.render.XrayModule;
import net.spectre.client.module.setting.ModeSetting;
import net.spectre.client.module.setting.NumberSetting;

/** Actual transformed lightmap extraction and saved option checks, not pixel certification. */
final class FullbrightGameChecks implements AutoCloseable {
    private final Minecraft mc;
    private final FullbrightModule fullbright;
    private final NoRenderModule noRender;
    private final XrayModule xray;
    private final ModeSetting mode;
    private final NumberSetting gamma;
    private final String oldMode;
    private final float oldGamma;
    private final double oldOption;
    private LightmapRenderStateExtractor extractor;
    private CompletableFuture<Integer> serverEffects;
    private int phase, ticks;
    private boolean closed;

    FullbrightGameChecks(Minecraft mc) {
        this.mc = mc;
        fullbright = ModuleRegistry.get(FullbrightModule.class);
        noRender = ModuleRegistry.get(NoRenderModule.class);
        xray = ModuleRegistry.get(XrayModule.class);
        require(mc.player != null && mc.level != null && mc.getSingleplayerServer() != null, "loaded singleplayer");
        require(fullbright != null && noRender != null && xray != null && !fullbright.isEnabled()
                && !noRender.isEnabled() && !xray.isEnabled() && XrayModule.active == null, "inactive fixture");
        require(mc.player.getActiveEffects().isEmpty(), "effect-free fixture");
        mode = (ModeSetting) fullbright.settings().stream().filter(s -> s.id().equals("mode")).findFirst().orElseThrow();
        gamma = (NumberSetting) fullbright.settings().stream().filter(s -> s.id().equals("gamma")).findFirst().orElseThrow();
        oldMode = mode.get(); oldGamma = gamma.get(); oldOption = mc.options.gamma().get();
    }
    boolean tick() throws Exception {
        require(++ticks < 100, "timeout phase " + phase);
        if (phase == 0) { serverEffects = sampleServerEffects(); phase = 1; return false; }
        if (phase == 1) {
            if (!serverEffects.isDone()) return false;
            require(serverEffects.join() == 0, "initial server effects");
            checkExtraction(); serverEffects = sampleServerEffects(); phase = 2; return false;
        }
        if (phase == 2) {
            if (!serverEffects.isDone()) return false;
            require(serverEffects.join() == 0 && mc.player.getActiveEffects().isEmpty(), "no client/server potion effect writes");
            close();
            System.out.println("FULLBRIGHT_GAME: PASS actual LightmapRenderStateExtractor Custom/Donut/edit/disable/release upload, Xray priority and No Render coexistence, saved gamma untouched and no client/server effects; not pixel certification");
            return true;
        }
        throw new AssertionError("FULLBRIGHT_GAME: unexpected phase " + phase);
    }
    private void checkExtraction() throws Exception {
        require(mode.is("Custom") && gamma.get() == 8 && gamma.isVisible(), "legacy defaults/visibility");
        extractor = createExtractor();
        mc.options.gamma().set(.35); mc.options.save(); assertSaved(.35);
        float ordinary = extract().brightness;
        fullbright.setEnabled(true); bright(8, "default Custom"); assertOption(.35);
        gamma.set(12.5F); bright(12.5F, "custom edit");
        mode.set("Donut"); require(!gamma.isVisible() && gamma.get() == 12.5F, "hidden custom retained");
        bright(1000, "Donut preset");
        mc.options.save(); assertSaved(.35);
        mc.options.gamma().set(.65); mc.options.save(); assertSaved(.65); bright(1000, "ordinary preference edited during projection");
        noRender.setEnabled(true); bright(1000, "No Render coexistence"); noRender.setEnabled(false);
        xray.setEnabled(true); require(XrayModule.active != null, "actual Xray enabled");
        var xr = extract(); require(xr.brightness == 1 && xr.darknessEffectScale == 0 && xr.needsUpdate
                && xr.ambientColor.x() == 1 && xr.ambientColor.y() == 1 && xr.ambientColor.z() == 1, "Xray wins lightmap");
        xray.setEnabled(false); bright(1000, "Xray release reveals Fullbright");
        mode.set("Custom"); require(gamma.isVisible() && gamma.get() == 12.5F, "custom switch back"); bright(12.5F, "retained custom");
        mode.set("Donut"); fullbright.setEnabled(false);
        var released = extract(); require(released.needsUpdate && released.brightness != 1000 && released.brightness != 12.5F, "release forces vanilla upload");
        require(Math.abs(released.brightness - .65F) < .00001F, "current ordinary option restored, not cached value: " + released.brightness);
        assertOption(.65); assertSaved(.65);
        fullbright.setEnabled(true); bright(1000, "reenable retains Donut"); fullbright.setEnabled(false);
        require(extract().needsUpdate, "second release upload");
        mc.options.gamma().set(.35);
        require(Math.abs(extract().brightness - ordinary) < .00001F, "same original brightness restored");
        // Exercise Xray-only release as well as the shared projection path.
        xray.setEnabled(true); bright(1, "Xray without Fullbright"); xray.setEnabled(false);
        var xrRelease = extract(); require(xrRelease.needsUpdate && Math.abs(xrRelease.brightness - ordinary) < .00001F, "Xray-only release upload");
        require(mc.player.getActiveEffects().isEmpty(), "no client effects");
    }
    private LightmapRenderStateExtractor createExtractor() throws Exception {
        // Prefer the constructor with the explicit Minecraft context; fail loudly on unknown APIs.
        List<Constructor<?>> constructors = Arrays.asList(LightmapRenderStateExtractor.class.getDeclaredConstructors());
        for (var ctor : constructors) {
            if (Arrays.equals(ctor.getParameterTypes(), new Class<?>[]{Minecraft.class})) {
                ctor.setAccessible(true); return (LightmapRenderStateExtractor) ctor.newInstance(mc);
            }
        }
        throw new AssertionError("FULLBRIGHT_GAME: unsupported extractor constructors " + constructors);
    }
    private LightmapRenderState extract() throws Exception {
        var state = LightmapRenderState.class.getDeclaredConstructor().newInstance();
        extractor.extract(state, .5F);
        return state;
    }
    private void bright(float value, String label) throws Exception {
        var state = extract(); require(state.brightness == value && state.needsUpdate, label + ": " + state.brightness);
    }
    private void assertOption(double expected) { require(Math.abs(mc.options.gamma().get() - expected) < .000001, "ordinary option changed"); }
    private void assertSaved(double expected) throws Exception {
        assertOption(expected);
        String line = Files.readAllLines(mc.gameDirectory.toPath().resolve("options.txt")).stream()
                .filter(s -> s.startsWith("gamma:")).findFirst().orElseThrow();
        require(Math.abs(Double.parseDouble(line.substring("gamma:".length())) - expected) < .000001, "saved gamma contaminated: " + line);
    }
    private CompletableFuture<Integer> sampleServerEffects() {
        var server = mc.getSingleplayerServer(); var id = mc.player.getUUID();
        return server.submit(() -> server.getPlayerList().getPlayer(id).getActiveEffects().size());
    }
    private static void require(boolean value, String label) { if (!value) throw new AssertionError("FULLBRIGHT_GAME: " + label); }
    @Override public void close() {
        if (closed) return; closed = true;
        fullbright.setEnabled(false); noRender.setEnabled(false); xray.setEnabled(false);
        mode.set(oldMode); gamma.set(oldGamma); mc.options.gamma().set(oldOption); mc.options.save();
    }
}
