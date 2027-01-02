"""Source boundary checks complement required real target render/world tests."""
import json
import re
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
        self.assertEqual(source.count('require=1'),3) # Existing motion hooks plus required positive-nausea warp adapter.
        for forbidden in ['send(','setHealth(','setDeltaMovement(','.options.','getChunk(']:self.assertNotIn(forbidden,source)
        view=(JAVA/'ViewModules.java').read_text()
        for token in ['ViewRules.suppressMotion','HudCards.draw','level.hasChunkAt(pos)?level.getBiome(pos)','ViewRules.heading','ViewRules.horizontalSpeed']:
            self.assertIn(token,view)
    def test_bootstrap_expectation_keeps_view_group_and_entire_canonical_set(self):
        source=(ROOT/'unknown-nova/fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        ids=re.search(r'List<String> IDS=List.of\(([^;]+)\);',source).group(1)
        values=json.loads('['+ids+']')
        canonical=json.loads((ROOT/'provenance/module-worklist.json').read_text())['implemented_canonical_ids']
        self.assertEqual(set(values),set(canonical));self.assertEqual(len(values),len(canonical))
        start=values.index('zoom');self.assertEqual(values[start:start+3],['zoom','world-info','camera-comfort'])
        self.assertIn('registry.register(zoom);registry.register(info);registry.register(comfort);',(JAVA/'ViewModules.java').read_text())
    def test_real_consumer_tests_cover_damage_filter_navigation_and_cleanup(self):
        world=(ROOT/'unknown-nova/fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        for token in ['UNKNOWN_NOVA_COMFORT_WORLD_PASS','damage @p 1 minecraft:generic','actual disconnect clears camera comfort gates','world-info biome ID matches','shorter ambient effect listed before','ambient filter hides row without removing received effect']:
            self.assertIn(token,world)
        self.assertNotIn('damage @a ',world)  # vanilla damage accepts a single-target selector only
        self.assertIn('camera-comfort',json.loads((ROOT/'provenance/module-worklist.json').read_text())['implemented_canonical_ids'])
if __name__=='__main__':unittest.main()
