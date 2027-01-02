package dev.unknownnova.core.features.combined;

/** Donut Aim Assist math (MIT), isolated from game state for deterministic contracts. */
public final class AimAssistRules {
    private AimAssistRules(){}
    public record Delta(float yaw,float pitch,double angle){}
    public static double height(int part){return switch(part){case 0->.83;case 1->.56;case 2->.22;default->throw new IllegalArgumentException("Aim part");};}
    public static Delta delta(double dx,double dy,double dz,float yaw,float pitch,double fov){
        if(!Double.isFinite(dx)||!Double.isFinite(dy)||!Double.isFinite(dz)||!Float.isFinite(yaw)||!Float.isFinite(pitch)||!Double.isFinite(fov)||fov<0||fov>360)throw new IllegalArgumentException("Aim geometry");
        if(dx*dx+dy*dy+dz*dz<1e-8)return null;
        float y=(float)Math.toDegrees(Math.atan2(-dx,dz))-yaw;y%=360;if(y>=180)y-=360;if(y< -180)y+=360;
        float p=(float)-Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz)))-pitch;double angle=Math.hypot(y,p);return angle>fov*.5?null:new Delta(y,p,angle);
    }
    public static double fraction(double angle,double speed,double seconds){
        if(!Double.isFinite(angle)||angle<0||!Double.isFinite(speed)||speed<.01||speed>1||!Double.isFinite(seconds)||seconds<0)throw new IllegalArgumentException("Aim smoothing");
        if(angle<=.45)return 0;double near=Math.pow(Math.min(angle/12,1),2.2);return -Math.expm1(Math.log1p(-speed*.18*near)*60*Math.min(seconds,.05));
    }
    public static double frameSeconds(long previous,long now){return previous==0?1d/60:Math.clamp((now-previous)/1_000_000_000d,0,.05);}
}
