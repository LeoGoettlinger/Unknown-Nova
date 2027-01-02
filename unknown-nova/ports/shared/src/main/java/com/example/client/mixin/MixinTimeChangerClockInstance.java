package com.example.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.ClientClockManager.ClientClockInstance;
import net.spectre.client.module.impl.render.DisplayedClock;
import net.spectre.client.module.impl.render.TimeChangerModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Registered only for the reviewed26.3 client-clock API. Server clocks are not targeted. */
@Environment(EnvType.CLIENT)
@Mixin(ClientClockInstance.class)
public abstract class MixinTimeChangerClockInstance implements DisplayedClock {
    @Unique private boolean nova$overworldDisplay;

    @Override
    public void nova$markOverworldDisplay() {
        nova$overworldDisplay = true;
    }

    @Inject(method = "totalTicks()J", at = @At("RETURN"), cancellable = true, require = 1)
    private void nova$displayTime(CallbackInfoReturnable<Long> cir) {
        TimeChangerModule module = TimeChangerModule.active;
        if (nova$overworldDisplay && module != null) {
            cir.setReturnValue(module.forcedDayTime());
        }
    }
}
