"""Renderer source-boundary contracts, explicitly not GPU or visual acceptance."""
import importlib.util
import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
BASE = ROOT/'unknown-nova/Spectre-26.2/src/main/java/net/spectre/client/module/impl/render'
PORT = ROOT/'unknown-nova/ports/shared/src/main/java/net/spectre/client/module/impl/render'
SPEC = importlib.util.spec_from_file_location('render_port', ROOT/'unknown-nova/tools/prepare-port-sources.py')
RULES = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(RULES)
CONFIG = json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())


class RenderPipelineContracts(unittest.TestCase):
    def transformed(self, name, target):
        return RULES.transform((PORT/(name+'.java')).read_text(), RULES.replacements_for(target, CONFIG))

    def test_pipeline_cache_uses_actual_subpass_only_on_target_that_requires_it(self):
        for name in ['AuraBlur','ColorGradingPass','MotionBlurPass','HandAuraPass','ShaderEspPass','SkyMesh']:
            for target in CONFIG['targets']:
                text = self.transformed(name,target)
                self.assertNotIn('precompilePipeline(',text)
                self.assertNotIn('pass.setPipeline(PIPELINE)',text)
                self.assertNotIn('pass.setPipeline(this.pipeline)',text)
                self.assertIn('RenderSystem.getCompiledPipeline(',text)
                self.assertEqual('pass.activeSubpass()' in text, target=='26.4.1')
                if name!='SkyMesh':
                    self.assertIn('getCompiledPipelineNullable(PIPELINE',text)
                    self.assertEqual('RenderPassLayouts.COLOR_ONLY.subpass(0)' in text,target=='26.4.1')

    def test_color_depth_formats_and_color_attachment_index_are_not_conflated(self):
        for target in CONFIG['targets']:
            hand=self.transformed('HandAuraPass',target)
            self.assertIn('width, height, com.mojang.renderpearl.api.GpuFormat.RGBA8_UNORM, com.mojang.renderpearl.api.GpuFormat.D32_FLOAT)',hand)
            for name in ['AuraBlur','ColorGradingPass','MotionBlurPass','ShaderEspPass']:
                text=self.transformed(name,target)
                self.assertIn('width, height, com.mojang.renderpearl.api.GpuFormat.RGBA8_UNORM, null)',text)
            for name in ['ColorGradingPass','MotionBlurPass','HandAuraPass','ShaderEspPass']:
                text=self.transformed(name,target)
                self.assertIn('.withColorTargetState(0, ',text)
                self.assertEqual('GpuFormat.RGBA8_UNORM, 7)' in text,target=='26.3')

    def test_fullscreen_draw_uses_vertex_and_instance_counts_and_keeps_uniforms(self):
        for name in ['AuraBlur','ColorGradingPass','MotionBlurPass','HandAuraPass','ShaderEspPass']:
            baseline=(BASE/(name+'.java')).read_text()
            for target in CONFIG['targets']:
                text=self.transformed(name,target)
                self.assertIn('pass.draw(3, 1, 0, 0)',text)
                self.assertNotIn('pass.bindTexture(',text)
                self.assertNotIn('.withSampler(',text)
                self.assertIn('UniformType.COMBINED_IMAGE_SAMPLER',text)
                self.assertEqual('RenderPassLayouts.COLOR_ONLY, ' in text,target=='26.4.1')
                # No lost or changed config values/effect math; the API port changes command wiring.
                for line in baseline.splitlines():
                    if 'configData.putFloat(' in line or 'private static final int CONFIG_SIZE' in line:
                        self.assertIn(line,text)

    def test_command_encoder_submission_is_owned_by_outer_pass_not_intermediate_blur(self):
        for name in ['ColorGradingPass','MotionBlurPass','HandAuraPass','ShaderEspPass','SkyMesh']:
            text=(PORT/(name+'.java')).read_text()
            self.assertIn('encoder.submit();',text)
        self.assertNotIn('encoder.submit();',(PORT/'AuraBlur.java').read_text())
        motion=(PORT/'MotionBlurPass.java').read_text()
        self.assertLess(motion.index('encoder.copyTextureToTexture'),motion.index('encoder.submit();'))
        self.assertLess(motion.index('encoder.submit();'),motion.index('primed = true;'))
        sky=(PORT/'SkyMesh.java').read_text()
        self.assertEqual(sky.count('encoder.submit();'),2)
        self.assertLess(sky.index('encoder.writeToBuffer'),sky.index('encoder.submit();'))

    def test_pipeline_split_layouts_keep_dynamic_and_projection_uniforms(self):
        for target in CONFIG['targets']:
            text=self.transformed('SkyMesh',target)
            self.assertIn('BindGroupLayouts.DYNAMIC_TRANSFORMS).withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.PROJECTION)',text)
            self.assertIn('pass.setUniform("DynamicTransforms", transforms)',text)
            self.assertIn('pass.drawIndexed(this.indexCount, 1, 0, 0, 0)',text)
            self.assertIn('RenderSystem.bindDefaultUniforms(pass)',text)
        # This batch does not introduce a private fake render-target override to conceal the missing capture port.
        self.assertIn('RenderSystem.outputColorTextureOverride',(PORT/'HandAuraPass.java').read_text())
