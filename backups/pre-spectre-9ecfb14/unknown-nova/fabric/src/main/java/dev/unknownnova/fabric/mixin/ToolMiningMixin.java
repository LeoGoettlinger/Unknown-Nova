package dev.unknownnova.fabric.mixin;

import dev.unknownnova.fabric.NovaRendering;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pre-action protection: neither first hit nor continued mining may consume a
 * protected tool. No forged attack keys, inventory writes or direct block edits. */
@Mixin(MultiPlayerGameMode.class)
abstract class ToolMiningMixin {
    @Inject(method="startDestroyBlock",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$start(BlockPos pos,Direction direction,CallbackInfoReturnable<Boolean> result){if(NovaRendering.protectMining(pos))result.setReturnValue(false);}
    @Inject(method="continueDestroyBlock",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$continue(BlockPos pos,Direction direction,CallbackInfoReturnable<Boolean> result){if(NovaRendering.protectMining(pos))result.setReturnValue(false);}
    @Inject(method="attack",at=@At("HEAD"),require=1)
    private void nova$combat(Player player,Entity target,CallbackInfo ci){NovaRendering.noteToolCombat();}
}
