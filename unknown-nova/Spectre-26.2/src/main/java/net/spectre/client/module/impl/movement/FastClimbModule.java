/*
 * Velocity and timer modes adapted from Meteor Client's FastClimb (Copyright Meteor Development).
 * Distributed under GPL-3.0; see LICENSE_meteor in the distributed resources.
 */
package net.spectre.client.module.impl.movement;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.phys.Vec3;
import net.spectre.client.event.Stage;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.module.ClientModule;
import net.spectre.client.module.ModuleCategory;
import net.spectre.client.module.ModuleRegistry;
import net.spectre.client.module.setting.BooleanSetting;
import net.spectre.client.module.setting.NumberSetting;

@Environment(EnvType.CLIENT)
public final class FastClimbModule extends ClientModule {
   public static volatile FastClimbModule active;
   private final BooleanSetting timerMode = this.addSetting("timer-mode", new BooleanSetting("Timer Mode", false));
   private final NumberSetting timer = this.addSetting("timer", new NumberSetting("Timer", 1.436F, 1.0F, 5.0F).step(0.001F));
   private final NumberSetting speed = this.addSetting("climb-speed", new NumberSetting("Climb Speed", 0.2872F, 0.0F, 2.0F).step(0.0001F));

   public FastClimbModule() {
      super("fast-climb", "Fast Climb", "Climb ladders, vines and walkable powder snow using velocity or a client timer.", ModuleCategory.MOVEMENT);
      speed.visibleWhen(() -> !timerMode.get());
      timer.visibleWhen(timerMode::get);
   }

   @Override
   public boolean persistEnabled() { return false; }

   @Override
   protected void onEnable() { active = this; this.on(TickEvent.TYPE, Stage.POST, this::onTick); }

   @Override
   protected void onDisable() { if (active == this) active = null; }

   boolean usesTimer(Minecraft mc, LocalPlayer player) { return isEnabled() && timerMode.get() && climbing(mc, player); }

   float timerValue() { return timer.get(); }

   private void onTick(TickEvent event) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (!timerMode.get() && climbing(mc, player)) {
         Vec3 velocity = player.getDeltaMovement();
         player.setDeltaMovement(velocity.x, speed.get(), velocity.z);
      }
   }

   private boolean climbing(Minecraft mc, LocalPlayer player) {
      if (!MovementTimer.canUpdate(mc, player) || player.isShiftKeyDown() || mc.options.keyShift.isDown()) return false;
      // Spider keeps ownership of wall-climbing, in either Fast Climb mode.
      SpiderModule spider = ModuleRegistry.get(SpiderModule.class);
      if (spider != null && spider.isEnabled() && player.horizontalCollision) return false;
      if (!player.horizontalCollision && !mc.options.keyJump.isDown()) return false;
      return player.onClimbable() || (player.getInBlockState().is(Blocks.POWDER_SNOW) && PowderSnowBlock.canEntityWalkOnPowderSnow(player));
   }
}
