package dev.unknownnova.core.features.combined;

import java.util.List;

/** Pure bounded editor-local snapping. No settings, world or persistent mode state.
 * Priority: Shift viewport anchors, nearest other-card anchor (stable list/anchor order), grid.
 * Snaps only feasible coordinates; cards may overlap. A guide describes a chosen card anchor,
 * not collision avoidance or a promise about differently sized live HUD content.
 */
public final class HudAlignment {
    public static final int MAX_ANCHORS=HudLayoutTools.MAX_CARDS-1;
    private HudAlignment(){}
    public record Axis(double pixel,Double guide) {}
    public static Axis axis(int viewport,int size,double pixel,boolean viewportSnap,int grid,List<HudRules.Panel> others,boolean horizontal){
        if(viewport<1 || size<1 || size>viewport || !Double.isFinite(pixel) || (grid!=0 && grid!=8 && grid!=16 && grid!=32) || others==null || others.size()>MAX_ANCHORS)throw new IllegalArgumentException("HUD alignment bounds");
        for(var p:others){
            if(p==null || p.width()<1 || p.height()<1 || p.x()<0 || p.y()<0)throw new IllegalArgumentException("HUD target bounds");
            long end=horizontal?(long)p.x()+p.width():(long)p.y()+p.height();
            if(end>viewport)throw new IllegalArgumentException("HUD target outside viewport");
        }
        int margin=Math.min(4,(viewport-size)/2),travel=viewport-size-2*margin;
        double min=margin,max=margin+travel,clamped=Math.max(min,Math.min(max,pixel));
        if(travel==0)return new Axis(clamped,null);
        double limit=Math.min(6,travel/4d);
        if(viewportSnap){
            double best=Double.POSITIVE_INFINITY,value=clamped;
            for(int p=0;p<=100;p+=50){double candidate=margin+travel*(p/100d),distance=Math.abs(pixel-candidate);if(distance<=limit && distance<best){best=distance;value=candidate;}}
            // Shift retains its established edge/center-only semantics; it bypasses card/grid modes.
            return new Axis(value,null);
        }
        double best=Double.POSITIVE_INFINITY,value=clamped;Double guide=null;
        for(var p:others){
            int start=horizontal?p.x():p.y(),extent=horizontal?p.width():p.height();
            for(int target=0;target<3;target++)for(int own=0;own<3;own++){
                double anchor=start+extent*(target/2d),candidate=anchor-size*(own/2d),distance=Math.abs(pixel-candidate);
                if(candidate>=min && candidate<=max && distance<=limit && distance<best){best=distance;value=candidate;guide=anchor;}
            }
        }
        if(guide!=null)return new Axis(value,guide);
        if(grid!=0){
            double candidate=Math.round(clamped/grid)*(double)grid;
            if(candidate>=min && candidate<=max)value=candidate;
        }
        return new Axis(value,null);
    }
}
