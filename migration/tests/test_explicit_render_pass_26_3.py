"""Generated source/lifetime contracts only; not GPU, frame execution or icon acceptance."""
import importlib.util
import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
SPEC = importlib.util.spec_from_file_location('explicit_render_ports', ROOT/'unknown-nova/tools/prepare-port-sources.py')
PORT = importlib.util.module_from_spec(SPEC); SPEC.loader.exec_module(PORT)
CONFIG = json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())
BASE = ROOT/'unknown-nova/Spectre-26.2/src/main/java'
OVERLAY = ROOT/'unknown-nova/ports/shared/src/main/java'
FILES = ['net/spectre/client/util/RenderBridge.java', 'net/spectre/client/gui/ItemIcons.java',
         'net/spectre/client/util/ShaderOverlay.java', 'net/spectre/client/module/impl/render/ShaderEspPass.java']


class ExplicitPass263Contracts(unittest.TestCase):
    def source(self, name):
        return ((OVERLAY/name) if (OVERLAY/name).exists() else (BASE/name)).read_text()

    def generated(self, name, target='26.3'):
        return PORT.transform_for_file(self.source(name), target, name, CONFIG)

    def test_target_and_path_scoping_never_changes_26_2_or_deferred_adapter(self):
        for name in FILES:
            self.assertEqual(self.generated(name, '26.4.1'), PORT.transform(self.source(name), PORT.replacements_for('26.4.1', CONFIG)))
        original = 'RenderSystem.outputColorTextureOverride = targetView;'
        self.assertEqual(PORT.transform_for_file(original, '26.3', 'unrelated/Module.java', CONFIG), original)

    def test_bridge_prepares_only_passed_storage_and_submits_before_frame_release(self):
        text = self.generated(FILES[0])
        self.assertIn('dispatcher.prepareFrame(storage)', text)
        self.assertIn('FeatureRenderDispatcher.renderAllFeatures(pass, frame)', text)
        self.assertIn('RenderSystem.bindDefaultUniforms(pass)', text)
        self.assertIn('            }\n            encoder.submit();\n        }', text)
        self.assertNotIn('outputColorTextureOverride', text)
        self.assertNotIn('getSubmitNodeStorage', text)

    def test_icons_preserve_owned_queue_finally_cleanup_and_bounded_cell_area(self):
        text = self.generated(FILES[0])
        self.assertIn('finally{clearIcons();}', text)
        self.assertIn('RenderPass.RenderArea(x, y, cell, cell)', text)
        self.assertIn('"Unknown Nova isolated icon cell", color, java.util.Optional.empty(), depth, java.util.OptionalDouble.empty(), area)', text)
        icons = self.generated(FILES[1])
        self.assertIn('RenderBridge.flushIcons(targetView, targetDepthView, x, glY, cell)', icons)
        self.assertNotIn('outputColorTextureOverride', icons)
        self.assertNotIn('outputDepthTextureOverride', icons)
        # Exact vanilla/backend instruction windows confirm final mip-level zero, not a full-atlas clear.
        self.assertIn('targetDepth, 0.0, x, glY, cell, cell, 0)', icons)
        self.assertIn('clear.submit();', icons)
        for restore in ['RenderSystem.setShaderLights(lightsBefore)', 'modelView.popMatrix()', 'GlStateManager._viewport(VIEWPORT[0]']:
            self.assertIn(restore, icons)

    def test_overlay_clear_is_submitted_between_standard_and_on_top_passes(self):
        text = self.generated(FILES[2])
        call = 'RenderBridge.renderFeatures(submissions, mc.gameRenderer.mainRenderTarget().getColorTextureView(), mc.gameRenderer.mainRenderTarget().getDepthTextureView())'
        self.assertEqual(text.count(call), 2)
        standard, clear, submit, on_top = [text.index(token) for token in ['standard.submit(submissions', 'clear.clearDepthTexture(', 'clear.submit();', 'onTop.submit(submissions']]
        self.assertLess(standard, clear); self.assertLess(clear, submit); self.assertLess(submit, on_top)
        self.assertIn('RenderSystem.setShaderFog(previousFog)', text)

    def test_outline_uses_color_only_mask_pass_and_no_global_output_mutation(self):
        text = self.generated(FILES[3])
        self.assertIn('"Unknown Nova outline capture", mask.getColorTextureView(), java.util.Optional.empty())', text)
        self.assertIn('frame.executeOutline(pass)', text)
        self.assertIn('            }\n            encoder.submit();\n         }', text)
        self.assertIn('rig.storage = new SubmitNodeStorage()', text)
        self.assertNotIn('outputColorTextureOverride', text)
        self.assertNotIn('outputDepthTextureOverride', text)
        self.assertNotIn('frame.executeOutline()', text)

    def test_source_drift_stops_each_reviewed_adapter(self):
        for name in FILES:
            with self.subTest(name=name), self.assertRaises(ValueError):
                PORT.transform_for_file('changed source', '26.3', name, CONFIG)
