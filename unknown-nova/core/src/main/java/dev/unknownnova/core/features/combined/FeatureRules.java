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
    public static boolean outline(double distanceSquared, double range, boolean self, boolean alive,
                                  boolean spectator, boolean invisible, boolean includeInvisible) {
        return !self && alive && !spectator && (!invisible || includeInvisible)
            && Double.isFinite(distanceSquared) && distanceSquared >= 0 && Double.isFinite(range)
            && range >= 16 && range <= 256 && distanceSquared <= range * range;
    }
    public static double toolScore(float speed, boolean correct, boolean requiresCorrect,
                                   boolean damageable, int damage, int maxDamage, double minimumPercent) {
        if (!Float.isFinite(speed) || speed < 0 || requiresCorrect && !correct) return -1;
        if (damageable && (maxDamage <= 0 || (maxDamage - (long)damage) * 100.0 / maxDamage < minimumPercent)) return -1;
        return speed;
    }
    /** One request per death screen; a manual respawn cancels the pending request. */
    public static final class RespawnGate {
        private Object screen;
        private int waited;
        private boolean sent;
        public boolean tick(Object next, boolean eligible, int delay) {
            if (delay < 0 || delay > 200) throw new IllegalArgumentException("Invalid respawn delay");
            if (!eligible || next == null) { reset(); return false; }
            if (next != screen) { screen = next; waited = 0; sent = false; }
            if (sent) return false;
            if (waited++ < delay) return false;
            sent = true; return true;
        }
        public void reset() { screen = null; waited = 0; sent = false; }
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
        public int release(int current, boolean restore) {
            int result = restore && !yielded && current == selected && original >= 0 ? original : current;
            original = selected = -1; yielded = false; return result;
        }
    }
}
