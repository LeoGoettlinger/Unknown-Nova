package dev.unknownnova.fabric.mixin;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.*;
/** Required Donut combat bridge (MIT); no optional injection fallback. */
@Mixin(ClientLevel.class)
public interface CombatPredictionAccessor {
    @Invoker("getBlockStatePredictionHandler") BlockStatePredictionHandler nova$predictionHandler();
}
