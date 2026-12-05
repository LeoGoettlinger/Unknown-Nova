"""Wiring contracts. Java helper/live checks provide separate behavioral evidence."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3]
MODULE = ROOT / "unknown-nova/Spectre-26.2"
MISC = MODULE / "src/main/java/net/spectre/client/module/impl/misc"


class AntiAfkContracts(unittest.TestCase):
    def test_optional_client_spin_preserves_existing_setting_ids_and_defaults(self):
        source = (MISC / "AntiAfkModule.java").read_text()
        self.assertIn('new BooleanSetting("Spin (client)", false)', source)
        for setting in ('"jump"', '"swing"', '"interval"', '"spin"', '"spin-speed"'):
            self.assertIn('this.addSetting(' + setting, source)
        self.assertIn('spinSpeed.visibleWhen(spin::get)', source)
        self.assertIn('public boolean persistEnabled() { return false; }', source)
        self.assertIn('interval.onChange(this::resetTimer)', source)

    def test_guards_precede_rotation_and_no_chat_inventory_key_or_custom_packet_actions(self):
        source = (MISC / "AntiAfkModule.java").read_text()
        for guard in ('mc.gui.screen() != null', 'mc.gui.overlay() != null', 'mc.isPaused()',
                      '!mc.isWindowActive()', 'FreecamModule.active != null', 'FlyModule.active != null',
                      'mc.options.keyAttack.isDown()', 'mc.options.keyUse.isDown()', 'player.isUsingItem()',
                      'player.isPassenger()', 'player.isSpectator()', 'player.getAbilities().flying', 'player.isFallFlying()'):
            self.assertLess(source.index(guard), source.index('if (spin.get()'))
        for forbidden in ('sendChat', 'sendCommand', 'Packet', '.setDown(', 'getInventory()', 'java.net', 'Rotations.rotate'):
            self.assertNotIn(forbidden, source)

    def test_rotation_uses_current_yaw_not_cached_activation_direction(self):
        source = (MISC / "AntiAfkModule.java").read_text()
        self.assertIn('Float.isFinite(player.getYRot())', source)
        self.assertIn('player.setYRot(player.getYRot() + spinSpeed.get())', source)
        self.assertNotIn('setXRot', source)
        self.assertNotIn('lastYaw', source)
        self.assertIn('mc.level != lastLevel', source)
        self.assertLess(source.index('if (spin.get()'), source.index('if (!cycle.tick())'))

    def test_pure_cycle_is_checked_by_gradle_without_game(self):
        source = (MISC / "AntiAfkCycle.java").read_text()
        for forbidden in ('net.minecraft', 'java.net', 'Thread', 'System.currentTimeMillis'):
            self.assertNotIn(forbidden, source)
        build = (MODULE / 'build.gradle').read_text()
        self.assertIn("source 'src/main/java/net/spectre/client/module/impl/misc/AntiAfkCycle.java'", build)
        entry = (MODULE / 'src/movementTest/java/net/spectre/client/module/impl/movement/AntiVoidRangeChecks.java').read_text()
        self.assertIn('AntiAfkCycleChecks.run()', entry)

    def test_live_driver_is_external_and_required_by_both_jobs(self):
        driver = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/AntiAfkGameChecks.java').read_text()
        for required in ('ModuleRegistry.get(AntiAfkModule.class)', 'TickEvent.dispatch()', 'focus(false)',
                         'registered PRE listener did not rotate', 'GLFW.glfwSetWindowFocusCallback(handle, callback)', 'module.setEnabled(false)', 'spin.set(oldSpin)'):
            self.assertIn(required, driver)
        self.assertIn('finally {', driver)
        self.assertIn('mc.isWindowActive() == focused', driver)
        self.assertNotIn('.free()', driver)
        workflow = (ROOT / '.github/workflows/build.yml').read_text()
        for directory in ('offline-smoke-instance', 'production-offline-instance'):
            self.assertIn(f'test -f Spectre-26.2/build/{directory}/anti-afk-game-pass.txt ||', workflow)


if __name__ == '__main__':
    unittest.main()
