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
    /** Additive HUD selectors; broad original group settings remain an independent outer gate. */
    public static boolean hideDetail(boolean enabled,boolean world,boolean player,int mask,int surface){
        if(mask<0||mask>63||surface<0||surface>5)throw new IllegalArgumentException("HUD detail selector");
        return enabled && world && player && (mask&(1<<surface))!=0;
    }
    public static boolean hide(boolean enabled, boolean selected) { return enabled && selected; }
    /** Bounded RGB only: Vanilla glow has no donor fill/line alpha or shader-width backend. */
    public static int rgb(int red,int green,int blue){
        if(red<0||red>255||green<0||green>255||blue<0||blue>255)throw new IllegalArgumentException("RGB channel");
        return red<<16|green<<8|blue;
    }
    /** Pinned Meteor two-segment health/distance palette, with defined finite fallbacks. */
    public static int meteorGradient(double fraction){
        if(!Double.isFinite(fraction))throw new IllegalArgumentException("Finite gradient");
        double p=Math.clamp(fraction,0,1);
        return p<.5?rgb(255,(int)(255*p/.5),0):rgb(255-(int)(255*(p-.5)/.5),255,0);
    }
    public static int outlineHealth(float health,float maximum,boolean meteor,int fallback){
        if(!Float.isFinite(health)||!Float.isFinite(maximum)||maximum<=0)return fallback&0xffffff;
        float p=Math.clamp(health/maximum,0,1);
        return meteor?meteorGradient(p):rgb((int)(255*(1-p)),(int)(255*p),0);
    }
    public static int outlineDistance(double distance){
        if(!Double.isFinite(distance)||distance<0)throw new IllegalArgumentException("Camera distance");
        return meteorGradient(distance/60);
    }
    /** Meteor default entity-category colors, excluding unported friend/team/framework policy. */
    public static int outlineCategory(int category){
        return switch(category){case 0->0xffffff;case 1->0x19ff19;case 2->0x1919ff;case 3->0xff1919;case 4->0xff19ff;case 5->0xafafaf;default->throw new IllegalArgumentException("Entity category");};
    }
    /** No exclusions or target highlight may turn an absent/transparent Vanilla outline on. */
    public static int outlinePriority(int original,int base,int policy,boolean living,boolean hurt,boolean invisible,boolean friend,boolean target,int friendColor,int invisibleColor,int hurtColor,int targetColor){
        if(policy<0||policy>2)throw new IllegalArgumentException("Outline priority");
        if(original==0)return original;
        int rgb=target?targetColor:policy==2&&living&&hurt?hurtColor:policy==2&&living&&invisible?invisibleColor:policy!=0&&living&&friend?friendColor:base;
        return (original&0xff000000)|(rgb&0xffffff);
    }
}
