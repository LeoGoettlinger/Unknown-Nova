package dev.unknownnova.fabric.mixin;
import dev.unknownnova.fabric.FreecamModule;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Observe actual requested motion before collision, never cancel or replace it. */
@Mixin(LocalPlayer.class)
abstract class FreecamMoveMixin {
    @Inject(method="move",at=@At("HEAD"),require=1)
    private void nova$requestedMove(MoverType type,Vec3 delta,CallbackInfo ci){FreecamModule.requestedMove((LocalPlayer)(Object)this,delta);}
}
