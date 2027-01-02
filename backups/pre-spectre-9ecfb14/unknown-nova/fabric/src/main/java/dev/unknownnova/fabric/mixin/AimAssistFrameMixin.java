package dev.unknownnova.fabric.mixin;

import dev.unknownnova.fabric.AimAssistModule;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Current renderer equivalent of Donut's frame hook: before camera update/extraction. */
@Mixin(GameRenderer.class)
abstract class AimAssistFrameMixin {
    @Inject(method="update",at=@At("HEAD"),require=1)
    private void nova$aim(DeltaTracker time,CallbackInfo ci){AimAssistModule.renderFrame(time.getGameTimeDeltaPartialTick(false));}
}
