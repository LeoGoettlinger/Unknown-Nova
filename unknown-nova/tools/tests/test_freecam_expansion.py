"""Pinned source integrity and mandatory fixture wiring; not behavioral game proof."""
import hashlib,json,unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class FreecamExpansion(unittest.TestCase):
    def test_pins_settings_and_identity(self):
        d=json.loads((ROOT/'provenance/freecam-expansion.json').read_text())
        self.assertFalse(d['all_three_clients_complete']);self.assertEqual(len(d['six_feature_areas']),6);self.assertEqual(len(d['new_profile_fields']),8)
        current=json.loads((ROOT/d['superseded_by']).read_text()) if d.get('superseded_by') else d
        for r in d['reference_files']+current['implementation_files']:self.assertEqual(hashlib.sha256((ROOT/r['path']).read_bytes()).hexdigest(),r['sha256'])
        runtime=(JAVA/'FreecamModule.java').read_text();profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for key in d['new_profile_fields']:self.assertIn('"'+key+'"',profile);self.assertIn('"'+key.rsplit('.',1)[1]+'"',runtime)
        self.assertEqual(runtime.count('new ModuleDefinition('),1)
    def test_mandatory_isolation_and_session_lifecycle(self):
        s=(JAVA/'FreecamModule.java').read_text()
        for token in ['FreecamMotion.move(motion.value()','FreecamMotion.healthDropped(health,nextHealth)','FreecamMotion.bodyMoved(body,nextBody)','player.isInWater()||player.isInLava()','speed.revision()!=speedRevision','refreshedTerrain && mc.level!=null && mc.level==level','refreshedTerrain=false','mc.levelExtractor.allChanged()','owner.hands.value()','owner.terrain.value()','exitObserved()','sessionSpeed=0','player.input==neutral','while(key.consumeClick())']:self.assertIn(token,s)
        for token in ['.setPos(','.setDeltaMovement(','.getAbilities(','.send(','.setClipboard(','.setHealth(','.setNoPhysics(','.getServer()']:self.assertNotIn(token,s)
        m=(JAVA/'mixin/FreecamMouseMixin.java').read_text();self.assertIn('FreecamModule.scroll(vertical) || NovaRendering.scrollZoom(vertical)',m);self.assertIn('require=1',m)
        self.assertLess(s.index('if(damage.value()&&lost)'),s.index('if(mc.gui.screen()!=null||mc.isPaused()'))
    def test_combined_native_world_fixtures_are_required(self):
        base=ROOT/'unknown-nova'
        core=(base/'core/src/test/java/dev/unknownnova/core/CombinedContracts.java').read_text()
        for token in ['FreecamMotion.move(0,','FreecamMotion.scroll(5,Double.MAX_VALUE','bodyMoved(origin','Integer.MIN_VALUE']:self.assertIn(token,core)
        profiles=(base/'core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text();self.assertIn('freecamExpansionUpgrade(temp);',profiles)
        screen=(base/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for token in ['definition.settings().size()!=10','all10 actual native controls','extra.size()!=8','testFreecamNoWorld(client)']:self.assertIn(token,screen)
        world=(base/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text();self.assertIn('new WorldInventorySmokeFreecam(context,world,nova,this::check).run();',world)
        fixture=(base/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmokeFreecam.java').read_text()
        for token in ['getDeclaredMethod("onScroll"','camera.policyCounters()[3]>handBefore','camera.policyCounters()[4]>terrainBefore','health(18)','tp(115.5,221,114.5)','Blocks.WATER,Blocks.LAVA','entry lease pairs exactly once','exact profile','authoritative inventory stack','UNKNOWN_NOVA_FREECAM_EXPANSION_WORLD_PASS']:self.assertIn(token,fixture)
        for token in ['registry().tick(','modules.tick(','camera.onTick(','cameraApplied()']:self.assertNotIn(token,fixture)
