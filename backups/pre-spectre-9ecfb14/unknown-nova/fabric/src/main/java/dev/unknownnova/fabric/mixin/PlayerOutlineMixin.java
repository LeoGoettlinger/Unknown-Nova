package dev.unknownnova.fabric.mixin;

import dev.unknownnova.fabric.NovaRendering;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** One local rendering hook for the combined ESP variant; no server entity flags are mutated. */
@Mixin(Minecraft.class)
abstract class PlayerOutlineMixin {
    @Inject(method="shouldEntityAppearGlowing",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$playerOutline(Entity entity, CallbackInfoReturnable<Boolean> result) {
        if (NovaRendering.outline(entity)) result.setReturnValue(true);
    }
}
