"""Declaration/provenance/required-hook checks. Not substitutes for Java/game fixtures."""
import hashlib
import importlib.util
import json
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
BASE=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
KEYS=['zoom-model','meteor-factor','target-fov','scroll-sensitivity','scroll-speed','duration-factor','smooth','scroll','cinematic','hide-hud','show-hands','easing']
class ZoomRespawnUnion(unittest.TestCase):
    def test_reproducible_complete_declaration_catalogue(self):
        spec=importlib.util.spec_from_file_location('catalogue',ROOT/'unknown-nova/tools/catalogue-source-modules.py');module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
        actual=json.loads((ROOT/'provenance/source-module-catalogue.json').read_text());self.assertEqual(actual,module.build());self.assertEqual(actual['counts'],{'donut':20,'meteor':170,'liquidbounce':239})
        self.assertEqual(actual['total'],429);self.assertEqual(len({(r['donor'],r['name']) for r in actual['modules']}),429)
        for row in actual['modules']:self.assertFalse(row['all_features_migrated'])
        for name in ['AutoBuff','Particles','BedDefender']:self.assertTrue(any(r['name']==name for r in actual['modules']))
        for donor in ['meteor','liquidbounce']:
            self.assertEqual(sum(r['donor']==donor and r['proposed_nova_id']=='zoom' for r in actual['modules']),1)
    def test_actual_settings_and_explicit_profile_keys(self):
        view=(BASE/'ViewModules.java').read_text();profile=(ROOT/'unknown-nova/core/src/main/java/dev/unknownnova/core/profiles/ProfileManager.java').read_text()
        for key in KEYS:self.assertIn('"'+key+'"',view);self.assertIn('"setting.zoom.'+key+'"',profile)
        self.assertIn('"setting.auto-respawn.instant-screen"',profile)
        meta=json.loads((ROOT/'provenance/zoom-respawn-expansion.json').read_text())
        for ref in meta['reference_files']:self.assertEqual(hashlib.sha256((ROOT/ref['path']).read_bytes()).hexdigest(),ref['sha256'])
        self.assertFalse(meta['all_three_clients_complete'])
        self.assertIn('screenRespawnRequests++',(BASE/'UtilityModules.java').read_text())
        for token in ['.sensitivity().set(','.smoothCamera=','.fov().set(']:self.assertNotIn(token,view)
    def test_input_and_visibility_share_required_hooks(self):
        mouse=(BASE/'mixin/FreecamMouseMixin.java').read_text()
        for token in ['NovaRendering.scrollZoom(vertical)','NovaRendering.scrollHotbarZoom(wheel)','@Local(name="wheel") int wheel','@Local(argsOnly=true,ordinal=1)','NovaRendering.zoomMouseScale()','NovaRendering.zoomSmoothCamera(original)','NovaRendering.scopedZoom()','FreecamModule.turn(player,dx*scale,dy*scale)']:self.assertIn(token,mouse)
        self.assertIn('NovaRendering.hideZoomHands()',(BASE/'mixin/FreecamHandMixin.java').read_text())
        config=json.loads((ROOT/'unknown-nova/fabric/src/main/resources/nova-client.mixins.json').read_text())
        for name in ['ZoomHudMixin','RespawnScreenMixin','ToolMiningMixin','SprintMovementMixin','SprintJumpMixin','SprintAttackMixin','SprintActionMixin','ComfortWeatherMixin','ComfortEffectFogMixin','ComfortFogMixin']:
            self.assertEqual(config['client'].count(name),1);source=(BASE/'mixin'/f'{name}.java').read_text();self.assertNotIn('require=0',source);self.assertIn('require=1',source)
    def test_fixtures_are_called_and_have_distinct_markers(self):
        view=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/ViewContracts.java').read_text();self.assertIn('zoomUnion();',view.split('public static void main(',1)[1])
        profile=(ROOT/'unknown-nova/core/src/test/java/dev/unknownnova/core/ProfileContracts.java').read_text();self.assertIn('zoomRespawnUpgrade(temp);',profile.split('public static void main(',1)[1])
        native=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text();self.assertIn('testZoomRespawnNoWorld(client);',native);self.assertIn('UNKNOWN_NOVA_ZOOM_RESPAWN_SCREEN_PASS',native)
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['testZoomUnion();','UNKNOWN_NOVA_ZOOM_UNION_WORLD_PASS','UNKNOWN_NOVA_RESPAWN_SCREEN_OPEN_WORLD_PASS','screenRespawnRequests()==screenBefore+1']:self.assertIn(token,world)
