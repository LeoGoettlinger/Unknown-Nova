/*
 * Jump, swing and client-spin actions adapted from Meteor Client's AntiAFK.
 * Copyright Meteor Development. Distributed under GPL-3.0;
 * see LICENSE_meteor in the distributed resources.
 */
package net.spectre.client.module.impl.misc;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.spectre.client.event.Stage;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.module.ClientModule;
import net.spectre.client.module.ModuleCategory;
import net.spectre.client.module.impl.movement.FlyModule;
import net.spectre.client.module.setting.BooleanSetting;
import net.spectre.client.module.setting.NumberSetting;

@Environment(EnvType.CLIENT)
public final class AntiAfkModule extends ClientModule {
   private final BooleanSetting jump = this.addSetting("jump", new BooleanSetting("Jump", true));
   private final BooleanSetting swing = this.addSetting("swing", new BooleanSetting("Swing", false));
   private final NumberSetting interval = this.addSetting("interval", new NumberSetting("Interval (seconds)", 30, 5, 300).step(1));
   private final BooleanSetting spin = this.addSetting("spin", new BooleanSetting("Spin (client)", false));
   private final NumberSetting spinSpeed = this.addSetting("spin-speed", new NumberSetting("Spin speed (degrees/tick)", 7, -30, 30).step(1));
   private final AntiAfkCycle cycle = new AntiAfkCycle();
   private ClientLevel lastLevel;
   private LocalPlayer lastPlayer;

   public AntiAfkModule() {
      super("anti-afk", "Anti AFK", "Periodic jump/swing and optional client spin; does not guarantee an AFK bypass.", ModuleCategory.MISC);
      spinSpeed.visibleWhen(spin::get);
      interval.onChange(this::resetTimer);
   }

   @Override
   public boolean persistEnabled() { return false; }

   @Override
   protected void onEnable() {
      lastPlayer = null;
      lastLevel = null;
      resetTimer();
      this.on(TickEvent.TYPE, Stage.PRE, this::onTick);
   }

   @Override
   protected void onDisable() { lastPlayer = null; lastLevel = null; resetTimer(); }

   private void resetTimer() { cycle.reset(interval.getInt()); }

   private void onTick(TickEvent event) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player != lastPlayer || mc.level != lastLevel) {
         lastPlayer = player;
         lastLevel = mc.level;
         resetTimer();
      }
      if (player == null || mc.level == null || mc.gui.screen() != null || mc.gui.overlay() != null
            || mc.isPaused() || !mc.isWindowActive() || FreecamModule.active != null || FlyModule.active != null
            || mc.options.keyAttack.isDown() || mc.options.keyUse.isDown()
            || player.isPassenger() || !player.isAlive() || player.isUsingItem() || player.isSpectator()
            || player.getAbilities().flying || player.isFallFlying()) {
         resetTimer();
         return;
      }
      // Always step from the current yaw: never restore a cached pre-user angle.
      // Do not wrap just this field at +/-180: vanilla interpolates previous yaw.
      if (spin.get() && Float.isFinite(player.getYRot())) player.setYRot(player.getYRot() + spinSpeed.get());
      if (!cycle.tick()) return;
      if (jump.get() && player.onGround() && !player.isShiftKeyDown()) player.jumpFromGround();
      if (swing.get()) player.swing(InteractionHand.MAIN_HAND);
   }
}
