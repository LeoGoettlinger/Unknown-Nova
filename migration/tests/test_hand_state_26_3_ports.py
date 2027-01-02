"""Scoped 26.3 generated-source contracts, NOT mixin or rendered-game acceptance."""
import importlib.util
import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
SPEC = importlib.util.spec_from_file_location('hand_state_ports', ROOT/'unknown-nova/tools/prepare-port-sources.py')
PORT = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(PORT)
CONFIG = json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())
SOURCE = ROOT/'unknown-nova/Spectre-26.2/src/main/java'
MIXIN = 'com/example/client/mixin/'
FILES = [MIXIN+'MixinGlDevice.java', MIXIN+'MixinHandsItemInHandRenderer.java',
         MIXIN+'MixinSwingAnimationItemInHandRenderer.java',
         'net/spectre/client/module/impl/render/character/CharacterJoints.java',
         'net/spectre/client/module/impl/combat/crystal/CrystalDamage.java']


class HandState263Contracts(unittest.TestCase):
    def generated(self, name, target='26.3'):
        return PORT.transform_for_file((SOURCE/name).read_text(), target, name, CONFIG)

    def test_no_26_2_or_deferred_target_edits_and_no_unscoped_replacement(self):
        for name in FILES:
            original = (SOURCE/name).read_text()
            self.assertEqual(self.generated(name, '26.4.1'), PORT.transform(original, PORT.replacements_for('26.4.1', CONFIG)))
        text = 'state.attackTime entity.invulnerableTime ItemInHandRenderer'
        self.assertEqual(PORT.transform_for_file(text, '26.3', 'unrelated/Module.java', CONFIG), text)

    def test_gl_workaround_moves_class_and_field_owner_together(self):
        text = self.generated(FILES[0])
        self.assertIn('import com.mojang.renderpearl.backend.opengl.DirectStateAccess;', text)
        self.assertIn('Lcom/mojang/renderpearl/backend/opengl/GlDevice;USE_GL_ARB_direct_state_access:Z', text)
        self.assertIn('opcode = 178', text)
        self.assertIn('renderer == null || !renderer.contains("AMD")', text)
        self.assertNotIn('blaze3d/opengl', text)

    def test_hand_pose_uses_two_state_arguments_and_snapshot_main_arm(self):
        text = self.generated(FILES[1])
        self.assertIn('@Mixin(FirstPersonHandsAndItemsRenderer.class)', text)
        self.assertIn('PlayerRenderState playerState,\n      FirstPersonHandsAndItemsRenderState state,\n      float partialTick,', text)
        self.assertIn('mainHand ? playerState.avatarRenderState.mainArm : playerState.avatarRenderState.mainArm.getOpposite()', text)
        self.assertIn('HandsModule.shape(poseStack, mainHand, arm == HumanoidArm.RIGHT ? 1 : -1)', text)
        self.assertIn('hidesHeldItems() ? ItemStack.EMPTY : original', text)
        self.assertNotIn('AbstractClientPlayer', text)

    def test_swing_keeps_exact_descriptor_hand_selection_and_vanilla_fallback(self):
        text = self.generated(FILES[2])
        self.assertIn('Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;swingArm(FLcom/mojang/blaze3d/vertex/PoseStack;ILnet/minecraft/world/entity/HumanoidArm;)V', text)
        self.assertIn('FirstPersonHandsAndItemsRenderer renderer,', text)
        self.assertIn('module.covers(hand == InteractionHand.MAIN_HAND)', text)
        self.assertIn('original.call(new Object[]{renderer, progress, poseStack, side, arm})', text)

    def test_character_optional_swing_resolves_hand_to_arm_not_always_right(self):
        text = self.generated(FILES[3])
        self.assertIn('state.currentSwing != null && state.swingAnimation > 0.0F', text)
        self.assertIn('(state.currentSwing.hand() == InteractionHand.MAIN_HAND ? state.mainArm : state.mainArm.getOpposite()) == arm', text)
        self.assertIn('state.currentSwing.animation().type() == SwingAnimationType.WHACK', text)
        self.assertIn('Mth.sin(state.swingAnimation * (float) Math.PI)', text)
        self.assertNotIn('state.attackTime', text)
        self.assertNotIn('state.attackArm', text)
        self.assertNotIn('state.swingAnimationType', text)

    def test_damage_estimate_keeps_ten_tick_threshold_without_private_field_access(self):
        text = self.generated(FILES[4])
        self.assertIn('entity.getInvulnerableTime() <= 10 && damage >= health(entity)', text)
        self.assertNotIn('entity.invulnerableTime', text)

    def test_all_five_rules_fail_on_source_drift(self):
        for name in FILES:
            with self.subTest(name=name), self.assertRaises(ValueError):
                PORT.transform_for_file('changed source', '26.3', name, CONFIG)
