package dev.unknownnova.fabric.mixin;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.*;
/** Required Donut combat bridge (MIT); no optional injection fallback. */
@Mixin(Minecraft.class)
public interface CombatInputAccessor {
    @Accessor("missTime") int nova$missTime();
}
