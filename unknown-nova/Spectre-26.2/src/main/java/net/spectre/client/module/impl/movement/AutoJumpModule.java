/* Parkour edge detection adapted from Meteor Client (Copyright Meteor Development).
 * Distributed under GPL-3.0; see LICENSE_meteor in the distributed resources. */
package net.spectre.client.module.impl.movement;

import net.spectre.client.event.Stage;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.module.ClientModule;
import net.spectre.client.module.ModuleCategory;
import net.spectre.client.module.impl.misc.FreecamModule;
import net.spectre.client.module.setting.ModeSetting;
import net.spectre.client.module.setting.NumberSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;

@Environment(EnvType.CLIENT)
public final class AutoJumpModule extends ClientModule {
   private final ModeSetting mode = this.addSetting("mode", new ModeSetting("Mode", "Jump", "Jump", "LowHop"));
   private final ModeSetting jumpIf = this.addSetting("jump-if", new ModeSetting("Jump If", "Always", "Sprinting", "Walking", "Always", "At Edge"));
   private final NumberSetting velocityHeight = this.addSetting("velocity-height", new NumberSetting("Velocity Height", 0.25F, 0.0F, 2.0F).step(0.05F));

   private final NumberSetting edgeDistance = this.addSetting("edge-distance", new NumberSetting("Edge Distance", 0.001F, 0.001F, 0.1F).step(0.001F));

   public AutoJumpModule() {
      super("auto-jump", "Auto Jump", "Automatically jumps, including at block edges.", ModuleCategory.MOVEMENT);
      this.edgeDistance.visibleWhen(() -> this.jumpIf.is("At Edge"));
   }

   @Override
   protected void onEnable() {
      this.on(TickEvent.TYPE, Stage.PRE, this::onPreTick);
   }

   private void onPreTick(TickEvent event) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         if (player.onGround() && !player.isShiftKeyDown() && this.shouldJump(player)) {
            if (this.mode.is("Jump")) {
               player.jumpFromGround();
            } else {
               Vec3 velocity = player.getDeltaMovement();
               player.setDeltaMovement(velocity.x, this.velocityHeight.get(), velocity.z);
            }
         }
      }
   }

   private boolean atEdge(LocalPlayer player) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null || mc.gui.screen() != null || FreecamModule.active != null
            || mc.options.keyJump.isDown() || mc.options.keyShift.isDown()) return false;
      AABB box = player.getBoundingBox().move(0, -0.5, 0).inflate(-this.edgeDistance.get(), 0, -this.edgeDistance.get());
      return !mc.level.getBlockCollisions(player, box).iterator().hasNext();
   }

   private boolean shouldJump(LocalPlayer player) {
      boolean moving = player.zza != 0.0F || player.xxa != 0.0F;
      String var3 = this.jumpIf.get();

      return switch (var3) {
         case "Sprinting" -> player.isSprinting() && moving;
         case "Walking" -> moving;
         case "At Edge" -> this.atEdge(player);
         default -> true;
      };
   }
}
