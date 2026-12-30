"""Pinned integrity/required camera boundaries. JVM/native/world tests prove behavior."""
import hashlib,json,unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class TimeAmbience(unittest.TestCase):
    def test_identity_settings_and_hashes(self):
        meta=json.loads((ROOT/'provenance/time-ambience-expansion.json').read_text());self.assertFalse(meta['all_three_clients_complete']);self.assertEqual(len(meta['six_feature_areas']),6);self.assertEqual(len(meta['new_profile_fields']),19)
        current=json.loads((ROOT/meta['superseded_by']).read_text()) if meta.get('superseded_by') else meta
        for ref in meta['reference_files']+current['implementation_files']:self.assertEqual(hashlib.sha256((ROOT/ref['path']).read_bytes()).hexdigest(),ref['sha256'])
        runtime=(JAVA/'TimeChangerModule.java').read_text();profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for key in meta['new_profile_fields']:self.assertIn('"'+key+'"',profile)
        for key in ['clock-mode','time-preset','absolute-time','sky-color','cloud-color','fog-color','skylight-color']:self.assertIn('"'+key+'"',runtime)
    def test_camera_only_exact_delegation_and_fresh_color_values(self):
        code=(JAVA/'TimeChangerModule.java').read_text()
        for token in ['attributeProbe()!=probe','hasFixedTime()','DimensionType.Skybox.OVERWORLD','!self.mc.isSameThread()','VisualClock.select(','VisualClock.overrides(','if(!clock && color<0)return null','new org.joml.Vector3f','new org.joml.Vector4f','new Vec3(r,g,b)','packed & 0xff000000','!next.equals(revisions)','Unsupported Vanilla camera color shape'] :self.assertIn(token,code)
        for token in ['setTimeFromServer','handleUpdates(','setRainLevel','setThunderLevel','setDayTime','sendPacket','getOptions','getServer()']:self.assertNotIn(token,code)
        mixin=(JAVA/'mixin/VisualTimeProbeMixin.java').read_text();self.assertIn('require=1',mixin);self.assertIn('TimeChangerModule.sample(',mixin)
    def test_fixtures_really_wired_and_not_forced_world_callbacks(self):
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text();self.assertIn('new WorldInventorySmokeAmbience(context,world,nova,this::check).run();',world)
        fixture=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmokeAmbience.java').read_text()
        for token in ['UNKNOWN_NOVA_AMBIENCE_WORLD_PASS','module.colorSamples(colorIndex)>renderedBefore','each preset leaves synchronized','absolute-time ABA','color override never mutates','color toggle-off delegates exact','non-camera probe rejected','authoritative server clock','exact profile']:self.assertIn(token,fixture)
        for token in ['registry().tick(','modules.tick(','TimeChangerModule.sample(client.gameRenderer']:self.assertNotIn(token,fixture)
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text();self.assertIn('testAmbienceNoWorld(client);',native);self.assertIn('UNKNOWN_NOVA_AMBIENCE_SCREEN_PASS',native)
        core=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text();self.assertIn('ambienceUpgrade(temp);',core)
