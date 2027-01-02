package dev.unknownnova.core.features.combined;

/** Camera-only math adapted from Donut Freecam (MIT). No player, packet or world access. */
public final class FreecamMotion {
    private FreecamMotion(){}
    public record Position(double x,double y,double z){public Position{if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))throw new IllegalArgumentException("Finite camera position required");}}
    public record Rotation(float yaw,float pitch){}
    public static Rotation turn(float yaw,float pitch,double dx,double dy){
        if(!Float.isFinite(yaw)||!Float.isFinite(pitch)||!Double.isFinite(dx)||!Double.isFinite(dy))throw new IllegalArgumentException("Finite camera rotation required");
        double next=(yaw+dx*.15)%360;return new Rotation((float)(next>=180?next-360:next< -180?next+360:next),(float)Math.clamp(pitch+dy*.15,-90,90));
    }
    public static Position move(Position p,float yaw,float pitch,int forward,int right,int up,double speed,double boost,boolean sprint){
        if(p==null||!Float.isFinite(yaw)||!Float.isFinite(pitch)||Math.abs(pitch)>90||forward< -1||forward>1||right< -1||right>1||up< -1||up>1||!Double.isFinite(speed)||speed<.1||speed>5||!Double.isFinite(boost)||boost<1||boost>10)throw new IllegalArgumentException("Freecam movement bounds");
        double y=Math.toRadians(yaw),v=Math.toRadians(pitch);double dx=-Math.sin(y)*Math.cos(v)*forward-Math.cos(y)*right,dy=-Math.sin(v)*forward+up,dz=Math.cos(y)*Math.cos(v)*forward-Math.sin(y)*right;
        double length=Math.sqrt(dx*dx+dy*dy+dz*dz);if(length<=1e-4)return p;double distance=speed*(sprint?boost:1)/length;
        return new Position(Math.clamp(p.x+dx*distance,-29_999_984,29_999_984),Math.clamp(p.y+dy*distance,-2048,4096),Math.clamp(p.z+dz*distance,-29_999_984,29_999_984));
    }
    /** 0 Donut pitch-following/3D normalization; 1 Meteor half/full horizontal;
     * 2 LiquidBounce horizontal with independent vertical speed. Shared Nova bounds. */
    public static Position move(int model,Position p,float yaw,float pitch,int forward,int right,int up,double speed,double boost,boolean sprint){
        if(model==0)return move(p,yaw,pitch,forward,right,up,speed,boost,sprint);
        if(model<1||model>2)throw new IllegalArgumentException("Freecam motion model");
        // Reuse all legacy argument validation, without changing its numerical behavior.
        move(p,yaw,pitch,forward,right,up,speed,boost,sprint);
        double y=Math.toRadians(yaw),dx=-Math.sin(y)*forward-Math.cos(y)*right,dz=Math.cos(y)*forward-Math.sin(y)*right;
        double length=Math.hypot(dx,dz),step=speed*(model==1&&!sprint?.5:1);
        if(length>0){dx=dx/length*step;dz=dz/length*step;}
        return new Position(Math.clamp(p.x+dx,-29_999_984,29_999_984),Math.clamp(p.y+up*step,-2048,4096),Math.clamp(p.z+dz,-29_999_984,29_999_984));
    }
    /** Meteor's proportional raw-wheel law, finite/clamped to the existing Nova speed range. */
    public static double scroll(double current,double wheel,double sensitivity){
        if(!Double.isFinite(current)||current<.1||current>5||!Double.isFinite(wheel)||!Double.isFinite(sensitivity)||sensitivity<0||sensitivity>2)throw new IllegalArgumentException("Freecam scroll bounds");
        if(sensitivity==0||wheel==0)return current;
        return Math.clamp(current+wheel*.25*(sensitivity*current),.1,5);
    }
    /** Observed health loss only, not absorption/damage prediction or a packet interception. */
    public static boolean healthDropped(float previous,float current){
        return Float.isFinite(previous)&&Float.isFinite(current)&&current<previous;
    }
    public static boolean bodyMoved(Position previous,Position current){
        if(previous==null||current==null)throw new IllegalArgumentException("Body observations required");
        return previous.x!=current.x||previous.z!=current.z; // Falling/gravity alone must not cancel.
    }
    public static Position interpolate(Position from,Position to,float partial){if(from==null||to==null||!Float.isFinite(partial))throw new IllegalArgumentException("Interpolation bounds");double t=Math.clamp(partial,0,1);return new Position(from.x+(to.x-from.x)*t,from.y+(to.y-from.y)*t,from.z+(to.z-from.z)*t);}
    /** LiquidBounce-style shortest-arc interpolation, preserving fractional angles. */
    public static Rotation interpolateRotation(float fromYaw,float fromPitch,float toYaw,float toPitch,float partial){
        if(!Float.isFinite(fromYaw)||!Float.isFinite(toYaw)||!Float.isFinite(fromPitch)||!Float.isFinite(toPitch)||Math.abs(fromPitch)>90||Math.abs(toPitch)>90||!Float.isFinite(partial))throw new IllegalArgumentException("Rotation interpolation bounds");
        double t=Math.clamp(partial,0,1),delta=Math.IEEEremainder((double)toYaw-fromYaw,360);
        double yaw=Math.IEEEremainder(fromYaw+delta*t,360);
        return new Rotation((float)yaw,(float)(fromPitch+((double)toPitch-fromPitch)*t));
    }
    /** Requested X/Z motion, before collision resolution. Gravity/Y alone is not a trigger. */
    public static boolean requestedHorizontal(double x,double z){return Double.isFinite(x)&&Double.isFinite(z)&&(x!=0||z!=0);}
    /** Move only the virtual camera 90% toward the bounded received-world ray result. */
    public static Position cameraJump(Position from,Position target,double range){
        if(from==null||target==null||!Double.isFinite(range)||range<1||range>128)throw new IllegalArgumentException("Camera jump bounds");
        double distance=Math.sqrt(Math.pow(target.x-from.x,2)+Math.pow(target.y-from.y,2)+Math.pow(target.z-from.z,2));
        if(!Double.isFinite(distance)||distance>range+1e-6)throw new IllegalArgumentException("Camera ray exceeds range");
        var p=new Position(from.x+(target.x-from.x)*.9,from.y+(target.y-from.y)*.9,from.z+(target.z-from.z)*.9);
        return new Position(Math.clamp(p.x,-29_999_984,29_999_984),Math.clamp(p.y,-2048,4096),Math.clamp(p.z,-29_999_984,29_999_984));
    }

}
