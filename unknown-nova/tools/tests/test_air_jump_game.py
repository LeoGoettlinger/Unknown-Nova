"""Live-test wiring only; the assertions themselves run inside Minecraft in CI."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3]
MODULE = ROOT / "unknown-nova/Spectre-26.2"
DRIVER = MODULE / "src/offlineSmokeTest/java/net/spectre/client/offline"


class AirJumpGameContracts(unittest.TestCase):
    def test_scenarios_use_registered_module_and_public_events_not_private_budget(self):
        source = (DRIVER / "AirJumpGameChecks.java").read_text()
        for required in ("ModuleRegistry.get(AirJumpModule.class)", "KeyInputEvent.dispatch(",
                         "MouseInputEvent.dispatch(", "air.setEnabled(", 'mode.set("Double Jump")'):
            self.assertIn(required, source)
        for forbidden in ("getDeclared", "AirJumpBudget", "budget.consume", "budget.reset"):
            self.assertNotIn(forbidden, source)

    def test_physics_arc_does_not_forge_ground_or_dispatch_extra_ticks(self):
        source = (DRIVER / "AirJumpGameChecks.java").read_text()
        natural = source.split("boolean tick()", 1)[1].split("private void matrix()", 1)[0]
        self.assertIn("player.jumpFromGround()", natural)
        self.assertIn("player.onGround()", natural)
        self.assertIn("second press grants another jump", natural)
        self.assertIn("natural landing did not rearm mouse jump", natural)
        self.assertNotIn(".setOnGround(", natural)
        self.assertNotIn("TickEvent.dispatch()", natural)

    def test_cleanup_restores_key_settings_player_and_module(self):
        source = (DRIVER / "AirJumpGameChecks.java").read_text()
        cleanup = source.split("@Override public void close()", 1)[1]
        for required in ("air.setEnabled(false)", "mode.set(oldMode)", "maintain.set(oldMaintain)",
                         "InputConstants.getKey(oldKey)", "restorePlayer()", "air.setEnabled(oldEnabled)"):
            self.assertIn(required, cleanup)
        driver = (DRIVER / "OfflineSmokeClient.java").read_text()
        self.assertIn("movement.close()", driver)
        self.assertLess(driver.index("if (!movement.tick()) return"), driver.index('Path.of("air-jump-game-pass.txt")'))

    def test_both_ci_runs_require_movement_evidence(self):
        workflow = (ROOT / ".github/workflows/build.yml").read_text()
        for directory in ("offline-smoke-instance", "production-offline-instance"):
            self.assertIn(f'test -f Spectre-26.2/build/{directory}/air-jump-game-pass.txt ||', workflow)
            self.assertIn(f'unknown-nova/Spectre-26.2/build/{directory}/air-jump-game-pass.txt', workflow)

    def test_normal_distribution_rejects_all_offline_driver_classes(self):
        verifier = (ROOT / "unknown-nova/tools/verify-release.py").read_text()
        self.assertIn('"/client/offline/"', verifier)
        self.assertFalse((MODULE / "src/main/java/net/spectre/client/offline").exists())


if __name__ == "__main__":
    unittest.main()
