package dev.unknownnova.fabric;

import net.minecraft.world.entity.Entity;

/** Narrow read-only mixin bridge, not a second module registry. */
public final class NovaRendering {
    private NovaRendering() {}
    public static boolean suppressHurt(){return ViewModules.suppressMotion(true);}
    public static boolean suppressBob(){return ViewModules.suppressMotion(false);}
    public static float fov(float vanilla) { return ViewModules.fov(vanilla); }
    public static float gamma(float vanilla) { return VisualModules.gamma(vanilla); }
    public static boolean outline(Entity entity) { return UtilityModules.shouldOutline(entity); }
}
