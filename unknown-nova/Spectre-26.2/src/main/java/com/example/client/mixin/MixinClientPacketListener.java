package com.example.client.mixin;

import net.spectre.client.event.impl.ChatSendEvent;
import net.spectre.client.event.impl.PacketAppliedEvent;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(ClientPacketListener.class)
public abstract class MixinClientPacketListener {
   @Inject(method = {"handleSoundEvent", "handleSoundEntityEvent", "handleBlockEvent", "handleLevelEvent", "handleBlockDestruction",
      "handleEntityEvent", "handleDamageEvent", "handleExplosion", "handleStopSoundEvent"}, at = @At("HEAD"))
   private void nova$beginSoundDispatch(CallbackInfo ci) {
      net.spectre.client.module.impl.misc.sound.SoundCapture.enterPacket();
   }


   @Inject(method = "sendChat", at = @At("HEAD"), cancellable = true)
   private void spectre$onSendChat(String message, CallbackInfo ci) {
      if (ChatSendEvent.dispatch(message)) {
         ci.cancel();
      }
   }

   @Inject(method = "handleLogin", at = @At("TAIL"))
   private void spectre$afterLogin(ClientboundLoginPacket packet, CallbackInfo ci) {
      PacketAppliedEvent.dispatch(packet);
   }

   @Inject(method = "handleLevelChunkWithLight", at = @At("TAIL"))
   private void spectre$afterChunkData(ClientboundLevelChunkWithLightPacket packet, CallbackInfo ci) {
      PacketAppliedEvent.dispatch(packet);
   }

   @Inject(method = "handleForgetLevelChunk", at = @At("TAIL"))
   private void spectre$afterChunkUnload(ClientboundForgetLevelChunkPacket packet, CallbackInfo ci) {
      PacketAppliedEvent.dispatch(packet);
   }

   @Inject(method = "handleBlockUpdate", at = @At("TAIL"))
   private void spectre$afterBlockUpdate(ClientboundBlockUpdatePacket packet, CallbackInfo ci) {
      PacketAppliedEvent.dispatch(packet);
   }

   @Inject(method = "handleChunkBlocksUpdate", at = @At("TAIL"))
   private void spectre$afterSectionUpdate(ClientboundSectionBlocksUpdatePacket packet, CallbackInfo ci) {
      PacketAppliedEvent.dispatch(packet);
   }

   @Inject(method = "handleLightUpdatePacket", at = @At("TAIL"))
   private void spectre$afterLightUpdate(ClientboundLightUpdatePacket packet, CallbackInfo ci) {
      PacketAppliedEvent.dispatch(packet);
   }
   // Main-thread, post-vanilla activity evidence for the integrated Donut detector.
   @Inject(method = "handleSoundEvent", at = @At("RETURN"))
   private void nova$afterSoundEvent(net.minecraft.network.protocol.game.ClientboundSoundPacket packet, CallbackInfo ci) {
      net.spectre.client.module.impl.misc.sound.SoundCapture.leavePacket();
      PacketAppliedEvent.dispatch(packet);
   }
   // Main-thread, post-vanilla activity evidence for the integrated Donut detector.
   @Inject(method = "handleSoundEntityEvent", at = @At("RETURN"))
   private void nova$afterSoundEntityEvent(net.minecraft.network.protocol.game.ClientboundSoundEntityPacket packet, CallbackInfo ci) {
      net.spectre.client.module.impl.misc.sound.SoundCapture.leavePacket();
      PacketAppliedEvent.dispatch(packet);
   }
   // Main-thread, post-vanilla activity evidence for the integrated Donut detector.
   @Inject(method = "handleBlockEvent", at = @At("RETURN"))
   private void nova$afterBlockEvent(net.minecraft.network.protocol.game.ClientboundBlockEventPacket packet, CallbackInfo ci) {
      net.spectre.client.module.impl.misc.sound.SoundCapture.leavePacket();
      PacketAppliedEvent.dispatch(packet);
   }
   // Main-thread, post-vanilla activity evidence for the integrated Donut detector.
   @Inject(method = "handleLevelEvent", at = @At("RETURN"))
   private void nova$afterLevelEvent(net.minecraft.network.protocol.game.ClientboundLevelEventPacket packet, CallbackInfo ci) {
      net.spectre.client.module.impl.misc.sound.SoundCapture.leavePacket();
      PacketAppliedEvent.dispatch(packet);
   }
   // Main-thread, post-vanilla activity evidence for the integrated Donut detector.
   @Inject(method = "handleBlockDestruction", at = @At("RETURN"))
   private void nova$afterBlockDestruction(net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket packet, CallbackInfo ci) {
      net.spectre.client.module.impl.misc.sound.SoundCapture.leavePacket();
      PacketAppliedEvent.dispatch(packet);
   }
   // Main-thread, post-vanilla activity evidence for the integrated Donut detector.
   @Inject(method = "handleEntityEvent", at = @At("RETURN"))
   private void nova$afterEntityEvent(net.minecraft.network.protocol.game.ClientboundEntityEventPacket packet, CallbackInfo ci) {
      net.spectre.client.module.impl.misc.sound.SoundCapture.leavePacket();
      PacketAppliedEvent.dispatch(packet);
   }
   // Main-thread, post-vanilla activity evidence for the integrated Donut detector.
   @Inject(method = "handleDamageEvent", at = @At("RETURN"))
   private void nova$afterDamageEvent(net.minecraft.network.protocol.game.ClientboundDamageEventPacket packet, CallbackInfo ci) {
      net.spectre.client.module.impl.misc.sound.SoundCapture.leavePacket();
      PacketAppliedEvent.dispatch(packet);
   }
   // Main-thread, post-vanilla activity evidence for the integrated Donut detector.
   @Inject(method = "handleExplosion", at = @At("RETURN"))
   private void nova$afterExplosion(net.minecraft.network.protocol.game.ClientboundExplodePacket packet, CallbackInfo ci) {
      net.spectre.client.module.impl.misc.sound.SoundCapture.leavePacket();
      PacketAppliedEvent.dispatch(packet);
   }
   // Main-thread, post-vanilla activity evidence for the integrated Donut detector.
   @Inject(method = "handleStopSoundEvent", at = @At("RETURN"))
   private void nova$afterStopSoundEvent(net.minecraft.network.protocol.game.ClientboundStopSoundPacket packet, CallbackInfo ci) {
      net.spectre.client.module.impl.misc.sound.SoundCapture.leavePacket();
      PacketAppliedEvent.dispatch(packet);
   }
}
