package dev.unknownnova.core.features.combined;

/** Read-only render decisions. No options, effects, world time, inventory or server mutations. */
public final class VisualRules {
    private VisualRules() {}
    public static float gamma(float vanilla, boolean enabled, double requested) {
        if (!enabled) return vanilla;
        if (!Double.isFinite(requested) || requested < 1 || requested > 1000)
            throw new IllegalArgumentException("Invalid visual gamma");
        // Never darken an already brighter value supplied by vanilla or another mod.
        return Math.max(Float.isFinite(vanilla) ? vanilla : 1f, (float)requested);
    }
    public static boolean hide(boolean enabled, boolean selected) { return enabled && selected; }
}
