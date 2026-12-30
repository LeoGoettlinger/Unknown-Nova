package dev.unknownnova.fabric.mixin;
import dev.unknownnova.fabric.NovaRendering;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Required target-specific Vanilla totem image boundary, never actual pop handling. */
@Mixin(net.minecraft.client.renderer.GameRenderer.class)
abstract class ComfortActivationMixin {
    @Inject(method="displayItemActivation",at=@At("HEAD"),cancellable=true,require=1)
    private void nova$totem(ItemStack item,CallbackInfo ci){if(item.is(Items.TOTEM_OF_UNDYING) && NovaRendering.suppressRenderEffect(1,true))ci.cancel();}
}
