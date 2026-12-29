package dev.unknownnova.core.features.combined;

/** Platform-free policies shared by the consolidated implementations. No packets or game globals. */
public final class FeatureRules {
    private FeatureRules() {}
    public static boolean sprint(float forward, float sideways, boolean omnidirectional, boolean water,
                                 boolean avoidWater, boolean blocked, boolean sneaking, boolean usingItem,
                                 boolean passenger, int food, boolean creative) {
        float movement = omnidirectional ? Math.abs(forward) + Math.abs(sideways) : forward;
        return Float.isFinite(movement) && movement > .8f && !(avoidWater && water)
            && !blocked && !sneaking && !usingItem && !passenger && (food > 6 || creative);
    }
    public enum EntityKind { PLAYER,MOB,ITEM,TNT,OTHER }
    public static boolean entityTarget(EntityKind kind,boolean players,boolean mobs,boolean items,boolean tnt,boolean emptyItem){
        return switch(kind){case PLAYER->players;case MOB->mobs;case ITEM->items && !emptyItem;case TNT->tnt;case OTHER->false;};
    }
    public static boolean outlineSelection(boolean exactTypes,boolean listed,boolean legacyFamily,boolean objectFamily,boolean emptyItem,boolean ownVehicle){
        return !ownVehicle&&!emptyItem&&(exactTypes?listed:legacyFamily||objectFamily);
    }
    public static boolean outlineSelf(boolean self,boolean includeSelf,boolean firstPerson){return !self||includeSelf&&!firstPerson;}
    public static boolean outline(double distanceSquared, double range, boolean self, boolean alive,
                                  boolean spectator, boolean invisible, boolean includeInvisible) {
        return !self && alive && !spectator && (!invisible || includeInvisible)
            && Double.isFinite(distanceSquared) && distanceSquared >= 0 && Double.isFinite(range)
            && range >= 16 && range <= 256 && distanceSquared <= range * range;
    }
    public static boolean toolContext(boolean alive,boolean spectator,boolean creative,boolean allowCreative,boolean screen,
                                      boolean focused,boolean paused,boolean attack,boolean usingItem,boolean passenger,boolean blockHit){
        return alive && !spectator && (!creative || allowCreative) && !screen && focused && !paused && attack && !usingItem && !passenger && blockHit;
    }
    public static boolean toolTarget(boolean loaded,boolean air,float hardness,double distanceSquared,double reach){
        return loaded && !air && Float.isFinite(hardness) && hardness>0 && Double.isFinite(distanceSquared) && distanceSquared>=0
            && Double.isFinite(reach) && reach>0 && distanceSquared<=reach*reach;
    }
    public static boolean respawnContext(boolean world,boolean dead,boolean spectator,boolean deathScreen,boolean hardcore,boolean focused,boolean requireFocus){
        return world && dead && !spectator && deathScreen && !hardcore && (!requireFocus || focused);
    }
    public static double toolScore(float speed, boolean correct, boolean requiresCorrect,
                                   boolean damageable, int damage, int maxDamage, double minimumPercent) {
        if(!Double.isFinite(minimumPercent) || minimumPercent<0 || minimumPercent>100)throw new IllegalArgumentException("Invalid durability threshold");
        if (!Float.isFinite(speed) || speed < 0 || requiresCorrect && !correct) return -1;
        if (damageable && (maxDamage <= 0 || damage<0 || damage>=maxDamage || (maxDamage - (long)damage) * 100.0 / maxDamage < minimumPercent)) return -1;
        return speed;
    }
    /** One automatic request per observed player death, even if its screen is recreated.
     * Focus/screen interruptions reset the unsent countdown, never a sent attempt.
     * Confirmed living/new player or explicit module disable resets the gate.
     */
    public static final class RespawnGate {
        private Object owner,screen;
        private int waited;
        private boolean sent;
        public boolean tick(Object player,Object next,boolean dead,boolean eligible,int delay) {
            if (delay < 0 || delay > 200) throw new IllegalArgumentException("Invalid respawn delay");
            if(player==null || !dead){reset();return false;}
            if(player!=owner){reset();owner=player;}
            if(!eligible || next==null){screen=null;waited=0;return false;}
            if(sent)return false;
            if(next!=screen){screen=next;waited=0;}
            if(waited++<delay)return false;
            sent=true;return true;
        }
        public void reset(){owner=screen=null;waited=0;sent=false;}
    }
    /** Yield to manual scrolling until attack is released. Never restore over a user's new selection. */
    public static final class ToolLease {
        private int original = -1, selected = -1;
        private boolean yielded;
        public boolean maySelect(int current) {
            if (current < 0 || current > 8) throw new IllegalArgumentException("Invalid hotbar slot");
            if (selected >= 0 && current != selected) yielded = true;
            return !yielded;
        }
        public void selected(int previous, int next) {
            if (previous < 0 || previous > 8 || next < 0 || next > 8) throw new IllegalArgumentException("Invalid hotbar slot");
            if (original < 0) original = previous;
            selected = next;
        }
        public int suspend(int current,boolean restore,boolean attackHeld){
            maySelect(current);boolean keep=yielded && attackHeld;
            int target=release(current,restore);yielded=keep;return target;
        }
        public int release(int current, boolean restore) {
            if(current<0 || current>8)throw new IllegalArgumentException("Invalid hotbar slot");
            int result = restore && !yielded && current == selected && original >= 0 ? original : current;
            original = selected = -1; yielded = false; return result;
        }
    }
}
