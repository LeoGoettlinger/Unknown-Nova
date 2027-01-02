package dev.unknownnova.fabric.mixin;
import dev.unknownnova.fabric.FreecamModule;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GameRenderer.class)
abstract class FreecamHandMixin {
    @Inject(method="renderItemInHand",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$hand(CallbackInfo ci){if(FreecamModule.blockHand() || dev.unknownnova.fabric.NovaRendering.hideZoomHands())ci.cancel();}
}
