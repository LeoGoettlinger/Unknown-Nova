"""Exact-target generated-source contracts; no mixin, GPU, skin/account or generation acceptance."""
import importlib.util
import json
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[2]
SPEC=importlib.util.spec_from_file_location('render_semantics',ROOT/'unknown-nova/tools/prepare-port-sources.py')
PORT=importlib.util.module_from_spec(SPEC);SPEC.loader.exec_module(PORT)
CONFIG=json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())
BASE=ROOT/'unknown-nova/Spectre-26.2/src/main/java'
FILES=['com/example/client/mixin/MixinSkinChangeItemInHandRenderer.java',
       'net/spectre/client/gui/ItemIcons.java',
       'net/spectre/client/module/impl/misc/noinvleak/StreamOverlay.java',
       'net/spectre/client/util/seedscan/SeedWorldgen.java']

class RenderSemantics263Contracts(unittest.TestCase):
    def generated(self,name,target='26.3'):
        return PORT.transform_for_file((BASE/name).read_text(),target,name,CONFIG)

    def test_scoped_rules_leave_deferred_adapter_and_unrelated_sources_unchanged(self):
        for name in FILES:
            self.assertEqual(self.generated(name,'26.4.1'),PORT.transform((BASE/name).read_text(),PORT.replacements_for('26.4.1',CONFIG)))
        text='win.isMinimized() RandomState.create(this.settings, lookup.lookupOrThrow(Registries.NOISE), seed)'
        self.assertEqual(PORT.transform_for_file(text,'26.3','unrelated/Example.java',CONFIG),text)

    def test_skin_hook_moves_to_shared_hand_path_including_map_delegation(self):
        text=self.generated(FILES[0])
        self.assertIn('@Mixin(FirstPersonHandsAndItemsRenderer.class)',text)
        self.assertIn('method = "renderPlayerHand"',text)
        self.assertNotIn('method = {"renderPlayerArm", "renderMapHand"}',text)
        self.assertIn('@Local(argsOnly = true) PlayerRenderState state',text)
        self.assertIn('AvatarRenderer;renderRightHand(',text)
        self.assertIn('AvatarRenderer;renderLeftHand(',text)
        self.assertNotIn('@Shadow',text)
        self.assertNotIn('this.entityRenderDispatcher',text)

    def test_skin_selects_public_renderer_from_snapshot_then_restores_snapshot_in_finally(self):
        text=self.generated(FILES[0])
        self.assertIn('var avatar = state.avatarRenderState',text)
        self.assertIn('mod != null && mod.isEnabled() && avatar != null',text)
        self.assertIn('mod.skinFor(avatar.id, own)',text)
        self.assertIn('getEntityRenderDispatcher().getRenderer(avatar)',text)
        self.assertIn('} finally {\n               avatar.skin = own;',text)
        self.assertLess(text.index('avatar.skin = skin'),text.index('getRenderer(avatar)'))
        self.assertLess(text.index('avatar.skin = own'),text.index('original.call('))
        self.assertNotIn('AccessorSkinChangeEntityRenderDispatcher',text)

    def test_original_skin_draw_is_single_and_keeps_sleeve_light_and_pose(self):
        text=self.generated(FILES[0])
        self.assertEqual(text.count('original.call('),1)
        self.assertIn('original.call(new Object[]{renderer, poseStack, collector, light, texture, sleeve})',text)
        self.assertIn('texture = skin.body().texturePath()',text)
        self.assertIn('if (byModel != null) renderer = byModel',text)

    def test_icon_clear_preserves_xy_extent_and_uses_verified_final_mip_argument(self):
        text=self.generated(FILES[1])
        self.assertIn('clear.clearColorAndDepthTextures(target, new org.joml.Vector4f(), targetDepth, 0.0, x, glY, cell, cell, 0)',text)
        self.assertLess(text.index('clear.clearColorAndDepthTextures(target,'),text.index('clear.submit();'))
        self.assertIn('int glY = side - y - cell',text)
        self.assertIn('RenderBridge.flushIcons(targetView, targetDepthView, x, glY, cell)',text)

    def test_minimized_privacy_branch_remains_fail_closed_and_seed_reordering_keeps_inputs(self):
        text=self.generated(FILES[2])
        self.assertIn('if (win.isIconified()) {\n               fakeMask = 0L;\n               hideAll();',text)
        self.assertNotIn('win.isMinimized()',text)
        generation=self.generated(FILES[3])
        self.assertIn('RandomState.create(lookup.lookupOrThrow(Registries.NOISE), seed, this.settings)',generation)
        # Reviewed26.3 buildTerrain owns fill/surface/carvers and their NoiseChunk lifetime.
        self.assertIn('this.generator.buildTerrain(',generation)
        self.assertIn('chunk.setPersistedStatus(ChunkStatus.TERRAIN)',generation)
        self.assertIn('this.biomeManager, null, Set.of()).join();',generation)

    def test_changed_sources_fail_before_silent_partial_rewrite(self):
        for name in FILES:
            with self.subTest(name=name),self.assertRaises(ValueError):
                PORT.transform_for_file('changed source','26.3',name,CONFIG)
