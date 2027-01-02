package dev.unknownnova.fabric.mixin;
import dev.unknownnova.fabric.FreecamModule;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(EntityRenderer.class)
abstract class FreecamBodyMixin {
    @Inject(method="shouldRender",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$body(Entity entity,Frustum frustum,double x,double y,double z,float partial,CallbackInfoReturnable<Boolean> cir){if(FreecamModule.hideBody(entity,x,y,z))cir.setReturnValue(false);}
}
