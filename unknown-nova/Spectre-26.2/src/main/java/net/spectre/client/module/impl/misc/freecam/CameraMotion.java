package net.spectre.client.module.impl.misc.freecam;

/** Camera-only arithmetic adapted from Donut's normalized, sprint-boosted flight; no player/world access. */
public final class CameraMotion {
    private static final double WORLD_EDGE=29_999_984;
    public record Position(double x,double y,double z) { }
    private CameraMotion() { }

    public static Position step(Position position,double ahead,double side,double rise,double yaw,double pitch,
                                double speed,double verticalSpeed,double boost,boolean sprint,boolean normalize,boolean pitchMovement) {
        ahead=finite(ahead,-1,1,0);side=finite(side,-1,1,0);rise=finite(rise,-1,1,0);
        yaw=Double.isFinite(yaw)?Math.IEEEremainder(yaw,360):0;
        double yr=Math.toRadians(yaw),pr=Math.toRadians(pitchMovement?finite(pitch,-90,90,0):0);
        double dx=-Math.sin(yr)*Math.cos(pr)*ahead+Math.cos(yr)*side;
        double dy=-Math.sin(pr)*ahead+rise;
        double dz=Math.cos(yr)*Math.cos(pr)*ahead+Math.sin(yr)*side;
        double length=Math.sqrt(dx*dx+dy*dy+dz*dz);
        if(normalize&&length>1e-8){dx/=length;dy/=length;dz/=length;}
        double step=finite(speed,0,50,1)*(sprint?finite(boost,1,10,3):1);
        return new Position(
            finite(finite(position.x,-WORLD_EDGE,WORLD_EDGE,0)+dx*step,-WORLD_EDGE,WORLD_EDGE,0),
            finite(finite(position.y,-2048,4096,0)+dy*step*finite(verticalSpeed,.2,5,1),-2048,4096,0),
            finite(finite(position.z,-WORLD_EDGE,WORLD_EDGE,0)+dz*step,-WORLD_EDGE,WORLD_EDGE,0));
    }
    private static double finite(double value,double min,double max,double fallback){return Double.isFinite(value)?Math.clamp(value,min,max):fallback;}
}
