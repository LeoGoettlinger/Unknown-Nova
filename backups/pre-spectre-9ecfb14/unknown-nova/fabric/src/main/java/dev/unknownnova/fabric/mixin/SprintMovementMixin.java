package dev.unknownnova.fabric.mixin;

import dev.unknownnova.fabric.SprintModule;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Actual start/continue decisions, not an END-tick flag that Vanilla immediately undoes. */
@Mixin(LocalPlayer.class)
abstract class SprintMovementMixin {
    @Inject(method="canStartSprinting",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$start(CallbackInfoReturnable<Boolean> cir){Boolean value=SprintModule.canStart((LocalPlayer)(Object)this);if(value!=null)cir.setReturnValue(value);}
    @Inject(method="shouldStopRunSprinting",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$stop(CallbackInfoReturnable<Boolean> cir){Boolean value=SprintModule.shouldStop((LocalPlayer)(Object)this);if(value!=null)cir.setReturnValue(value);}
    @Inject(method="aiStep",at=@At("RETURN"),require=1)
    private void nova$automatic(CallbackInfo ci){SprintModule.movementTail((LocalPlayer)(Object)this);}
}
