package dev.unknownnova.core.features.combined;

/** Pinned Meteor/LiquidBounce sprint policies; no event bus, game state or packets. */
public final class SprintRules {
    private SprintRules() {}
    public record State(float forward,float sideways,boolean water,boolean underwater,boolean shallow,
                        boolean restricted,boolean blind,int food,boolean creative,boolean collision,
                        boolean minorCollision,boolean sneak,boolean usingItem) {}
    /** Models1/2 Meteor Strict/Rage,3/4 LiquidBounce Legit/Omnidirectional.
     * Legacy is deliberately still FeatureRules.sprint and cannot enter this method. */
    public static boolean desired(int model,State s,boolean stationary,boolean waterStop,
                                  boolean ignoreBlind,boolean ignoreHunger,boolean ignoreCollision,
                                  boolean stopSneak,boolean stopUsing){
        if(model<1||model>4||s==null)throw new IllegalArgumentException("Sprint model/state");
        if(!Float.isFinite(s.forward)||!Float.isFinite(s.sideways))return false;
        boolean moving=Math.abs(s.forward)>1e-5f||Math.abs(s.sideways)>1e-5f;
        if(model==2)return !(waterStop&&s.water) && (stationary || Math.abs(s.forward)+Math.abs(s.sideways)>(s.underwater?1e-5f:.8f));
        if(model==1)return !(waterStop&&s.water) && s.forward>(s.underwater?1e-5f:.8f)
            && !s.shallow && !s.restricted && (s.food>6||s.creative) && (!s.collision||s.minorCollision);
        if(!moving || model==3 && s.forward<=1e-5f || stopSneak&&s.sneak || stopUsing&&s.usingItem)return false;
        return (!s.restricted||ignoreBlind&&s.blind) && (s.food>6||s.creative||ignoreHunger)
            && (!s.collision||s.minorCollision||ignoreCollision);
    }
    public static boolean directionalJump(int model){return model==2||model==4;}
    public static boolean moving(float forward,float sideways){return Float.isFinite(forward)&&Float.isFinite(sideways)&&(Math.abs(forward)>1e-5f||Math.abs(sideways)>1e-5f);}
    /** Positive Minecraft sideways input points left; only the jump impulse rotates. */
    public static float jumpYaw(float yaw,float forward,float sideways){
        if(!Float.isFinite(yaw)||!Float.isFinite(forward)||!Float.isFinite(sideways))throw new IllegalArgumentException("Sprint direction");
        if(!moving(forward,sideways))return yaw;
        double angle=yaw-Math.toDegrees(Math.atan2(sideways,forward));
        return (float)(angle-Math.floor((angle+180)/360)*360);
    }
}
