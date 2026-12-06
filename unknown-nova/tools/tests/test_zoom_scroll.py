"""Source wiring contracts, not input/device or camera semantics by themselves."""
import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3]
MODULE = ROOT / 'unknown-nova/Spectre-26.2'
JAVA = MODULE / 'src/main/java'


class ZoomScrollContracts(unittest.TestCase):
    def test_one_existing_module_with_backward_compatible_controls(self):
        text = (JAVA / 'net/spectre/client/module/impl/render/ZoomModule.java').read_text()
        for value in ('new ModeSetting("Scroll response", "Legacy", "Legacy", "Scaled")',
                      'new NumberSetting("Scroll sensitivity", 1, 0, 3).step(.1F)',
                      'scrollResponse.visibleWhen(this.scroll::get)', 'this.scroll.get() && this.scrollResponse.is("Scaled")',
                      'new NumberSetting("Zoom", 4.0F, 1.5F, 20.0F)', 'new NumberSetting("Smoothness", 60.0F',
                      'this.setKeybind(67)', 'this.setHoldMode(true)', 'LICENSE_meteor'):
            self.assertIn(value, text)
        provider = (JAVA / 'net/spectre/client/module/BuiltinModuleProvider.java').read_text()
        self.assertEqual(provider.count('new ZoomModule()'), 1)
        modules = json.loads((ROOT / 'unknown-nova/docs/modules.json').read_text())['modules']
        self.assertEqual(len(modules), 120)
        entry = next(m for m in modules if m['id'] == 'zoom')
        labels = [s['label'] for s in entry['settings']]
        self.assertEqual(labels.count('Scroll response'), 1)
        self.assertEqual(labels.count('Scroll sensitivity'), 1)

    def test_guards_and_existing_mandatory_input_hook(self):
        text = (JAVA / 'net/spectre/client/module/impl/render/ZoomModule.java').read_text()
        for value in ('mc.player == null', 'mc.level == null', 'mc.gui.screen() != null', 'mc.gui.overlay() != null',
                      'mc.isPaused()', '!mc.isWindowActive()', 'ZoomScrollPolicy.apply(', 'if (step.consumed()) target = step.target()'):
            self.assertIn(value, text)
        hook = (JAVA / 'com/example/client/mixin/MixinMouseHandler.java').read_text()
        self.assertIn('@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true, require = 1)', hook)
        self.assertIn('window == mc.getWindow().handle()', hook)
        self.assertIn('ZoomModule.scroll(vertical) || FreecamModule.scroll(vertical)', hook)
        self.assertEqual(json.loads((MODULE / 'src/main/resources/spectre.mixins.json').read_text())['client'].count('MixinMouseHandler'), 1)

    def test_pure_checks_and_release_wiring(self):
        policy = (JAVA / 'net/spectre/client/module/impl/render/ZoomScrollPolicy.java').read_text()
        for value in ('Double.isFinite(amount)', 'Float.isFinite(sensitivity)', 'Math.pow(1.2, exponent)', '1.1, 50'):
            self.assertIn(value, policy)
        for value in ('net.minecraft', 'java.net', 'imgui'):
            self.assertNotIn(value, policy)
        checks = (MODULE / 'src/renderTest/java/net/spectre/client/module/impl/render/ZoomScrollChecks.java').read_text()
        for value in ('Float.floatToIntBits', 'Double.MAX_VALUE', 'Double.NaN', 'Float.NaN', 'null', '"unknown"', 'split delta equivalence'):
            self.assertIn(value, checks)
        self.assertIn('ZoomScrollChecks.run();', (MODULE / 'src/renderTest/java/net/spectre/client/module/impl/render/TimeChangerChecks.java').read_text())
        self.assertIn("source 'src/main/java/net/spectre/client/module/impl/render/ZoomScrollPolicy.java'", (MODULE / 'build.gradle').read_text())
        release = (ROOT / 'unknown-nova/tools/verify-release.py').read_text()
        self.assertIn('ZoomScrollPolicy.class', release)
        self.assertIn('/module/impl/render/ZoomScrollChecks', release)

    def test_real_registered_wheel_and_camera_checks_gate_completion(self):
        text = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/ZoomScrollGameChecks.java').read_text()
        for value in ('GLFW.glfwSetScrollCallback(handle, null)', 'callback.invoke(handle, 0, amount)',
                      'fovMethod.invoke(mc.gameRenderer.mainCamera(), args)', 'calculateFov',
                      'getSelectedSlot() != 4', 'sensitivity.set(0)', 'focus(false)', 'Scroll',
                      'mc.options.sensitivity().get() == oldMouseSensitivity', 'factor.set(oldFactor)'):
            self.assertIn(value, text)
        self.assertNotIn('ZoomScrollPolicy.apply(', text)
        harness = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/OfflineSmokeClient.java').read_text()
        self.assertLess(harness.index('if (!zoomScroll.tick()) return;'), harness.index('Path.of("offline-smoke-pass.txt")'))
        self.assertIn('try { zoomScroll.close(); }', harness)
        workflow = (ROOT / '.github/workflows/build.yml').read_text()
        for folder in ('offline-smoke-instance', 'production-offline-instance'):
            self.assertIn(f'test -f Spectre-26.2/build/{folder}/zoom-scroll-game-pass.txt ||', workflow)
            self.assertIn(f'unknown-nova/Spectre-26.2/build/{folder}/zoom-scroll-game-pass.txt', workflow)


if __name__ == '__main__':
    unittest.main()
