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
    public Bounds layout(int screenWidth,int screenHeight){
        if(screenWidth<1 || screenHeight<1)throw new IllegalArgumentException("Empty viewport");
        // Fit panel geometry even in tiny windows. Content is clipped by the renderer.
        int w=Math.min(WIDTH,screenWidth),h=Math.min(HEIGHT,screenHeight);
        int marginX=Math.min(MARGIN,(screenWidth-w)/2),marginY=Math.min(MARGIN,(screenHeight-h)/2);
        int travelX=screenWidth-w-2*marginX,travelY=screenHeight-h-2*marginY;
        return new Bounds(marginX+(int)Math.round(travelX*xPercent()/100),marginY+(int)Math.round(travelY*yPercent()/100),w,h);
    }
}
