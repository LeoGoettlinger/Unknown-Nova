/*
 * Jump and swing actions inspired by Meteor Client's AntiAFK.
 * Copyright Meteor Development. Distributed under GPL-3.0;
 * see LICENSE_meteor in the distributed resources.
 */
package net.spectre.client.module.impl.misc;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.spectre.client.event.Stage;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.module.ClientModule;
import net.spectre.client.module.ModuleCategory;
import net.spectre.client.module.setting.BooleanSetting;
import net.spectre.client.module.setting.NumberSetting;

@Environment(EnvType.CLIENT)
public final class AntiAfkModule extends ClientModule {
   private final BooleanSetting jump = this.addSetting("jump", new BooleanSetting("Jump", true));
   private final BooleanSetting swing = this.addSetting("swing", new BooleanSetting("Swing", false));
   private final NumberSetting interval = this.addSetting("interval", new NumberSetting("Interval (seconds)", 30, 5, 300).step(1));
   private int ticksLeft;
   private LocalPlayer lastPlayer;

   public AntiAfkModule() {
      super("anti-afk", "Anti AFK", "Periodically jumps or swings while in game; does not guarantee an AFK bypass.", ModuleCategory.MISC);
   }

   @Override
   public boolean persistEnabled() { return false; }

   @Override
   protected void onEnable() {
      lastPlayer = null;
      resetTimer();
      this.on(TickEvent.TYPE, Stage.PRE, this::onTick);
   }

   @Override
   protected void onDisable() { lastPlayer = null; }

   private void resetTimer() { ticksLeft = interval.getInt() * 20; }

   private void onTick(TickEvent event) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player != lastPlayer) {
         lastPlayer = player;
         resetTimer();
      }
      if (player == null || mc.level == null || mc.gui.screen() != null || FreecamModule.active != null
            || player.isPassenger() || !player.isAlive() || player.isUsingItem()) {
         resetTimer();
         return;
      }
      if (--ticksLeft > 0) return;
      resetTimer();
      if (jump.get() && player.onGround() && !player.isShiftKeyDown()) player.jumpFromGround();
      if (swing.get()) player.swing(InteractionHand.MAIN_HAND);
   }
}
