/* Time presets adapted from LiquidBounce CustomAmbience.
 * Copyright (c) 2015 - 2026 CCBlueX. GPL-3.0-or-later; see LICENSE_liquidbounce. */
package net.spectre.client.module.impl.render;

/** Client clock projection only. Does not store, replace or restore a synchronized clock. */
public final class TimeChangerPolicy {
    private TimeChangerPolicy() { }
    public static long resolve(String mode, long original, long custom) {
        if (mode == null) return original;
        return switch (mode) {
            case "Custom" -> custom;
            case "Dawn" -> 23041L;
            case "Day" -> 1000L;
            case "Noon" -> 6000L;
            case "Dusk" -> 12610L;
            case "Night" -> 13000L;
            case "Midnight" -> 18000L;
            default -> original; // Server and unrecognized modes never replace live time.
        };
    }
}
