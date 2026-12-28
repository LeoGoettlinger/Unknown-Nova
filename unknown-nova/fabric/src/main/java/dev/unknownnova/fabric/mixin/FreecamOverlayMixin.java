package dev.unknownnova.fabric.mixin;
import dev.unknownnova.fabric.FreecamModule;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Body-relative first-person overlays must not follow the detached camera. */
@Mixin(ScreenEffectRenderer.class)
abstract class FreecamOverlayMixin {
    @Inject(method="submit",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$overlays(CallbackInfo ci){if(FreecamModule.blockOverlays())ci.cancel();}
}
