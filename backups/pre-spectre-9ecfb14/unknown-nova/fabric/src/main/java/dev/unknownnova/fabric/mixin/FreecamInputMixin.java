package dev.unknownnova.fabric.mixin;
import dev.unknownnova.fabric.FreecamModule;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(Minecraft.class)
abstract class FreecamInputMixin {
    @Inject(method="handleKeybinds",at=@At("HEAD"),require=1)
    private void nova$drain(CallbackInfo ci){FreecamModule.drainActions();}
    @Inject(method={"startUseItem","continueAttack","pickBlockOrEntity"},at=@At("HEAD"),cancellable=true,require=1)
    private void nova$interaction(CallbackInfo ci){if(FreecamModule.blockAction())ci.cancel();}
    @Inject(method="startAttack",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$attack(CallbackInfoReturnable<Boolean> cir){if(FreecamModule.blockAction())cir.setReturnValue(false);}
    @Inject(method="pick",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$pick(CallbackInfo ci){if(FreecamModule.clearPick())ci.cancel();}
}
