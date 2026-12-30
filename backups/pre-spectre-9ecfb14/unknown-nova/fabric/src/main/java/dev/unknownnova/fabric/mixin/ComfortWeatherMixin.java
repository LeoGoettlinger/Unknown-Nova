package dev.unknownnova.fabric.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.unknownnova.fabric.NovaRendering;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Meteor precipitation draw-state suppression; weather, sounds and particles remain real. */
@Mixin(LevelExtractor.class)
abstract class ComfortWeatherMixin {
    @WrapWithCondition(method="extract",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/WeatherEffectRenderer;extractRenderState(Lnet/minecraft/client/multiplayer/ClientLevel;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/state/level/WeatherRenderState;)V"),require=1,allow=1)
    private boolean nova$weather(WeatherEffectRenderer renderer,ClientLevel level,float partial,Vec3 camera,WeatherRenderState state){
        if(NovaRendering.suppressRenderEffect(2,level.getRainLevel(partial)>0)){state.intensity=0;return false;}
        return true;
    }
}
