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
    /** LiquidBounce's upward-only 0.1 per tick gamma ramp; target changes never overshoot. */
    public static float ramp(float previous,int brightness){
        if(brightness<1||brightness>15)throw new IllegalArgumentException("Brightness");
        if(!Float.isFinite(previous)||previous<0)previous=0;
        return previous<brightness?Math.min(brightness,previous+.1f):previous;
    }
    public static int luminance(int original,boolean enabled,int selectedLayer,int layer,int floor){
        if(floor<0||floor>15||selectedLayer<0||selectedLayer>1)throw new IllegalArgumentException("Light floor");
        return enabled&&selectedLayer==layer?Math.max(original,floor):original;
    }
    public static boolean hide(boolean enabled, boolean selected) { return enabled && selected; }
}
