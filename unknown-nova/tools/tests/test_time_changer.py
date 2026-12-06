"""Source wiring contracts; Java policy checks and external game scenarios are separate evidence."""
import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3]
MODULE = ROOT / 'unknown-nova/Spectre-26.2'
JAVA = MODULE / 'src/main/java'


class TimeChangerContracts(unittest.TestCase):
    def test_existing_module_and_custom_default_with_conditional_presets(self):
        source = (JAVA / 'net/spectre/client/module/impl/render/TimeChangerModule.java').read_text()
        self.assertIn('new NumberSetting("Time", 0, -20000, 20000).step(1)', source)
        self.assertIn('addSetting("time-mode", new ModeSetting("Time mode", "Custom"', source)
        self.assertIn('time.visibleWhen(() -> mode.is("Custom"))', source)
        self.assertIn('time.onChange(TimeChangerModule::invalidate)', source)
        self.assertIn('mode.onChange(TimeChangerModule::invalidate)', source)
        self.assertIn('public long forcedDayTime()', source)
        self.assertIn('TimeChangerPolicy.resolve(mode.get(), original, forcedDayTime())', source)
        self.assertIn('LICENSE_liquidbounce', source)
        provider = (JAVA / 'net/spectre/client/module/BuiltinModuleProvider.java').read_text()
        self.assertEqual(provider.count('new TimeChangerModule()'), 1)
        modules = json.loads((ROOT / 'unknown-nova/docs/modules.json').read_text())['modules']
        entry = next(m for m in modules if m['id'] == 'time-changer')
        self.assertEqual(len(entry['settings']), 2)
        self.assertIsNone(entry['key'])

    def test_existing_clock_projection_is_scoped_and_has_no_clock_writes(self):
        source = (JAVA / 'com/example/client/mixin/MixinTimeChangerClientLevel.java').read_text()
        for text in ('@Mixin(ClientClockManager.class)', 'method = "getTotalTicks"', '@At("RETURN")',
                     '!module.isEnabled()', '(Object) this != level.clockManager()',
                     '!clock.is(WorldClocks.OVERWORLD)', 'module.displayTime(original)',
                     'if (projected != original) cir.setReturnValue(projected)'):
            self.assertIn(text, source)
        module = (JAVA / 'net/spectre/client/module/impl/render/TimeChangerModule.java').read_text()
        for forbidden in ('Packet', 'handleUpdates', 'setTimeFromServer', 'sendCommand', 'System.currentTimeMillis', 'java.net'):
            self.assertNotIn(forbidden, source + module)
        self.assertIn('if (active == this) active = null;', module)
        metadata = json.loads((MODULE / 'src/main/resources/spectre.mixins.json').read_text())
        self.assertEqual(metadata['client'].count('MixinTimeChangerClientLevel'), 1)

    def test_pure_policy_task_and_packaging(self):
        source = (JAVA / 'net/spectre/client/module/impl/render/TimeChangerPolicy.java').read_text()
        for text in ('23041L', '1000L', '6000L', '12610L', '13000L', '18000L', 'default -> original', 'if (mode == null) return original'):
            self.assertIn(text, source)
        for forbidden in ('net.minecraft', 'imgui', 'java.net', 'Minecraft'):
            self.assertNotIn(forbidden, source)
        build = (MODULE / 'build.gradle').read_text()
        self.assertIn("tasks.named('check') { dependsOn 'renderPolicyChecks' }", build)
        self.assertIn("source fileTree('src/renderTest/java')", build)
        checks = (MODULE / 'src/renderTest/java/net/spectre/client/module/impl/render/TimeChangerChecks.java').read_text()
        for text in ('Long.MIN_VALUE', 'Long.MAX_VALUE', '"future-mode"', '"Server"', '"Custom"'):
            self.assertIn(text, checks)
        packaging = (ROOT / 'unknown-nova/tools/verify-release.py').read_text()
        self.assertIn('TimeChangerPolicy.class', packaging)
        self.assertIn('/module/impl/render/TimeChangerChecks', packaging)

    def test_game_uses_actual_clock_packets_and_read_only_server_samples(self):
        source = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/TimeChangerGameChecks.java').read_text()
        for text in ('mc.level.clockManager().getTotalTicks(clock)', 'ClientboundSetTimePacket update',
                     'entry.getKey().is(WorldClocks.OVERWORLD)', 'bundle.subPackets()', 'observe(inner)', 'packets.get() < 2',
                     'if (mc.level.getGameTime() < latestPacketGameTime.get()) return false;',
                     'live - firstClientClock == mc.level.getGameTime() - firstClientGame',
                     'if (update.gameTime() > previous) packets.incrementAndGet();', 'server.submit(',
                     'server.overworld().getDefaultClockTime()', 'last.clock() - first.clock() == last.game() - first.game()',
                     'observer.unregister()', 'mode.set(oldMode); time.set(oldTime)'):
            self.assertIn(text, source)
        for forbidden in ('handleUpdates(', 'performPrefixedCommand(', 'setTimeFromServer(', 'setDayTime('):
            self.assertNotIn(forbidden, source)
        harness = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/OfflineSmokeClient.java').read_text()
        self.assertLess(harness.index('if (!timeChanger.tick()) return;'), harness.index('Path.of("offline-smoke-pass.txt")'))
        self.assertIn('try { timeChanger.close(); }', harness)
        workflow = (ROOT / '.github/workflows/build.yml').read_text()
        for folder in ('offline-smoke-instance', 'production-offline-instance'):
            self.assertIn(f'test -f Spectre-26.2/build/{folder}/time-changer-game-pass.txt ||', workflow)
            self.assertIn(f'unknown-nova/Spectre-26.2/build/{folder}/time-changer-game-pass.txt', workflow)


if __name__ == '__main__':
    unittest.main()
