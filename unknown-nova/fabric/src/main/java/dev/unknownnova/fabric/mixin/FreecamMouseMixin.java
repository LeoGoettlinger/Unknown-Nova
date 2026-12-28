package dev.unknownnova.fabric.mixin;
import dev.unknownnova.fabric.FreecamModule;
import dev.unknownnova.fabric.NovaRendering;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(MouseHandler.class)
abstract class FreecamMouseMixin {
    @Redirect(method="turnPlayer",at=@At(value="INVOKE",target="Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"),require=1)
    private void nova$turn(LocalPlayer player,double dx,double dy){double scale=NovaRendering.zoomMouseScale();FreecamModule.turn(player,dx*scale,dy*scale);}
    @Inject(method="onScroll",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$scroll(CallbackInfo ci,@Local(argsOnly=true,ordinal=1) double vertical){if(FreecamModule.active()&&Minecraft.getInstance().gui.screen()==null || NovaRendering.scrollZoom(vertical))ci.cancel();}
    // LiquidBounce consumes the accumulated integer hotbar wheel, AFTER vanilla's
    // discrete/sensitivity conversion, not Meteor's raw fractional wheel event.
    @Inject(method="onScroll",at=@At(value="INVOKE",target="Lnet/minecraft/client/player/LocalPlayer;isSpectator()Z"),cancellable=true,require=1)
    private void nova$hotbarScroll(CallbackInfo ci,@Local(name="wheel") int wheel){if(NovaRendering.scrollHotbarZoom(wheel))ci.cancel();}
    @ModifyExpressionValue(method="turnPlayer",at=@At(value="FIELD",target="Lnet/minecraft/client/Options;smoothCamera:Z"),require=1)
    private boolean nova$cinematic(boolean original){return NovaRendering.zoomSmoothCamera(original);}
    @ModifyExpressionValue(method="turnPlayer",at=@At(value="INVOKE",target="Lnet/minecraft/client/CameraType;isFirstPerson()Z"),require=1)
    private boolean nova$firstPerson(boolean original){return original || NovaRendering.scopedZoom();}
    @ModifyExpressionValue(method="turnPlayer",at=@At(value="INVOKE",target="Lnet/minecraft/client/player/LocalPlayer;isScoping()Z"),require=1)
    private boolean nova$scoped(boolean original){return original || NovaRendering.scopedZoom();}
}
