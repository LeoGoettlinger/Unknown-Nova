"""Source boundary checks complement required real target render/world tests."""
import json
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]
JAVA=ROOT/'unknown-nova/fabric/src/main/java/dev/unknownnova/fabric'
class ComfortContracts(unittest.TestCase):
    def test_single_required_render_only_comfort_hook(self):
        source=(JAVA/'mixin/CameraComfortMixin.java').read_text()
        config=json.loads((ROOT/'unknown-nova/fabric/src/main/resources/nova-client.mixins.json').read_text())
        self.assertEqual(config['client'].count('CameraComfortMixin'),1)
        for method in ['bobHurt','bobView']:self.assertIn('method="'+method+'"',source)
        self.assertEqual(source.count('require=1'),2)
        for forbidden in ['send(','setHealth(','setDeltaMovement(','.options.','getChunk(']:self.assertNotIn(forbidden,source)
        view=(JAVA/'ViewModules.java').read_text()
        for token in ['ViewRules.suppressMotion','finally{g.disableScissor();}','level.hasChunkAt(pos)?level.getBiome(pos)','ViewRules.heading','ViewRules.horizontalSpeed']:
            self.assertIn(token,view)
    def test_real_consumer_tests_cover_damage_filter_navigation_and_cleanup(self):
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_COMFORT_WORLD_PASS','damage @a 1 minecraft:generic','actual disconnect clears camera comfort gates','world-info biome ID matches','shorter ambient effect listed before','ambient filter hides row without removing received effect']:
            self.assertIn(token,world)
        self.assertIn('camera-comfort',json.loads((ROOT/'provenance/module-worklist.json').read_text())['implemented_canonical_ids'])
if __name__=='__main__':unittest.main()
