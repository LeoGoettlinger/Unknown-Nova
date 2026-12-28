package dev.unknownnova.fabric.mixin;

import dev.unknownnova.fabric.FlyModule;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remember received flight permissions without changing the packet or its vanilla handler. */
@Mixin(ClientPacketListener.class)
abstract class FlyAbilitiesMixin {
    @Inject(method = "handlePlayerAbilities", at = @At("TAIL"), require=1)
    private void nova$rememberServerFlight(ClientboundPlayerAbilitiesPacket packet, CallbackInfo ci) {
        FlyModule.onServerAbilities((ClientPacketListener)(Object)this,packet);
    }
}
