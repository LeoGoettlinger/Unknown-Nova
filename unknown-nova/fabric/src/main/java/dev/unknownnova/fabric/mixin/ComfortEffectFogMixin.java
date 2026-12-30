package dev.unknownnova.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.unknownnova.fabric.NovaRendering;
import net.minecraft.client.renderer.fog.environment.MobEffectFogEnvironment;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Meteor per-effect fog selection, not effect removal or a lightmap/sky-blocking override. */
@Mixin(MobEffectFogEnvironment.class)
abstract class ComfortEffectFogMixin {
    @Shadow public abstract Holder<MobEffect> getMobEffect();
    @ModifyReturnValue(method="isApplicable",at=@At("RETURN"),require=1)
    private boolean nova$effectFog(boolean original){
        int surface=getMobEffect()==MobEffects.BLINDNESS?3:getMobEffect()==MobEffects.DARKNESS?4:-1;
        return surface<0?original:original && !NovaRendering.suppressRenderEffect(surface,original);
    }
}
