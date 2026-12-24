package dev.unknownnova.core.features.combined;

import dev.unknownnova.core.Setting;
import java.util.Objects;
import java.util.List;

/** One editor-local transaction over EXISTING percentage settings. No writes until release.
 * Cancel never rolls back someone else's later setting edits. Geometry is frozen during a drag.
 */
public final class HudPlacement {
    private final Setting<Double> x,y;
    private final int cardWidth,cardHeight;
    private boolean active,moved;
    private Double guideX,guideY;
    public Double guideX(){return guideX;}public Double guideY(){return guideY;}
    private int width,height;
    private long startXRevision,startYRevision;
    private double startX,startY,nextX,nextY,offsetX,offsetY,pointerX,pointerY;
    public HudPlacement(Setting<Double> x,Setting<Double> y,int cardWidth,int cardHeight){
        this.x=Objects.requireNonNull(x);this.y=Objects.requireNonNull(y);
        if(x==y || cardWidth<1 || cardHeight<1)throw new IllegalArgumentException("HUD definition");
        this.cardWidth=cardWidth;this.cardHeight=cardHeight;
    }
    public boolean active(){return active;}
    public double x(){return active?nextX:x.value();}
    public double y(){return active?nextY:y.value();}
    public HudRules.Panel layout(int width,int height){return HudRules.panel(width,height,cardWidth,cardHeight,x(),y());}
    private static void finite(double a,double b){if(!Double.isFinite(a)||!Double.isFinite(b))throw new IllegalArgumentException("Non-finite pointer");}
    public boolean begin(int width,int height,double mouseX,double mouseY){
        finite(mouseX,mouseY);if(active)return false;
        var bounds=layout(width,height);
        if(mouseX<bounds.x() || mouseY<bounds.y() || mouseX>=bounds.x()+bounds.width() || mouseY>=bounds.y()+bounds.height())return false;
        this.width=width;this.height=height;startXRevision=x.revision();startYRevision=y.revision();startX=nextX=x.value();startY=nextY=y.value();
        offsetX=mouseX-bounds.x();offsetY=mouseY-bounds.y();pointerX=mouseX;pointerY=mouseY;moved=false;guideX=guideY=null;active=true;return true;
    }
    public boolean move(int width,int height,double mouseX,double mouseY,boolean snap){return move(width,height,mouseX,mouseY,snap,0,List.of());}
    public boolean move(int width,int height,double mouseX,double mouseY,boolean snap,int grid,List<HudRules.Panel> others){
        if(!active)return false;
        if(width!=this.width || height!=this.height || x.revision()!=startXRevision || y.revision()!=startYRevision || !Objects.equals(x.value(),startX) || !Objects.equals(y.value(),startY)){cancel();return false;}
        finite(mouseX,mouseY);moved|=mouseX!=pointerX || mouseY!=pointerY;
        if(moved){
            var initial=HudRules.panel(width,height,cardWidth,cardHeight,startX,startY);
            double rawX=mouseX-offsetX,rawY=mouseY-offsetY;
            var ax=HudAlignment.axis(width,initial.width(),rawX,snap,grid,others,true);
            var ay=HudAlignment.axis(height,initial.height(),rawY,snap,grid,others,false);
            boolean assisted=snap || grid!=0 || !others.isEmpty();
            nextX=alignedAxis(width,initial.width(),ax.pixel(),rawX,initial.x(),startX,assisted);nextY=alignedAxis(height,initial.height(),ay.pixel(),rawY,initial.y(),startY,assisted);
            guideX=ax.guide();guideY=ay.guide();
        }
        return true;
    }
    public boolean finish(int width,int height,double mouseX,double mouseY,boolean snap){return finish(width,height,mouseX,mouseY,snap,0,List.of());}
    public boolean finish(int width,int height,double mouseX,double mouseY,boolean snap,int grid,List<HudRules.Panel> others){
        if(!move(width,height,mouseX,mouseY,snap,grid,others))return false;
        double px=nextX,py=nextY;active=false;
        x.validate(px);y.validate(py);x.set(px);y.set(py);return true;
    }
    public void cancel(){active=false;guideX=guideY=null;}
    private static double alignedAxis(int viewport,int size,double pixel,double raw,int original,double percent,boolean assisted){
        int margin=Math.min(4,(viewport-size)/2),travel=viewport-size-2*margin;
        // A clamped/snapped pixel can equal the already-rounded start with nonzero travel.
        // Only the RAW unchanged axis (no aid) retains exact percentages; movement to an
        // endpoint must commit 0/100 even if both render at the same pixel in a tiny viewport.
        if(travel==0 || !assisted && raw==original)return percent;
        return Math.max(0,Math.min(100,(pixel-margin)/travel*100));
    }
    private static double axis(int viewport,int size,double pixel,int original,double percent,boolean snap){
        int margin=Math.min(4,(viewport-size)/2),travel=viewport-size-2*margin;
        if(travel==0)return percent;
        if(snap){
            double limit=Math.min(6,travel/4d),best=Double.POSITIVE_INFINITY,result=Double.NaN;
            for(int p=0;p<=100;p+=50){double distance=Math.abs(pixel-(margin+travel*(p/100d)));if(distance<=limit && distance<best){best=distance;result=p;}}
            if(!Double.isNaN(result))return result;
        }
        return pixel==original?percent:Math.max(0,Math.min(100,(pixel-margin)/travel*100));
    }
    public HudLayoutTools.Position nudgeTarget(int width,int height,int dx,int dy){
        if(Math.abs((long)dx)>10 || Math.abs((long)dy)>10)throw new IllegalArgumentException("HUD nudge");
        var b=layout(width,height);
        return new HudLayoutTools.Position(axis(width,b.width(),(double)b.x()+dx,b.x(),x.value(),false),axis(height,b.height(),(double)b.y()+dy,b.y(),y.value(),false));
    }
    public void nudge(int width,int height,int dx,int dy){
        if(active)return;var next=nudgeTarget(width,height,dx,dy);x.validate(next.x());y.validate(next.y());x.set(next.x());y.set(next.y());
    }
}
