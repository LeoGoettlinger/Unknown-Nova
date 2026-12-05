/*
 * Jump mode adapted from Meteor Client's AntiVoid (Copyright Meteor Development).
 * Distributed under GPL-3.0; see LICENSE_meteor in the distributed resources.
 */
package net.spectre.client.module.impl.movement;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.spectre.client.event.Stage;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.module.ClientModule;
import net.spectre.client.module.ModuleCategory;
import net.spectre.client.module.impl.misc.FreecamModule;

@Environment(EnvType.CLIENT)
public final class AntiVoidModule extends ClientModule {
   public AntiVoidModule() {
      super("anti-void", "Anti Void", "Attempts a jump while falling near the bottom of the world; survival is not guaranteed.", ModuleCategory.MOVEMENT);
   }

   @Override
   public boolean persistEnabled() { return false; }

   @Override
   protected void onEnable() { this.on(TickEvent.TYPE, Stage.PRE, this::onTick); }

   private void onTick(TickEvent event) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player == null || mc.level == null || player.level() != mc.level || mc.gui.screen() != null
            || mc.gui.overlay() != null || mc.isPaused() || !mc.isWindowActive()
            || FreecamModule.active != null || FlyModule.active != null || !player.isAlive()
            || player.isPassenger() || player.isSpectator() || player.getAbilities().flying
            || player.isFallFlying() || player.onGround()) return;
      if (AntiVoidRange.shouldJump(player.getY(), mc.level.getMinY(), player.getDeltaMovement().y)) player.jumpFromGround();
   }
}
