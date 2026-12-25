"""Six utility-card editor integrations; source guards are not runtime acceptance."""
import json
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
CORE=ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/features/combined'
FABRIC=ROOT/'unknown-nova/fabric/src'
IDS=['inventory-summary','keystrokes','session-timer','world-clock','fps-hud','connection-hud']
class UtilityLayoutContracts(unittest.TestCase):
    def test_all_six_use_shared_layout_and_actual_existing_positions(self):
        editor=(FABRIC/'main/java/dev/unknownnova/fabric/HudLayoutScreen.java').read_text()
        for token in ['UtilityHudPreview.IDS.stream()','UtilityHudPreview.lines(c.id','HudCards.width(font,sample(c),wide(c))','HudCards.height(sample(c))','HudCards.draw(g,font,b,sample(c),wide(c))','position(d,id.equals("sound-detector")?"x-percent":"hud-x")']:
            self.assertIn(token,editor)
        for token in ['.enable(','.disable(','.level','getClipboard','Setting.decimal(','Setting.flag(','UtilityHudModules','utilityHudFeatures()']:
            self.assertNotIn(token,editor)
        metadata=json.loads((ROOT/'provenance/module-worklist.json').read_text())['utility_layout']
        self.assertEqual(metadata['added_card_ids'],IDS)
        self.assertEqual(metadata['editor_card_count'],12)
        self.assertEqual(metadata['canonical_module_count'],25)
        self.assertEqual(metadata['known_additive_fields'],59)
        self.assertEqual(metadata['new_profile_fields'],[])
    def test_samples_are_immutable_explicit_and_option_aware_without_live_reads(self):
        source=(CORE/'UtilityHudPreview.java').read_text()
        for id in IDS:self.assertIn('case "'+id+'"',source)
        self.assertEqual(source.count(' · MUSTER"'),6)
        for token in ['List.copyOf(result)','options.slotBreakdown()','options.movementState()','options.countMenus()','options.onlyFocused()','options.cycleDetails()','options.statistics()','options.warningMs()','UtilityHudRules.latencyWarning(150']:
            self.assertIn(token,source)
        for token in ['Minecraft','ModuleRegistry','getItem(','getFps(','getLatency(','currentTimeMillis','Files.','Socket','Setting<']:
            self.assertNotIn(token,source)
    def test_selected_and_other_geometry_revisions_reject_aba(self):
        editor=(FABRIC/'main/java/dev/unknownnova/fabric/HudLayoutScreen.java').read_text()
        for token in ['selectedPresentation.equals(revisions(card()))','anchorRevisions.equals(geometryRevisions())','r.add(c.x.revision())','r.add(c.y.revision())','r.addAll(revisions(c))','selectedPresentation=List.of();anchorRevisions=List.of()']:
            self.assertIn(token,editor)
        placement=(CORE/'HudPlacement.java').read_text()
        for token in ['startXRevision=x.revision()','startYRevision=y.revision()','x.revision()!=startXRevision','y.revision()!=startYRevision']:
            self.assertIn(token,placement)
    def test_core_native_and_world_helpers_are_executed(self):
        core=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/ViewContracts.java').read_text()
        self.assertIn('utilityPreviews();',core.split('public static void main(',1)[1])
        for token in ['mask<64','150,151,5000','Mutable sample','changeBack','same-value']:
            self.assertIn(token.lower(),core.lower())
        native=(FABRIC/'smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['testUtilityHudLayout(client);','HudLayoutScreen.IDS.size()!=24','UNKNOWN_NOVA_UTILITY_LAYOUT_SCREEN_PASS','Utility presentation ABA overwrote profile','Other utility anchor ABA overwrote frozen gesture']:
            self.assertIn(token,native)
        world=(FABRIC/'worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testUtilityHudLayoutWorld();','UNKNOWN_NOVA_UTILITY_LAYOUT_WORLD_PASS','utility layout undo restores exact pre-gesture profile bytes','live utility renderer consumes editor percentages','utility layout batch restores initial complete profile','stones<17 || sticks<2','inventory(counts).equals(utilities.inventory())']:
            self.assertIn(token,world)
if __name__=='__main__':unittest.main()
