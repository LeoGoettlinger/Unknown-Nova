package dev.unknownnova.core.features.combined;

import java.util.Objects;
import java.util.function.IntUnaryOperator;

/** Pure inventory-selection, bounded search and real-time constraint rules.
 * Adapted from LiquidBounce AutoTool/InventoryConstraints, not its inventory scheduler. */
public final class ToolInventoryRules {
    private ToolInventoryRules() {}
    /** Hotbar wins equal scores; inventory ties retain ascending source order. */
    public static int best(double[] scores,int selected,boolean inventory){
        if(scores.length!=36 || selected<0 || selected>8)throw new IllegalArgumentException("Tool snapshot");
        int best=selected;
        for(int i=0;i<(inventory?36:9);i++){
            if(!Double.isFinite(scores[i]))throw new IllegalArgumentException("Tool score");
            if(scores[i]>scores[best] || scores[i]>=0 && scores[i]==scores[best] && i<9 && (best>=9 || Math.abs(i-selected)<Math.abs(best-selected)))best=i;
        }
        return scores[best]>=0?best:-1;
    }
    public static int anchor(boolean[] empty,int selected){
        if(empty.length!=9 || selected<0 || selected>8)throw new IllegalArgumentException("Tool anchor");
        for(int i=0;i<9;i++)if(empty[i])return i;
        return selected;
    }
    public static boolean constraints(boolean moving,boolean rotating,boolean breaking,boolean noMove,boolean noRotate,boolean notBreaking){
        return !(moving && noMove || rotating && noRotate || breaking && notBreaking);
    }
    public static boolean range(int min,int max){return min>=0 && max<=1000 && min<=max;}
    /** Block-center distance from actual eyes, including vertical separation. */
    public static boolean near(double eyesX,double eyesY,double eyesZ,int x,int y,int z,double distance){
        if(!Double.isFinite(eyesX)||!Double.isFinite(eyesY)||!Double.isFinite(eyesZ)||!Double.isFinite(distance)||distance<3||distance>50)throw new IllegalArgumentException("Bed distance");
        double dx=x+.5-eyesX,dy=y+.5-eyesY,dz=z+.5-eyesZ;
        return dx*dx+dy*dy+dz*dz<=distance*distance;
    }
    /** Cube cursor visits every possible center once; adapters bound work and loaded reads. */
    public static int offset(int cursor,int radius,int axis){
        if(radius<3||radius>50||axis<0||axis>2||cursor<0||cursor>=volume(radius))throw new IllegalArgumentException("Bed cursor");
        int side=radius*2+1;return (axis==0?cursor%side:axis==1?cursor/side%side:cursor/(side*side))-radius;
    }
    public static int volume(int radius){if(radius<3||radius>50)throw new IllegalArgumentException("Bed radius");int side=radius*2+1;return side*side*side;}
    /** Stable sampled start delay and per-click cooldown in monotonic milliseconds.
     * Same-tick hook repetition does not accelerate time or resample a request. */
    public static final class Gate {
        private Object key;
        private long started,last,clicked;
        private int wait,gap;
        private boolean hasClick;
        public boolean ready(Object candidate,long now,int min,int max,IntUnaryOperator random){
            Objects.requireNonNull(random);
            if(candidate==null || !range(min,max)){interrupt();return false;}
            if(now<last){reset();}last=now;
            if(!candidate.equals(key)){key=candidate;started=now;wait=sample(min,max,random);}
            return now-started>=wait && (!hasClick || now-clicked>=gap);
        }
        public void clicked(long now,int min,int max,IntUnaryOperator random){
            if(!range(min,max))throw new IllegalArgumentException("Tool click range");
            gap=sample(min,max,random);clicked=now;hasClick=true;interrupt();last=now;
        }
        private static int sample(int min,int max,IntUnaryOperator random){int n=random.applyAsInt(max-min+1);if(n<0||n>max-min)throw new IllegalArgumentException("Tool random bound");return min+n;}
        public void interrupt(){key=null;}
        public void reset(){interrupt();hasClick=false;last=0;}
    }
}
