// SPDX-License-Identifier: AGPL-3.0-only
package dev.unknownnova.fabric.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Adapted from Donut TimeChangerClientLevelAccessor (MIT). */
@Mixin(ClientLevel.class)
public interface VisualEnvironmentAccessor {
    @Invoker("addEnvironmentAttributeLayers")
    EnvironmentAttributeSystem.Builder nova$addLayers(EnvironmentAttributeSystem.Builder builder);
}
