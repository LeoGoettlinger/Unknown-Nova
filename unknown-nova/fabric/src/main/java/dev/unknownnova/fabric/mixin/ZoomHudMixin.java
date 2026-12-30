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
    @Inject(method="extractConfusionOverlay",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$confusion(CallbackInfo ci){if(NovaRendering.suppressNauseaOverlay())ci.cancel();}

    @Inject(method="extractCrosshair",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$crosshair(CallbackInfo ci){if(NovaRendering.hideHudDetail(0))ci.cancel();}
    @Inject(method="extractEffects",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$effects(CallbackInfo ci){if(NovaRendering.hideHudDetail(1))ci.cancel();}
    @Inject(method="extractVignette",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$vignette(CallbackInfo ci){if(NovaRendering.hideHudDetail(2))ci.cancel();}
    @Inject(method="extractSpyglassOverlay",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$spyglass(CallbackInfo ci){if(NovaRendering.hideHudDetail(3))ci.cancel();}
    @Inject(method="extractTitle",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$titles(CallbackInfo ci){if(NovaRendering.hideHudDetail(4))ci.cancel();}
    @Inject(method="extractSelectedItemName",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$itemName(CallbackInfo ci){if(NovaRendering.hideHudDetail(5))ci.cancel();}
    @Inject(method="extractPortalOverlay",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$portal(CallbackInfo ci){if(NovaRendering.suppressOverlay(3))ci.cancel();}
    @Inject(method="extractTextureOverlay",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$comfortTexture(net.minecraft.client.gui.GuiGraphicsExtractor graphics,net.minecraft.resources.Identifier texture,float alpha,CallbackInfo ci){
        if(NovaRendering.suppressOverlayTexture(texture))ci.cancel();
    }
    @ModifyExpressionValue(method="extractRenderState",at=@At(value="FIELD",target="Lnet/minecraft/client/gui/Hud;isHidden:Z"),require=1)
    private boolean nova$hidden(boolean original){return original || NovaRendering.hideZoomHud();}
    @Inject(method="extractDebugOverlay",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$debug(CallbackInfo ci){if(NovaRendering.hideZoomHud())ci.cancel();}
}
