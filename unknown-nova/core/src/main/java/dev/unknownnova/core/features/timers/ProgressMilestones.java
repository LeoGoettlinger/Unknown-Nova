package dev.unknownnova.core.features.timers;

import dev.unknownnova.core.Setting;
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
    public List<Setting<?>> settings(){return List.of(stages,bases,x,y);}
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
    public void positionAt(int screenWidth,int screenHeight,double left,double top){
        if(!Double.isFinite(left) || !Double.isFinite(top))throw new IllegalArgumentException("Non-finite HUD position");
        var bounds=layout(screenWidth,screenHeight);
        int mx=Math.min(MARGIN,(screenWidth-bounds.width())/2),my=Math.min(MARGIN,(screenHeight-bounds.height())/2);
        int tx=screenWidth-bounds.width()-2*mx,ty=screenHeight-bounds.height()-2*my;
        double nextX=tx==0 || left==bounds.x()?xPercent():Math.max(0,Math.min(100,(left-mx)/tx*100));
        double nextY=ty==0 || top==bounds.y()?yPercent():Math.max(0,Math.min(100,(top-my)/ty*100));
        x.validate(nextX);y.validate(nextY);x.set(nextX);y.set(nextY);
    }
    /** One preview-local gesture; no singleton, pixel persistence, or dependency on a game event bus. */
    public static final class Drag {
        private final ProgressMilestones progress;
        private boolean active;
        private int width,height;
        private double offsetX,offsetY,startX,startY;
        public Drag(ProgressMilestones progress){this.progress=java.util.Objects.requireNonNull(progress);}
        public boolean active(){return active;}
        public boolean begin(int width,int height,double mouseX,double mouseY){
            if(!Double.isFinite(mouseX) || !Double.isFinite(mouseY))throw new IllegalArgumentException("Non-finite pointer");
            var bounds=progress.layout(width,height);
            if(active || mouseX<bounds.x() || mouseY<bounds.y() || mouseX>=bounds.x()+bounds.width() || mouseY>=bounds.y()+bounds.height())return false;
            startX=progress.xPercent();startY=progress.yPercent();
            this.width=width;this.height=height;offsetX=mouseX-bounds.x();offsetY=mouseY-bounds.y();active=true;
            return true;
        }
        public boolean move(int width,int height,double mouseX,double mouseY){
            if(!active)return false;
            if(width!=this.width || height!=this.height){cancel();return false;}
            progress.positionAt(width,height,mouseX-offsetX,mouseY-offsetY);return true;
        }
        public boolean finish(int width,int height,double mouseX,double mouseY){
            if(!active)return false;
            boolean handled=move(width,height,mouseX,mouseY);active=false;return handled;
        }
        public void cancel(){
            if(active){progress.setXPercent(startX);progress.setYPercent(startY);active=false;}
        }
    }
    public Bounds layout(int screenWidth,int screenHeight){
        if(screenWidth<1 || screenHeight<1)throw new IllegalArgumentException("Empty viewport");
        // Fit panel geometry even in tiny windows. Content is clipped by the renderer.
        int w=Math.min(WIDTH,screenWidth),h=Math.min(HEIGHT,screenHeight);
        int marginX=Math.min(MARGIN,(screenWidth-w)/2),marginY=Math.min(MARGIN,(screenHeight-h)/2);
        int travelX=screenWidth-w-2*marginX,travelY=screenHeight-h-2*marginY;
        return new Bounds(marginX+(int)Math.round(travelX*xPercent()/100),marginY+(int)Math.round(travelY*yPercent()/100),w,h);
    }
}
