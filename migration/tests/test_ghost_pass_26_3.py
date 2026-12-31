"""Generated-source lifetime contracts, not GPU/render-type/mixin acceptance."""
import importlib.util
import json
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[2]
SPEC=importlib.util.spec_from_file_location('ghost_port',ROOT/'unknown-nova/tools/prepare-port-sources.py')
PORT=importlib.util.module_from_spec(SPEC);SPEC.loader.exec_module(PORT)
CONFIG=json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())
NAME='net/spectre/client/builder/GhostBlocks.java'
SOURCE=(ROOT/'unknown-nova/Spectre-26.2/src/main/java'/NAME).read_text()

class GhostPass263(unittest.TestCase):
    def test_pass_closes_and_submits_before_prepared_frame_closes(self):
        text=PORT.transform_for_file(SOURCE,'26.3',NAME,CONFIG)
        ordered=['try(var frame=','prepareFrame(submissions)', 'var encoder=', 'try(var pass=',
                 'RenderSystem.bindDefaultUniforms(pass)', 'FeatureRenderDispatcher.renderAllFeatures(pass,frame)',
                 '}\n                encoder.submit();\n            }', 'renderedFaces=batches']
        positions=[text.index(token) for token in ordered]
        self.assertEqual(positions,sorted(positions))
        self.assertIn('target.getColorTextureView(),Optional.empty(),target.getDepthTextureView(),OptionalDouble.empty()',text)
        self.assertIn('finally{modelView.popMatrix();RenderSystem.restoreProjectionMatrix();RenderSystem.setShaderFog(previousFog);}',text)
        self.assertNotIn('renderAllFeatures(submissions)',text)

    def test_no_unreviewed_shading_or_render_type_semantic_change(self):
        text=PORT.transform_for_file(SOURCE,'26.3',NAME,CONFIG)
        self.assertIn('q.materialInfo().shade()?',text)
        # New one-argument emissive factory hardcodes true, while Nova explicitly used false.
        self.assertIn('entityTranslucentEmissive(batch.getKey(),false)',text)
        self.assertIn('entityTranslucentEmissive(sprite.atlasLocation(),false)',text)
        self.assertIn('submissions.submitModel(model,0F',text)
        self.assertIn('submissions.submitCustomGeometry(',text)

    def test_only_exact_target_and_file_change_fail_closed(self):
        self.assertEqual(PORT.transform_for_file(SOURCE,'26.4.1',NAME,CONFIG),PORT.transform(SOURCE,PORT.replacements_for('26.4.1',CONFIG)))
        self.assertEqual(PORT.transform_for_file(SOURCE,'26.3','other/GhostBlocks.java',CONFIG),PORT.transform(SOURCE,PORT.replacements_for('26.3',CONFIG)))
        with self.assertRaises(ValueError):PORT.transform_for_file('changed','26.3',NAME,CONFIG)
