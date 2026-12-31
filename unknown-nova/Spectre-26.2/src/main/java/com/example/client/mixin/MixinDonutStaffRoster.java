// Adapted from Donut Client; MIT, copyright 2026 Donut Client contributors.
// See LICENSE_donut-client.txt. Spectre lifecycle/settings/privacy integration.
package com.example.client.mixin;

import net.spectre.client.module.impl.misc.staff.StaffRosterMonitor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundCommandSuggestionsPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** RETURN runs after vanilla applies the packet on its client-thread dispatch. */
@Mixin(ClientPacketListener.class)
abstract class MixinDonutStaffRoster {
    @Inject(method = "handlePlayerInfoUpdate", at = @At("RETURN"))
    private void donut$staffRoster(ClientboundPlayerInfoUpdatePacket packet, CallbackInfo ci) {
        StaffRosterMonitor.rosterUpdated((ClientPacketListener) (Object) this, packet);
    }
    @Inject(method = "handlePlayerInfoRemove", at = @At("RETURN"))
    private void donut$staffRemove(ClientboundPlayerInfoRemovePacket packet, CallbackInfo ci) {
        StaffRosterMonitor.rosterRemoved((ClientPacketListener) (Object) this, packet);
    }
    @Inject(method = "handleCommandSuggestions", at = @At("RETURN"))
    private void donut$staffSuggestions(ClientboundCommandSuggestionsPacket packet, CallbackInfo ci) {
        StaffRosterMonitor.suggestionsApplied((ClientPacketListener) (Object) this, packet);
    }
}
