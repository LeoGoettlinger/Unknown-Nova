package dev.unknownnova.fabric.mixin;
import dev.unknownnova.fabric.NovaRendering;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
/** Meteor render-coordinate brightness floor (GPL); applied after actual light reads only. */
@Mixin(LightCoordsUtil.BrightnessGetter.class)
interface FullbrightLuminanceMixin {
    @ModifyVariable(method="lambda$static$0",at=@At("STORE"),name="sky",require=1,allow=1)
    private static int nova$sky(int value){return NovaRendering.luminance(LightLayer.SKY,value);}
    @ModifyVariable(method="lambda$static$0",at=@At("STORE"),name="block",require=1,allow=1)
    private static int nova$block(int value){return NovaRendering.luminance(LightLayer.BLOCK,value);}
}
