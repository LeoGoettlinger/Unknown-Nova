"""Source wiring only; actual transformed extraction is a separate mandatory game check."""
import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3]
MODULE = ROOT / 'unknown-nova/Spectre-26.2'
JAVA = MODULE / 'src/main/java'


class FullbrightContracts(unittest.TestCase):
    def test_existing_module_retains_legacy_gamma(self):
        text = (JAVA / 'net/spectre/client/module/impl/render/FullbrightModule.java').read_text()
        for value in ('new ModeSetting("Mode", "Custom", "Custom", "Donut")',
                      'addSetting("gamma", new NumberSetting("Gamma", 8.0F, 1.0F, 16.0F).step(0.5F))',
                      'gamma.visibleWhen(() -> this.mode.is("Custom"))', 'FullbrightPolicy.gamma(', 'LICENSE_donut'):
            self.assertIn(value, text)
        self.assertEqual((JAVA / 'net/spectre/client/module/BuiltinModuleProvider.java').read_text().count('new FullbrightModule()'), 1)
        modules = json.loads((ROOT / 'unknown-nova/docs/modules.json').read_text())['modules']
        self.assertEqual(len(modules), 120)
        entry = next(m for m in modules if m['id'] == 'fullbright')
        self.assertEqual([s['label'] for s in entry['settings']], ['Mode', 'Gamma'])

    def test_existing_mixin_keeps_xray_priority_and_release_upload(self):
        text = (JAVA / 'com/example/client/mixin/MixinLightTexture.java').read_text()
        for value in ('@Mixin(LightmapRenderStateExtractor.class)', 'at = @At("TAIL"), require = 1',
                      '@Unique private boolean spectre$previouslyProjectedLightmap',
                      'FullbrightPolicy.needsUpdate(projected, spectre$previouslyProjectedLightmap)',
                      'spectre$previouslyProjectedLightmap = projected', 'NoRenderModule.hideBlindnessDarkness()'):
            self.assertIn(value, text)
        self.assertLess(text.index('state.brightness = fullbright.gamma()'), text.index('if (XrayModule.active != null)'))
        self.assertIn('state.brightness = 1;', text)
        for forbidden in ('gamma().set(', 'addEffect(', 'removeEffect(', 'java.net', 'require = 0'):
            self.assertNotIn(forbidden, text)
        config = json.loads((MODULE / 'src/main/resources/spectre.mixins.json').read_text())
        self.assertEqual(config['client'].count('MixinLightTexture'), 1)

    def test_policy_task_and_release_package(self):
        text = (JAVA / 'net/spectre/client/module/impl/render/FullbrightPolicy.java').read_text()
        self.assertIn('if ("Donut".equals(mode)) return 1000.0F;', text)
        for forbidden in ('net.minecraft', 'java.net', 'new Thread'):
            self.assertNotIn(forbidden, text)
        checks = (MODULE / 'src/renderTest/java/net/spectre/client/module/impl/render/FullbrightChecks.java').read_text()
        for value in ('Float.NaN', 'Float.NEGATIVE_INFINITY', 'Float.POSITIVE_INFINITY', '"unknown"', 'null', 'previous'):
            self.assertIn(value, checks)
        self.assertIn('FullbrightChecks.run();', (MODULE / 'src/renderTest/java/net/spectre/client/module/impl/render/TimeChangerChecks.java').read_text())
        self.assertIn("source 'src/main/java/net/spectre/client/module/impl/render/FullbrightPolicy.java'", (MODULE / 'build.gradle').read_text())
        packaging = (ROOT / 'unknown-nova/tools/verify-release.py').read_text()
        for value in ('/module/impl/render/FullbrightChecks', 'FullbrightPolicy.class', 'MixinLightTexture.class'):
            self.assertIn(value, packaging)

    def test_real_extractor_saved_options_and_effect_checks_gate_completion(self):
        text = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/FullbrightGameChecks.java').read_text()
        for value in ('extractor.extract(state, .5F)', 'bright(1000, "Donut preset")',
                      'XrayModule.active != null', 'released.needsUpdate', 'assertSaved(.35)', 'assertSaved(.65)',
                      'mc.player.getActiveEffects().isEmpty()', 'getPlayer(id).getActiveEffects().size()',
                      'mc.options.gamma().set(oldOption)', 'mode.set(oldMode); gamma.set(oldGamma)'):
            self.assertIn(value, text)
        for forbidden in ('FullbrightPolicy.gamma(', 'addEffect(', 'removeEffect(', 'performPrefixedCommand('):
            self.assertNotIn(forbidden, text)
        harness = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/OfflineSmokeClient.java').read_text()
        self.assertLess(harness.index('if (!fullbright.tick()) return;'), harness.index('Path.of("offline-smoke-pass.txt")'))
        self.assertIn('try { fullbright.close(); }', harness)
        workflow = (ROOT / '.github/workflows/build.yml').read_text()
        for folder in ('offline-smoke-instance', 'production-offline-instance'):
            self.assertIn(f'test -f Spectre-26.2/build/{folder}/fullbright-game-pass.txt ||', workflow)
            self.assertIn(f'unknown-nova/Spectre-26.2/build/{folder}/fullbright-game-pass.txt', workflow)


if __name__ == '__main__':
    unittest.main()
