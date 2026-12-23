"""Source wiring/compatibility checks only. Real Java/UI results come from scoped CI."""
import json
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
class ProgressDragContracts(unittest.TestCase):
    def test_drag_reuses_existing_normalized_profile_fields_and_never_activates(self):
        model=(ROOT/'core/src/main/java/dev/unknownnova/core/features/timers/ProgressMilestones.java').read_text()
        self.assertEqual(model.count('=Setting.'),7)
        for token in ['"hud-x"','"hud-y"','class Drag','positionAt(', 'tx==0 || left==bounds.x()', 'new HudPlacement(progress.x,progress.y,style.width(),style.height())','placement.move(width,height','placement.cancel()']:
            self.assertIn(token,model)
        screen=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/ProgressScreen.java').read_text()
        for token in ['boolean mouseClicked(MouseButtonEvent','boolean mouseDragged(MouseButtonEvent','boolean mouseReleased(MouseButtonEvent','event.button()==0','void removed(){drag.cancel()','void onClose(){drag.cancel()','!minecraft.isWindowActive()','TimerHud.draw(g,module,bounds)']:
            self.assertIn(token,screen)
        for token in ['.enable(','.start(','Files.','getGuiScale()','ClientConfig','HudEditorScreen']:
            self.assertNotIn(token,screen)
        data=json.loads((ROOT.parent/'provenance/module-worklist.json').read_text())
        self.assertEqual(data['implemented_canonical_ids'].count('progress-timers'),1)
        self.assertEqual(len(data['implemented_canonical_ids']),19)
    def test_core_and_native_probe_cover_drag_lifecycle_and_explicit_profile_roundtrip(self):
        core=(ROOT/'core/src/test/java/dev/unknownnova/core/MilestoneContracts.java').read_text()
        for token in ['click/release is not a position edit','stationary axis never drifts','resize rolls back unfinished movement','Double.MAX_VALUE','Double.NaN','failed.get() instanceof IllegalStateException']:
            self.assertIn(token,core)
        profiles=(ROOT/'core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text()
        self.assertIn('Arrays.equals(beforeDrag,manager.snapshot())',profiles)
        self.assertIn('restarted.timers.milestones().xPercent()==100',profiles)
        smoke=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_PROGRESS_DRAG_SCREEN_PASS:','preview.mouseClicked','preview.mouseDragged','preview.mouseReleased','preview.onClose()','preview.resize','testProgressDrag(client)']:
            self.assertIn(token,smoke)

    def test_precision_uses_platform_key_semantics_and_unchanged_profile_layout(self):
        model=(ROOT/'core/src/main/java/dev/unknownnova/core/features/timers/ProgressMilestones.java').read_text()
        self.assertEqual(model.count('=Setting.'),7)
        for token in ['snapPercent(', 'Math.min(6,travel/4d)', 'travel*(percent/100d)', 'geometryCurrent() && placement.finish(', 'public void nudge(']:self.assertIn(token,model)
        screen=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/ProgressScreen.java').read_text()
        for token in ['boolean keyPressed(KeyEvent event)', 'event.isLeft()', 'event.isRight()', 'event.isUp()', 'event.isDown()', 'event.hasShiftDown()?10:1', 'if(!drag.active())', '!event.hasControlDown() && !event.hasAltDown()']:self.assertIn(token,screen)
        smoke=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        self.assertIn('UNKNOWN_NOVA_PROGRESS_PRECISION_SCREEN_PASS:',smoke)
        self.assertIn('testProgressPrecision(preview)',smoke)
        profiles=(ROOT/'core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text()
        self.assertIn('same old profile schema/keys',profiles)
        self.assertIn('Arrays.equals(fineSnapshot,loadedFine.manager.snapshot())',profiles)
