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
        if(p==null||!Float.isFinite(yaw)||!Float.isFinite(pitch)||Math.abs(pitch)>90||Math.abs(forward)>1||Math.abs(right)>1||Math.abs(up)>1||!Double.isFinite(speed)||speed<.1||speed>5||!Double.isFinite(boost)||boost<1||boost>10)throw new IllegalArgumentException("Freecam movement bounds");
        double y=Math.toRadians(yaw),v=Math.toRadians(pitch);double dx=-Math.sin(y)*Math.cos(v)*forward-Math.cos(y)*right,dy=-Math.sin(v)*forward+up,dz=Math.cos(y)*Math.cos(v)*forward-Math.sin(y)*right;
        double length=Math.sqrt(dx*dx+dy*dy+dz*dz);if(length<=1e-4)return p;double distance=speed*(sprint?boost:1)/length;
        return new Position(Math.clamp(p.x+dx*distance,-29_999_984,29_999_984),Math.clamp(p.y+dy*distance,-2048,4096),Math.clamp(p.z+dz*distance,-29_999_984,29_999_984));
    }
    public static Position interpolate(Position from,Position to,float partial){if(from==null||to==null||!Float.isFinite(partial))throw new IllegalArgumentException("Interpolation bounds");double t=Math.clamp(partial,0,1);return new Position(from.x+(to.x-from.x)*t,from.y+(to.y-from.y)*t,from.z+(to.z-from.z)*t);}
}
