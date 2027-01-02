package dev.unknownnova.fabric.mixin;

import dev.unknownnova.fabric.NovaRendering;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Original render-only motion comfort. Vanilla runs unchanged unless explicitly enabled.
 * These helpers affect world camera AND first-person hands; never health, packets or saved options.
 */
@Mixin(GameRenderer.class)
abstract class CameraComfortMixin {
    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method="renderLevel",at=@At(value="INVOKE",target="Ljava/lang/Math;max(FF)F",ordinal=0),require=1,allow=1)
    private float nova$nausea(float original){return NovaRendering.nauseaWarp(original);}

    @Inject(method="bobHurt",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$hurt(CallbackInfo ci){if(NovaRendering.suppressHurt())ci.cancel();}
    @Inject(method="bobView",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$bob(CallbackInfo ci){if(NovaRendering.suppressBob())ci.cancel();}
}
