"""Source wiring only. Java clock/layout checks and external game driver are separate evidence."""
from pathlib import Path
import json
import unittest

ROOT = Path(__file__).resolve().parents[3]
MODULE = ROOT / 'unknown-nova/Spectre-26.2'
JAVA = MODULE / 'src/main/java'


class ProgressHudContracts(unittest.TestCase):
    def test_single_registered_module_actions_and_mascot(self):
        source = (JAVA / 'net/spectre/client/module/impl/client/ProgressHudModule.java').read_text()
        self.assertIn('implements HudOverlayProvider', source)
        self.assertIn('ModuleCategory.DONUT', source)
        self.assertIn('LICENSE_donut', source)
        for i in range(1, 4):
            for action in ('start', 'pause', 'reset'):
                self.assertIn(f'addSetting("{action}-{i}", new ActionSetting(', source)
            self.assertIn(f'addSetting("duration-{i}"', source)
        provider = (JAVA / 'net/spectre/client/module/BuiltinModuleProvider.java').read_text()
        self.assertEqual(provider.count('new ProgressHudModule()'), 1)
        catalog = (JAVA / 'net/spectre/client/gui/ModuleMascotCatalog.java').read_text()
        self.assertIn('add("progress-hud",', catalog)
        data = json.loads((ROOT / 'unknown-nova/docs/modules.json').read_text())
        entry = next(m for m in data['modules'] if m['id'] == 'progress-hud')
        self.assertEqual(len(entry['settings']), 17)
        self.assertIsNone(entry['key'])
        packaging = (ROOT / 'unknown-nova/tools/verify-release.py').read_text()
        self.assertIn('len(catalog["modules"]) == 120', packaging)
        self.assertIn('ProgressCountdown.class', packaging)
        self.assertIn('/gui/progress/ProgressChecks.class', packaging)

    def test_no_start_on_load_or_enable_no_network_or_automatic_discovery(self):
        source = (JAVA / 'net/spectre/client/module/impl/client/ProgressHudModule.java').read_text()
        self.assertIn('if (!isEnabled()) return;', source)
        self.assertIn('if (world != mc.level || player != mc.player) { pauseAll();', source)
        self.assertIn('protected void onDisable() { pauseAll(); world = null; player = null; }', source)
        for forbidden in ('Packet', 'sendCommand', 'sendChat', 'java.net', 'new Thread', 'Scheduled', 'Files.', 'getChunk'):
            self.assertNotIn(forbidden, source)
        enable = source.split('protected void onEnable()', 1)[1].split('protected void onDisable()', 1)[0]
        self.assertNotIn('.start()', enable)
        action = (JAVA / 'net/spectre/client/module/setting/ActionSetting.java').read_text()
        self.assertIn('protected void deserializeValue(JsonElement element) {\n   }', action)

    def test_pure_monotonic_timer_and_checks_task(self):
        source = (JAVA / 'net/spectre/client/gui/progress/ProgressCountdown.java').read_text()
        for text in ('LongSupplier clock', 'Math.max(1, Math.min(359999, value))', 'Math.min(remaining,',
                     'seconds * 1000L', 'remainingMillis(); running = false;', '(remainingMillis() + 999) / 1000'):
            self.assertIn(text, source)
        self.assertNotIn('net.minecraft', source)
        self.assertNotIn('System.currentTimeMillis', source)
        build = (MODULE / 'build.gradle').read_text()
        self.assertIn("tasks.named('check') { dependsOn 'progressChecks' }", build)
        self.assertIn("source fileTree('src/main/java/net/spectre/client/gui/progress')", build)

    def test_external_frame_probe_restores_callbacks_and_required_markers(self):
        source = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/ProgressHudGameChecks.java').read_text()
        for text in ('ModuleRegistry.instancesOf(HudOverlayProvider.class).contains(module)',
                     'System.nanoTime() - started < 200_000_000L', 'getVtxCurrentIdx() != before',
                     'setOverlayRenderer(previousOverlay, previousWork)', 'if (previousOverlay != null) previousOverlay.run()',
                     'module.setEnabled(false)', 'entry.getKey().set(entry.getValue())'):
            self.assertIn(text, source)
        workflow = (ROOT / '.github/workflows/build.yml').read_text()
        for directory in ('offline-smoke-instance', 'production-offline-instance'):
            self.assertIn(f'test -f Spectre-26.2/build/{directory}/progress-hud-game-pass.txt ||', workflow)
        harness = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/OfflineSmokeClient.java').read_text()
        self.assertLess(harness.index('if (!progressHud.tick()) return;'), harness.index('Path.of("offline-smoke-pass.txt")'))


if __name__ == '__main__':
    unittest.main()
