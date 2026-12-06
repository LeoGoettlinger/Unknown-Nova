package com.example.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.ClientClockManager;
import net.minecraft.core.Holder;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.spectre.client.module.impl.render.TimeChangerModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Project the current client's Overworld clock; do not modify synchronized state or packets. */
@Mixin(ClientClockManager.class)
public abstract class MixinTimeChangerClientLevel {
    @Inject(method = "getTotalTicks", at = @At("RETURN"), cancellable = true)
    private void spectre$displayTime(Holder<WorldClock> clock, CallbackInfoReturnable<Long> cir) {
        var module = TimeChangerModule.active;
        var level = Minecraft.getInstance().level;
        if (module == null || !module.isEnabled() || level == null
                || (Object) this != level.clockManager() || !clock.is(WorldClocks.OVERWORLD)) return;
        long original = cir.getReturnValue();
        long projected = module.displayTime(original);
        if (projected != original) cir.setReturnValue(projected);
    }
}
