// SPDX-License-Identifier: AGPL-3.0-only
package dev.unknownnova.fabric.mixin;

import dev.unknownnova.fabric.TimeChangerModule;
import dev.unknownnova.fabric.PlatformClocks;
import net.minecraft.world.clock.ClockManager;
import java.util.function.LongSupplier;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Adapted from Donut TimeChangerTimelineMixin (MIT); opt-in builder only. */
@Mixin(EnvironmentAttributeSystem.Builder.class)
abstract class VisualTimelineMixin implements TimeChangerModule.Clock {
    @Unique private LongSupplier nova$clock;
    public void nova$clock(LongSupplier clock){nova$clock=clock;}
    @ModifyVariable(method="addTimelineLayer",at=@At("HEAD"),argsOnly=true,ordinal=0,require=1)
    private ClockManager nova$visualClock(ClockManager original){return nova$clock==null?original:PlatformClocks.visual(original,nova$clock);}
}
