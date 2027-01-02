"""Generated snapshot classification contracts; not tag-data/game/generation acceptance."""
import importlib.util
import json
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
SPEC=importlib.util.spec_from_file_location('snapshot_port',ROOT/'unknown-nova/tools/prepare-port-sources.py')
PORT=importlib.util.module_from_spec(SPEC);SPEC.loader.exec_module(PORT)
CONFIG=json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())
NAME='net/spectre/client/util/seedscan/ShownChunk.java'
SOURCE=(ROOT/'unknown-nova/Spectre-26.2/src/main/java'/NAME).read_text()
class SnapshotMotion263(unittest.TestCase):
    def test_motion_snapshot_uses_current_vanilla_tag_not_legacy_solid_or_fluid(self):
        text=PORT.transform_for_file(SOURCE,'26.3',NAME,CONFIG)
        tag='state.is(net.minecraft.tags.BlockTags.BLOCKS_MOTION_IN_HEIGHTMAP)'
        self.assertEqual(text.count(tag),2)
        self.assertIn('kind != 0 && '+tag+' && top > shown.motionTop[column]',text)
        self.assertIn('} else if (!'+tag+') {\n         return false;',text)
        self.assertNotIn('blocksMotion()',text)
        self.assertNotIn('isSolid()',text)
        self.assertNotIn('getFluidState()',text)
    def test_compression_limits_terrain_exclusions_and_top_order_unchanged(self):
        text=PORT.transform_for_file(SOURCE,'26.3',NAME,CONFIG)
        for token in ['kind == 0 || kind == 1 || kind == 2','byte[] packed = null',
                      'packed = new byte[2048]', 'shown.uniform[i] = keep ? first : 15',
                      'shown.iceTop[column] = isIce(state)', 'top > shown.terrainTop[column]',
                      'return this.iceTop[column] ? Integer.MIN_VALUE : this.terrainTop[column]']:
            self.assertIn(token,text)
        self.assertEqual(text,SOURCE.replace('state.blocksMotion()','state.is(net.minecraft.tags.BlockTags.BLOCKS_MOTION_IN_HEIGHTMAP)'))
    def test_exact_target_and_path_and_both_reviewed_branches_required(self):
        self.assertEqual(PORT.transform_for_file(SOURCE,'26.4.1',NAME,CONFIG),SOURCE)
        self.assertEqual(PORT.transform_for_file(SOURCE,'26.3','other/Snapshot.java',CONFIG),SOURCE)
        for snippet in ['kind != 0 && state.blocksMotion() && top > shown.motionTop[column]',
                        '} else if (!state.blocksMotion()) {']:
            with self.assertRaises(ValueError):PORT.transform_for_file(SOURCE.replace(snippet,'changed'),'26.3',NAME,CONFIG)
