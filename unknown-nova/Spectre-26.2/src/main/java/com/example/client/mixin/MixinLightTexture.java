package com.example.client.mixin;

import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.spectre.client.module.ModuleRegistry;
import net.spectre.client.module.impl.render.FullbrightModule;
import net.spectre.client.module.impl.render.FullbrightPolicy;
import net.spectre.client.module.impl.render.NoRenderModule;
import net.spectre.client.module.impl.render.XrayModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class MixinLightTexture {
    @Unique private boolean spectre$previouslyProjectedLightmap;

    @Inject(method = "extract", at = @At("TAIL"), require = 1)
    private void spectre$lighting(LightmapRenderState state, float partialTick, CallbackInfo ci) {
        if (NoRenderModule.hideBlindnessDarkness()) state.darknessEffectScale = 0;
        var fullbright = ModuleRegistry.get(FullbrightModule.class);
        boolean projected = fullbright != null && fullbright.isEnabled();
        if (projected) state.brightness = fullbright.gamma();
        if (XrayModule.active != null) {
            state.ambientColor = new org.joml.Vector3f(1);
            state.darknessEffectScale = 0;
            state.brightness = 1;
            projected = true;
        }
        // Vanilla's cached brightness still contains its ordinary value while we project.
        // Upload once after release, even if vanilla otherwise considers the lightmap clean.
        if (FullbrightPolicy.needsUpdate(projected, spectre$previouslyProjectedLightmap)) state.needsUpdate = true;
        spectre$previouslyProjectedLightmap = projected;
    }
}
