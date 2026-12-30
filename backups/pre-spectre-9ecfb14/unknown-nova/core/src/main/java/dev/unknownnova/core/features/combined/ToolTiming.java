package dev.unknownnova.core.features.combined;

import java.util.Objects;

/** Per-block observed-tick delay and quiet return cooldown. Repeated render/input
 * calls in a single tick cannot consume time. Any context interruption resets entry. */
public final class ToolTiming {
    private Object target;
    private long started,lastActivity=Long.MIN_VALUE,last=Long.MIN_VALUE;
    public boolean ready(Object block,long tick,int delay){
        if(delay<0||delay>100)throw new IllegalArgumentException("Tool switch delay");
        if(block==null){interrupt();return false;}
        if(last!=Long.MIN_VALUE && tick<last)interrupt();
        last=tick;
        if(!Objects.equals(target,block)){target=block;started=tick;}
        return tick-started>=delay;
    }
    public void active(long tick){lastActivity=tick;}
    public boolean returnReady(long tick,int delay){
        if(delay<0||delay>100)throw new IllegalArgumentException("Tool return delay");
        return lastActivity==Long.MIN_VALUE || tick<lastActivity || tick-lastActivity>=delay;
    }
    public void interrupt(){target=null;started=0;last=Long.MIN_VALUE;}
    public void reset(){interrupt();lastActivity=Long.MIN_VALUE;}
}
