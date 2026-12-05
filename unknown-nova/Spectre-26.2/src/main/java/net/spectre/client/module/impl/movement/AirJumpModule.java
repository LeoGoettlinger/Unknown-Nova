/*
 * Adapted from Meteor Client's AirJump (Copyright Meteor Development).
 * Distributed under GPL-3.0; see LICENSE_meteor in the distributed resources.
 */
package net.spectre.client.module.impl.movement;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import net.spectre.client.event.Stage;
import net.spectre.client.event.impl.KeyInputEvent;
import net.spectre.client.event.impl.MouseInputEvent;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.module.ClientModule;
import net.spectre.client.module.ModuleCategory;
import net.spectre.client.module.impl.misc.FreecamModule;
import net.spectre.client.module.setting.BooleanSetting;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public final class AirJumpModule extends ClientModule {
   private final BooleanSetting maintainLevel = this.addSetting("maintain-level", new BooleanSetting("Maintain Level", false));
   private LocalPlayer trackedPlayer;
   private int level;

   public AirJumpModule() {
      super("air-jump", "Air Jump", "Jump in mid-air; optionally maintain your height while holding jump.", ModuleCategory.MOVEMENT);
   }

   @Override
   public boolean persistEnabled() { return false; }

   @Override
   protected void onEnable() {
      trackedPlayer = null;
      this.on(KeyInputEvent.TYPE, this::onKey);
      this.on(MouseInputEvent.TYPE, this::onMouse);
      this.on(TickEvent.TYPE, Stage.PRE, this::onTick);
   }

   @Override
   protected void onDisable() { trackedPlayer = null; }

   private LocalPlayer player(Minecraft mc) {
      LocalPlayer player = mc.player;
      if (player != trackedPlayer) {
         trackedPlayer = player;
         if (player != null) level = player.blockPosition().getY();
      }
      return player;
   }

   private boolean canJump(Minecraft mc, LocalPlayer player) {
      return player != null && mc.level != null && mc.gui.screen() == null && FreecamModule.active == null && !player.onGround();
   }

   private void onKey(KeyInputEvent event) {
      if (event.action != GLFW.GLFW_PRESS || event.key == GLFW.GLFW_KEY_UNKNOWN) return;
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = player(mc);
      if (!canJump(mc, player)) return;
      KeyEvent key = new KeyEvent(event.key, event.scancode, event.mods);
      handlePress(player, mc.options.keyJump.matches(key), mc.options.keyShift.matches(key));
   }

   private void onMouse(MouseInputEvent event) {
      if (event.action != GLFW.GLFW_PRESS) return;
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = player(mc);
      if (!canJump(mc, player)) return;
      MouseButtonEvent click = new MouseButtonEvent(0.0, 0.0, new MouseButtonInfo(event.button, event.mods));
      handlePress(player, mc.options.keyJump.matchesMouse(click), mc.options.keyShift.matchesMouse(click));
   }

   private void handlePress(LocalPlayer player, boolean jump, boolean sneak) {
      if (jump) {
         level = player.blockPosition().getY();
         player.jumpFromGround();
      } else if (sneak) {
         level--;
      }
   }

   private void onTick(TickEvent event) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = player(mc);
      if (player == null) return;
      if (player.onGround()) {
         level = player.blockPosition().getY();
      } else if (canJump(mc, player) && maintainLevel.get() && mc.options.keyJump.isDown()
            && player.blockPosition().getY() == level) {
         player.jumpFromGround();
      }
   }
}
