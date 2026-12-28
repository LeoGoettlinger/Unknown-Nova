package dev.unknownnova.fabric.mixin;
import dev.unknownnova.fabric.FreecamModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(MouseHandler.class)
abstract class FreecamMouseMixin {
    @Redirect(method="turnPlayer",at=@At(value="INVOKE",target="Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"),require=1)
    private void nova$turn(LocalPlayer player,double dx,double dy){FreecamModule.turn(player,dx,dy);}
    @Inject(method="onScroll",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$scroll(CallbackInfo ci){if(FreecamModule.active()&&Minecraft.getInstance().gui.screen()==null)ci.cancel();}
}
