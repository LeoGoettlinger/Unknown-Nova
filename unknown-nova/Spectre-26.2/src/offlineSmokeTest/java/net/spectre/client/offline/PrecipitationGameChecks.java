package net.spectre.client.offline;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import net.spectre.client.module.ModuleRegistry;
import net.spectre.client.module.impl.render.AtmosphereModule;
import net.spectre.client.module.impl.render.NoRenderModule;
import net.spectre.client.module.setting.BooleanSetting;
import net.spectre.client.module.setting.ModeSetting;
import net.spectre.client.module.setting.NumberSetting;

/** Isolated actual weather extraction, not helper-only selection or pixel certification. */
final class PrecipitationGameChecks implements AutoCloseable {
    private record ServerWeather(float rain, float thunder, boolean raining) { }
    private record Extracted(float intensity, Map<String, Integer> columns) {
        int total() { return columns.values().stream().mapToInt(Integer::intValue).sum(); }
    }
    private final Minecraft mc;
    private final AtmosphereModule atmosphere;
    private final NoRenderModule noRender;
    private final ModeSetting mode;
    private final NumberSetting strength;
    private final BooleanSetting hideWeather;
    private final String oldMode;
    private final float oldStrength;
    private final boolean oldHide;
    private final BlockPos probe;
    private final Biome.Precipitation originalType;
    private CompletableFuture<ServerWeather> serverSample;
    private WeatherEffectRenderer renderer;
    private Method extraction;
    private int phase, ticks;
    private boolean closed;

    PrecipitationGameChecks(Minecraft mc) {
        this.mc = mc;
        atmosphere = ModuleRegistry.get(AtmosphereModule.class); noRender = ModuleRegistry.get(NoRenderModule.class);
        require(mc.level != null && mc.player != null && mc.getSingleplayerServer() != null
                && mc.level.dimension().equals(Level.OVERWORLD), "Overworld fixture");
        require(atmosphere != null && noRender != null && !atmosphere.isEnabled() && !noRender.isEnabled(), "inactive module fixture");
        mode = (ModeSetting) atmosphere.settings().stream().filter(s -> s.id().equals("precipitation-mode")).findFirst().orElseThrow();
        strength = (NumberSetting) atmosphere.settings().stream().filter(s -> s.id().equals("precipitation-strength")).findFirst().orElseThrow();
        hideWeather = (BooleanSetting) noRender.settings().stream().filter(s -> s.id().equals("weather")).findFirst().orElseThrow();
        oldMode = mode.get(); oldStrength = strength.get(); oldHide = hideWeather.get();
        probe = new BlockPos((int) Math.floor(mc.player.getX()), 100, (int) Math.floor(mc.player.getZ()));
        originalType = mc.level.getPrecipitationAt(probe);
    }
    boolean tick() throws Exception {
        require(++ticks < 100, "timeout phase " + phase);
        if (phase == 0) {
            require(mode.is("Server") && Math.abs(strength.get() - .7F) < .00001F && !strength.isVisible(), "precipitation defaults/visibility");
            serverSample = sampleServer(); phase = 1; return false;
        }
        if (phase == 1) {
            if (!serverSample.isDone()) return false;
            requireClear(serverSample.join());
            checkExtraction();
            serverSample = sampleServer(); phase = 2; return false;
        }
        if (phase == 2) {
            if (!serverSample.isDone()) return false;
            requireClear(serverSample.join()); requireLogicalWeather(); close();
            System.out.println("PRECIPITATION_GAME: PASS actual WeatherEffectRenderer extraction Server/Clear/Rain/Snow/strength/No Render priority, column geometry/type distinction, disable/reenable and unchanged clear client/server weather; not pixel certification");
            return true;
        }
        throw new AssertionError("Unexpected precipitation phase " + phase);
    }
    private void checkExtraction() throws Exception {
        var ctor = Arrays.stream(WeatherEffectRenderer.class.getDeclaredConstructors()).filter(c -> c.getParameterCount() == 0).findFirst();
        require(ctor.isPresent(), "weather renderer constructors: " + Arrays.toString(WeatherEffectRenderer.class.getDeclaredConstructors()));
        ctor.orElseThrow().setAccessible(true); renderer = (WeatherEffectRenderer) ctor.orElseThrow().newInstance();
        var candidates = Arrays.stream(WeatherEffectRenderer.class.getDeclaredMethods())
                .filter(m -> m.getName().equals("extractRenderState")
                        && Arrays.asList(m.getParameterTypes()).contains(ClientLevel.class)
                        && Arrays.asList(m.getParameterTypes()).contains(WeatherRenderState.class)).toList();
        require(candidates.size() == 1, "weather extraction signatures: " + Arrays.toString(WeatherEffectRenderer.class.getDeclaredMethods()));
        extraction = candidates.getFirst(); extraction.setAccessible(true);
        empty(extract(), "disabled");
        atmosphere.setEnabled(true); empty(extract(), "Server in clear world");
        mode.set("Rain"); require(strength.isVisible(), "Rain strength visibility");
        var rain = extract(); wet(rain, .7F, "Rain"); requireLogicalWeather();
        mode.set("Snow"); var snow = extract(); wet(snow, .7F, "Snow"); requireLogicalWeather();
        require(!rain.columns().equals(snow.columns()), "forced Rain and Snow used the same column lists: " + rain.columns());
        strength.set(.25F); wet(extract(), .25F, "edited strength");
        mode.set("Clear"); require(!strength.isVisible(), "Clear strength visibility"); empty(extract(), "Clear");
        mode.set("Snow"); strength.set(0); empty(extract(), "zero strength");
        strength.set(.25F); wet(extract(), .25F, "restored strength");
        hideWeather.set(true); noRender.setEnabled(true); empty(extract(), "No Render priority over Snow");
        hideWeather.set(false); wet(extract(), .25F, "No Render weather option off");
        noRender.setEnabled(false); atmosphere.setEnabled(false); empty(extract(), "disable restores original");
        atmosphere.setEnabled(true); wet(extract(), .25F, "reenable retains chosen visual mode");
        mode.set("Server"); empty(extract(), "live Server return"); requireLogicalWeather();
        atmosphere.setEnabled(false);
    }
    private Extracted extract() throws Exception {
        var state = WeatherRenderState.class.getDeclaredConstructor().newInstance();
        Object[] args = new Object[extraction.getParameterCount()];
        Class<?>[] types = extraction.getParameterTypes();
        for (int i = 0; i < args.length; i++) {
            if (types[i] == ClientLevel.class) args[i] = mc.level;
            else if (types[i] == WeatherRenderState.class) args[i] = state;
            else if (types[i] == Vec3.class) args[i] = new Vec3(mc.player.getX(), 100, mc.player.getZ());
            else if (types[i] == int.class) args[i] = 123;
            else if (types[i] == float.class) args[i] = .5F;
            else if (types[i] == boolean.class) args[i] = true;
            else throw new AssertionError("PRECIPITATION_GAME: unsupported extraction argument " + types[i] + " in " + extraction);
        }
        extraction.invoke(renderer, args);
        var columns = new TreeMap<String, Integer>();
        for (var field : WeatherRenderState.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) && Collection.class.isAssignableFrom(field.getType())) {
                field.setAccessible(true);
                columns.put(field.getName(), ((Collection<?>) field.get(state)).size());
            }
        }
        require(columns.size() >= 2, "missing Rain/Snow column lists: " + Arrays.toString(WeatherRenderState.class.getDeclaredFields()));
        var intensity = WeatherRenderState.class.getDeclaredField("intensity"); intensity.setAccessible(true);
        return new Extracted(intensity.getFloat(state), Map.copyOf(columns));
    }
    private void requireLogicalWeather() {
        require(mc.level.getRainLevel(.5F) == 0 && mc.level.getThunderLevel(.5F) == 0 && !mc.level.isRaining(), "visual override changed logical client weather");
        require(mc.level.getPrecipitationAt(probe) == originalType, "visual type override changed actual biome precipitation");
    }
    private CompletableFuture<ServerWeather> sampleServer() {
        var server = mc.getSingleplayerServer();
        return server.submit(() -> new ServerWeather(server.overworld().getRainLevel(.5F), server.overworld().getThunderLevel(.5F), server.overworld().isRaining()));
    }
    private static void requireClear(ServerWeather sample) { require(sample.rain() == 0 && sample.thunder() == 0 && !sample.raining(), "clear server weather changed"); }
    private static void empty(Extracted state, String label) { require(state.total() == 0 && state.intensity() == 0, label + ": " + state); }
    private static void wet(Extracted state, float expected, String label) { require(state.total() > 0 && Math.abs(state.intensity() - expected) < .00001F, label + ": " + state); }
    private static void require(boolean value, String label) { if (!value) throw new AssertionError("PRECIPITATION_GAME: " + label); }
    @Override public void close() throws Exception {
        if (closed) return; closed = true;
        atmosphere.setEnabled(false); noRender.setEnabled(false);
        mode.set(oldMode); strength.set(oldStrength); hideWeather.set(oldHide);
        if ((Object) renderer instanceof AutoCloseable resource) resource.close();
    }
}
