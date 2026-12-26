"""Structural checks only; executable Java/native/world results require actual CI evidence."""
from pathlib import Path
import json,re,unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
CORE=ROOT/'unknown-nova/core/src'
class WaypointSetContracts(unittest.TestCase):
    def test_six_bounded_frozen_pure_analyses(self):
        text=(CORE/'main/java/dev/unknownnova/core/features/combined/WaypointSetAnalysis.java').read_text()
        for name in ['CENSUS','BOUNDS','CENTROID','CLOSEST','FARTHEST','POLYLINE']:self.assertIn(name+'(',text)
        for token in ['input.size()>WaypointBook.LIMIT','!ids.add(p.id())','all=List.copyOf(copy)','p.dimension().equals(this.dimension)','Collections.unmodifiableMap(counts)','long dx=(long)b.x()-a.x()','dx*dx+dy*dy+dz*dz','a.id()<best.a().id()','BigInteger.valueOf(x()).multiply','Math.sqrt(squared/points.size())','points.get(i-1)','ascent+=Math.max(0,dy)','List.copyOf(lines)']:self.assertIn(token,text)
        for token in ['Files.','net.minecraft','Socket','System.currentTimeMillis','book.select','book.append','book.remove']:self.assertNotIn(token,text)
    def test_native_guarded_snapshot_and_read_only_reviews(self):
        text=(JAVA/'WaypointSetScreen.java').read_text()
        for token in ['new WaypointSetAnalysis.Snapshot(service.book().points(),source.dimension())','revision!=service.book().revision()','!service.accepts(context)','captured==generation','minecraft.gui.screen()==this','minecraft.isWindowActive()','generation++','if(!local(captured))return;guard();if(ready())']:self.assertIn(token,text)
        review=(JAVA/'ValueReviewScreen.java').read_text().split('static ValueReviewScreen waypointSet(',1)[1].split('static ValueReviewScreen adventureDetails(',1)[0]
        self.assertIn('snapshot.lines(kind)',review);self.assertIn('null,()->true,()->false,null',review)
        self.assertIn('new WaypointSetScreen(this,service,source)',(JAVA/'WaypointToolsScreen.java').read_text())
        for token in ['setClipboard','getEntities(','getChunk(','setPos(','.enable(','.save(']:self.assertNotIn(token,text+review)
    def test_invoked_executable_fixtures(self):
        core=(CORE/'test/java/dev/unknownnova/core/ViewContracts.java').read_text();self.assertIn('waypointSetAnalysis();',core.split('public static void main(',1)[1])
        for token in ['trial<500','BigInteger.valueOf(60000001).pow(3)','10800000000000000L','reversed.pair(false).equals','1920000000L','mutable snapshot','java.util.Collections.nCopies(65,a)']:self.assertIn(token,core)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['testWaypointSetsNoWorld(client)','phase==102','phase>=103 && phase<=108','UNKNOWN_NOVA_WAYPOINT_SET_SCREEN_PASS','one hundred twenty-three themed screens','Set hub widgets overlap','Disabled set callback opened result']:self.assertIn(token,native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testWaypointSets();','UNKNOWN_NOVA_WAYPOINT_SET_WORLD_PASS','set tool computes expected result via actual entry','set analysis never changes source/order/target','set hub rejects old snapshot after book ABA before tick','resized set analysis callback cannot open result','actual dimension replacement rejects captured set hub','six set tools preserve player/clipboard/profile']:self.assertIn(token,world)
    def test_counts_and_jar_boundary_preserved(self):
        profile=(CORE/'main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        keys=re.findall(r'"((?:favorite|setting)\.[^"]+)"',profile.split('ADDITIVE_KEYS=Set.of(',1)[1].split(');',1)[0]);self.assertEqual(len(keys),127)
        work=json.loads((ROOT/'provenance/module-worklist.json').read_text());self.assertEqual(len(work['implemented_canonical_ids']),37)
        text=(ROOT/'unknown-nova/tools/verify-foundation.py').read_text()
        for token in ['MAX_ENTRIES=320','WaypointSetAnalysis.class','WaypointSetScreen.class']:self.assertIn(token,text)
        self.assertIn('MAX_CARDS=24',(CORE/'main/java/dev/unknownnova/core/features/combined/HudLayoutTools.java').read_text())
if __name__=='__main__':unittest.main()
