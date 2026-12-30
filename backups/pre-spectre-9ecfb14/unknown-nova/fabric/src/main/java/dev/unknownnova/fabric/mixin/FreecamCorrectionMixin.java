package dev.unknownnova.fabric.mixin;
import dev.unknownnova.fabric.FreecamModule;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Vanilla still processes the received correction and acknowledgement unchanged. */
@Mixin(ClientPacketListener.class)
abstract class FreecamCorrectionMixin {
    @Inject(method="handleMovePlayer",at=@At("RETURN"),require=1)
    private void nova$correction(ClientboundPlayerPositionPacket packet,CallbackInfo ci){FreecamModule.receivedCorrection((ClientPacketListener)(Object)this);}
}
