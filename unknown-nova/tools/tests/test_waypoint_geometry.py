"""Structural checks only. Core/runtime/launcher evidence must be recorded from actual jobs."""
from pathlib import Path
import json,re,unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
CORE=ROOT/'unknown-nova/core/src'
class WaypointGeometryContracts(unittest.TestCase):
    def test_six_pure_tools_and_bounded_exact_arithmetic(self):
        text=(CORE/'main/java/dev/unknownnova/core/features/combined/WaypointGeometry.java').read_text()
        for name in ['MEASURE','MIDPOINT','RADIAL','GRID','BOX','PROJECTION']:self.assertIn('case '+name+'->',text)
        for token in ['Math.floorDiv((long)a.x()+b.x(),2)','Math.round(a.x()-Math.sin(radians)*distance)','Math.floorDiv(2L*coordinate+spacing,2L*spacing)','spacing>512','distance>4096','yaw>359','BigInteger.valueOf(x).multiply','Math.max(0,Math.min(1,raw))','a.x()+.5','!a.dimension().equals(b.dimension())']:
            self.assertIn(token,text)
        for token in ['Files.','Socket','net.minecraft','.select(','.clear(','.rename(','.getChunk(','.setPos(']:self.assertNotIn(token,text)
        for token in ['book.prepareImport(List.of(result))','used=true;return owner.append(pending)','long now=owner.revision()','List.copyOf(lines)']:self.assertIn(token,text)
    def test_native_generation_context_and_reference_isolation(self):
        form=(JAVA/'WaypointGeometryScreen.java').read_text();picker=(JAVA/'WaypointReferenceScreen.java').read_text()
        for token in ['revision!=service.book().revision()','!service.accepts(context)','captured==generation','minecraft.gui.screen()==this','minecraft.isWindowActive()','prepare!=b','picker.parent()!=this','new WaypointBook.Origin(service.dimension(),p.getX(),p.getY(),p.getZ())','void removed(){generation++']:
            self.assertIn(token,form)
        for token in ['List.copyOf(parent.service().book().points())','generation==stamp','parent.acceptReference(this,point)','parent.sourceReady()','void removed(){generation++']:self.assertIn(token,picker)
        self.assertNotIn('.select(',picker)
        for source in [form,picker]:
            for token in ['setClipboard','getEntities(','getChunk(','setPos(','.enable(','.save(']:self.assertNotIn(token,source)
        review=(JAVA/'ValueReviewScreen.java').read_text().split('static ValueReviewScreen waypointGeometry(',1)[1].split('static ValueReviewScreen waypointDerivation(',1)[0]
        for token in ['plan.result().isEmpty()','null,()->true,()->false,null','service.accepts(context) && plan.current()','Geometriepunkt anhängen','plan.apply()']:self.assertIn(token,review)
        self.assertNotIn('Clipboard',review)
        self.assertIn('new WaypointGeometryScreen(this,service,source)',(JAVA/'WaypointToolsScreen.java').read_text())
    def test_invoked_core_and_native_world_fixtures(self):
        core=(CORE/'test/java/dev/unknownnova/core/ViewContracts.java').read_text();self.assertIn('waypointGeometry();',core.split('public static void main(',1)[1])
        for token in ['BigInteger.valueOf(60000001).pow(3)','for(int grid=1;grid<=64','for(int n=0;n<2000','threadPlan.apply()','book.rename(a.id(),"ABA")']:self.assertIn(token,core)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['testWaypointGeometryNoWorld(client)','phase>=89 && phase<=94','phase==95','phase>=96 && phase<=101','UNKNOWN_NOVA_WAYPOINT_GEOMETRY_SCREEN_PASS','one hundred twenty-three themed screens']:self.assertIn(token,native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testWaypointGeometry();','UNKNOWN_NOVA_WAYPOINT_GEOMETRY_WORLD_PASS','paged geometry reference selection never changes book revision','midpoint floors negative half coordinates','bearing offset applies Vanilla east heading','grid copy rounds negative/positive XZ','box measures inclusive coordinates','line projection freezes own position','geometry append rejects source ABA before tick','actual dimension replacement rejects captured geometry append']:self.assertIn(token,world)
    def test_no_profile_module_or_archive_budget_increase(self):
        profile=(CORE/'main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        keys=re.findall(r'"((?:favorite|setting)\.[^"]+)"',profile.split('ADDITIVE_KEYS=Set.of(',1)[1].split(');',1)[0]);self.assertEqual(len(keys),127)
        self.assertNotIn('geometry',profile)
        work=json.loads((ROOT/'provenance/module-worklist.json').read_text());self.assertEqual(len(work['implemented_canonical_ids']),37)
        verify=(ROOT/'unknown-nova/tools/verify-foundation.py').read_text()
        for token in ['MAX_ENTRIES=320','WaypointGeometry.class','WaypointGeometryScreen.class','WaypointReferenceScreen.class']:self.assertIn(token,verify)
        self.assertIn('MAX_CARDS=24',(CORE/'main/java/dev/unknownnova/core/features/combined/HudLayoutTools.java').read_text())
if __name__=='__main__':unittest.main()
