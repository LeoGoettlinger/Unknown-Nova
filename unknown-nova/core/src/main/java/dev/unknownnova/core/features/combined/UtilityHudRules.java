package dev.unknownnova.core.features.combined;

import java.util.*;
import java.util.function.LongSupplier;

/** Original passive utility policies. No gameplay writes, identities, network or wall-clock time. */
public final class UtilityHudRules {
    private UtilityHudRules(){}
    public record Inventory(int occupied,int free,long items){}
    public static Inventory inventory(List<Integer> counts){
        if(counts==null || counts.size()!=36)throw new IllegalArgumentException("Exactly36 own inventory slots required");
        int occupied=0;long total=0;
        for(Integer count:counts){if(count==null || count<0)throw new IllegalArgumentException("Invalid stack count");if(count>0)occupied++;total+=count;}
        return new Inventory(occupied,36-occupied,total);
    }
    /** Current Vanilla key-mapping states, not hardware events or keylogging. */
    public static List<String> keys(int mask){
        if(mask<0 || mask>127)throw new IllegalArgumentException("Invalid movement keys");
        return List.of("W "+bit(mask,0)+" · A "+bit(mask,1)+" · S "+bit(mask,2)+" · D "+bit(mask,3),
            "Sprung "+bit(mask,4)+" · Ducken "+bit(mask,5)+" · Sprint "+bit(mask,6));
    }
    private static String bit(int mask,int index){return (mask&(1<<index))==0?"–":"●";}
    public static String worldClock(long ticks){long clock=(Math.floorMod(ticks,24000L)+6000)%24000;return String.format(Locale.ROOT,"%02d:%02d",clock/1000,clock%1000*60/1000);}
    public static String fps(int value){return value<0?"FPS: nicht verfügbar":"FPS: "+value;}
    public static String latency(Integer value){return value==null || value<0?"Latenz: unbekannt":"Latenz: "+value+" ms";}
    public static String duration(long seconds){if(seconds<0)throw new IllegalArgumentException("Negative elapsed time");return String.format(Locale.ROOT,"%02d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60);}
    /** Thread-owned sampled eligible intervals, monotonic nanoTime wrap safe. No persisted history. */
    public static final class Elapsed {
        private final Thread owner=Thread.currentThread();private final LongSupplier clock;
        private long last,nanos;private boolean previous,initialized;
        public Elapsed(){this(System::nanoTime);}
        public Elapsed(LongSupplier clock){this.clock=Objects.requireNonNull(clock);}
        private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Wrong client thread");}
        public void reset(){check();last=clock.getAsLong();nanos=0;previous=false;initialized=true;}
        public void tick(boolean eligible){
            check();long now=clock.getAsLong();if(!initialized){last=now;initialized=true;}
            long delta=now-last;if(delta>0){last=now;if(previous && eligible)nanos=nanos>Long.MAX_VALUE-delta?Long.MAX_VALUE:nanos+delta;}
            previous=eligible;
        }
        public long seconds(){check();return nanos/1000000000L;}
    }
}
