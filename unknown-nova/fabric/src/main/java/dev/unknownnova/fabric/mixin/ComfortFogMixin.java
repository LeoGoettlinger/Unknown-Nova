package dev.unknownnova.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.unknownnova.fabric.NovaRendering;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Meteor Vanilla fog buffer gate only; never mutates the static saved/debug fogEnabled flag. */
@Mixin(FogRenderer.class)
abstract class ComfortFogMixin {
    @ModifyExpressionValue(method="getBuffer",at=@At(value="FIELD",target="Lnet/minecraft/client/renderer/fog/FogRenderer;fogEnabled:Z"),require=1)
    private boolean nova$fog(boolean original){return original && !NovaRendering.suppressRenderEffect(5,original);}
}
