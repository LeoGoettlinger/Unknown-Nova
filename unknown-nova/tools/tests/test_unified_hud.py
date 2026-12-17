"""Six existing HUD adapters share placement, never clocks/observations or activation."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class UnifiedHudContracts(unittest.TestCase):
    def test_existing_settings_and_pure_samples_without_runtime_module_dependency(self):
        screen=(JAVA/'HudLayoutScreen.java').read_text()
        for token in ['"break-progress","progress-timers","sound-detector"','?"x-percent":"hud-x"','?"y-percent":"hud-y"','ProgressMilestones.WIDTH','ProgressMilestones.HEIGHT','?320:','TimerHud.drawSample']:
            self.assertIn(token,screen)
        for token in ['.start(','.enable(','.level','soundFeatures()','timerFeature()','Setting.decimal','Setting.flag']:
            self.assertNotIn(token,screen)
        renderer=(JAVA/'TimerHud.java').read_text()
        sample=renderer.split('static void drawSample')[1].split('private static void draw')[0]
        self.assertNotIn('module.',sample)
        self.assertIn('new double[]{.75,.5,.25}',sample)
        self.assertIn('sample?"NOVA / PROGRESS · MUSTER"',renderer)
    def test_legacy_progress_drag_is_deferred_and_never_rolls_back_external_settings(self):
        model=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/features/timers/ProgressMilestones.java').read_text()
        drag=model.split('public static final class Drag')[1].split('public Bounds layout(int screenWidth')[0]
        for token in ['HudPlacement placement','placement.move(','placement.finish(','placement.cancel()']:
            self.assertIn(token,drag)
        for token in ['setXPercent','setYPercent','positionAt(','startX','startY']:
            self.assertNotIn(token,drag)
        preview=(JAVA/'ProgressScreen.java').read_text()
        self.assertIn('var bounds=previewBounds()',preview)
        self.assertIn('return drag.layout(width,height)',preview)
        self.assertGreaterEqual(preview.count('if(!minecraft.isWindowActive()){drag.cancel();return false;}'),4)
    def test_native_and_shared_world_verify_both_new_cards_and_real_adapters(self):
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['HudLayoutScreen.IDS.size()!=6','Progress cancellation overwrote external position edits','Native drag must clamp preview without pending setting writes']:
            self.assertIn(token,native)
        for token in ['UNKNOWN_NOVA_UNIFIED_HUD_WORLD_PASS','actual progress renderer reads shared-editor','actual received-sound renderer reads shared-editor','six-card sample drawing never restarts','six-card pending drag never touches']:
            self.assertIn(token,world)
if __name__=='__main__':unittest.main()
