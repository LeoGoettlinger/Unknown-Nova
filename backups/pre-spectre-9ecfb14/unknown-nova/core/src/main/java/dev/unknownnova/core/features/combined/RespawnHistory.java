package dev.unknownnova.core.features.combined;

import java.util.*;

/** Original bounded local ATTEMPT log, not server acknowledgement or fatal-hit attribution.
 * No IO, clock, account/server identity or activation state. Locations may be unavailable.
 */
public final class RespawnHistory {
    public static final int LIMIT=16;
    public enum Waypoint { OFF,CREATED,UNAVAILABLE }
    public record Attempt(long id,WaypointBook.Draft point,Waypoint waypoint){}
    private final Thread owner=Thread.currentThread();
    private final Deque<Attempt> entries=new ArrayDeque<>();
    private long nextId=1,revision;
    public long revision(){check();return revision;}
    private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Wrong client thread");}
    public List<Attempt> entries(){check();return List.copyOf(entries);}
    public boolean contains(Attempt entry){check();return entries.stream().anyMatch(p->p==entry);}
    public void clear(){check();entries.clear();revision++;} // Never reuse IDs or revive old row actions.
    /** Called once immediately before a gated local respawn request. Optional point creation
     * is append-only and best effort for capacity/name/bounds issues; it never chooses a route.
     */
    public Attempt record(WaypointBook.Draft snapshot,boolean automatic,WaypointBook book){
        check();Objects.requireNonNull(book);if(nextId==Long.MAX_VALUE)throw new IllegalStateException("Respawn history IDs exhausted");
        long id=nextId++;
        Waypoint state=automatic?Waypoint.UNAVAILABLE:Waypoint.OFF;
        WaypointBook.Draft captured=snapshot==null?null:renamed(snapshot,"Tod "+id);
        if(automatic && captured!=null && book.points().size()<WaypointBook.LIMIT){
            var points=book.points();String base=captured.name();
            for(int suffix=1;suffix<=WaypointBook.LIMIT;suffix++){
                String label=suffix==1?base:base+"_"+suffix;
                if(points.stream().anyMatch(p->p.dimension().equals(snapshot.dimension()) && p.name().equalsIgnoreCase(label)))continue;
                captured=renamed(snapshot,label);
                try{if(book.append(book.prepareImport(List.of(captured))))state=Waypoint.CREATED;}
                catch(IllegalArgumentException unavailable){state=Waypoint.UNAVAILABLE;}
                break;
            }
        }
        var entry=new Attempt(id,captured,state);
        if(entries.size()==LIMIT)entries.removeLast();entries.addFirst(entry);revision++;return entry;
    }
    public enum Action { REMOVE,CLEAR,EXPORT }
    /** Owner-thread, full revision and exact entry identities; write actions consume once. */
    public static final class Review {
        private final RespawnHistory owner;private final long revision;private final Action action;
        private final List<Attempt> entries;private final String text;private boolean used;
        private Review(RespawnHistory owner,Action action,List<Attempt> entries,String text){this.owner=owner;revision=owner.revision;this.action=action;this.entries=List.copyOf(entries);this.text=text;}
        public Action action(){return action;}public List<Attempt> entries(){return entries;}public String text(){return text;}
        public boolean current(){owner.check();return !used && revision==owner.revision;}
    }
    private Review prepare(Action action,List<Attempt> selected,String text){
        check();if(selected==null || selected.isEmpty() || selected.size()>LIMIT)throw new IllegalArgumentException("Empty/large attempt capture");
        var identities=new IdentityHashMap<Attempt,Boolean>();
        for(var entry:selected)if(entry==null || identities.put(entry,true)!=null || !contains(entry))throw new IllegalArgumentException("Foreign/duplicate attempt");
        return new Review(this,action,selected,text);
    }
    public Review prepareRemoval(Attempt entry){check();if(entry==null)throw new IllegalArgumentException("Missing attempt");return prepare(Action.REMOVE,List.of(entry),null);}
    public Review prepareClear(){return prepare(Action.CLEAR,entries(),null);}
    public Review prepareExport(List<Attempt> selected){
        var plan=prepare(Action.EXPORT,selected,null);
        var text=new StringBuilder("unknown-nova-respawn-attempts\t1\nlocal-attempts-only\tno-server-acknowledgement\n");
        for(var entry:plan.entries){
            text.append(entry.id()).append('\t').append(entry.waypoint()).append('\t');var point=entry.point();
            if(point==null)text.append("-\t-\t-\t-\t-");
            else text.append(point.dimension()).append('\t').append(point.x()).append('\t').append(point.y()).append('\t').append(point.z()).append('\t').append(point.name());
            text.append('\n');
        }
        if(text.length()>8192)throw new IllegalArgumentException("Attempt export too large");
        return new Review(this,Action.EXPORT,plan.entries,text.toString());
    }
    private boolean consume(Review plan,Action action){
        check();if(plan==null || plan.owner!=this || plan.action!=action)throw new IllegalArgumentException("Foreign/missing attempt review");
        if(!plan.current())return false;plan.used=true;return true;
    }
    public boolean remove(Review plan){if(!consume(plan,Action.REMOVE))return false;entries.removeIf(e->e==plan.entries.getFirst());revision++;return true;}
    public boolean clear(Review plan){if(!consume(plan,Action.CLEAR))return false;entries.clear();revision++;return true;}
    public Optional<String> export(Review plan){return consume(plan,Action.EXPORT)?Optional.of(plan.text):Optional.empty();}
    private static WaypointBook.Draft renamed(WaypointBook.Draft source,String name){return new WaypointBook.Draft(name,source.dimension(),source.x(),source.y(),source.z());}
}
