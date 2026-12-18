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
    private long nextId=1;
    private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Wrong client thread");}
    public List<Attempt> entries(){check();return List.copyOf(entries);}
    public boolean contains(Attempt entry){check();return entries.stream().anyMatch(p->p==entry);}
    public void clear(){check();entries.clear();} // Never reuse IDs or revive old row actions.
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
        if(entries.size()==LIMIT)entries.removeLast();entries.addFirst(entry);return entry;
    }
    private static WaypointBook.Draft renamed(WaypointBook.Draft source,String name){return new WaypointBook.Draft(name,source.dimension(),source.x(),source.y(),source.z());}
}
