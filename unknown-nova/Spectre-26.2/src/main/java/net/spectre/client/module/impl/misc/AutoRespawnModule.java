/*
 * Adapted from Meteor Client's AutoRespawn (Copyright Meteor Development).
 * Optional tick delay adapted from LiquidBounce's ModuleAutoRespawn,
 * Copyright (c) 2015-2026 CCBlueX (GPL-3.0-or-later).
 * Distributed under GPL-3.0; see LICENSE_meteor and LICENSE_liquidbounce.
 */
package net.spectre.client.module.impl.misc;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.spectre.client.event.Stage;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.module.ClientModule;
import net.spectre.client.module.ModuleCategory;
import net.spectre.client.module.setting.NumberSetting;

@Environment(EnvType.CLIENT)
public final class AutoRespawnModule extends ClientModule {
   private final NumberSetting delay = this.addSetting("delay", new NumberSetting("Delay (ticks)", 0, 0, 20).step(1));
   private final RespawnCycle cycle = new RespawnCycle();

   public AutoRespawnModule() {
      super("auto-respawn", "Auto Respawn", "Automatically requests respawn after death, optionally delayed by up to 20 client ticks.", ModuleCategory.MISC);
   }

   @Override
   protected void onEnable() {
      cycle.reset();
      this.on(TickEvent.TYPE, Stage.POST, this::onTick);
   }

   @Override
   protected void onDisable() { cycle.reset(); }

   private void onTick(TickEvent event) {
      Minecraft client = Minecraft.getInstance();
      var player = client.player;
      var screen = client.gui.screen();
      boolean eligible = player != null && client.level != null && player.level() == client.level
            && client.getConnection() != null && screen instanceof DeathScreen && client.gui.overlay() == null
            && !client.isPaused() && client.isWindowActive() && !player.isSpectator();
      if (cycle.tick(player, client.level, screen instanceof DeathScreen ? screen : null,
            player != null && player.isDeadOrDying(), eligible, delay.getInt())) {
         // Marked sent before invoking vanilla: a persistent/reopened death screen
         // cannot issue another request for the same life. Do not close a replacement screen.
         player.respawn();
         if (client.gui.screen() == screen) client.gui.setScreen(null);
      }
   }
}
