/*
 * Velocity mode adapted from Meteor Client's FastClimb (Copyright Meteor Development).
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
import net.spectre.client.module.impl.misc.FreecamModule;
import net.spectre.client.module.setting.NumberSetting;

@Environment(EnvType.CLIENT)
public final class FastClimbModule extends ClientModule {
   private final NumberSetting speed = this.addSetting("climb-speed", new NumberSetting("Climb Speed", 0.2872F, 0.0F, 2.0F).step(0.0001F));

   public FastClimbModule() {
      super("fast-climb", "Fast Climb", "Climb ladders, vines and walkable powder snow faster.", ModuleCategory.MOVEMENT);
   }

   @Override
   public boolean persistEnabled() { return false; }

   @Override
   protected void onEnable() { this.on(TickEvent.TYPE, Stage.POST, this::onTick); }

   private void onTick(TickEvent event) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player == null || mc.level == null || mc.gui.screen() != null || FreecamModule.active != null || player.isPassenger() || player.isShiftKeyDown()) return;
      // Spider also modifies vertical speed on walls. Leave it in charge when both are active.
      SpiderModule spider = ModuleRegistry.get(SpiderModule.class);
      if (spider != null && spider.isEnabled() && player.horizontalCollision) return;
      if (!player.horizontalCollision && !mc.options.keyJump.isDown()) return;
      boolean climbable = player.onClimbable() || (player.getInBlockState().is(Blocks.POWDER_SNOW) && PowderSnowBlock.canEntityWalkOnPowderSnow(player));
      if (climbable) {
         Vec3 velocity = player.getDeltaMovement();
         player.setDeltaMovement(velocity.x, speed.get(), velocity.z);
      }
   }
}
