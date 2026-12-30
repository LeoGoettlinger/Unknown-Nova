package dev.unknownnova.fabric.mixin;

import dev.unknownnova.fabric.AnchorMacroModule;
import dev.unknownnova.fabric.FreecamModule;
import dev.unknownnova.fabric.TriggerbotModule;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** Actual Vanilla use/manual-attack entrypoints; no injected key simulation. */
@Mixin(Minecraft.class)
abstract class CombatActionsMixin {
    @Inject(method="startUseItem",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$anchorUse(CallbackInfo ci){if(!FreecamModule.active()&&AnchorMacroModule.consumeUse((Minecraft)(Object)this))ci.cancel();}
    @Inject(method="startAttack",at=@At("HEAD"),require=1)
    private void nova$manualAttack(CallbackInfoReturnable<Boolean> cir){if(!FreecamModule.active())TriggerbotModule.noteManualAttack();}
}
