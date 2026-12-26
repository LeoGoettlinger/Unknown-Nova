"""Source integration guards; Java/native/world fixtures provide executable evidence separately."""
from pathlib import Path
import json
import unittest
ROOT=Path(__file__).resolve().parents[2]
CORE=ROOT/'core/src/main/java/dev/unknownnova/core/features/combined'
JAVA=ROOT/'fabric/src/main/java/dev/unknownnova/fabric'
class WaypointToolsContracts(unittest.TestCase):
    def test_three_tools_use_existing_opaque_append_and_never_mutate_source_or_route(self):
        model=(CORE/'WaypointDerivations.java').read_text()
        for token in ['enum Kind { COPY, OFFSET, DIMENSION }','private Plan(','pending=book.prepareImport(List.of(result))','pending.current()','used=true;return book.append(pending)','bounded((long)p.x()+dx)','bounded((long)p.y()+dy)','bounded((long)p.z()+dz)']:
            self.assertIn(token,model)
        for token in ['.select(','.unselect(','.rename(','.remove(','.clear(','.apply(', 'Files.','Minecraft','getChunk','nextId++']:
            self.assertNotIn(token,model)
    def test_conversion_is_nominal_explicit_and_bounded_not_a_portal_prediction(self):
        model=(CORE/'WaypointDerivations.java').read_text()
        for token in ['case "minecraft:overworld"','case "minecraft:the_nether"','Math.floorDiv(p.x(),8)','Math.floorDiv(p.z(),8)','bounded((long)p.x()*8)','bounded((long)p.z()*8)','default->throw new IllegalArgumentException','name,target,x,p.y(),z']:
            self.assertIn(token,model)
        review=(JAVA/'ValueReviewScreen.java').read_text().split('static ValueReviewScreen waypointDerivation')[1].split('private int rows()')[0]
        for token in ['Original #','Neue Kopie:','KEINE sichere Höhe','Keine Terrain-/Border-/Bauhöhenprüfung','service.accepts(context) && plan.current()','Punkt anhängen','plan.apply()']:
            self.assertIn(token,review)
    def test_native_source_context_and_stale_widget_guards_are_explicit(self):
        source=(JAVA/'WaypointToolsScreen.java').read_text()
        for token in ['revision!=service.book().revision()','!service.accepts(context)','captured==generation','minecraft.gui.screen()==this','minecraft.isWindowActive()','prepare!=b','void removed(){generation++','void onClose(){generation++','ValueReviewScreen.waypointDerivation','box.active=i==0 || kind==WaypointDerivations.Kind.OFFSET']:
            self.assertIn(token,source)
        screen=(JAVA/'WaypointScreen.java').read_text()
        self.assertIn('new WaypointToolsScreen(this,service,point)',screen)
        self.assertIn('tools.active=selected',screen)
        for token in ['Files.','setClipboard','sendCommand','getChunk(','.setPos(','.enable(','.save(']:
            self.assertNotIn(token,source)
    def test_core_and_both_game_fixtures_cover_guards_and_arithmetic(self):
        core=(ROOT/'core/src/test/java/dev/unknownnova/core/ViewContracts.java').read_text()
        for token in ['waypointDerivations();','observed source ABA','Math.floorDiv(x,8)*8','count<=64','threadPlan.apply()','captured owner, no alternate-book apply API']:
            self.assertIn(token,core)
        native=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_WAYPOINT_TOOLS_SCREEN_PASS','testWaypointToolsNoWorld(client)','Stale resized mode widget','one hundred twenty-three themed screens']:
            self.assertIn(token,native)
        world=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testWaypointTools();','UNKNOWN_NOVA_WAYPOINT_TOOLS_WORLD_PASS','copy preview shows captured source/result without append','derivation review rejects source revision ABA before tick','actual dimension replacement rejects old captured derived append','coordinate derivations never teleport actual player']:
            self.assertIn(token,world)
        self.assertNotIn('modules().tick()',world)
    def test_no_new_module_or_profile_fields(self):
        modules=json.loads((ROOT.parent/'provenance/module-worklist.json').read_text())
        self.assertEqual(len(modules['implemented_canonical_ids']),37)
        proof=json.loads((ROOT.parent/'provenance/waypoint-tools.json').read_text())
        self.assertEqual(proof['canonical_module_count'],19)
        self.assertEqual(proof['explicit_known_additive_profile_fields'],34)
        self.assertEqual(proof['new_profile_setting_keys'],[])
        self.assertEqual(modules['waypoint_tools']['ram_points'],64)
        profiles=(ROOT/'core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        self.assertNotIn('waypoint-tools',profiles)
        self.assertNotIn('waypoint-derivations',profiles)
if __name__=='__main__':unittest.main()
