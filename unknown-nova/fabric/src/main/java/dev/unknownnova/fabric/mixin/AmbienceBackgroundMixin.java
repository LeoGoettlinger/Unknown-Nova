package dev.unknownnova.fabric.mixin;

import dev.unknownnova.fabric.TimeChangerModule;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** One exact world clear invocation; compiler-generated lambda numbering is not stable.
 * require/allow enforce exactly one site in LevelRenderer, not an optional wildcard hook. */
@Mixin(LevelRenderer.class)
abstract class AmbienceBackgroundMixin {
    @ModifyArg(method="*",at=@At(value="INVOKE",target="Lcom/mojang/renderpearl/api/commands/CommandEncoder;clearColorAndDepthTextures(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lorg/joml/Vector4fc;Lcom/mojang/renderpearl/api/textures/GpuTexture;D)V"),index=1,require=1,allow=1)
    private Vector4fc nova$background(Vector4fc original){return TimeChangerModule.backgroundColor(original);}
}
