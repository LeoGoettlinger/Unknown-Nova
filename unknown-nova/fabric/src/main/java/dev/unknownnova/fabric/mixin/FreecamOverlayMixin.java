package dev.unknownnova.fabric.mixin;
import dev.unknownnova.fabric.FreecamModule;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Body-relative first-person overlays must not follow the detached camera. */
@Mixin(ScreenEffectRenderer.class)
abstract class FreecamOverlayMixin {
    // Individual Meteor overlays, independent from Freecam's mandatory whole-body isolation.
    @Inject(method="submitFire",at=@At("HEAD"),cancellable=true,require=1)
    private static void nova$fire(CallbackInfo ci){if(dev.unknownnova.fabric.NovaRendering.suppressOverlay(0))ci.cancel();}
    @Inject(method="submitWater",at=@At("HEAD"),cancellable=true,require=1)
    private static void nova$water(CallbackInfo ci){if(dev.unknownnova.fabric.NovaRendering.suppressOverlay(1))ci.cancel();}
    @Inject(method="submitBlockSprite",at=@At("HEAD"),cancellable=true,require=1)
    private static void nova$block(CallbackInfo ci){if(dev.unknownnova.fabric.NovaRendering.suppressOverlay(2))ci.cancel();}
    @Inject(method="submit",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$overlays(CallbackInfo ci){if(FreecamModule.blockOverlays())ci.cancel();}
}
