package dev.unknownnova.core.features.combined;

import java.util.*;

/** Own bounded unit-block wire geometry. No block shapes, world reads or visibility inference. */
public final class AmethystMarkers {
    private AmethystMarkers(){}
    public record Line(double x1,double y1,double z1,double x2,double y2,double z2,int color){}
    public static List<Line> lines(List<ObservationRules.Hit> hits){
        Objects.requireNonNull(hits);if(hits.size()>ObservationRules.Amethyst.LIMIT)throw new IllegalArgumentException("Marker limit");
        var lines=new ArrayList<Line>(hits.size()*12);
        for(var hit:hits){
            Objects.requireNonNull(hit);
            for(int a=0;a<2;a++)for(int b=0;b<2;b++){
                int color=hit.kind().color();double x=hit.x(),y=hit.y(),z=hit.z();
                lines.add(new Line(x,y+a,z+b,x+1,y+a,z+b,color));
                lines.add(new Line(x+a,y,z+b,x+a,y+1,z+b,color));
                lines.add(new Line(x+a,y+b,z,x+a,y+b,z+1,color));
            }
        }
        return List.copyOf(lines);
    }
}
