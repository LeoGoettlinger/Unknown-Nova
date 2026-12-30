"""Own shared HUD editor source boundaries; real native/world probes separately required."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class HudLayoutContracts(unittest.TestCase):
    def test_editor_reuses_existing_position_settings_and_never_activates_saves_or_reads_world(self):
        source=(JAVA/'HudLayoutScreen.java').read_text()
        for token in ['"world-info","status-hud","tnt-timer","break-progress"','position(d,id.equals("sound-detector")?"x-percent":"hud-x")','position(d,id.equals("sound-detector")?"y-percent":"hud-y")','HudPlacement','isWindowActive()','void removed()','void onClose()','void init()','MUSTER','HudCards.draw']:
            self.assertIn(token,source)
        for token in ['.enable(','.disable(','.save(','.load(','.level','getClipboard','new Thread','Setting.decimal','Setting.flag']:
            self.assertNotIn(token,source)
        journal=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined/HudLayoutTools.java').read_text()
        for token in ['undo.size()==64','change.after()','public boolean redo()']:self.assertIn(token,journal)
        self.assertIn('button("HUD Layout"',(JAVA/'NovaScreen.java').read_text())
        self.assertIn('literal("hud")',(JAVA/'NovaClient.java').read_text())
    def test_one_clipped_renderer_is_shared_by_preview_and_both_live_card_adapters(self):
        for name in ['TelemetryModules.java','ViewModules.java','HudLayoutScreen.java']:
            source=(JAVA/name).read_text();self.assertIn('HudCards.draw',source)
            self.assertNotIn('enableScissor(',source)
        renderer=(JAVA/'HudCards.java').read_text()
        for token in ['enableScissor','finally{g.disableScissor();}','plainSubstrByWidth','HudRules.Panel']:
            self.assertIn(token,renderer)
    def test_native_and_world_probes_assert_real_callbacks_and_existing_activation(self):
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_HUD_LAYOUT_SCREEN_PASS','Unfinished HUD drag leaked to profile','HUD resize didn\'t cancel pending gesture','HUD undo didn\'t preserve profile bytes','one hundred forty themed screens','if(++ticks>7200)','if(frames<30)return;']:
            self.assertIn(token,native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_HUD_LAYOUT_WORLD_PASS','layout editor preserves already-active World Info','actual shared card renderer uses bounded editor position','editor undo restores original actual left margin']:
            self.assertIn(token,world)
if __name__=='__main__':unittest.main()
