"""Exact-target attachment routing and exception cleanup contracts; no GPU/mixin acceptance."""
import importlib.util
import json
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
SPEC=importlib.util.spec_from_file_location('hand_port',ROOT/'unknown-nova/tools/prepare-port-sources.py')
PORT=importlib.util.module_from_spec(SPEC);SPEC.loader.exec_module(PORT)
CONFIG=json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())
BASE=ROOT/'unknown-nova/Spectre-26.2/src/main/java'
OVERLAY=ROOT/'unknown-nova/ports/shared/src/main/java'
FILES=['com/example/client/mixin/MixinHandAuraItemInHandRenderer.java',
       'net/spectre/client/module/impl/render/HandAuraModule.java',
       'net/spectre/client/module/impl/render/HandAuraPass.java']
class HandCapture263(unittest.TestCase):
    def source(self,name):return ((OVERLAY/name) if (OVERLAY/name).exists() else (BASE/name)).read_text()
    def generated(self,index):
        name=FILES[index];return PORT.transform_for_file(self.source(name),'26.3',name,CONFIG)
    def test_exact_descriptor_is_renderpearl_and_draw_is_not_duplicated(self):
        text=self.generated(0)
        self.assertIn('Lcom/mojang/renderpearl/api/commands/CommandEncoder;createRenderPass(',text)
        self.assertIn('Ljava/util/OptionalDouble;)Lcom/mojang/renderpearl/api/commands/RenderPass;',text)
        self.assertNotIn('Lcom/mojang/blaze3d/',text)
        self.assertNotIn('renderAllFeatures',text)
        self.assertNotIn('prepareFrame(',text)
        self.assertIn('original.call(encoder, label, HandAuraModule.captureColor(), clearColor,',text)
        self.assertIn('HandAuraModule.captureDepth(), clearDepth)',text)
        self.assertIn('original.call(encoder, label, color, clearColor, depth, clearDepth)',text)
    def test_composition_occurs_after_vanilla_closes_frame_and_pass(self):
        text=self.generated(0)
        self.assertIn('@WrapMethod(method = "renderItemInHand")',text)
        self.assertIn('original.call(camera, player, depth);\n         drawn = true;\n      } finally {',text)
        self.assertIn('spectre$handAuraEncoder = null;',text)
        self.assertIn('HandAuraModule.endCapture(drawn && submitted);',text)
        self.assertIn('spectre$handAuraSubmitted = false;',text)
        self.assertIn('Lcom/mojang/renderpearl/api/commands/RenderPass;close()V',text)
        self.assertIn('original.call(pass);\n      CommandEncoder encoder = spectre$handAuraEncoder;',text)
        self.assertIn('if (encoder != null && !spectre$handAuraSubmitted)',text)
        self.assertIn('encoder.submit();\n         spectre$handAuraSubmitted = true;',text)
        self.assertLess(text.index('spectre$handAuraEncoder = encoder'),text.index('return original.call(encoder, label, HandAuraModule'))
    def test_no_globals_and_capture_access_requires_active_lifetime(self):
        text=self.generated(2)
        self.assertNotIn('outputColorTextureOverride',text)
        self.assertNotIn('outputDepthTextureOverride',text)
        self.assertEqual(text.count('if (!capturing || hand == null) throw new IllegalStateException'),2)
        self.assertIn('clear.clearColorAndDepthTextures(hand.getColorTexture(), new org.joml.Vector4f(), hand.getDepthTexture(), 0.0)',text)
        self.assertLess(text.index('clear.submit();'),text.index('capturing = true'))
        self.assertIn('capturing = false;',text)
        module=self.generated(1)
        self.assertIn('if (HandAuraPass.end() && drawn)',module)
        self.assertIn('return HandAuraPass.captureColor()',module)
        self.assertIn('return HandAuraPass.captureDepth()',module)
    def test_baseline_and_deferred_target_unchanged_and_source_drift_rejected(self):
        for name in FILES:
            source=self.source(name)
            self.assertEqual(PORT.transform_for_file(source,'26.4.1',name,CONFIG),PORT.transform(source,PORT.replacements_for('26.4.1',CONFIG)))
            with self.assertRaises(ValueError):PORT.transform_for_file('changed','26.3',name,CONFIG)
