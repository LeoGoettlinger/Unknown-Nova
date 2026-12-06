/* Visual precipitation adapted from LiquidBounce CustomAmbience.
 * Copyright (c) 2015 - 2026 CCBlueX. GPL-3.0-or-later; see LICENSE_liquidbounce. */
package net.spectre.client.module.impl.render;

/** Render extraction only; never a world-weather or gameplay predicate override. */
public final class PrecipitationPolicy {
    private PrecipitationPolicy() { }
    public static float intensity(String mode, float original, float strength, boolean hidden) {
        if (hidden || "Clear".equals(mode)) return 0;
        if (!forced(mode)) return original;
        return Float.isFinite(strength) ? Math.clamp(strength, 0, 1) : .7F;
    }
    public static boolean forced(String mode) { return "Rain".equals(mode) || "Snow".equals(mode); }
    public static <T> T type(String mode, T original, T rain, T snow) {
        if ("Rain".equals(mode)) return rain;
        if ("Snow".equals(mode)) return snow;
        return original;
    }
}
