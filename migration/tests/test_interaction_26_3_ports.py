"""Exact26.3 source selection contracts; no game, mixin, animation or packet acceptance."""
import importlib.util
import json
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
SPEC=importlib.util.spec_from_file_location('interaction_ports',ROOT/'unknown-nova/tools/prepare-port-sources.py')
PORT=importlib.util.module_from_spec(SPEC);SPEC.loader.exec_module(PORT)
CONFIG=json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())
SOURCE=ROOT/'unknown-nova/Spectre-26.2/src/main/java'

class Interaction263Contracts(unittest.TestCase):
    def generated(self,name,target='26.3'):
        return PORT.transform_for_file((SOURCE/name).read_bytes().decode(),target,name,CONFIG)

    def test_scoped_rules_only_affect_reviewed_target_and_files(self):
        self.assertEqual(set(CONFIG['target_file_replacements']),{'26.3'})
        for name in CONFIG['target_file_replacements']['26.3']:
            original=(SOURCE/name).read_bytes().decode()
            self.assertEqual(self.generated(name,'26.4.1'),PORT.transform(original,PORT.replacements_for('26.4.1',CONFIG)))
        text='player.swing(InteractionHand.MAIN_HAND);'
        self.assertEqual(PORT.transform_for_file(text,'26.3','unrelated/Module.java',CONFIG),text)

    def test_attacks_and_interactions_keep_distinct_animations_and_packet_paths(self):
        attack=self.generated('net/spectre/client/module/impl/combat/melee/MeleeAttacks.java')
        self.assertIn('getAttackAnimation(), false)',attack)
        self.assertIn('ServerboundPunchPacket.INSTANCE',attack)
        interaction=self.generated('net/spectre/client/module/impl/combat/SingleAnchorMacroModule.java')
        self.assertIn('getInteractAnimation(), false)',interaction)
        self.assertNotIn('ServerboundPunchPacket.INSTANCE',interaction)
        self.assertIn('SwingSource.PREDICTED',interaction)
        self.assertNotIn('SwingSource.CLIENT',interaction)
        self.assertIn('player.itemUsed(',interaction)

    def test_mixed_mining_placement_files_do_not_use_a_blanket_animation(self):
        for name,attacks,interactions in [('builder/ScaffoldAccess.java',1,1),('module/impl/misc/SpawnerProtectModule.java',1,2)]:
            text=self.generated('net/spectre/client/'+name)
            self.assertEqual(text.count('getAttackAnimation()'),attacks)
            self.assertEqual(text.count('ServerboundPunchPacket.INSTANCE'),attacks)
            self.assertEqual(text.count('getInteractAnimation()'),interactions)

    def test_passive_anti_vanish_observes_record_accessors_without_adding_sends(self):
        name='net/spectre/client/module/impl/misc/AntiVanishModule.java'
        original=(SOURCE/name).read_text();text=self.generated(name)
        for before,after in [('useOn.getHitResult()','useOn.hitResult()'),('useOn.getHand()','useOn.hand()'),('particles.getParticle()','particles.particle()'),('particles.getX()','particles.x()'),('particles.getY()','particles.y()'),('particles.getZ()','particles.z()')]:
            self.assertNotIn(before,text);self.assertIn(after,text)
        self.assertNotIn('ServerboundSwingPacket',text)
        self.assertEqual(text.count('.send('),original.count('.send('))

    def test_drift_and_unsafe_paths_fail_instead_of_silently_skipping(self):
        with self.assertRaises(ValueError):PORT.transform_for_file('changed source','26.3','net/spectre/client/module/impl/combat/melee/MeleeAttacks.java',CONFIG)
        for name in ['../../source.java','/absolute.java','not-java.txt']:
            with self.assertRaises(ValueError):PORT.transform_for_file('','26.3',name,CONFIG)

    def test_piercing_keeps_stab_route_without_a_second_swing_or_punch(self):
        text=self.generated('net/spectre/client/module/impl/combat/SpearLungeModule.java')
        self.assertIn('piercingAttack(spear.getAttackAnimation(), weapon)',text)
        self.assertNotIn('player.swing(',text)
        self.assertNotIn('ServerboundPunchPacket.INSTANCE',text)

    def test_vehicle_pose_record_and_accessor_preserve_rotation_and_ground_state(self):
        text=self.generated('net/spectre/client/module/impl/movement/entitycontrol/VehicleAntiKick.java')
        self.assertIn('current.movingTo().position()',text)
        self.assertIn('current.movingTo().yRot(), current.movingTo().xRot()), current.onGround()',text)
        self.assertIn('packet.movingTo().position()',text)
        accessor=self.generated('com/example/client/mixin/AccessorBoatFlyServerboundMoveVehiclePacket.java')
        self.assertEqual(accessor.count('@Accessor("movingTo")'),2)
        self.assertNotIn('default ',accessor)
        self.assertIn('movingTo.yRot(), movingTo.xRot()',text)
        self.assertIn('accessor.spectre$setMovingTo(',text)
        self.assertNotIn('spectre$setPosition(',text)
        self.assertNotIn('@Accessor("position")',accessor)

    def test_accessor_interfaces_are_pure_accessors_not_class_targeting_interface_mixins(self):
        from pathlib import Path
        for path in (ROOT/'unknown-nova/Spectre-26.2/src/main/java/com/example/client/mixin').rglob('*.java'):
            generated=self.generated(path.relative_to(ROOT/'unknown-nova/Spectre-26.2/src/main/java').as_posix())
            if 'public interface ' in generated and '@Mixin(' in generated:
                self.assertNotIn('default ',generated,path.name)

    def test_startup_mixins_use_exact_26_3_swing_and_surface_targets(self):
        living=self.generated('com/example/client/mixin/MixinLivingEntity.java')
        self.assertIn('getModifiedSwingDuration(Lnet/minecraft/world/item/component/SwingAnimation;)I',living)
        self.assertNotIn('getCurrentSwingDuration',living)
        self.assertIn('at = @At("RETURN"), cancellable = true',living)
        self.assertIn('(Object)this == Minecraft.getInstance().player',living)
        renderer=self.generated('com/example/client/mixin/MixinGameRenderer.java')
        self.assertIn('Lcom/mojang/renderpearl/api/device/GpuSurface;present()V',renderer)
        self.assertNotIn('Lcom/mojang/blaze3d/systems/GpuSurface;',renderer)
        self.assertIn('StreamOverlay.endFrame();',renderer)
        self.assertIn('ImGuiManager.getInstance().renderIfActive();',renderer)
        for text in [living,renderer]:
            self.assertNotIn('require = 0',text)
            self.assertNotIn('require=0',text)

    def test_swing_animation_tempo_is_cached_and_latch_only_follows_accepted_local_swing(self):
        text=self.generated('com/example/client/mixin/MixinSwingAnimationLivingEntity.java')
        descriptor='swing(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/component/SwingAnimation;Z)Z'
        self.assertEqual(text.count(descriptor),2)
        self.assertIn('getModifiedSwingDuration(Lnet/minecraft/world/item/component/SwingAnimation;)I',text)
        self.assertIn('module.swingTicks(ticks)',text)
        self.assertIn('CallbackInfoReturnable<Boolean> cir',text)
        self.assertIn('Boolean.TRUE.equals(cir.getReturnValue()) && module != null',text)
        self.assertEqual(text.count('(Object)this == Minecraft.getInstance().player'),2)
        self.assertIn('module.latch();',text)
        for stale in ['getCurrentSwingDuration', 'updateSwingTime', 'swinging:Z', 'require = 0', 'require=0']:
            self.assertNotIn(stale,text)

    def test_packet_sneak_moves_to_send_changes_without_weakening_three_site_invariant(self):
        text=self.generated('com/example/client/mixin/MixinSneakLocalPlayer.java')
        self.assertIn('method = "sendChanges"',text)
        self.assertNotIn('method = "tick"',text)
        self.assertIn('require = 3',text)
        self.assertIn('allow = 3',text)
        self.assertIn('ClientInput;keyPresses:Lnet/minecraft/world/entity/player/Input;',text)
        self.assertIn('sneak.doPacket()',text)
        self.assertIn('original.jump(), true, original.sprint()',text)

    def test_window_icon_hook_uses_actual_metadata_resources_signature(self):
        text=self.generated('com/example/client/mixin/MixinWindow.java')
        self.assertIn('import net.minecraft.server.packs.PackMetadataResources;',text)
        self.assertIn('setIcon(Lnet/minecraft/server/packs/PackMetadataResources;Lcom/mojang/blaze3d/platform/IconSet;)V',text)
        self.assertIn('spectre$setIcon(PackMetadataResources resources, IconSet iconSet, CallbackInfo ci)',text)
        self.assertIn('@At("TAIL")',text)
        self.assertIn('WindowIcon.apply(this.handle());',text)
        self.assertNotIn('PackResources',text)

    def test_freecam_visibility_hook_preserves_gating_and_exact_added_section_key(self):
        text=self.generated('com/example/client/mixin/MixinFreecamLevelRenderer.java')
        self.assertIn('isSectionCompiledAndVisible(Lnet/minecraft/core/BlockPos;J)Z',text)
        self.assertIn('BlockPos pos, long sectionKey, CallbackInfoReturnable<Boolean> cir',text)
        self.assertIn('@At("HEAD"), cancellable = true',text)
        self.assertIn('if (FreecamModule.active != null)',text)
        self.assertIn('cir.setReturnValue(true)',text)
        self.assertNotIn('require = 0',text)

    def test_local_sound_actions_use_one_combined_entity_hook_on_both_exact_targets(self):
        name='com/example/client/mixin/MixinDonutSoundLocal.java'
        for target in ['26.2','26.3']:
            text=(SOURCE/name).read_text() if target=='26.2' else self.generated(name)
            with self.subTest(target=target):
                self.assertIn('interact(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/EntityHitResult;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;',text)
                self.assertIn('Player player, Entity target, EntityHitResult hit, InteractionHand hand, CallbackInfoReturnable<InteractionResult> ci',text)
                self.assertEqual(text.count('LocalActionTracker.record(target.position(), "farming")'),1)
                self.assertIn('SoundCapture.active() && ci.getReturnValue().consumesAction()',text)
                self.assertNotIn('interactAt',text)
                self.assertEqual(text.count('@Inject('),4)
                self.assertEqual(text.count('require = 1'),4)
                self.assertIn('useItemOn(Lnet/minecraft/client/player/LocalPlayer;',text)
                for method in ['startDestroyBlock','continueDestroyBlock']:
                    self.assertIn(method+'(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z',text)
                self.assertEqual(text.count('LocalActionTracker.record(pos, "building")'),2)
                self.assertIn('ChestBlock.getConnectedBlockPos',text)
                for forbidden in ['require = 0','ci.cancel(','.send(','.setReturnValue(']:
                    self.assertNotIn(forbidden,text)

    def test_item_activation_moves_owner_without_losing_conditional_cancellation(self):
        name='com/example/client/mixin/MixinItemActivation.java'
        original=(SOURCE/name).read_text();text=self.generated(name)
        self.assertIn('@Mixin(GameRenderer.class)',original)
        self.assertIn('displayItemActivation(Lnet/minecraft/world/item/ItemStack;)V',original)
        self.assertIn('@Mixin(ItemActivation.class)',text)
        self.assertIn('activate(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/util/RandomSource;)V',text)
        self.assertIn('ItemStack stack, RandomSource random, CallbackInfo ci',text)
        for code in [original,text]:
            self.assertIn('@At("HEAD"), cancellable = true, require = 1',code)
            self.assertIn('if (NoRenderModule.hideTotemAnimation())',code)
            self.assertEqual(code.count('ci.cancel();'),1)
            self.assertNotIn('require = 0',code)
        self.assertNotIn('displayItemActivation',text)
        effects=self.generated('com/example/client/mixin/MixinGameRendererEffects.java')
        self.assertIn('freecam.keepHands()',effects)
        self.assertIn('NoRenderModule.hideNauseaPortal()',effects)
        mixins=json.loads((ROOT/'unknown-nova/Spectre-26.2/src/main/resources/spectre.mixins.json').read_text())['client']
        self.assertIn('MixinItemActivation',mixins)
        self.assertIn('MixinGameRendererEffects',mixins)

    def test_post_effects_keep_fog_phase_and_extracted_world_gate_with_noarg_render(self):
        for cls,method,module in [('MixinColorGradingGameRenderer','colorGrading','ColorGradingModule'),('MixinMotionBlurGameRenderer','motionBlur','MotionBlurModule')]:
            name='com/example/client/mixin/'+cls+'.java'
            original=(SOURCE/name).read_text();text=self.generated(name)
            with self.subTest(mixin=cls):
                self.assertIn('DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci',original)
                self.assertIn('method = "render()V"',text)
                self.assertIn('spectre$'+method+'(CallbackInfo ci)',text)
                self.assertIn('Lnet/minecraft/client/renderer/fog/FogRenderer;endFrame()V',text)
                self.assertIn('require = 1',text)
                self.assertIn('if ('+module+'.active != null)',text)
                self.assertIn(module+'.afterWorld(((GameRenderer)(Object)this).gameRenderState().shouldRenderLevel)',text)
                self.assertNotIn('DeltaTracker',text)
                self.assertNotIn('.afterWorld(true)',text)
                self.assertNotIn('require = 0',text)

    def test_hand_visibility_and_nausea_keep_exact_verified_26_3_callsites(self):
        text=self.generated('com/example/client/mixin/MixinGameRendererEffects.java')
        self.assertIn('renderItemInHand(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V',text)
        self.assertIn('method = "renderLevel()V"',text)
        self.assertIn('CameraType;isFirstPerson()Z',text)
        self.assertIn('Ljava/lang/Math;max(FF)F',text)
        self.assertIn('freecam != null && freecam.keepHands() || firstPerson',text)
        self.assertIn('NoRenderModule.hideNauseaPortal() ? 0.0F',text)

    def test_camera_state_callback_uses_delta_tracker_without_changing_effect_or_culling_gates(self):
        name='com/example/client/mixin/MixinCamera.java'
        original=(SOURCE/name).read_text();text=self.generated(name)
        self.assertIn('CameraRenderState state,float tick,CallbackInfo ci',original)
        self.assertIn('extractRenderState(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/DeltaTracker;)V',text)
        self.assertIn('CameraRenderState state,net.minecraft.client.DeltaTracker deltaTracker,CallbackInfo ci',text)
        self.assertIn('at=@At("TAIL"),require=1',text)
        for gate in ['NoRenderModule.hideBlindnessDarkness())state.entityRenderState.doesMobEffectBlockSky=false',
                     'FreecamModule.active!=null || ((Camera)(Object)this).isDetached()&&FreelookModule.throughBlocks())state.smartCull=false']:
            self.assertIn(gate,text)
        self.assertIn('freecam.getX(partialTick)',text)
        self.assertIn('freelook.cameraYaw(), freelook.cameraPitch()',text)
        self.assertNotIn('require=0',text)

    def test_cloud_color_moves_to_preparation_without_modifying_quality_or_draw_pass(self):
        name='com/example/client/mixin/MixinAtmosphereCloudRenderer.java'
        original=(SOURCE/name).read_text();text=self.generated(name)
        self.assertIn('@ModifyVariable(method = "render"',original)
        self.assertIn('prepare(ILnet/minecraft/client/CloudStatus;FILnet/minecraft/world/phys/Vec3;JF)V',text)
        self.assertIn('at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 1',text)
        self.assertIn('private int spectre$cloudColour(int color)',text)
        self.assertIn('AtmosphereModule atmosphere = AtmosphereModule.get()',text)
        self.assertIn('return atmosphere != null ? atmosphere.clouds(color) : color',text)
        self.assertNotIn('require = 0',text)
        self.assertEqual(text.count('@ModifyVariable'),1)

    def test_weather_render_callback_keeps_opt_in_cancellation_with_exact_pass_arguments(self):
        name='com/example/client/mixin/MixinNoRenderWeather.java'
        text=self.generated(name)
        self.assertIn('render(Lnet/minecraft/client/renderer/state/level/WeatherRenderState;Lcom/mojang/renderpearl/api/commands/RenderPass;)V',text)
        self.assertIn('WeatherRenderState state, com.mojang.renderpearl.api.commands.RenderPass pass, CallbackInfo ci',text)
        self.assertIn('at = @At("HEAD"), cancellable = true, require = 1',text)
        self.assertIn('if (NoRenderModule.hideWeather())',text)
        self.assertEqual(text.count('ci.cancel();'),1)
        self.assertNotIn('Vec3 camera, WeatherRenderState',text)
        self.assertNotIn('require = 0',text)

    def test_sky_callbacks_capture_exact_pass_and_vector_types_without_dropping_any_effect(self):
        name='com/example/client/mixin/MixinAtmosphereSkyRenderer.java'
        original=(SOURCE/name).read_text();text=self.generated(name)
        self.assertEqual(text.count('@Inject('),original.count('@Inject('))
        self.assertEqual(text.count('ci.cancel();'),original.count('ci.cancel();'))
        self.assertIn('RenderPass pass, org.joml.Vector3fc color',text)
        self.assertIn('float sunAngle, org.joml.Vector4fc color',text)
        self.assertIn('renderMoon(Lcom/mojang/renderpearl/api/commands/RenderPass;Lnet/minecraft/world/level/MoonPhase;',text)
        self.assertEqual(text.count('RenderPass pass, PoseStack pose, float sunAngle, float moonAngle'),3)
        for call in ['atmosphere.renderSpectralSun(pose,visibility)','atmosphere.renderGhostMoon(pose,visibility)',
                     'atmosphere.extract(level, partialTick, state)','atmosphere.skyDisc()',
                     'atmosphere.replacesSunrise()','atmosphere.stars(pose)','atmosphere.beforeMoon(pose)',
                     'atmosphere.afterMoon(pose)','atmosphere.afterCelestials()','atmosphere.endSky()']:
            self.assertIn(call,text)
        self.assertIn('shift = Shift.AFTER',text)
        self.assertNotIn('require = 0',text)

    def test_falling_block_culling_captures_added_partial_tick_without_changing_hide_gate(self):
        text=self.generated('com/example/client/mixin/MixinFallingBlockRenderer.java')
        self.assertIn('Frustum;DDDF)Z',text)
        self.assertIn('double z, float partialTick, CallbackInfoReturnable<Boolean> cir',text)
        self.assertIn('if (NoRenderModule.hideFallingBlocks())',text)
        self.assertIn('cir.setReturnValue(false)',text)
        self.assertIn('at = @At("HEAD"), cancellable = true',text)

    def test_vanilla_gui_descriptors_use_actual_pipeline_namespace_and_keep_branding_logic(self):
        name='com/example/client/mixin/MixinVanillaUiGraphics.java'
        original=(SOURCE/name).read_text();text=self.generated(name)
        self.assertNotIn('Lcom/mojang/blaze3d/pipeline/RenderPipeline;',text)
        self.assertEqual(text.count('Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;'),3)
        for call in ['VanillaUi.containerCanvas(', 'VanillaUi.auxiliaryCanvas(', 'VanillaUi.sprite(',
                     'VanillaUi.textureTint(texture,color)', 'VanillaUi.textColor(color)']:
            self.assertIn(call,text)
        self.assertEqual(original.count('@Inject('),text.count('@Inject('))
        self.assertEqual(original.count('@ModifyVariable('),text.count('@ModifyVariable('))
        self.assertNotIn('require=0',text)

    def test_time_changer_tracks_only_client_overworld_identity_without_mutating_clock_data(self):
        text=self.generated('com/example/client/mixin/MixinTimeChangerClientLevel.java')
        child=(ROOT/'unknown-nova/ports/shared/src/main/java/com/example/client/mixin/MixinTimeChangerClockInstance.java').read_text()
        self.assertIn('getInstance(Lnet/minecraft/core/Holder;)Lnet/minecraft/client/ClientClockManager$ClientClockInstance;',text)
        self.assertIn('clock.is(WorldClocks.OVERWORLD)',text)
        self.assertIn('((DisplayedClock)(Object)cir.getReturnValue()).nova$markOverworldDisplay()',text)
        self.assertNotIn('cir.setReturnValue',text)
        self.assertIn('@Mixin(ClientClockInstance.class)',child)
        self.assertIn('totalTicks()J',child)
        self.assertIn('nova$overworldDisplay && module != null',child)
        self.assertIn('cir.setReturnValue(module.forcedDayTime())',child)
        self.assertIn('require = 1',child)
        for forbidden in ['@Shadow','partialTick =','totalTicks =','rate =','.tick(','.handleUpdates(', 'new ClientClockInstance']:
            self.assertNotIn(forbidden,text+child)
        gradle=(ROOT/'unknown-nova/ports/spectre-candidate.gradle').read_text()
        self.assertIn("if (minecraftTarget == '26.3') mixins.client.add('MixinTimeChangerClockInstance')",gradle)

    def test_no_inventory_leak_selection_keeps_private_stream_overlay_gate(self):
        text=self.generated('com/example/client/mixin/MixinNoInvLeakGui.java')
        self.assertIn('Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V',text)
        for needle in ['@WrapWithCondition(', 'method = "extractItemHotbar"',
                       'NoInvLeakModule.hidesSelectedSlot() && SPECTRE$SELECTION.equals(sprite)',
                       'if (NoInvLeakModule.overlaying())', 'StreamOverlay.selection(x, y)',
                       'NoInvLeakModule.hotbar(stack, x, y, seed)', 'NoInvLeakModule.hidesItemName()',
                       'StreamOverlay.itemName(this.lastToolHighlight, alpha, y)', 'ci.cancel()']:
            self.assertIn(needle,text)
        self.assertNotIn('Lcom/mojang/blaze3d/pipeline/RenderPipeline;',text)
        self.assertNotIn('require = 0',text)
