package dev.unknownnova.core.features.combined;

/** Platform-free Meteor factor / LiquidBounce angle zoom. Continuous output preserves the
 * fractional FOV that the source client has to reinsert into its integer FOV pipeline.
 * Monotonic time; re-press/scroll retarget the displayed value, not an old endpoint.
 */
public final class ZoomDynamics {
    private int model=-1,curve;
    private boolean held;
    private double value=1,configured,blend,base=90,from=90,target=90,current=90,duration;
    private long last,started;
    public void reset(){model=-1;held=false;value=1;blend=0;}
    public boolean held(){return held;}
    public boolean tail(){return model==1?blend>0:model==2&&current!=base;}
    public double scaling(){return model==1?1+(value-1)*cubic(blend):model==2&&current>0?base/current:1;}
    public double sample(int next,boolean pressed,boolean context,double vanillaBase,double option,boolean smooth,int easing,double durationFactor,long now){
        if(next<1||next>2||!Double.isFinite(vanillaBase)||vanillaBase<1||vanillaBase>=180||!Double.isFinite(option)||option<1||option>1_000_000||easing<0||easing>6||!Double.isFinite(durationFactor)||durationFactor<0||durationFactor>10)throw new IllegalArgumentException("Zoom state");
        if(!context){reset();return 1;}
        if(model!=next){reset();model=next;last=started=now;configured=option;value=next==1?option:1;base=vanillaBase;from=target=current=base;}
        if(now<last)now=last;
        double seconds=Math.min(1,elapsed(now,last)/1_000_000_000d);last=now;base=vanillaBase;curve=easing;
        if(model==1){
            if(pressed&&!held&&blend==0){value=option;blend=.001;}
            if(configured!=option){configured=option;value=option;}
            blend=smooth?Math.max(0,Math.min(1,blend+(pressed?seconds:-seconds)*5)):pressed?1:0;
            held=pressed;return 1/(1+(value-1)*cubic(blend));
        }
        current=at(now);
        if(pressed!=held||pressed&&configured!=option||!pressed&&target!=base){
            held=pressed;configured=option;retarget(pressed?Math.max(1,Math.min(179,option)):base,durationFactor,now);
        }
        current=at(now);return current/base;
    }
    public boolean scroll(double steps,double meteorSensitivity,double liquidSpeed,double durationFactor,long now){
        if(!Double.isFinite(durationFactor)||durationFactor<0||durationFactor>10)throw new IllegalArgumentException("Scroll duration");
        if(!held||!Double.isFinite(steps)||steps==0)return false;
        if(model==1){if(meteorSensitivity<=0||!Double.isFinite(meteorSensitivity))return false;value=Math.max(1,Math.min(1_000_000,value+steps*.25*meteorSensitivity*value));return true;}
        if(model!=2||!Double.isFinite(liquidSpeed)||liquidSpeed<.5||liquidSpeed>8)return false;
        // Kotlin round uses ties-to-even, unlike Java Math.round.
        now=Math.max(last,now);current=at(now);retarget(Math.max(1,Math.min(179,target-Math.rint(steps*liquidSpeed))),durationFactor,now);return true;
    }
    private void retarget(double next,double speed,long now){from=current;target=next;started=now;duration=speed*Math.abs(target-from)*1_000_000d;}
    private static long elapsed(long now,long start){long delta=now-start;return delta<0?Long.MAX_VALUE:delta;}
    private double at(long now){double t=duration<=0?1:Math.min(1,elapsed(now,started)/duration);return t>=1 || curve==6?target:from+(target-from)*ease(curve,t);}
    public static double cubic(double x){return x<.5?4*x*x*x:1-Math.pow(-2*x+2,3)/2;}
    public static double ease(int curve,double x){
        if(curve<0||curve>6||!Double.isFinite(x))throw new IllegalArgumentException("Easing");x=Math.max(0,Math.min(1,x));
        return switch(curve){case 0->x;case 1->x*x;case 2->1-(1-x)*(1-x);case 3->2*(1-x)*x*x+x*x;case 4->x==0?0:Math.pow(2,10*x-10);case 5->x==1?1:1-Math.pow(2,-10*x);default->1;};
    }
    /** Meteor's sensitivity reduction expressed at the final mouse delta, without ever
     * modifying/saving Options.sensitivity. Vanilla's cubic transfer is respected. */
    public static double mouseScale(double sensitivity,double scaling){
        if(!Double.isFinite(sensitivity)||sensitivity<0||sensitivity>1||!Double.isFinite(scaling)||scaling<=0)throw new IllegalArgumentException("Mouse scale");
        double original=sensitivity*.6+.2,adjusted=(sensitivity/Math.max(scaling*.5,1))*.6+.2;
        return Math.pow(adjusted/original,3);
    }
}
