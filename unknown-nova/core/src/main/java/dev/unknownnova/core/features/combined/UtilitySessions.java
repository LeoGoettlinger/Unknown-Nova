package dev.unknownnova.core.features.combined;

import java.util.*;

/** Bounded local utility arithmetic and RAM summaries. No game, IO, identity or wall clock. */
public final class UtilitySessions {
    private UtilitySessions(){}
    private static long inc(long n){return n==Long.MAX_VALUE?n:n+1;}
    public static List<String> stacks(List<Integer> counts){
        var totals=UtilityHudRules.inventory(counts);var histogram=new TreeMap<Integer,Integer>();
        for(int count:counts)if(count>0)histogram.merge(count,1,Integer::sum);
        var lines=new ArrayList<String>();lines.add("Stapelverteilung · eigene36 Slots · ohne Nebenhand/Rüstung/Container");
        lines.add(totals.occupied()+" belegt · "+totals.free()+" frei · "+totals.items()+" Items");
        if(histogram.isEmpty())lines.add("Keine belegten Stapel");
        else{lines.add(String.format(Locale.ROOT,"Kleinster %d · größter %d · Mittel %.3f Items je belegtem Slot",histogram.firstKey(),histogram.lastKey(),(double)totals.items()/totals.occupied()));for(var e:histogram.entrySet())lines.add(e.getKey()+" Items pro Stapel: "+e.getValue()+" Slots");}
        lines.add("Nur beobachtete Mengen, keine Itemtypen/Komponenten oder freie Stapelkapazität");return List.copyOf(lines);
    }
    /** Seven aggregate mapping-state counters only. No event/chord sequence or physical-key claims. */
    public static final class Keys {
        private final Thread owner=Thread.currentThread();private final long[] held=new long[7];
        private long ticks,any,opposed,windows,gaps;private int simultaneous;private boolean eligible;
        private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Utility keys owner thread");}
        public void clear(){check();Arrays.fill(held,0);ticks=any=opposed=windows=gaps=0;simultaneous=0;eligible=false;}
        public void gap(){check();if(eligible)gaps=inc(gaps);eligible=false;}
        public void observe(int mask){
            check();if(mask<0||mask>127)throw new IllegalArgumentException("Movement mapping mask");
            if(!eligible)windows=inc(windows);eligible=true;ticks=inc(ticks);if(mask!=0)any=inc(any);
            for(int i=0;i<7;i++)if((mask&(1<<i))!=0)held[i]=inc(held[i]);
            if((mask&5)==5 || (mask&10)==10)opposed=inc(opposed);simultaneous=Math.max(simultaneous,Integer.bitCount(mask));
        }
        public long ticks(){check();return ticks;}public long held(int index){check();if(index<0||index>=7)throw new IllegalArgumentException("Mapping index");return held[index];}
        public List<String> lines(){check();var lines=new ArrayList<String>();lines.add("Berechtigte Tickbeobachtungen "+ticks+" · mit Mapping "+any);lines.add("Fenster "+windows+" · Unterbrechungen "+gaps+" · max. gleichzeitig "+simultaneous);String[] labels={"Vorwärts","Links","Rückwärts","Rechts","Sprung","Ducken","Sprint"};for(int i=0;i<7;i++)lines.add(labels[i]+": "+held[i]+" beobachtete Halteticks");lines.add("Gegenläufige Richtungszustände: "+opposed+" Ticks");lines.add("GUI/Fokus/Pause unterbrechen · keine Tastendrücke, Hardwareereignisse, CPS oder Eingabefolge");return List.copyOf(lines);}
    }
    /** Last60 received tick reports; unknown entries age out valid ones. Not independent samples. */
    public static final class Reports {
        public static final int LIMIT=60;
        private final Thread owner=Thread.currentThread();private final int[] values=new int[LIMIT];private int size,next;
        private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Utility reports owner thread");}
        public void clear(){check();Arrays.fill(values,-1);size=next=0;}
        public void add(Integer value){check();values[next]=value==null||value<0?-1:value;next=(next+1)%LIMIT;size=Math.min(LIMIT,size+1);}
        public int size(){check();return size;}
        public List<Integer> validSorted(){check();var result=new ArrayList<Integer>();for(int i=0;i<size;i++)if(values[i]>=0)result.add(values[i]);result.sort(Integer::compare);return List.copyOf(result);}
        /** Nearest-rank order statistic, including even-size median: rank ceil(p*n/100). */
        public OptionalInt percentile(int percent){check();if(percent<1||percent>100)throw new IllegalArgumentException("Percentile1..100");var sorted=validSorted();return sorted.isEmpty()?OptionalInt.empty():OptionalInt.of(sorted.get((percent*sorted.size()+99)/100-1));}
        public List<String> lines(String unit){
            check();if(!"FPS".equals(unit)&&!"ms".equals(unit))throw new IllegalArgumentException("Report unit");var sorted=validSorted();var lines=new ArrayList<String>();
            lines.add(size+" /60 Tickreports · "+sorted.size()+" gültig · "+(size-sorted.size())+" unbekannt");
            if(sorted.isEmpty())lines.add("Keine gültigen empfangenen Reports");
            else{long sum=0;for(int v:sorted)sum+=v;lines.add(String.format(Locale.ROOT,"Min %d · Mittel %.3f · Max %d %s",sorted.getFirst(),(double)sum/sorted.size(),sorted.getLast(),unit));lines.add("P10 "+percentile(10).orElseThrow()+" · P50 "+percentile(50).orElseThrow()+" · P90 "+percentile(90).orElseThrow()+" "+unit);}
            lines.add("Nearest rank: ceil(p*n/100), P50 ist unterer Median bei geradem n");
            lines.add("FPS".equals(unit)?"Wiederholte Vanilla-FPS-Tickwerte · KEINE Framezeiten,1%-Lows, GPU-Benchmarks oder TPS":"Wiederholte eigene empfangene Latenzwerte · KEINE eigenen Pings, Jitter-/Paketverlustmessung oder TPS");return List.copyOf(lines);
        }
    }
    /** Strictly next nominal clock markers. Offsets only, never add to potentially extreme long ticks. */
    public static List<String> clock(long ticks,boolean fixed){
        var lines=new ArrayList<String>();lines.add("Empfangene Uhr: "+UtilityHudRules.worldClock(ticks)+" · Zyklustick "+Math.floorMod(ticks,24000L));
        if(fixed){lines.add("Feste Dimension · keine fortlaufenden Meilensteine");return List.copyOf(lines);}
        int tick=(int)Math.floorMod(ticks,24000L);int[] marks={0,6000,12000,13000,18000,23000};String[] names={"Tagbeginn","Mittag","Abendbeginn","Nachtbeginn","Mitternacht","Morgenbeginn"};
        var indices=new ArrayList<Integer>();for(int i=0;i<marks.length;i++)indices.add(i);
        indices.sort(Comparator.comparingInt(i->{int delta=Math.floorMod(marks[i]-tick,24000);return delta==0?24000:delta;}));
        for(int i:indices){int delta=Math.floorMod(marks[i]-tick,24000);if(delta==0)delta=24000;lines.add(names[i]+" (Tick "+marks[i]+"): +"+delta+" nominale Ticks");}
        lines.add("Strikt nächstes Auftreten · Gleichstand erst nächster Zyklus; keine Echtzeit-, Schlaf-, Licht- oder Wetterprognose");return List.copyOf(lines);
    }
    public record Lap(long number,long totalSeconds,long segmentSeconds){}
    /** Frozen capture may be confirmed while elapsed time advances. Reset/another review invalidates. */
    public static final class Laps {
        private final Thread owner=Thread.currentThread();private final Deque<Lap> entries=new ArrayDeque<>();
        private long revision,total,last,sequence;
        private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Utility laps owner thread");}
        public void reset(){check();entries.clear();total=last=sequence=0;revision++;}
        public void observe(long seconds){check();if(seconds<total)throw new IllegalArgumentException("Elapsed time regressed");total=seconds;}
        public List<Lap> entries(){check();return List.copyOf(entries);}
        public List<String> lines(){check();var result=new ArrayList<String>();result.add(entries.size()+" /8 manuelle Runden · nur RAM");for(var e:entries)result.add("#"+e.number()+" Gesamt "+UtilityHudRules.duration(e.totalSeconds())+" · Abschnitt "+UtilityHudRules.duration(e.segmentSeconds()));result.add("Erster Abschnitt seit Aktivierung; nach Leeren seit erfasstem Leerzeitpunkt · Sekundenauflösung");return List.copyOf(result);}
        public final class Review {
            private final long stamp=revision,captured=total;private final boolean clearing;private boolean used;
            private Review(boolean clearing){this.clearing=clearing;}
            public long captured(){check();return captured;}public boolean clearing(){check();return clearing;}
            public boolean current(){check();return !used && stamp==revision;}
            public boolean apply(){
                check();if(!current())return false;used=true;
                if(clearing){entries.clear();last=captured;sequence=0;revision++;return true;}
                if(captured<last||sequence==Long.MAX_VALUE)return false;
                if(entries.size()==8)entries.removeFirst();entries.addLast(new Lap(++sequence,captured,captured-last));last=captured;revision++;return true;
            }
        }
        public Review prepare(boolean clearing){check();return new Review(clearing);}
    }
}
