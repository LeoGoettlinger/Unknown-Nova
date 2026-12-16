package dev.unknownnova.fabric;

import java.util.function.LongSupplier;
import net.minecraft.world.clock.ClockInstance;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.clock.WorldClocks;

/** Own 26.3 adapter; the real instance/clock manager is never modified or replaced. */
public final class PlatformClocks {
    private PlatformClocks(){}
    public static ClockManager visual(ClockManager original,LongSupplier clock){
        ClockInstance visual=new ClockInstance(){
            public long totalTicks(){return clock.getAsLong();}
            public float partialTick(){return 0;}
            public float rate(){return 0;}
            public boolean isPaused(){return true;}
        };
        return definition->definition.is(WorldClocks.OVERWORLD)?visual:original.getInstance(definition);
    }
}
