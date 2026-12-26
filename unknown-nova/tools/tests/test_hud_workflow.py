"""Source boundaries only. Exact Java/native/world execution is recorded separately."""
import json
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
CORE=ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined'
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class HudWorkflowContracts(unittest.TestCase):
    def test_metadata_search_and_local_preview_filter(self):
        model=(CORE/'HudLayoutTools.java').read_text()
        for token in ['query.length()>64','Normalizer.Form.NFKC','words.stream().allMatch','source.size()>MAX_CARDS','List<Card> find']:
            self.assertIn(token,model)
        picker=(JAVA/'HudCardPickerScreen.java').read_text()
        for token in ['setMaxLength(64)','captured==rowGeneration','live(screen)','generation++;rowGeneration++','page=Math.max']:
            self.assertIn(token,picker)
        editor=(JAVA/'HudLayoutScreen.java').read_text()
        self.assertIn('return !selectedOnly || c==card()',editor)
        self.assertGreaterEqual(editor.count('visible(c)'),2)
        self.assertIn('visible(cards.get(i))',editor)
        for token in ['.enable(','.disable(','.save(','.level','getClipboard']:
            self.assertNotIn(token,editor)
    def test_copy_and_position_defaults_are_captured_atomic_one_shot(self):
        model=(CORE/'HudLayoutTools.java').read_text()
        for token in ['p.x().initialValue()','p.y().initialValue()','sourceStamp.equals(stamp(point(source)))','targetStamp.equals(stamp(point(target)))','plan.book!=this','plan.used=true','p.x().validate(next.x());p.y().validate(next.y());']:
            self.assertIn(token,model)
        review=(JAVA/'ValueReviewScreen.java').read_text()
        self.assertIn('registry.revision()==lifecycle && plan.current()',review)
        self.assertIn('tools.apply(plan)',review)
        tools=(JAVA/'HudLayoutToolsScreen.java').read_text()
        for token in ['ModuleSettingsScreen.reveal','"X bearbeiten"','"Y bearbeiten"','tools().copy(','tools().reset(','"Wiederholen"','generation==captured']:
            self.assertIn(token,tools)
        for token in ['Files.','Socket','Minecraft','ModuleRegistry','getItem(','getFps(']:
            self.assertNotIn(token,model)
    def test_revision_journal_and_nonmutating_nudge_target(self):
        model=(CORE/'HudLayoutTools.java').read_text()
        for token in ['undo.removeIf','redo.removeIf','stamp(p)','undo.size()==64','redo.clear()','public boolean undo()','public boolean redo()','Wrong client thread']:
            self.assertIn(token,model)
        editor=(JAVA/'HudLayoutScreen.java').read_text()
        for token in ['tools.move(c.id','nudgeTarget(','tools.sync()','tools.undo()','tools.redo()','drag.move(width,height,event.x()']:
            self.assertIn(token,editor)
        data=json.loads((ROOT/'provenance/module-worklist.json').read_text())['hud_workflow_tools']
        self.assertEqual(data['canonical_module_count'],25)
        self.assertEqual(data['known_additive_fields'],59)
        self.assertEqual(data['new_profile_fields'],[])
        self.assertEqual(len(data['operations']),6)
    def test_all_executable_helpers_and_three_new_screen_cases_are_invoked(self):
        core=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/ViewContracts.java').read_text()
        self.assertIn('hudLayoutTools();',core.split('public static void main(',1)[1])
        for token in ['i<10000','Random(48370)','same existing settings','source?ax:by','other.apply(initialBook.reset','guarded.move']:
            self.assertIn(token,core)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['testHudWorkflow(client);','UNKNOWN_NOVA_HUD_WORKFLOW_SCREEN_PASS','phase==56','phase==57','phase==58','one hundred twenty-three themed screens','Stale card row navigated','oneShot.onPress(pointer(0,0,0))','Undo position ABA overwrote external edit','Resized position review accepted stale confirmation']:
            self.assertIn(token,native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testHudWorkflowWorld();','UNKNOWN_NOVA_HUD_WORKFLOW_WORLD_PASS','reviewed X-only copy preserves target Y','workflow batch restores exact initial profile','live FPS HUD consumes position reset/redo result','source-picker choice preserves selected target','consumed live position-copy confirmation cannot write twice','live source-coordinate ABA rejects captured position-copy review']:
            self.assertIn(token,world)
if __name__=='__main__':unittest.main()
