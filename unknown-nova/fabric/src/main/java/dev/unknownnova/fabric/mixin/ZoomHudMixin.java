package dev.unknownnova.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.unknownnova.fabric.NovaRendering;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Frame-local donor Zoom visibility, never changes F1 or the user's saved options. */
@Mixin(Hud.class)
abstract class ZoomHudMixin {
    @ModifyExpressionValue(method="extractRenderState",at=@At(value="FIELD",target="Lnet/minecraft/client/gui/Hud;isHidden:Z"),require=1)
    private boolean nova$hidden(boolean original){return original || NovaRendering.hideZoomHud();}
    @Inject(method="extractDebugOverlay",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$debug(CallbackInfo ci){if(NovaRendering.hideZoomHud())ci.cancel();}
}
