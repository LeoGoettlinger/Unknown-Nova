package dev.unknownnova.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.unknownnova.fabric.SprintModule;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Vanilla applies its own jump impulse; never rotate the camera or add another vector. */
@Mixin(LivingEntity.class)
abstract class SprintJumpMixin {
    @ModifyExpressionValue(method="jumpFromGround",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;getYRot()F"),require=1)
    private float nova$direction(float original){return SprintModule.jumpYaw((LivingEntity)(Object)this,original);}
    @ModifyExpressionValue(method="jumpFromGround",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;isSprinting()Z"),require=1)
    private boolean nova$stationary(boolean original){return SprintModule.jumpSprint((LivingEntity)(Object)this,original);}
}
