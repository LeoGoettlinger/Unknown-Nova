package dev.unknownnova.core.features.timers;

import dev.unknownnova.core.Setting;
import dev.unknownnova.core.features.combined.HudPlacement;
import java.util.List;

/** Donut ProgressBarSettings behavior adapted (MIT); own bounded in-memory state. Explicit Nova profiles may snapshot it.
 * Manual milestones/counter only, never automatic world detection or a second timer engine.
 */
public final class ProgressMilestones {
    public static final int STAGES=3, MAX_BASES=999999, WIDTH=216, HEIGHT=124, MARGIN=4;
    private final Setting<Integer> stages=Setting.integer("completed-stages","Abgeschlossene Stufen",0,0,STAGES);
    private final Setting<Integer> bases=Setting.integer("bases-found","Funde (manuell)",0,0,MAX_BASES);
    private final Setting<Double> x=Setting.decimal("hud-x","HUD X in %",0,0,100);
    private final Setting<Double> y=Setting.decimal("hud-y","HUD Y in %",0,0,100);
    private final Setting<Integer> scale=Setting.integer("hud-scale","HUD-Größe in % (50–200)",100,50,200);
    private final Setting<Integer> palette=Setting.integer("hud-palette","Palette 0=Nova 1=Ozean 2=Sonnenuntergang",0,0,2);
    private final Setting<Integer> opacity=Setting.integer("hud-opacity","Paneldeckkraft in % (Text bleibt)",100,0,100);
    public List<Setting<?>> settings(){return List.of(stages,bases,x,y,scale,palette,opacity);}
    public ProgressStyle.Style appearance(){return new ProgressStyle.Style(scale.value(),palette.value(),opacity.value());}
    public void setScalePercent(int value){scale.set(value);}
    public void setPalette(int value){palette.set(value);}
    public void setOpacityPercent(int value){opacity.set(value);}
    public int completed(){return stages.value();}
    public int bases(){return bases.value();}
    public double xPercent(){return x.value();}
    public double yPercent(){return y.value();}
    public void setCompleted(int value){stages.set(value);}
    public void setBases(int value){bases.set(value);}
    public void setXPercent(double value){x.set(value);}
    public void setYPercent(double value){y.set(value);}
    public void resetPosition(){x.reset();y.reset();}
    public boolean completed(int stage){if(stage<0 || stage>=STAGES)throw new IndexOutOfBoundsException(stage);return stage<completed();}
    public record Bounds(int x,int y,int width,int height) {}
    /** Move the existing normalized position, retaining an axis with no available travel.
     * Percent values/profile keys are unchanged; this neither activates nor touches timers.
     */
    public void positionAt(int screenWidth,int screenHeight,double left,double top){positionAt(screenWidth,screenHeight,left,top,false);}
    public void positionAt(int screenWidth,int screenHeight,double left,double top,boolean snap){
        if(!Double.isFinite(left) || !Double.isFinite(top))throw new IllegalArgumentException("Non-finite HUD position");
        var bounds=layout(screenWidth,screenHeight);
        int mx=Math.min(MARGIN,(screenWidth-bounds.width())/2),my=Math.min(MARGIN,(screenHeight-bounds.height())/2);
        int tx=screenWidth-bounds.width()-2*mx,ty=screenHeight-bounds.height()-2*my;
        double nextX=tx==0 || left==bounds.x()?xPercent():Math.max(0,Math.min(100,(left-mx)/tx*100));
        double nextY=ty==0 || top==bounds.y()?yPercent():Math.max(0,Math.min(100,(top-my)/ty*100));
        if(snap){
            double sx=snapPercent(left,mx,tx),sy=snapPercent(top,my,ty);
            if(!Double.isNaN(sx))nextX=sx;if(!Double.isNaN(sy))nextY=sy;
        }
        x.validate(nextX);y.validate(nextY);x.set(nextX);y.set(nextY);
    }
    /** Only viewport edges/center; at most six logical GUI pixels, reduced for tiny travel.
     * Equal-distance ties prefer the lower percentage, independent of drag direction.
     */
    private static double snapPercent(double pixel,int margin,int travel){
        if(travel==0)return Double.NaN;
        double limit=Math.min(6,travel/4d),best=Double.POSITIVE_INFINITY,result=Double.NaN;
        for(int percent=0;percent<=100;percent+=50){
            double distance=Math.abs(pixel-(margin+travel*(percent/100d)));
            if(distance<=limit && distance<best){best=distance;result=percent;}
        }
        return result;
    }
    /** Keyboard displacement in logical GUI pixels, not percentage steps or physical pixels. */
    public void nudge(int screenWidth,int screenHeight,int dx,int dy){
        if(dx < -10 || dx > 10 || dy < -10 || dy > 10)throw new IllegalArgumentException("Invalid HUD nudge");
        var bounds=layout(screenWidth,screenHeight);
        positionAt(screenWidth,screenHeight,(double)bounds.x()+dx,(double)bounds.y()+dy);
    }
    /** Same deferred transaction as the shared HUD editor. No pending setting writes or rollback.
     * External edits win; cancel never restores stale values over another editor/profile action.
     */
    public static final class Drag {
        private final ProgressMilestones progress;private HudPlacement placement;private long scaleRevision=-1;
        public Drag(ProgressMilestones progress){this.progress=java.util.Objects.requireNonNull(progress);geometryCurrent();}
        private boolean geometryCurrent(){
            long current=progress.scale.revision();if(current==scaleRevision)return true;
            if(placement!=null)placement.cancel();var style=progress.appearance();placement=new HudPlacement(progress.x,progress.y,style.width(),style.height());scaleRevision=current;return false;
        }
        public boolean active(){geometryCurrent();return placement.active();}
        public Bounds layout(int width,int height){geometryCurrent();var b=placement.layout(width,height);return new Bounds(b.x(),b.y(),b.width(),b.height());}
        public boolean begin(int width,int height,double mouseX,double mouseY){geometryCurrent();return placement.begin(width,height,mouseX,mouseY);}
        public boolean move(int width,int height,double mouseX,double mouseY){return move(width,height,mouseX,mouseY,false);}
        public boolean move(int width,int height,double mouseX,double mouseY,boolean snap){return geometryCurrent() && placement.move(width,height,mouseX,mouseY,snap);}
        public boolean finish(int width,int height,double mouseX,double mouseY){return finish(width,height,mouseX,mouseY,false);}
        public boolean finish(int width,int height,double mouseX,double mouseY,boolean snap){return geometryCurrent() && placement.finish(width,height,mouseX,mouseY,snap);}
        public void cancel(){placement.cancel();}
    }
    public Bounds layout(int screenWidth,int screenHeight){
        if(screenWidth<1 || screenHeight<1)throw new IllegalArgumentException("Empty viewport");
        // Fit panel geometry even in tiny windows. Content is clipped by the renderer.
        var style=appearance();int w=Math.min(style.width(),screenWidth),h=Math.min(style.height(),screenHeight);
        int marginX=Math.min(MARGIN,(screenWidth-w)/2),marginY=Math.min(MARGIN,(screenHeight-h)/2);
        int travelX=screenWidth-w-2*marginX,travelY=screenHeight-h-2*marginY;
        return new Bounds(marginX+(int)Math.round(travelX*xPercent()/100),marginY+(int)Math.round(travelY*yPercent()/100),w,h);
    }
}
