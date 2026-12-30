package dev.unknownnova.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.unknownnova.fabric.SprintModule;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

/** STOP before the real attack packet; optional START only after the original
 * action and fresh context validation. The finally block also handles exceptions. */
@Mixin(MultiPlayerGameMode.class)
abstract class SprintActionMixin {
    @WrapMethod(method="attack",require=1)
    private void nova$attack(Player player,Entity entity,Operation<Void> original){
        boolean stopped=SprintModule.beforeAttack(player);
        try{original.call(player,entity);}finally{SprintModule.afterAttack(player,stopped);}
    }
}
