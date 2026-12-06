/* Precipitation read interception adapted from LiquidBounce CustomAmbience.
 * Copyright (c) 2015 - 2026 CCBlueX. GPL-3.0-or-later; see LICENSE_liquidbounce. */
package com.example.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.spectre.client.module.impl.render.AtmosphereModule;
import net.spectre.client.module.impl.render.NoRenderModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(WeatherEffectRenderer.class)
public abstract class MixinNoRenderWeather {
   @Inject(method = "render", at = @At("HEAD"), cancellable = true)
   private void spectre$hideWeather(Vec3 camera, WeatherRenderState state, CallbackInfo ci) {
      if (NoRenderModule.hideWeather()) ci.cancel();
   }

   @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"), require = 1)
   private float spectre$precipitationIntensity(ClientLevel level, float partialTick, Operation<Float> original) {
      return AtmosphereModule.precipitationIntensity(level, original.call(level, partialTick));
   }

   @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/client/multiplayer/ClientLevel;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"), require = 1)
   private Biome.Precipitation spectre$precipitationType(ClientLevel level, BlockPos pos, Operation<Biome.Precipitation> original) {
      return AtmosphereModule.precipitationType(level, original.call(level, pos));
   }
}
