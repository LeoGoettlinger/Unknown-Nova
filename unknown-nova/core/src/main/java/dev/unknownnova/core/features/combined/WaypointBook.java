package dev.unknownnova.core.features.combined;

import java.util.*;

/** Original bounded session navigation model. No IO, world reads, teleport, chat or persistence.
 * Stable monotonically allocated IDs and revisions protect UI actions across removals/connection resets.
 */
public final class WaypointBook {
    public static final int LIMIT=64,COORDINATE_LIMIT=30_000_000;
    private final Thread owner=Thread.currentThread();
    private final List<Point> points=new ArrayList<>();
    private long nextId=1,revision;
    private Long selected;
    public record Point(long id,String name,String dimension,int x,int y,int z){
        public Point {if(id<1)throw new IllegalArgumentException("Wegpunkt-ID");name=WaypointBook.name(name);dimension=WaypointBook.dimension(dimension);coordinate(x);coordinate(y);coordinate(z);}
    }
    public record Draft(String name,String dimension,int x,int y,int z){
        public Draft {name=WaypointBook.name(name);dimension=WaypointBook.dimension(dimension);coordinate(x);coordinate(y);coordinate(z);}
    }
    /** Captured received playback/scan position, floored like blockPosition (not truncation).
     * No source/actor attribution, lookup, clamping or implicit append/target selection.
     */
    public static Draft observed(String name,String dimension,double x,double y,double z){
        return new Draft(name,dimension,observedCoordinate(x),observedCoordinate(y),observedCoordinate(z));
    }
    private static int observedCoordinate(double value){
        if(!Double.isFinite(value) || Math.abs(value)>COORDINATE_LIMIT)throw new IllegalArgumentException("Ungültige Fundposition");
        return (int)Math.floor(value);
    }
    /** Book-bound immutable append plan. Revision includes target selection and connection clear. */
    public static final class Import {
        private final WaypointBook owner;private final long revision;private final List<Draft> points;
        private Import(WaypointBook owner,long revision,List<Draft> points){this.owner=owner;this.revision=revision;this.points=List.copyOf(points);}
        public List<Draft> points(){return points;}
        public boolean current(){owner.check();return owner.revision==revision;}
    }
    public Import prepareImport(List<Draft> drafts){
        check();if(drafts==null || drafts.isEmpty() || drafts.size()>LIMIT || points.size()>LIMIT-drafts.size() || nextId>Long.MAX_VALUE-drafts.size())throw new IllegalArgumentException("Wegpunktliste fehlt/voll (64)");
        for(int i=0;i<drafts.size();i++){
            var point=drafts.get(i);if(point==null)throw new IllegalArgumentException("Fehlender Wegpunkt");
            unique(point.name(),point.dimension(),0);
            for(int j=0;j<i;j++){var previous=drafts.get(j);if(previous.dimension().equals(point.dimension()) && previous.name().equalsIgnoreCase(point.name()))throw new IllegalArgumentException("Doppelter Name im Import");}
        }
        return new Import(this,revision,drafts);
    }
    public boolean append(Import staged){
        check();if(staged==null || staged.owner!=this)throw new IllegalArgumentException("Fremde/fehlende Vorschau");
        if(!staged.current())return false;
        // Validate everything before allocating IDs or mutating this book. Selection stays unchanged.
        prepareImport(staged.points);
        for(var p:staged.points)points.add(new Point(nextId++,p.name(),p.dimension(),p.x(),p.y(),p.z()));
        revision++;return true;
    }
    public record Route(double horizontal,double direct,int vertical,double bearing,double turn){}
    public enum Order { CREATED, NAME, NEAREST }
    public record Origin(String dimension,double x,double y,double z){
        public Origin {dimension=WaypointBook.dimension(dimension);for(double value:new double[]{x,y,z})if(!Double.isFinite(value) || Math.abs(value)>COORDINATE_LIMIT)throw new IllegalArgumentException("Ungültige Sortierposition");}
    }
    /** Immutable display order only. Nearest is direct XYZ distance to block center XZ/foot Y.
     * Foreign dimensions are last, never scaled/compared spatially; name then stable ID break ties.
     */
    public List<Point> view(String query,String dimension,Order order,Origin origin){
        check();if(order==null || order==Order.NEAREST && origin==null)throw new IllegalArgumentException("Sortierkontext fehlt");
        var entries=filter(query,dimension);if(order==Order.CREATED)return entries;
        Comparator<Point> names=Comparator.comparing(Point::name,String.CASE_INSENSITIVE_ORDER).thenComparingLong(Point::id);
        return entries.stream().sorted(order==Order.NAME?names:Comparator.comparingDouble((Point p)->distanceSquared(p,origin)).thenComparing(names)).toList();
    }
    private static double distanceSquared(Point p,Origin origin){
        if(!p.dimension().equals(origin.dimension()))return Double.POSITIVE_INFINITY;
        double dx=p.x()+.5-origin.x(),dy=p.y()-origin.y(),dz=p.z()+.5-origin.z();return dx*dx+dy*dy+dz*dz;
    }
    public static final class Edit {
        private final WaypointBook owner;private final long revision;private final Point before,after;
        private Edit(WaypointBook owner,long revision,Point before,Point after){this.owner=owner;this.revision=revision;this.before=before;this.after=after;}
        public Point before(){return before;}
        public Point after(){return after;}
        public boolean current(){owner.check();return owner.revision==revision;}
    }
    public Edit prepareEdit(long id,Draft replacement){
        check();if(replacement==null)throw new IllegalArgumentException("Fehlender Wegpunkt");var before=find(id);
        unique(replacement.name(),replacement.dimension(),id);
        return new Edit(this,revision,before,new Point(id,replacement.name(),replacement.dimension(),replacement.x(),replacement.y(),replacement.z()));
    }
    public boolean apply(Edit staged){
        check();if(staged==null || staged.owner!=this)throw new IllegalArgumentException("Fremde/fehlende Vorschau");
        if(!staged.current())return false;
        points.set(points.indexOf(staged.before),staged.after);revision++;return true; // same ID, order and selection; also consumes a no-op plan
    }
    public static final class Removal {
        private final WaypointBook owner;private final long revision;private final String dimension;private final List<Point> points;
        private Removal(WaypointBook owner,long revision,String dimension,List<Point> points){this.owner=owner;this.revision=revision;this.dimension=dimension;this.points=List.copyOf(points);}
        public String dimension(){return dimension;}
        public List<Point> points(){return points;}
        public boolean current(){owner.check();return owner.revision==revision;}
    }
    public Removal prepareRemoval(String dimension){
        check();dimension=dimension(dimension);var captured=filter("",dimension);
        if(captured.isEmpty())throw new IllegalArgumentException("Keine Punkte in dieser Dimension");
        return new Removal(this,revision,dimension,captured);
    }
    public boolean remove(Removal staged){
        check();if(staged==null || staged.owner!=this)throw new IllegalArgumentException("Fremde/fehlende Vorschau");
        if(!staged.current())return false;
        var ids=new HashSet<Long>();for(var point:staged.points)ids.add(point.id());
        points.removeIf(p->ids.contains(p.id()));if(selected!=null && ids.contains(selected))selected=null;revision++;return true;
    }

    private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Wrong client thread");}
    public static String name(String value){
        if(value==null || value.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("Name fehlt/enthält Steuerzeichen");
        String name=value.trim();
        if(!name.matches("[\\p{L}\\p{N} _.-]{1,32}"))throw new IllegalArgumentException("Name: 1–32 Buchstaben/Zahlen, Leerzeichen, _ . -");
        return name;
    }
    public static String dimension(String dimension){
        if(dimension==null || dimension.length()>128 || !dimension.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))throw new IllegalArgumentException("Ungültige Dimension");
        return dimension;
    }
    private static void coordinate(int value){if(Math.abs((long)value)>COORDINATE_LIMIT)throw new IllegalArgumentException("Koordinate außerhalb ±30000000");}
    private void unique(String name,String dimension,long except){
        if(points.stream().anyMatch(p->p.id()!=except && p.dimension().equals(dimension) && p.name().equalsIgnoreCase(name)))throw new IllegalArgumentException("Name in dieser Dimension bereits vergeben");
    }
    public Point add(String name,String dimension,int x,int y,int z){
        check();name=name(name);dimension=dimension(dimension);coordinate(x);coordinate(y);coordinate(z);unique(name,dimension,0);
        if(points.size()>=LIMIT || nextId==Long.MAX_VALUE)throw new IllegalArgumentException("Wegpunktliste voll (64)");
        var point=new Point(nextId++,name,dimension,x,y,z);points.add(point);revision++;return point;
    }
    public void rename(long id,String name){
        check();name=name(name);var previous=find(id);unique(name,previous.dimension(),id);
        if(previous.name().equals(name))return;
        int index=points.indexOf(previous);points.set(index,new Point(id,name,previous.dimension(),previous.x(),previous.y(),previous.z()));revision++;
    }
    private Point find(long id){return points.stream().filter(p->p.id()==id).findFirst().orElseThrow(()->new IllegalArgumentException("Wegpunkt nicht mehr vorhanden"));}
    public Point point(long id){check();return find(id);}
    public void select(long id){check();find(id);if(!Objects.equals(selected,id)){selected=id;revision++;}}
    public void unselect(){check();if(selected!=null){selected=null;revision++;}}
    public Optional<Point> selected(){check();return selected==null?Optional.empty():points.stream().filter(p->p.id()==selected).findFirst();}
    public boolean remove(long id,long expectedRevision){
        check();if(revision!=expectedRevision)return false;
        boolean removed=points.removeIf(p->p.id()==id);
        if(removed){if(Objects.equals(selected,id))selected=null;revision++;}return removed;
    }
    public long revision(){check();return revision;}
    public List<Point> points(){check();return List.copyOf(points);}
    public List<Point> filter(String query,String dimension){
        check();if(query==null || query.length()>64)throw new IllegalArgumentException("Filter maximal 64 Zeichen");
        if(dimension!=null)dimension(dimension);
        String needle=query.toLowerCase(Locale.ROOT);final String wanted=dimension;
        return points.stream().filter(p->(wanted==null || p.dimension().equals(wanted)) && (p.name()+" "+p.dimension()+" "+p.x()+" "+p.y()+" "+p.z()).toLowerCase(Locale.ROOT).contains(needle)).toList();
    }
    public void clear(){check();points.clear();selected=null;revision++;} // IDs intentionally never reused
    public static Route route(Point target,String dimension,double x,double y,double z,double yaw){
        Objects.requireNonNull(target);dimension(dimension);
        if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)||!Double.isFinite(yaw) || Math.abs(x)>COORDINATE_LIMIT || Math.abs(y)>COORDINATE_LIMIT || Math.abs(z)>COORDINATE_LIMIT)throw new IllegalArgumentException("Ungültige lokale Position");
        if(!target.dimension().equals(dimension))throw new IllegalArgumentException("Andere Dimension: keine Entfernung/Umrechnung");
        // Aim at block centers horizontally, foot-level Y; yaw 0=south, -90=east as in Vanilla.
        double dx=target.x()+.5-x,dz=target.z()+.5-z,dy=target.y()-y;
        double horizontal=Math.hypot(dx,dz),direct=Math.hypot(horizontal,dy);
        double bearing=horizontal<1e-6?0:Math.toDegrees(Math.atan2(-dx,dz));
        double turn=horizontal<1e-6?0:((bearing-(yaw%360)+540)%360)-180;
        return new Route(horizontal,direct,(int)Math.round(dy),bearing,turn);
    }
    public static String routeText(Route route){
        String turn=route.horizontal()<.5?"XZ erreicht":Math.abs(route.turn())<=5?"geradeaus":Math.round(Math.abs(route.turn()))+"° "+(route.turn()>0?"rechts":"links");
        return String.format(Locale.ROOT,"XZ %.1f m · direkt %.1f m · ΔY %+d · %s",route.horizontal(),route.direct(),route.vertical(),turn);
    }
    public static String clipboard(Point point){return point.dimension()+" "+point.x()+" "+point.y()+" "+point.z()+" · "+point.name();}
}
