/*
 * Adapted from Meteor Client's AutoRespawn (Copyright Meteor Development),
 * distributed under GPL-3.0. See LICENSE_meteor in the distributed resources.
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

@Environment(EnvType.CLIENT)
public final class AutoRespawnModule extends ClientModule {
   public AutoRespawnModule() {
      super("auto-respawn", "Auto Respawn", "Automatically respawns after death.", ModuleCategory.MISC);
   }

   @Override
   protected void onEnable() {
      this.on(TickEvent.TYPE, Stage.POST, this::onTick);
   }

   private void onTick(TickEvent event) {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && client.gui.screen() instanceof DeathScreen) {
         client.player.respawn();
         client.gui.setScreen(null);
      }
   }
}
