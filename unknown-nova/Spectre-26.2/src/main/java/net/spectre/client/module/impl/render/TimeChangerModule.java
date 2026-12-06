/* LiquidBounce CustomAmbience time presets adapted into Nova's existing time-changer.
 * Copyright (c) 2015 - 2026 CCBlueX. GPL-3.0-or-later; see LICENSE_liquidbounce. */
package net.spectre.client.module.impl.render;

import net.minecraft.client.Minecraft;
import net.spectre.client.event.Stage;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.module.ClientModule;
import net.spectre.client.module.ModuleCategory;
import net.spectre.client.module.setting.ModeSetting;
import net.spectre.client.module.setting.NumberSetting;

public final class TimeChangerModule extends ClientModule {
    public static volatile TimeChangerModule active;
    private final NumberSetting time = addSetting("time", new NumberSetting("Time", 0, -20000, 20000).step(1));
    private final ModeSetting mode = addSetting("time-mode", new ModeSetting("Time mode", "Custom",
            "Custom", "Server", "Dawn", "Day", "Noon", "Dusk", "Night", "Midnight"));

    public TimeChangerModule() {
        super("time-changer", "Time Changer", "Local clock view: custom ticks, server time or fixed daylight presets. Does not change server time.", ModuleCategory.RENDER);
        time.visibleWhen(() -> mode.is("Custom"));
        time.onChange(TimeChangerModule::invalidate);
        mode.onChange(TimeChangerModule::invalidate);
    }
    @Override protected void onEnable() { active = this; on(TickEvent.TYPE, Stage.POST, e -> invalidate()); invalidate(); }
    @Override protected void onDisable() { if (active == this) active = null; invalidate(); }
    private static void invalidate() {
        var level = Minecraft.getInstance().level;
        if (level != null) level.environmentAttributes().invalidateTickCache();
    }
    /** Legacy custom accessor retained for addons; modes are resolved only by displayTime. */
    public long forcedDayTime() { return (long) time.get(); }
    public long displayTime(long original) { return TimeChangerPolicy.resolve(mode.get(), original, forcedDayTime()); }
}
