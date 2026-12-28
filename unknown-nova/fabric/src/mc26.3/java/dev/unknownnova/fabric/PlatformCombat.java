package dev.unknownnova.fabric;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
/** Vanilla swing semantics for this target; no duplicate attack/use or permission bypass. */
final class PlatformCombat {
    private PlatformCombat(){}
    static boolean predictedSwing(InteractionResult result){return result instanceof InteractionResult.Success success&&success.swingSource()==InteractionResult.SwingSource.PREDICTED;}
    static void interactSwing(LocalPlayer player){player.swing(InteractionHand.MAIN_HAND,player.getMainHandItem().getInteractAnimation(),false);}
    static void attackSwing(LocalPlayer player){
        player.swing(InteractionHand.MAIN_HAND,player.getMainHandItem().getAttackAnimation(),false);
        // 26.3 separates the ordinary Vanilla punch notification from local animation.
        player.connection.send(net.minecraft.network.protocol.game.ServerboundPunchPacket.INSTANCE);
    }
}
