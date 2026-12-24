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
    public record InventorySplit(Inventory hotbar,Inventory main){}
    public static InventorySplit splitInventory(List<Integer> counts){
        inventory(counts); // Validate all36 once; split the copied observations, never re-read game slots.
        return new InventorySplit(range(counts,0,9),range(counts,9,36));
    }
    private static Inventory range(List<Integer> counts,int start,int end){int occupied=0;long items=0;for(int i=start;i<end;i++){int count=counts.get(i);if(count>0)occupied++;items+=count;}return new Inventory(occupied,end-start-occupied,items);}
    public static String movementState(boolean sprinting,boolean crouching,boolean grounded){return "Spieler: Sprint "+yes(sprinting)+" · Ducken "+yes(crouching)+" · Boden "+yes(grounded);}
    private static String yes(boolean value){return value?"ja":"nein";}
    public static boolean timerEligible(boolean paused,boolean screen,boolean focused,boolean countMenus,boolean onlyFocused){return !paused && (countMenus || !screen) && (!onlyFocused || focused);}
    public record Cycle(long day,int tick,String phase){}
    /** Deliberately nominal bins, not actual sunlight, weather, sleep eligibility or fixed-dimension time. */
    public static Cycle cycle(long ticks){int tick=(int)Math.floorMod(ticks,24000L);return new Cycle(Math.floorDiv(ticks,24000L),tick,tick<12000?"Tag":tick<13000?"Abend":tick<23000?"Nacht":"Morgen");}
    public static boolean latencyWarning(Integer latency,int threshold){
        if(threshold<0 || threshold>5000)throw new IllegalArgumentException("Latency warning threshold");
        return threshold>0 && latency!=null && latency>=threshold;
    }
    public record FpsStats(int observations,int valid,int minimum,double mean,int maximum){}
    /** Bounded latest60 tick-reports, not measured frame durations/1% lows. Unknowns age old reports. */
    public static final class FpsReports {
        public static final int LIMIT=60;
        private final Thread owner=Thread.currentThread();private final int[] reports=new int[LIMIT];private int size,next;
        private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Wrong client thread");}
        public void clear(){check();Arrays.fill(reports,-1);size=next=0;}
        public void add(int report){check();reports[next]=report<0?-1:report;next=(next+1)%LIMIT;size=Math.min(LIMIT,size+1);}
        public Optional<FpsStats> stats(){
            check();int count=0,min=Integer.MAX_VALUE,max=0;long sum=0;
            for(int i=0;i<size;i++)if(reports[i]>=0){int value=reports[i];count++;sum+=value;min=Math.min(min,value);max=Math.max(max,value);}
            return count==0?Optional.empty():Optional.of(new FpsStats(size,count,min,sum/(double)count,max));
        }
        public int observations(){check();return size;}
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
