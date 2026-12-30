package dev.unknownnova.fabric.mixin;

import dev.unknownnova.fabric.NovaRendering;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Opt-in Meteor screen-open path shares the tick adapter's per-death attempt gate. */
@Mixin(Gui.class)
abstract class RespawnScreenMixin {
    @Inject(method="setScreen",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$death(Screen screen,CallbackInfo ci){if(NovaRendering.respawnScreen(screen))ci.cancel();}
}
