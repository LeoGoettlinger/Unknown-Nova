"""Wiring contracts only; policy and actual weather extraction are checked separately in Java/game CI."""
import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3]
MODULE = ROOT / 'unknown-nova/Spectre-26.2'
JAVA = MODULE / 'src/main/java'


class PrecipitationContracts(unittest.TestCase):
    def test_existing_sky_module_keeps_server_default_and_conditional_strength(self):
        source = (JAVA / 'net/spectre/client/module/impl/render/AtmosphereModule.java').read_text()
        for text in ('addSetting("precipitation-mode"', 'new ModeSetting("Precipitation mode", "Server", "Server", "Clear", "Rain", "Snow")',
                     'new NumberSetting("Precipitation strength", .7F, 0, 1).step(.05F)',
                     'precipitationStrength.visibleWhen(() -> PrecipitationPolicy.forced',
                     'Minecraft.getInstance().level == level', 'level.dimension().equals(Level.OVERWORLD)',
                     'NoRenderModule.hideWeather()', 'LICENSE_liquidbounce'):
            self.assertIn(text, source)
        provider = (JAVA / 'net/spectre/client/module/BuiltinModuleProvider.java').read_text()
        self.assertEqual(provider.count('new AtmosphereModule()'), 1)
        modules = json.loads((ROOT / 'unknown-nova/docs/modules.json').read_text())['modules']
        self.assertEqual(len(modules), 120)
        entry = next(m for m in modules if m['id'] == 'atmosphere')
        self.assertEqual(sum(s['label'] == 'Precipitation mode' for s in entry['settings']), 1)
        self.assertEqual(sum(s['label'] == 'Precipitation strength' for s in entry['settings']), 1)

    def test_only_weather_renderer_reads_are_wrapped_with_mandatory_targets(self):
        source = (JAVA / 'com/example/client/mixin/MixinNoRenderWeather.java').read_text()
        self.assertEqual(source.count('@WrapOperation(method = "extractRenderState"'), 2)
        self.assertEqual(source.count('require = 1'), 2)
        self.assertIn('@Mixin(WeatherEffectRenderer.class)', source)
        self.assertIn('getRainLevel(F)F', source)
        self.assertIn('getPrecipitationAt(Lnet/minecraft/core/BlockPos;)', source)
        self.assertIn('original.call(level, partialTick)', source)
        self.assertIn('original.call(level, pos)', source)
        self.assertIn('if (NoRenderModule.hideWeather()) ci.cancel();', source)
        for forbidden in ('require = 0', 'setRainLevel(', 'setThunderLevel(', 'ClientboundGameEventPacket', 'java.net', 'setRaining('):
            self.assertNotIn(forbidden, source)
        config = json.loads((MODULE / 'src/main/resources/spectre.mixins.json').read_text())
        self.assertEqual(config['client'].count('MixinNoRenderWeather'), 1)

    def test_pure_policy_task_and_packaging(self):
        source = (JAVA / 'net/spectre/client/module/impl/render/PrecipitationPolicy.java').read_text()
        for forbidden in ('net.minecraft', 'imgui', 'java.net', 'new Thread'):
            self.assertNotIn(forbidden, source)
        self.assertIn('if (hidden || "Clear".equals(mode)) return 0;', source)
        self.assertIn('if (!forced(mode)) return original;', source)
        checks = (MODULE / 'src/renderTest/java/net/spectre/client/module/impl/render/PrecipitationChecks.java').read_text()
        for text in ('Float.NaN', 'Float.POSITIVE_INFINITY', 'Float.NEGATIVE_INFINITY', 'Float.floatToIntBits', '"unknown"', 'null'):
            self.assertIn(text, checks)
        entry = (MODULE / 'src/renderTest/java/net/spectre/client/module/impl/render/TimeChangerChecks.java').read_text()
        self.assertIn('PrecipitationChecks.run();', entry)
        build = (MODULE / 'build.gradle').read_text()
        self.assertIn("source 'src/main/java/net/spectre/client/module/impl/render/PrecipitationPolicy.java'", build)
        packaging = (ROOT / 'unknown-nova/tools/verify-release.py').read_text()
        self.assertIn('PrecipitationPolicy.class', packaging)
        self.assertIn('/module/impl/render/PrecipitationChecks', packaging)

    def test_actual_extraction_and_read_only_weather_checks_gate_game_completion(self):
        source = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/PrecipitationGameChecks.java').read_text()
        for text in ('WeatherEffectRenderer.class.getDeclaredMethods()', 'extraction.invoke(renderer, args)',
                     'state.total() > 0', 'state.total() == 0', '!rain.columns().equals(snow.columns())',
                     'No Render priority over Snow', 'server.overworld().getRainLevel(.5F)',
                     'mc.level.getPrecipitationAt(probe) == originalType', 'mode.set(oldMode); strength.set(oldStrength); hideWeather.set(oldHide)'):
            self.assertIn(text, source)
        for forbidden in ('setRainLevel(', 'setThunderLevel(', 'setRaining(', 'performPrefixedCommand(',
                          'AtmosphereModule.precipitationIntensity(', 'AtmosphereModule.precipitationType('):
            self.assertNotIn(forbidden, source)
        harness = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/OfflineSmokeClient.java').read_text()
        self.assertLess(harness.index('if (!precipitation.tick()) return;'), harness.index('Path.of("offline-smoke-pass.txt")'))
        self.assertIn('try { precipitation.close(); }', harness)
        workflow = (ROOT / '.github/workflows/build.yml').read_text()
        for folder in ('offline-smoke-instance', 'production-offline-instance'):
            self.assertIn(f'test -f Spectre-26.2/build/{folder}/precipitation-game-pass.txt ||', workflow)
            self.assertIn(f'unknown-nova/Spectre-26.2/build/{folder}/precipitation-game-pass.txt', workflow)


if __name__ == '__main__':
    unittest.main()
