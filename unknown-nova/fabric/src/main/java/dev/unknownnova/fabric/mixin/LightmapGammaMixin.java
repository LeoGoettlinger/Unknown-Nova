package dev.unknownnova.fabric.mixin;

import dev.unknownnova.fabric.NovaRendering;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;

/** Donut's render-only gamma policy on the current lightmap extractor.
 * Select the first Double.floatValue immediately after Options.gamma, not all option reads.
 * No saved gamma edits and no night-vision effect removal/addition. Exact hook is mandatory.
 */
@Mixin(LightmapRenderStateExtractor.class)
abstract class LightmapGammaMixin {
    @Redirect(method="extract",at=@At(value="INVOKE",target="Ljava/lang/Double;floatValue()F",ordinal=0),
        slice=@Slice(from=@At(value="INVOKE",target="Lnet/minecraft/client/Options;gamma()Lnet/minecraft/client/OptionInstance;")),
        require=1,allow=1)
    private float nova$visualGamma(Double vanilla) { return NovaRendering.gamma(vanilla.floatValue()); }
}
