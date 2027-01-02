package dev.unknownnova.fabric.mixin;

import dev.unknownnova.fabric.NovaRendering;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** One camera return hook, not a saved Options.fov edit. No packet/input suppression. */
@Mixin(Camera.class)
abstract class CameraZoomMixin {
    @Inject(method="calculateFov",at=@At("RETURN"),cancellable=true,require=1)
    private void nova$zoom(CallbackInfoReturnable<Float> result){result.setReturnValue(NovaRendering.fov(result.getReturnValue()));}
}
