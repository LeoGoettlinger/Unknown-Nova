package dev.unknownnova.core.features.combined;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

/** Bounded local sound observations, NOT actor/base attribution. No disk or engine dependencies. */
public final class SoundHistory {
    public static final int LIMIT=32, MAX_COUNT=999;
    private static final long GROUP_NANOS=250_000_000L;
    private final Thread owner=Thread.currentThread();
    private final LongSupplier clock;
    private final ArrayList<Entry> entries=new ArrayList<>();
    private long now,revision;
    public long revision(){check();return revision;}
    public boolean contains(Entry entry,int seconds){return snapshot(seconds).stream().anyMatch(e->e==entry);}
    public record Entry(String id,double x,double y,double z,long observedNanos,int count){}
    public SoundHistory(){this(System::nanoTime);}
    public SoundHistory(LongSupplier clock){this.clock=Objects.requireNonNull(clock);now=clock.getAsLong();}
    private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Wrong client thread");}
    private long time(){long next=clock.getAsLong();if(next-now>0)now=next;return now;}
    private static void lifetime(int seconds){if(seconds<1 || seconds>30)throw new IllegalArgumentException("Sound lifetime");}
    private static boolean position(double x,double y,double z){return Double.isFinite(x)&&Double.isFinite(y)&&Double.isFinite(z)&&Math.abs(x)<=30000000 && Math.abs(z)<=30000000 && Math.abs(y)<=4096;}
    public static boolean inRange(double x,double y,double z,double playerX,double playerY,double playerZ,double range){
        if(!Double.isFinite(range)||range<0||range>128)throw new IllegalArgumentException("Sound range");
        if(!position(x,y,z)||!position(playerX,playerY,playerZ))return false;
        double dx=x-playerX,dy=y-playerY,dz=z-playerZ;return dx*dx+dy*dy+dz*dz<=range*range;
    }
    public boolean add(String id,double x,double y,double z,int seconds){
        check();lifetime(seconds);
        if(id==null || id.length()>160 || !id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || !position(x,y,z))return false;
        long tick=time();pruneAt(tick,seconds);
        for(int i=0;i<entries.size();i++){
            var old=entries.get(i);
            if(old.id().equals(id) && Math.floor(old.x())==Math.floor(x) && Math.floor(old.y())==Math.floor(y) && Math.floor(old.z())==Math.floor(z) && tick-old.observedNanos()<GROUP_NANOS){
                entries.remove(i);entries.addFirst(new Entry(id,x,y,z,tick,Math.min(MAX_COUNT,old.count()+1)));revision++;return true;
            }
        }
        if(entries.size()==LIMIT)entries.removeLast();
        entries.addFirst(new Entry(id,x,y,z,tick,1));revision++;return true;
    }
    private void pruneAt(long tick,int seconds){if(entries.removeIf(entry->tick-entry.observedNanos()>=seconds*1_000_000_000L))revision++;}
    public List<Entry> snapshot(int seconds){check();lifetime(seconds);pruneAt(time(),seconds);return List.copyOf(entries);}
    public long ageSeconds(Entry entry){check();return Math.max(0,(time()-entry.observedNanos())/1_000_000_000L);}
    public void clear(){check();entries.clear();revision++;}
    public enum Action { REMOVE, CLEAR, EXPORT }
    /** Immutable captured identities/order, lifetime and full history revision. Only owner applies. */
    public static final class Review {
        private final SoundHistory owner;private final long revision;private final int seconds;
        private final Action action;private final List<Entry> entries;private final String text;private boolean used;
        private Review(SoundHistory owner,int seconds,Action action,List<Entry> entries,String text){this.owner=owner;this.seconds=seconds;this.action=action;this.entries=List.copyOf(entries);this.text=text;revision=owner.revision;}
        public Action action(){return action;}public List<Entry> entries(){return entries;}public String text(){return text;}
        public boolean current(){owner.snapshot(seconds);return !used && revision==owner.revision;}
    }
    private Review prepare(int seconds,Action action,List<Entry> selected,String text){
        var source=snapshot(seconds);if(selected==null || selected.isEmpty() || selected.size()>LIMIT)throw new IllegalArgumentException("Empty/large sound capture");
        var identities=new java.util.IdentityHashMap<Entry,Boolean>();
        for(var entry:selected)if(entry==null || identities.put(entry,true)!=null || source.stream().noneMatch(e->e==entry))throw new IllegalArgumentException("Foreign/duplicate/expired sound");
        return new Review(this,seconds,action,selected,text);
    }
    public Review prepareRemoval(Entry entry,int seconds){check();if(entry==null)throw new IllegalArgumentException("Missing sound");return prepare(seconds,Action.REMOVE,List.of(entry),null);}
    public Review prepareClear(int seconds){return prepare(seconds,Action.CLEAR,snapshot(seconds),null);}
    public Review prepareExport(List<Entry> selected,int seconds,String dimension){
        check();dimension=WaypointBook.dimension(dimension);var text=new StringBuilder("unknown-nova-sound-observations\t1\ndimension\t").append(dimension).append('\n');
        // Validate ownership BEFORE serializing untrusted Entry records.
        var review=prepare(seconds,Action.EXPORT,selected,null);
        for(var entry:review.entries)text.append(entry.id()).append('\t').append(SoundHistoryView.coordinates(entry)).append('\t').append(entry.count()).append('\n');
        if(text.length()>8192)throw new IllegalArgumentException("Sound export too large");
        return new Review(this,seconds,Action.EXPORT,review.entries,text.toString());
    }
    private boolean consume(Review review,Action action){
        check();if(review==null || review.owner!=this || review.action!=action)throw new IllegalArgumentException("Foreign/missing sound review");
        if(!review.current())return false;review.used=true;return true;
    }
    public boolean remove(Review review){if(!consume(review,Action.REMOVE))return false;entries.removeIf(e->e==review.entries.getFirst());revision++;return true;}
    public boolean clear(Review review){if(!consume(review,Action.CLEAR))return false;entries.clear();revision++;return true;}
    public java.util.Optional<String> export(Review review){return consume(review,Action.EXPORT)?java.util.Optional.of(review.text):java.util.Optional.empty();}

}
