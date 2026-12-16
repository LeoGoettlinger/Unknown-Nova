package dev.unknownnova.fabric;

import dev.unknownnova.core.features.timers.CountdownTimers;
import dev.unknownnova.core.features.timers.ProgressTimerModule;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Own HUD; inherits vanilla hidden-HUD condition (F1), never changes gameplay/server time. */
final class TimerHud {
    private TimerHud() {}
    static void register(ProgressTimerModule module) {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("unknown-nova", "progress-timers"), (graphics, delta) -> {
            var client = Minecraft.getInstance();
            if (!module.active() || client.level == null || client.player == null) return;
            for (int i = 0; i < CountdownTimers.COUNT; i++) {
                int y = 8 + i * 26;
                graphics.fill(8, y, 154, y + 23, 0xce181b28);
                graphics.text(client.font, "Timer " + (i + 1) + "  " + module.timers().formatted(i), 12, y + 3, 0xfff5d7eb);
                graphics.fill(12, y + 17, 150, y + 20, 0xff37394b);
                graphics.fill(12, y + 17, 12 + (int)(138 * module.timers().fraction(i)), y + 20, 0xffe879b9);
            }
        });
    }
}
