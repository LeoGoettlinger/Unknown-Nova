/* Donut fullbright preset adapted from FullbrightController.
 * Copyright (c) 2026 Donut Client contributors. MIT; see LICENSE_donut. */
package net.spectre.client.module.impl.render;

/** Lightmap-only selection; never writes the saved brightness or player effects. */
public final class FullbrightPolicy {
    private FullbrightPolicy() { }
    public static float gamma(String mode, float custom) {
        if ("Donut".equals(mode)) return 1000.0F;
        return Float.isFinite(custom) ? Math.clamp(custom, 1.0F, 16.0F) : 8.0F;
    }
    /** Force a final vanilla upload after the last projected extraction, too. */
    public static boolean needsUpdate(boolean projected, boolean previouslyProjected) {
        return projected || previouslyProjected;
    }
}
