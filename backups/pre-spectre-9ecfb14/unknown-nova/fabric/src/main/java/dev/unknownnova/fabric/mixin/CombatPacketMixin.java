package dev.unknownnova.fabric.mixin;

import dev.unknownnova.fabric.AnchorMacroModule;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Observe applied server state and acknowledgements, never forge confirmations. */
@Mixin(ClientPacketListener.class)
abstract class CombatPacketMixin {
    private boolean nova$current(){return AnchorMacroModule.acceptsUpdates((ClientPacketListener)(Object)this);}
    @Inject(method="handleBlockUpdate",at=@At("RETURN"),require=1)
    private void nova$block(ClientboundBlockUpdatePacket packet,CallbackInfo ci){if(nova$current())AnchorMacroModule.blockUpdated(packet.getPos(),packet.getBlockState());}
    @Inject(method="handleChunkBlocksUpdate",at=@At("RETURN"),require=1)
    private void nova$section(ClientboundSectionBlocksUpdatePacket packet,CallbackInfo ci){if(nova$current())packet.runUpdates(AnchorMacroModule::blockUpdated);}
    @Inject(method="handleBlockChangedAck",at=@At("RETURN"),require=1)
    private void nova$ack(ClientboundBlockChangedAckPacket packet,CallbackInfo ci){if(nova$current())AnchorMacroModule.acknowledged(packet.sequence());}
}
