package dev.unknownnova.core.features.combined;

/** Preserve the world's day index for ordinary clocks; bounded phase fallback only at long overflow. */
public final class VisualClock {
    private VisualClock(){}
    public static long at(long dayTime,int phase){
        if(phase<0 || phase>=24000)throw new IllegalArgumentException("Visual phase");
        try{return Math.addExact(Math.subtractExact(dayTime,Math.floorMod(dayTime,24000L)),phase);}
        catch(ArithmeticException overflow){return phase;}
    }
}
