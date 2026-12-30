package dev.unknownnova.fabric.mixin;

import dev.unknownnova.fabric.TimeChangerModule;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** LB final distance data and Meteor final fog-buffer RGBA, not synchronized world state. */
@Mixin(FogRenderer.class)
abstract class AmbienceFogMixin {
    @Inject(method="setupFog",at=@At("RETURN"),require=1)
    private void nova$ranges(CallbackInfoReturnable<FogData> cir){TimeChangerModule.fogData(cir.getReturnValue());}
    @ModifyVariable(method="updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V",at=@At("HEAD"),argsOnly=true,ordinal=0,require=1)
    private Vector4f nova$color(Vector4f original){return TimeChangerModule.fogColor(original);}
}
