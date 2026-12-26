package dev.unknownnova.core.features.combined;

import java.math.BigInteger;
import java.util.*;

/** Pure, bounded, frozen session-book arithmetic. No world, IO, tracking or mutations. */
public final class WaypointSetAnalysis {
    private WaypointSetAnalysis(){}
    public enum Kind {
        CENSUS("Dimensionen"), BOUNDS("Hüllquader"), CENTROID("Schwerpunkt"),
        CLOSEST("Nächstes Paar"), FARTHEST("Fernstes Paar"), POLYLINE("Speicherfolge");
        private final String title;Kind(String title){this.title=title;}public String title(){return title;}
    }
    public record Bounds(int minX,int minY,int minZ,int maxX,int maxY,int maxZ){
        public long x(){return (long)maxX-minX+1;}public long y(){return (long)maxY-minY+1;}public long z(){return (long)maxZ-minZ+1;}
        public BigInteger volume(){return BigInteger.valueOf(x()).multiply(BigInteger.valueOf(y())).multiply(BigInteger.valueOf(z()));}
    }
    public record Centroid(double x,double y,double z,double rms,double maximumRadius){}
    public record Pair(WaypointBook.Point a,WaypointBook.Point b,long squared){
        public double direct(){return Math.sqrt(squared);}
        public double horizontal(){return Math.hypot((long)b.x()-a.x(),(long)b.z()-a.z());}
    }
    public record Polyline(int legs,int zeroLegs,double horizontal,double direct,long ascent,long descent,double closingDistance){}
    /** Constructor validates cardinality/identities BEFORE any quadratic operation. Captures creation order. */
    public static final class Snapshot {
        private final List<WaypointBook.Point> all,points;
        private final String dimension;
        public Snapshot(List<WaypointBook.Point> input,String dimension){
            this.dimension=WaypointBook.dimension(dimension);
            if(input==null || input.size()>WaypointBook.LIMIT)throw new IllegalArgumentException("Höchstens64 Punkte");
            var ids=new HashSet<Long>();var copy=new ArrayList<WaypointBook.Point>();
            for(var p:input){if(p==null || !ids.add(p.id()))throw new IllegalArgumentException("Fehlende/doppelte Punktidentität");copy.add(p);}
            all=List.copyOf(copy);points=all.stream().filter(p->p.dimension().equals(this.dimension)).toList();
        }
        public List<WaypointBook.Point> all(){return all;}public List<WaypointBook.Point> points(){return points;}public String dimension(){return dimension;}
        public Map<String,Integer> census(){var counts=new TreeMap<String,Integer>();for(var p:all)counts.merge(p.dimension(),1,Integer::sum);return Collections.unmodifiableMap(counts);}
        public Optional<Bounds> bounds(){
            if(points.isEmpty())return Optional.empty();
            int lx=Integer.MAX_VALUE,ly=lx,lz=lx,hx=Integer.MIN_VALUE,hy=hx,hz=hx;
            for(var p:points){lx=Math.min(lx,p.x());ly=Math.min(ly,p.y());lz=Math.min(lz,p.z());hx=Math.max(hx,p.x());hy=Math.max(hy,p.y());hz=Math.max(hz,p.z());}
            return Optional.of(new Bounds(lx,ly,lz,hx,hy,hz));
        }
        public Optional<Centroid> centroid(){
            if(points.isEmpty())return Optional.empty();
            long sx=0,sy=0,sz=0;for(var p:points){sx+=p.x();sy+=p.y();sz+=p.z();}
            double x=(double)sx/points.size(),y=(double)sy/points.size(),z=(double)sz/points.size(),squared=0,max=0;
            for(var p:points){double d=Math.hypot(Math.hypot(p.x()-x,p.z()-z),p.y()-y);squared+=d*d;max=Math.max(max,d);}
            return Optional.of(new Centroid(x,y,z,Math.sqrt(squared/points.size()),max));
        }
        /** Exact long squared XYZ comparison, lexicographic stable ID tie-break independent of list order. */
        public Optional<Pair> pair(boolean farthest){
            Pair best=null;
            for(int i=0;i<points.size();i++)for(int j=i+1;j<points.size();j++){
                var a=points.get(i);var b=points.get(j);if(a.id()>b.id()){var t=a;a=b;b=t;}
                long dx=(long)b.x()-a.x(),dy=(long)b.y()-a.y(),dz=(long)b.z()-a.z();long squared=dx*dx+dy*dy+dz*dz;
                boolean tie=best!=null && squared==best.squared() && (a.id()<best.a().id() || a.id()==best.a().id() && b.id()<best.b().id());
                if(best==null || (farthest?squared>best.squared():squared<best.squared()) || tie)best=new Pair(a,b,squared);
            }
            return Optional.ofNullable(best);
        }
        public Polyline polyline(){
            double horizontal=0,direct=0;long ascent=0,descent=0;int zeros=0;
            for(int i=1;i<points.size();i++){
                var a=points.get(i-1);var b=points.get(i);double h=Math.hypot((long)b.x()-a.x(),(long)b.z()-a.z());long dy=(long)b.y()-a.y();double d=Math.hypot(h,dy);
                horizontal+=h;direct+=d;ascent+=Math.max(0,dy);descent+=Math.max(0,-dy);if(d==0)zeros++;
            }
            double closing=points.size()<2?0:WaypointGeometry.measure(points.getLast(),points.getFirst()).direct();
            return new Polyline(Math.max(0,points.size()-1),zeros,horizontal,direct,ascent,descent,closing);
        }
        public List<String> lines(Kind kind){
            if(kind==null)throw new IllegalArgumentException("Analyse fehlt");
            var lines=new ArrayList<String>();lines.add("Analyse: "+kind.title());
            lines.add("Erfasst: "+all.size()+" /64 Punkte · Dimension "+dimension+": "+points.size()+" · andere ausgelassen: "+(all.size()-points.size()));
            switch(kind){
                case CENSUS->{lines.add("Dimensionszählung: alle gespeicherten Punkte, keine Weltdaten");for(var e:census().entrySet())lines.add(e.getKey()+": "+e.getValue());if(all.isEmpty())lines.add("Leeres Wegpunktbuch");}
                case BOUNDS->{var b=bounds();if(b.isEmpty())lines.add("Keine Punkte in dieser Dimension");else{var box=b.get();lines.add("Minimum XYZ: "+box.minX()+" / "+box.minY()+" / "+box.minZ());lines.add("Maximum XYZ: "+box.maxX()+" / "+box.maxY()+" / "+box.maxZ());lines.add("Inklusive Maße XYZ: "+box.x()+" / "+box.y()+" / "+box.z());lines.add("Exaktes Hüllvolumen: "+box.volume()+" Blockpositionen · keine Materialzählung");}}
                case CENTROID->{var c=centroid();if(c.isEmpty())lines.add("Keine Punkte in dieser Dimension");else{var v=c.get();lines.add(String.format(Locale.ROOT,"Arithmetisches Koordinatenmittel XYZ: %.6f / %.6f / %.6f",v.x(),v.y(),v.z()));lines.add(String.format(Locale.ROOT,"RMS-Abstand XYZ %.6f B · maximaler Radius %.6f B",v.rms(),v.maximumRadius()));lines.add("Gleiches Gewicht je gespeichertem Punkt, auch bei gleichen Koordinaten · kein neuer Punkt");}}
                case CLOSEST,FARTHEST->{var pair=pair(kind==Kind.FARTHEST);if(pair.isEmpty())lines.add("Mindestens2 Punkte in dieser Dimension nötig");else{var p=pair.get();lines.add("Paar #"+p.a().id()+" / #"+p.b().id()+" · XYZ-Vergleich · Gleichstand: kleinste ID-Paarfolge");lines.add(String.format(Locale.ROOT,"Direkt XYZ %.6f B · XZ %.6f B · ΔY %+d B",p.direct(),p.horizontal(),(long)p.b().y()-p.a().y()));lines.add("Exakter quadratischer XYZ-Abstand: "+p.squared()+" · max.2016 Paarvergleiche");}}
                case POLYLINE->{var p=polyline();lines.add("Nur diese Dimension, gespeicherte Reihenfolge; fremde Punkte übersprungen");lines.add("Offene Folge: "+p.legs()+" Abschnitte · "+p.zeroLegs()+" Nullabschnitte");lines.add(String.format(Locale.ROOT,"Summen XZ %.6f B · direkt XYZ %.6f B",p.horizontal(),p.direct()));lines.add("Koordinatenanstieg "+p.ascent()+" B · Koordinatenabstieg "+p.descent()+" B");lines.add(String.format(Locale.ROOT,"Zusätzlicher Rückschluss letzter→erster XYZ %.6f B (NICHT in Summe)",p.closingDistance()));lines.add("Keine Optimierung, Route, Hindernisprüfung, Laufstrecke oder Bewegungsaufzeichnung");}
            }
            lines.add("Eingaben in Speicherfolge (IDs/Namen/Koordinaten sichtbar):");
            for(var p:kind==Kind.CENSUS?all:points)lines.add("#"+p.id()+": "+WaypointBook.clipboard(p));
            lines.add("Eingefrorener RAM-Stand · Koordinatenarithmetik ohne Blockzentrumversatz · kein Export, Zielwechsel, Weltlesen oder Speichern");
            return List.copyOf(lines);
        }
    }
}
