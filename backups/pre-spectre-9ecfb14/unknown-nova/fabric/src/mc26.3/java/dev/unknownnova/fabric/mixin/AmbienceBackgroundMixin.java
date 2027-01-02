package dev.unknownnova.fabric.mixin;

import dev.unknownnova.fabric.TimeChangerModule;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** One verified world-background clear invocation; never the separate main-pass clear.
 * Current target method and GPU owners are independently checked with javap in CI. */
@Mixin(LevelRenderer.class)
abstract class AmbienceBackgroundMixin {
    @ModifyArg(method="lambda$render$0",at=@At(value="INVOKE",target="Lcom/mojang/renderpearl/api/commands/CommandEncoder;clearColorAndDepthTextures(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lorg/joml/Vector4fc;Lcom/mojang/renderpearl/api/textures/GpuTexture;D)V"),index=1,require=1,allow=1)
    private Vector4fc nova$background(Vector4fc original){return TimeChangerModule.backgroundColor(original);}
}
