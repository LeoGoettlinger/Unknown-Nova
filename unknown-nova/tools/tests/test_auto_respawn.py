"""Wiring contracts, not a substitute for helper or live death/respawn execution."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3]
MODULE = ROOT / 'unknown-nova/Spectre-26.2'
MISC = MODULE / 'src/main/java/net/spectre/client/module/impl/misc'


class AutoRespawnContracts(unittest.TestCase):
    def test_default_delay_and_same_registry_module(self):
        source = (MISC / 'AutoRespawnModule.java').read_text()
        self.assertIn('super("auto-respawn", "Auto Respawn"', source)
        self.assertIn('this.addSetting("delay", new NumberSetting("Delay (ticks)", 0, 0, 20).step(1))', source)
        self.assertIn('Stage.POST, this::onTick', source)
        self.assertIn('LICENSE_liquidbounce', source)
        self.assertNotIn('persistEnabled()', source)  # Retain prior ordinary toggle persistence.

    def test_life_screen_guarded_vanilla_request_without_async_work(self):
        source = (MISC / 'AutoRespawnModule.java').read_text()
        for text in ('cycle.reset()', 'player.level() == client.level', 'client.getConnection() != null',
                     'screen instanceof DeathScreen', 'client.gui.overlay() == null', '!client.isPaused()',
                     'client.isWindowActive()', '!player.isSpectator()', 'player.isDeadOrDying()',
                     'player.respawn()', 'if (client.gui.screen() == screen) client.gui.setScreen(null)'):
            self.assertIn(text, source)
        for forbidden in ('Thread', 'schedule', 'CompletableFuture', 'java.net', 'new Serverbound', '.setHealth('):
            self.assertNotIn(forbidden, source)

    def test_pure_cycle_identity_one_shot_and_gradle_wiring(self):
        source = (MISC / 'RespawnCycle.java').read_text()
        for text in ('player != currentPlayer', 'world != currentWorld', 'screen != deathScreen',
                     'delay != bounded', 'if (sent) return false', 'sent = true', 'Math.max(0, Math.min(20, ticks))'):
            self.assertIn(text, source)
        self.assertNotIn('net.minecraft', source)
        self.assertIn("source 'src/main/java/net/spectre/client/module/impl/misc/RespawnCycle.java'", (MODULE / 'build.gradle').read_text())
        entry = (MODULE / 'src/movementTest/java/net/spectre/client/module/impl/movement/AntiVoidRangeChecks.java').read_text()
        self.assertIn('RespawnCycleChecks.run()', entry)

    def test_real_deaths_observed_and_marker_required_in_both_jobs(self):
        source = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/AutoRespawnGameChecks.java').read_text()
        for text in ('false, mc.player)', '"kill " + id', 'server.submit(', 'Action.PERFORM_RESPAWN', 'firstRequestPosts == 21',
                     'secondRequestPosts == 1', 'mc.player == firstLife', 'mc.player == secondLife',
                     'samples.unregister()', 'packets.unregister()', 'server.getTickCount() - baseline >= 100',
                     'vanilla kill did not produce server death', 'firstRequestPosts = validPosts', 'secondRequestPosts = validPosts',
                     'respawn send must be observed synchronously on client thread'):
            self.assertIn(text, source)
        self.assertNotIn('.setHealth(', source)
        self.assertNotIn('event.cancel()', source)
        workflow = (ROOT / '.github/workflows/build.yml').read_text()
        for directory in ('offline-smoke-instance', 'production-offline-instance'):
            self.assertIn(f'test -f Spectre-26.2/build/{directory}/auto-respawn-game-pass.txt ||', workflow)
        harness = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/OfflineSmokeClient.java').read_text()
        self.assertLess(harness.index('if (!autoRespawn.tick()) return;'), harness.index('Path.of("offline-smoke-pass.txt")'))


if __name__ == '__main__':
    unittest.main()
