/* Donut fullbright preset adapted from FullbrightController.
 * Copyright (c) 2026 Donut Client contributors. MIT; see LICENSE_donut. */
package net.spectre.client.module.impl.render;

import net.spectre.client.module.ClientModule;
import net.spectre.client.module.ModuleCategory;
import net.spectre.client.module.setting.ModeSetting;
import net.spectre.client.module.setting.NumberSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class FullbrightModule extends ClientModule {
   private final ModeSetting mode = this.addSetting("mode", new ModeSetting("Mode", "Custom", "Custom", "Donut"));
   private final NumberSetting gamma = this.addSetting("gamma", new NumberSetting("Gamma", 8.0F, 1.0F, 16.0F).step(0.5F));

   public FullbrightModule() {
      super("fullbright", "Fullbright", "Brighten the client lightmap without changing saved brightness or player effects.", ModuleCategory.RENDER);
      this.gamma.visibleWhen(() -> this.mode.is("Custom"));
   }

   public float gamma() {
      return FullbrightPolicy.gamma(this.mode.get(), this.gamma.get());
   }
}
