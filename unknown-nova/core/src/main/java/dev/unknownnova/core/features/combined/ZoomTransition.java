package dev.unknownnova.core.features.combined;

import java.util.Objects;
import java.util.function.LongSupplier;

/** Render-sampled monotonic smoothstep zoom factor; release/context loss is immediate.
 * Never changes camera options, mouse sensitivity, input state or world state.
 */
public final class ZoomTransition {
    private final LongSupplier nanos;
    private double value=1,from=1,target=1;
    private long last,started;
    private int duration;
    private boolean active;
    public ZoomTransition(){this(System::nanoTime);}
    public ZoomTransition(LongSupplier nanos){this.nanos=Objects.requireNonNull(nanos);}
    public void reset(){active=false;value=from=target=1;duration=0;}
    public double sample(boolean eligible,double factor,int millis){
        if(!Double.isFinite(factor) || factor<1 || factor>16 || millis<0 || millis>1000)throw new IllegalArgumentException("Zoom transition bounds");
        if(!eligible){reset();return 1;}
        long now=nanos.getAsLong();
        if(!active){active=true;last=started=now;from=value=1;target=factor;duration=millis;}
        else{
            // Backwards injected clock cannot move a transition backwards.
            if(now<last)now=last;last=now;
            value=at(now);
            if(target!=factor || duration!=millis){from=value;target=factor;started=now;duration=millis;}
        }
        value=at(now);return value;
    }
    private double at(long now){
        if(duration==0)return target;
        // Difference is at most 1s while interpolating; clamp large/overflowed gaps to complete.
        long delta=now-started;
        double t=delta<0?1:Math.min(1,delta/(duration*1_000_000d));
        double ease=t*t*(3-2*t);
        return Math.max(1,Math.min(16,from+(target-from)*ease));
    }
}
