package dev.unknownnova.fabric.mixin;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
/** Copies/ages the owned local effect without discarding its other attributes. */
@Mixin(MobEffectInstance.class)
public interface FullbrightEffectAccessor {
    @Accessor("duration") void nova$duration(int duration);
}
