package dev.unknownnova.core.features.combined;

/** Preserve the world's day index for ordinary clocks; bounded phase fallback only at long overflow. */
public final class VisualClock {
    private VisualClock(){}
    public static long at(long dayTime,int phase){
        if(phase<0 || phase>=24000)throw new IllegalArgumentException("Visual phase");
        try{return Math.addExact(Math.subtractExact(dayTime,Math.floorMod(dayTime,24000L)),phase);}
        catch(ArithmeticException overflow){return phase;}
    }
    /** Legacy preserves day index. Pinned LB presets and Meteor signed absolute
     * time intentionally use their own day index, affecting visual lunar phase.
     * Server/no-change is exact, not an inferred phase or a saved old clock.
     */
    public static long select(long server,int phase,int mode,int preset,int absolute){
        if(phase<0 || phase>=24000 || mode<0 || mode>3 || preset<0 || preset>6
            || absolute< -2000000000 || absolute>2000000000)throw new IllegalArgumentException("Visual clock options");
        return switch(mode){
            case 0 -> at(server,phase);
            case 1 -> switch(preset){case 1->23041L;case 2->1000L;case 3->6000L;case 4->12610L;case 5->13000L;case 6->18000L;default->server;};
            case 2 -> absolute;
            default -> server;
        };
    }
    public static boolean overrides(int mode,int preset){
        if(mode<0 || mode>3 || preset<0 || preset>6)throw new IllegalArgumentException("Visual clock options");
        return mode!=3 && (mode!=1 || preset!=0);
    }
    public static int rgb(int red,int green,int blue){
        if(red<0 || red>255 || green<0 || green>255 || blue<0 || blue>255)throw new IllegalArgumentException("RGB channel");
        return red<<16 | green<<8 | blue;
    }
    public static float channel(int rgb,int component){
        if(rgb<0 || rgb>0xffffff || component<0 || component>2)throw new IllegalArgumentException("RGB component");
        return (rgb >>> (16-component*8) & 255)/255f;
    }

    /** Ordered finite range for render-time use. Independent saved endpoints are not rewritten.
     * A binary-exact minimum span prevents fog shader division by zero at equal endpoints. */
    public record FogRange(float start,float end) {public FogRange{if(!Float.isFinite(start)||!Float.isFinite(end)||start>=end)throw new IllegalArgumentException("Ordered finite fog span");}}
    public static FogRange fogRange(double first,double second,double min,double max){
        if(!Double.isFinite(first)||!Double.isFinite(second)||!Double.isFinite(min)||!Double.isFinite(max)||min< -16||max>4096||max-min<1d/1024||first<min||first>max||second<min||second>max)throw new IllegalArgumentException("Fog range bounds");
        double start=Math.min(first,second),end=Math.max(first,second);
        if(end-start<1d/1024){if(end-min>=1d/1024)start=end-1d/1024;else end=start+1d/1024;}
        float lo=(float)start,hi=(float)end;
        if(hi-lo<1f/1024){if(hi-min>=1d/1024)lo=hi-1f/1024;else hi=lo+1f/1024;}
        return new FogRange(lo,hi);
    }
    public static float opacity(int alpha){if(alpha<0||alpha>255)throw new IllegalArgumentException("Alpha channel");return alpha/255f;}

}
