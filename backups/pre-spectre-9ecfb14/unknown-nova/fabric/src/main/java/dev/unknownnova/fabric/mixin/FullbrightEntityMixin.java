package dev.unknownnova.fabric.mixin;
import dev.unknownnova.fabric.NovaRendering;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Meteor entity-light floor, independent from the stored world lighting. */
@Mixin(EntityRenderer.class)
abstract class FullbrightEntityMixin {
    /** Shared existing entity extractor: changes transient outline state, not synchronized team/glow. */
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V",at=@At("RETURN"),require=1)
    private void nova$outlineColor(Entity entity,EntityRenderState state,float partial,CallbackInfo ci){state.outlineColor=NovaRendering.outlineColor(entity,state.outlineColor);}

    @Inject(method="getSkyLightLevel",at=@At("RETURN"),cancellable=true,require=1)
    private void nova$sky(CallbackInfoReturnable<Integer> cir){cir.setReturnValue(NovaRendering.luminance(LightLayer.SKY,cir.getReturnValue()));}
    @Inject(method="getBlockLightLevel",at=@At("RETURN"),cancellable=true,require=1)
    private void nova$block(CallbackInfoReturnable<Integer> cir){cir.setReturnValue(NovaRendering.luminance(LightLayer.BLOCK,cir.getReturnValue()));}
    @Redirect(method="extractRenderState",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;getBrightness(Lnet/minecraft/world/level/LightLayer;Lnet/minecraft/core/BlockPos;)I"),require=1)
    private int nova$extract(net.minecraft.world.level.Level level,LightLayer layer,net.minecraft.core.BlockPos pos){return NovaRendering.luminance(layer,level.getBrightness(layer,pos));}
}
