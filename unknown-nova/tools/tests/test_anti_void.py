"""Source contracts only. Pure Java and external game fixtures verify behavior separately."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3]
MODULE = ROOT / 'unknown-nova/Spectre-26.2'
MOVEMENT = MODULE / 'src/main/java/net/spectre/client/module/impl/movement'


class AntiVoidContracts(unittest.TestCase):
    def test_same_module_no_persisted_activation_or_flight_ownership(self):
        source = (MOVEMENT / 'AntiVoidModule.java').read_text()
        self.assertIn('super("anti-void", "Anti Void"', source)
        self.assertIn('public boolean persistEnabled() { return false; }', source)
        self.assertIn('Stage.PRE, this::onTick', source)
        for forbidden in ('setEnabled(', 'setDown(', 'Packet', 'setPos(', 'fallDistance =', 'java.net', 'addSetting('):
            self.assertNotIn(forbidden, source)

    def test_guards_precede_jump(self):
        source = (MOVEMENT / 'AntiVoidModule.java').read_text()
        for guard in ('player == null', 'mc.level == null', 'player.level() != mc.level', 'mc.gui.screen() != null',
                      'mc.gui.overlay() != null', 'mc.isPaused()', '!mc.isWindowActive()', 'FreecamModule.active != null',
                      'FlyModule.active != null', '!player.isAlive()', 'player.isPassenger()', 'player.isSpectator()',
                      'player.getAbilities().flying', 'player.isFallFlying()', 'player.onGround()'):
            self.assertLess(source.index(guard), source.index('player.jumpFromGround()'))
        self.assertIn('AntiVoidRange.shouldJump(player.getY(), mc.level.getMinY(), player.getDeltaMovement().y)', source)

    def test_pure_falling_gate_with_gradle_boundary_checks(self):
        source = (MOVEMENT / 'AntiVoidRange.java').read_text()
        self.assertIn('contains(y, minY) && Double.isFinite(velocityY) && velocityY < 0.0', source)
        self.assertNotIn('net.minecraft', source)
        checks = (MODULE / 'src/movementTest/java/net/spectre/client/module/impl/movement/AntiVoidRangeChecks.java').read_text()
        for test in ('Integer.MIN_VALUE', 'Integer.MAX_VALUE', 'Double.NaN', 'Double.NEGATIVE_INFINITY', '-0.0', 'AntiVoidRange.shouldJump'):
            self.assertIn(test, checks)
        self.assertIn("source 'src/main/java/net/spectre/client/module/impl/movement/AntiVoidRange.java'", (MODULE / 'build.gradle').read_text())

    def test_natural_fall_is_observed_passively_and_marker_required(self):
        source = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/AntiVoidGameChecks.java').read_text()
        for required in ('server.submit(', 'Blocks.AIR', 'player.teleportTo(destination.x, destination.y, destination.z)',
                         'EventPriority.HIGHEST', 'EventPriority.LOWEST', 'sawFallingAbove', 'sawBoundaryImpulse',
                         'before.unregister()', 'after.unregister()', 'finally { FreecamModule.active = null; }',
                         'finally { GLFW.glfwSetWindowFocusCallback(handle, callback); }'):
            self.assertIn(required, source)
        observers = source[source.index('    private void observeBefore()'):source.index('    private void falling(')]
        for forbidden in ('setDeltaMovement', 'setPos(', 'setOnGround', 'jumpFromGround', 'dispatch()'):
            self.assertNotIn(forbidden, observers)
        self.assertNotIn('.free()', source)
        workflow = (ROOT / '.github/workflows/build.yml').read_text()
        for directory in ('offline-smoke-instance', 'production-offline-instance'):
            self.assertIn(f'test -f Spectre-26.2/build/{directory}/anti-void-game-pass.txt ||', workflow)
        harness = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/OfflineSmokeClient.java').read_text()
        self.assertLess(harness.index('if (!antiVoid.tick()) return;'), harness.index('Path.of("offline-smoke-pass.txt")'))


if __name__ == '__main__':
    unittest.main()
