package dev.unknownnova.fabric.mixin;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import dev.unknownnova.fabric.SprintModule;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Exactly the local attack sprint/slowdown writes from the pinned Meteor policy. */
@Mixin(Player.class)
abstract class SprintAttackMixin {
    @WrapWithCondition(method="causeExtraKnockback",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"),require=1)
    private boolean nova$velocity(Player player,Vec3 velocity){return !SprintModule.keepAttack(player);}
    @WrapWithCondition(method="causeExtraKnockback",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;setSprinting(Z)V"),require=1)
    private boolean nova$flag(Player player,boolean sprinting){return !SprintModule.keepAttack(player);}
}
