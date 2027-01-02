package dev.unknownnova.core.features.combined;

import java.util.List;

/** Original explicit coordinate tools. Arithmetic only: no portal/world lookup or route selection.
 * Every result is a NEW point with an explicit name, appended only through a captured book plan.
 */
public final class WaypointDerivations {
    private WaypointDerivations(){}
    public enum Kind { COPY, OFFSET, DIMENSION }
    public static final class Plan {
        private final Kind kind;
        private final WaypointBook.Point source;
        private final WaypointBook.Draft result;
        private final WaypointBook book;
        private final WaypointBook.Import pending;
        private boolean used;
        private Plan(Kind kind,WaypointBook.Point source,WaypointBook.Draft result,WaypointBook book){
            this.kind=kind;this.source=source;this.result=result;this.book=book;pending=book.prepareImport(List.of(result));
        }
        public Kind kind(){return kind;}
        public WaypointBook.Point source(){return source;}
        public WaypointBook.Draft result(){return result;}
        public boolean current(){boolean current=pending.current();return !used && current;}
        public boolean apply(){if(!current())return false;used=true;return book.append(pending);}
    }
    private static WaypointBook.Point source(WaypointBook book,long id){
        if(book==null)throw new IllegalArgumentException("Fehlende Wegpunktliste");return book.point(id);
    }
    private static int bounded(long value){
        if(value < -WaypointBook.COORDINATE_LIMIT || value > WaypointBook.COORDINATE_LIMIT)throw new IllegalArgumentException("Koordinaten/Versatz außerhalb ±30000000");
        return (int)value;
    }
    public static Plan copy(WaypointBook book,long id,String name){
        var p=source(book,id);return new Plan(Kind.COPY,p,new WaypointBook.Draft(name,p.dimension(),p.x(),p.y(),p.z()),book);
    }
    public static Plan offset(WaypointBook book,long id,String name,int dx,int dy,int dz){
        var p=source(book,id);bounded(dx);bounded(dy);bounded(dz);
        return new Plan(Kind.OFFSET,p,new WaypointBook.Draft(name,p.dimension(),bounded((long)p.x()+dx),bounded((long)p.y()+dy),bounded((long)p.z()+dz)),book);
    }
    /** Vanilla nominal 8:1 X/Z ratio on integer block coordinates; negative division floors.
     * Y is copied, NOT a safe height. Unsupported/custom dimensions and overflowing results reject.
     * This does not predict a portal link, border/build-height validity, terrain or safe arrival.
     */
    public static Plan dimension(WaypointBook book,long id,String name){
        var p=source(book,id);String target;int x,z;
        switch(p.dimension()){
            case "minecraft:overworld"->{target="minecraft:the_nether";x=Math.floorDiv(p.x(),8);z=Math.floorDiv(p.z(),8);}
            case "minecraft:the_nether"->{target="minecraft:overworld";x=bounded((long)p.x()*8);z=bounded((long)p.z()*8);}
            default->throw new IllegalArgumentException("Nur Vanilla Overworld/Nether umrechnen");
        }
        return new Plan(Kind.DIMENSION,p,new WaypointBook.Draft(name,target,x,p.y(),z),book);
    }
}
