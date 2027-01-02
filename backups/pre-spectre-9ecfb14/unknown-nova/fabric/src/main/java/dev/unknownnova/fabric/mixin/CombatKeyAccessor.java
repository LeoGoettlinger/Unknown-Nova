package dev.unknownnova.fabric.mixin;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.*;
/** Required Donut combat bridge (MIT); no optional injection fallback. */
@Mixin(KeyMapping.class)
public interface CombatKeyAccessor {
    @Accessor("clickCount") int nova$queuedClicks();
}
