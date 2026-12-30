// SPDX-License-Identifier: AGPL-3.0-only
package dev.unknownnova.fabric.mixin;

import dev.unknownnova.fabric.TimeChangerModule;
import net.minecraft.world.attribute.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adapted from Donut TimeChangerProbeMixin (MIT). Only selected camera visual attributes. */
@Mixin(EnvironmentAttributeProbe.class)
abstract class VisualTimeProbeMixin {
    @Shadow Level level;
    @Shadow Vec3 position;
    @Shadow @Final SpatialAttributeInterpolator biomeInterpolator;
    @Inject(method="getValue",at=@At("HEAD"),cancellable=true,require=1)
    private <V> void nova$time(EnvironmentAttribute<V> attribute,float partialTick,CallbackInfoReturnable<V> result){
        V value=TimeChangerModule.sample((EnvironmentAttributeProbe)(Object)this,level,position,biomeInterpolator,attribute);
        if(value!=null)result.setReturnValue(value);
    }
}
