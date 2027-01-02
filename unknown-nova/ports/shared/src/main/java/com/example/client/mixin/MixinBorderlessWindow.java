package com.example.client.mixin;

import com.mojang.blaze3d.platform.Window;
import net.spectre.client.gui.BorderlessFullscreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Use Minecraft's SDL borderless-window transition, including geometry/scale/grab restoration.
 * Both target bytecodes were inspected in run52877409902. No GLFW callbacks or old fields. */
@Mixin(Window.class)
public abstract class MixinBorderlessWindow implements BorderlessFullscreen.Switchable {
    @Shadow private boolean fullscreenRequested;
    @Shadow private boolean borderlessFullscreen;
    @Shadow private void setMode() { throw new AssertionError("Mixin shadow"); }
    @Unique private boolean nova$forcedBorderless;

    @Inject(method = "useBorderlessFullscreenWindow", at = @At("HEAD"), cancellable = true)
    private void nova$preferBorderless(CallbackInfoReturnable<Boolean> cir) {
        if (BorderlessFullscreen.wanted()) cir.setReturnValue(true);
    }

    @Inject(method = "applyFullscreen", at = @At("RETURN"))
    private void nova$appliedFullscreen(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) nova$forcedBorderless = BorderlessFullscreen.wanted() && borderlessFullscreen;
    }

    @Inject(method = "applyWindowed", at = @At("RETURN"))
    private void nova$appliedWindowed(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) nova$forcedBorderless = false;
    }

    @Override public boolean spectre$isBorderless() { return nova$forcedBorderless; }
    @Override public boolean spectre$isFullscreenRequested() { return fullscreenRequested; }
    @Override public void spectre$reapplyMode() { setMode(); }
}
