package dev.unknownnova.fabric.mixin;
import dev.unknownnova.fabric.FreecamModule;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Render modifier only; saved FOV/FOV-effects and remote players are never edited. */
@Mixin(AbstractClientPlayer.class)
abstract class FreecamFovMixin {
    @Inject(method="getFieldOfViewModifier",at=@At("RETURN"),cancellable=true,require=1)
    private void nova$staticFov(CallbackInfoReturnable<Float> cir){cir.setReturnValue(FreecamModule.staticFov((AbstractClientPlayer)(Object)this,cir.getReturnValue()));}
}
