package dev.unknownnova.core.features.combined;

import java.math.BigInteger;
import java.util.*;

/** Original manual arithmetic on explicit waypoint coordinates. No terrain, pathfinder, IO or actions. */
public final class WaypointGeometry {
    private WaypointGeometry(){}
    public enum Kind {
        MEASURE("Messen",true,false), MIDPOINT("Mittelpunkt",true,true),
        RADIAL("Peilversatz",false,true), GRID("Raster",false,true),
        BOX("Quader",true,false), PROJECTION("Linienabstand",true,false);
        private final String title;private final boolean reference,creating;
        Kind(String title,boolean reference,boolean creating){this.title=title;this.reference=reference;this.creating=creating;}
        public String title(){return title;}public boolean reference(){return reference;}public boolean creating(){return creating;}
    }
    public record Measurement(double horizontal,double direct,long vertical,Double yaw){}
    public record Box(long x,long y,long z,BigInteger volume){}
    public record Projection(double fraction,double rawFraction,double x,double y,double z,double crossTrack,double verticalOffset,double along){}
    private static void pair(WaypointBook.Point a,WaypointBook.Point b){
        if(a==null||b==null||!a.dimension().equals(b.dimension()))throw new IllegalArgumentException("Zwei Punkte derselben Dimension erforderlich");
    }
    public static Measurement measure(WaypointBook.Point a,WaypointBook.Point b){
        pair(a,b);double dx=(long)b.x()-a.x(),dy=(long)b.y()-a.y(),dz=(long)b.z()-a.z(),h=Math.hypot(dx,dz);
        Double yaw=h==0?null:(Math.toDegrees(Math.atan2(-dx,dz))+360)%360;
        return new Measurement(h,Math.hypot(h,dy),(long)b.y()-a.y(),yaw);
    }
    /** Inclusive block extents. Full coordinate-range volume exceeds long; never wrap or saturate. */
    public static Box box(WaypointBook.Point a,WaypointBook.Point b){
        pair(a,b);long x=Math.abs((long)b.x()-a.x())+1,y=Math.abs((long)b.y()-a.y())+1,z=Math.abs((long)b.z()-a.z())+1;
        return new Box(x,y,z,BigInteger.valueOf(x).multiply(BigInteger.valueOf(y)).multiply(BigInteger.valueOf(z)));
    }
    /** XZ closest point on the CLOSED segment between block centers; Y linearly interpolated.
     * Captured own position only. Not terrain clearance, a safe path, arrival or a travel command.
     */
    public static Projection project(WaypointBook.Point a,WaypointBook.Point b,WaypointBook.Origin origin){
        pair(a,b);if(origin==null||!a.dimension().equals(origin.dimension()))throw new IllegalArgumentException("Erfasste eigene Position in derselben Dimension erforderlich");
        double dx=(long)b.x()-a.x(),dz=(long)b.z()-a.z(),lengthSquared=dx*dx+dz*dz;
        if(lengthSquared==0)throw new IllegalArgumentException("Strecke braucht verschiedene XZ-Endpunkte");
        double ox=origin.x()-(a.x()+.5),oz=origin.z()-(a.z()+.5),raw=(ox*dx+oz*dz)/lengthSquared,t=Math.max(0,Math.min(1,raw));
        double x=a.x()+.5+t*dx,z=a.z()+.5+t*dz,y=a.y()+t*((long)b.y()-a.y());
        return new Projection(t,raw,x,y,z,Math.hypot(origin.x()-x,origin.z()-z),origin.y()-y,t*Math.sqrt(lengthSquared));
    }
    private static int bounded(long n){if(Math.abs(n)>WaypointBook.COORDINATE_LIMIT)throw new IllegalArgumentException("Ergebnis außerhalb ±30000000");return (int)n;}
    /** Nearest multiple; exact half steps choose the more positive result, including negatives. */
    public static int grid(int coordinate,int spacing){
        if(Math.abs((long)coordinate)>WaypointBook.COORDINATE_LIMIT||spacing<1||spacing>512)throw new IllegalArgumentException("Raster1..512 / Koordinatengrenze");
        return bounded(Math.floorDiv(2L*coordinate+spacing,2L*spacing)*spacing);
    }
    private static WaypointBook.Draft radial(WaypointBook.Point a,String name,int yaw,int distance){
        if(yaw<0||yaw>359||distance<0||distance>4096)throw new IllegalArgumentException("Gier0..359 / Entfernung0..4096");
        double radians=Math.toRadians(yaw);
        int x=bounded(Math.round(a.x()-Math.sin(radians)*distance)),z=bounded(Math.round(a.z()+Math.cos(radians)*distance));
        return new WaypointBook.Draft(name,a.dimension(),x,a.y(),z);
    }
    public static final class Plan {
        private final WaypointBook owner;private final long revision;
        private final Kind kind;private final List<String> lines;
        private final WaypointBook.Draft result;private final WaypointBook.Import pending;
        private boolean used;
        private Plan(WaypointBook book,Kind kind,List<String> lines,WaypointBook.Draft result){
            owner=book;revision=book.revision();this.kind=kind;this.lines=List.copyOf(lines);this.result=result;
            pending=result==null?null:book.prepareImport(List.of(result));
        }
        public Kind kind(){return kind;}public List<String> lines(){return lines;}public Optional<WaypointBook.Draft> result(){return Optional.ofNullable(result);}
        public boolean current(){long now=owner.revision();if(!used && now!=revision)used=true;return !used;}
        public boolean apply(){
            if(pending==null)throw new IllegalStateException("Nur lesende Geometrie");
            if(!current())return false;used=true;return owner.append(pending);
        }
    }
    public static Plan prepare(WaypointBook book,Kind kind,long sourceId,Long referenceId,String name,int yaw,int distance,int spacing,WaypointBook.Origin origin){
        if(book==null||kind==null)throw new IllegalArgumentException("Geometriekontext fehlt");
        if(kind.reference() && referenceId==null)throw new IllegalArgumentException("Referenz fehlt");
        var a=book.point(sourceId);WaypointBook.Point b=kind.reference()?book.point(referenceId):null;
        if(kind.reference())pair(a,b);
        var lines=new ArrayList<String>();lines.add("Werkzeug: "+kind.title());lines.add("Quelle #"+a.id()+": "+WaypointBook.clipboard(a));
        if(b!=null)lines.add("Referenz #"+b.id()+": "+WaypointBook.clipboard(b));
        WaypointBook.Draft result=null;
        switch(kind){
            case MEASURE->{var m=measure(a,b);lines.add(String.format(Locale.ROOT,"XZ %.3f B · direkt XYZ %.3f B · ΔY %+d B",m.horizontal(),m.direct(),m.vertical()));lines.add(m.yaw()==null?"Kein XZ-Bearing (gleiche X/Z)":String.format(Locale.ROOT,"Vanilla-Gier %.3f° · 0 Süd /90 West /180 Nord /270 Ost",m.yaw()));}
            case MIDPOINT->{result=new WaypointBook.Draft(name,a.dimension(),(int)Math.floorDiv((long)a.x()+b.x(),2),(int)Math.floorDiv((long)a.y()+b.y(),2),(int)Math.floorDiv((long)a.z()+b.z(),2));lines.add("Koordinatenmittel X/Y/Z gegen minus unendlich abgerundet · keine sichere Höhe");}
            case RADIAL->{result=radial(a,name,yaw,distance);lines.add("Vanilla-Gier "+yaw+"° · XZ-Entfernung "+distance+" B · Y bleibt");lines.add("X/Z jeweils auf nächsten Block runden, halbe Werte nach positiv · keine Terrain-/Portalprüfung");}
            case GRID->{result=new WaypointBook.Draft(name,a.dimension(),grid(a.x(),spacing),a.y(),grid(a.z(),spacing));lines.add("Nächstes X/Z-Vielfaches von "+spacing+" B · Y bleibt · exakte Hälfte nach positiv");}
            case BOX->{var box=box(a,b);lines.add("Inklusive Blockmaße X/Y/Z: "+box.x()+" / "+box.y()+" / "+box.z());lines.add("Exaktes geometrisches Volumen: "+box.volume()+" Blockpositionen");lines.add("Keine Block-/Inhalts-/Materialzählung · keine Region geladen oder abgefragt");}
            case PROJECTION->{var p=project(a,b,origin);lines.add(String.format(Locale.ROOT,"Eigene erfasste Position: %.3f / %.3f / %.3f",origin.x(),origin.y(),origin.z()));lines.add(String.format(Locale.ROOT,"XZ-Abschnitt %.2f %% · entlang %.3f B · XZ-Abstand %.3f B",p.fraction()*100,p.along(),p.crossTrack()));lines.add(String.format(Locale.ROOT,"Nächster XZ-Streckenpunkt: %.3f / %.3f / %.3f · eigener ΔY %+.3f B",p.x(),p.y(),p.z(),p.verticalOffset()));lines.add(p.rawFraction()<0?"Vor dem Start · auf Start begrenzt":p.rawFraction()>1?"Hinter dem Ende · auf Ende begrenzt":"Projektion innerhalb der XZ-Strecke");lines.add("Y nur linear interpoliert · keine sichere Route, Hindernis-/Ankunftsprüfung oder automatische Navigation");}
        }
        if(result!=null){lines.add("Neue Kopie: "+result.name()+" · "+result.dimension()+" "+result.x()+" "+result.y()+" "+result.z());lines.add("Nur nach Bestätigung anhängen · Originale und aktive Zielwahl bleiben");}
        lines.add("Koordinaten sichtbar · reine Arithmetik · kein Teleport, Welt-/Terrainlesen, Modulstart, Export oder Profilzugriff");
        return new Plan(book,kind,lines,result);
    }
}
