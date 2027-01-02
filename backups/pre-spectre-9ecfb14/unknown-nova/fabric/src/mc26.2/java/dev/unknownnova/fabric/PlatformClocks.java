package dev.unknownnova.fabric;

import java.util.function.LongSupplier;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.clock.WorldClocks;

/** Own 26.2 adapter; separate builder only, never installed on the level. */
public final class PlatformClocks {
    private PlatformClocks(){}
    public static ClockManager visual(ClockManager original,LongSupplier clock){
        return definition->definition.is(WorldClocks.OVERWORLD)?clock.getAsLong():original.getTotalTicks(definition);
    }
}
