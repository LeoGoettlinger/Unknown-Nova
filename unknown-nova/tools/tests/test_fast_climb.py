"""Source wiring only; behavioral timer/game evidence is separate."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3]
MODULE = ROOT / 'unknown-nova/Spectre-26.2'
MOVEMENT = MODULE / 'src/main/java/net/spectre/client/module/impl/movement'


class FastClimbContracts(unittest.TestCase):
    def test_defaults_ids_and_nonpersistent_activation(self):
        source = (MOVEMENT / 'FastClimbModule.java').read_text()
        for text in ('this.addSetting("timer-mode", new BooleanSetting("Timer Mode", false))',
                     'this.addSetting("climb-speed", new NumberSetting("Climb Speed", 0.2872F',
                     'this.addSetting("timer", new NumberSetting("Timer", 1.436F',
                     'speed.visibleWhen(() -> !timerMode.get())', 'timer.visibleWhen(timerMode::get)',
                     'public boolean persistEnabled() { return false; }', '!timerMode.get() && climbing(mc, player)'):
            self.assertIn(text, source)

    def test_single_live_timer_hook_without_stored_climb_override(self):
        hook = (MODULE / 'src/main/java/com/example/client/mixin/MixinSpeedDeltaTrackerTimer.java').read_text()
        self.assertIn('float multiplier = MovementTimer.multiplier()', hook)
        self.assertNotIn('SpeedModule.timerMultiplier', hook)
        resolver = (MOVEMENT / 'MovementTimer.java').read_text()
        for text in ('speed.requestedTimer(player)', 'climb.usesTimer(mc, player)', 'MovementTimerPolicy.resolve',
                     'mc.gui.screen() == null', 'mc.gui.overlay() == null', '!mc.isPaused()', 'mc.isWindowActive()',
                     'FreecamModule.active == null', 'FlyModule.active == null', '!player.isPassenger()',
                     '!player.isSpectator()', '!player.getAbilities().flying', '!player.isFallFlying()'):
            self.assertIn(text, resolver)
        policy = (MOVEMENT / 'MovementTimerPolicy.java').read_text()
        self.assertIn('climbOwnsTimer ? climb : speed', policy)
        self.assertIn('Float.isFinite(multiplier)', policy)
        self.assertNotIn('static float timer', (MOVEMENT / 'FastClimbModule.java').read_text())

    def test_policy_part_of_gradle_checks(self):
        build = (MODULE / 'build.gradle').read_text()
        self.assertIn("source 'src/main/java/net/spectre/client/module/impl/movement/MovementTimerPolicy.java'", build)
        entry = (MODULE / 'src/movementTest/java/net/spectre/client/module/impl/movement/AntiVoidRangeChecks.java').read_text()
        self.assertIn('MovementTimerPolicyChecks.run()', entry)

    def test_external_ladder_and_actual_timer_probe_required_by_both_jobs(self):
        driver = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/FastClimbGameChecks.java').read_text()
        for text in ('server.submit(', 'Blocks.LADDER', 'mc.player.onClimbable()', 'probe(1.436F)',
                     'getDeclaredMethod("advanceGameTime", long.class)', 'getDeclaredField("deltaTicks")',
                     'constructor.newInstance(20.0F, 0L, identity)', 'finally { GLFW.glfwSetWindowFocusCallback(handle, callback); }'):
            self.assertIn(text, driver)
        self.assertNotIn('.free()', driver)
        workflow = (ROOT / '.github/workflows/build.yml').read_text()
        for directory in ('offline-smoke-instance', 'production-offline-instance'):
            self.assertIn(f'test -f Spectre-26.2/build/{directory}/fast-climb-game-pass.txt ||', workflow)


if __name__ == '__main__':
    unittest.main()
