package dev.unknownnova.fabric.mixin;
import dev.unknownnova.fabric.FreecamModule;
import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Current-version equivalent of Donut Camera + terrain-culling hooks. */
@Mixin(Camera.class)
abstract class FreecamCameraMixin {
    @Shadow private boolean detached;
    @Shadow public abstract void setPosition(Vec3 position);
    @Shadow protected abstract void setRotation(float yaw,float pitch);
    @Inject(method="alignWithEntity",at=@At("RETURN"),require=1)
    private void nova$camera(float partial,CallbackInfo ci){if(!FreecamModule.active())return;setPosition(FreecamModule.cameraPosition(partial));setRotation(FreecamModule.cameraYaw(partial),FreecamModule.cameraPitch(partial));detached=true;FreecamModule.cameraApplied();}
    @Redirect(method="extractRenderState",at=@At(value="INVOKE",target="Lnet/minecraft/client/player/LocalPlayer;isSpectator()Z"),require=1)
    private boolean nova$terrain(LocalPlayer player){return FreecamModule.terrainSpectator(player.isSpectator());}
}
