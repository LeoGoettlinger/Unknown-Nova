package dev.unknownnova.core.features.combined;

import java.util.Objects;

/** Shared conservative inventory policies. No packets, game globals or item data; transient templates belong to the adapter. */
public final class InventoryRules {
    private InventoryRules() {}
    public record Context(boolean worldReady, boolean alive, boolean spectator, boolean screenOpen,
                          boolean ownMenu, boolean cursorEmpty, boolean usingItem, boolean attacking,
                          boolean usingKey, boolean focused, boolean paused) {
        /** Preserve observed hotbar templates during real consumption/placement, not
         * across inventory editing, lost context/focus, pause or manual drop/hand-swap.
         */
        public boolean retainTemplates(boolean manualInventoryKey){
            return worldReady && alive && !spectator && !screenOpen && ownMenu && cursorEmpty
                && focused && !paused && !manualInventoryKey;
        }
        public boolean allowed() {
            return worldReady && alive && !spectator && !screenOpen && ownMenu && cursorEmpty
                && !usingItem && !attacking && !usingKey && focused && !paused;
        }
        /** Intentional tool mining may hold attack; all other inventory safety gates remain. */
        public boolean toolAllowed() {
            return worldReady && alive && !spectator && !screenOpen && ownMenu && cursorEmpty
                && !usingItem && !usingKey && focused && !paused;
        }
    }
    /** Source is a player-inventory index, button is a hotbar index or vanilla offhand button 40. */
    public record Swap(int source, int button) {
        public Swap {
            if (source < 0 || source >= 36 || !(button >= 0 && button < 9 || button == 40) || source == button)
                throw new IllegalArgumentException("Invalid inventory swap");
        }
        public int menuSlot() { return source < 9 ? source + 36 : source; }
    }
    public static boolean needsTotem(boolean alreadyTotem, boolean offhandEmpty, boolean replace) {
        return !alreadyTotem && (offhandEmpty || replace);
    }
    public static int totemSource(boolean[] matches,int selected,boolean includeHotbar) {
        if (matches.length != 36 || selected < 0 || selected > 8) throw new IllegalArgumentException("Invalid inventory snapshot");
        for(int i=9;i<36;i++) if(matches[i]) return i;
        if(includeHotbar) for(int i=0;i<9;i++) if(i!=selected && matches[i]) return i;
        return -1;
    }
    /** Opt-in Strict/Smart offhand policies. Legacy remains in the adapter.
     * Received own physiology only, never a damage/explosion prediction.
     */
    public static boolean wantsTotem(int policy,double health,double absorption,double threshold,
                                     boolean elytraOverride,boolean flyingWithElytra,
                                     boolean armorOverride,boolean missingArmor){
        if(policy<1 || policy>2 || !Double.isFinite(health) || health<0
            || !Double.isFinite(absorption) || absorption<0 || !Double.isFinite(threshold)
            || threshold<0 || threshold>36)throw new IllegalArgumentException("Totem policy snapshot");
        return policy==1 || health+absorption<=threshold || elytraOverride && flyingWithElytra
            || armorOverride && missingArmor;
    }
    /**0 unchanged,1 golden apple,2 enchanted apple,3 crystal,4 shield,5 totem.
     * Danger always wins; sword/axe override precedes the safe preferred item.
     */
    public static int offhandChoice(boolean danger,int preferred,boolean swordGapple,boolean weapon){
        if(preferred<0 || preferred>4)throw new IllegalArgumentException("Preferred offhand");
        return danger?5:swordGapple && weapon?2:preferred;
    }
    /** Only replace a still-present, stackable low stack with a strictly larger compatible reserve.
     * Reserve must exceed the threshold too: prevents repetitive tiny refill swaps.
     */
    public static int replenishSource(int current,int max,int threshold,boolean[] compatible,int[] counts) {
        if(compatible.length!=36 || counts.length!=36 || threshold<1 || threshold>63)
            throw new IllegalArgumentException("Invalid replenish snapshot");
        if(current<=0 || max<=1 || current>threshold || current>max) return -1;
        int best=-1,largest=Math.max(current,threshold);
        for(int i=9;i<36;i++) if(compatible[i] && counts[i]>largest && counts[i]<=max){best=i;largest=counts[i];}
        return best;
    }
    /** Empty targets require a separately opted-in, previously observed exact template.
     * Never infer a type from reserves. Same threshold/size/order policy as a low stack.
     */
    public static int emptySource(int templateMax,int threshold,boolean[] compatible,int[] counts){
        return replenishSource(1,templateMax,threshold,compatible,counts);
    }
    /** Unified SWAP-only reserve policy. Main inventory always precedes optional hotbar.
     * Hotbar fallback only fills an empty target: never shuffles two occupied slots.
     * Selected, target and excluded sources are removed by the adapter before planning.
     * Empty-only threshold zero still accepts a one-item reserve. Stable ascending ties.
     */
    public static int refillSource(int current,int max,int threshold,boolean unstackable,
                                   boolean hotbar,int order,boolean[] matches,int[] counts){
        if(matches.length!=36 || counts.length!=36 || current<0 || max<1 || current>max
            || threshold<0 || threshold>63 || order<0 || order>1)throw new IllegalArgumentException("Refill snapshot");
        if(current>threshold || max==1 && (!unstackable || current!=0))return -1;
        int minimum=max==1?0:current==0?threshold:Math.max(current,threshold);
        for(int pass=0;pass<(hotbar && current==0?2:1);pass++){
            int best=-1;
            for(int i=pass==0?9:0;i<(pass==0?36:9);i++){
                if(!matches[i] || counts[i]<=minimum || counts[i]>max)continue;
                if(best<0 || (order==0?counts[i]>counts[best]:counts[i]<counts[best]))best=i;
            }
            if(best>=0)return best;
        }
        return -1;
    }
    /** Warm-up restarts on interruption or a changed source/target, no background countdown. */
    public static final class Delay {
        private Swap pending;
        private int waited;
        public boolean ready(Swap candidate,int delay) {
            if(delay<1 || delay>100) throw new IllegalArgumentException("Invalid action delay");
            if(candidate==null){reset();return false;}
            if(!candidate.equals(pending)){pending=candidate;waited=0;}
            waited=Math.min(delay,waited+1);
            return waited>=delay;
        }
        public void reset(){pending=null;waited=0;}
    }
    /** One attempted vanilla click across all participating inventory modules per client tick.
     * Reserve BEFORE invoking: an exception cannot allow a second module to issue another click.
     */
    public static final class Budget {
        private boolean used=true; // Must be opened by the owning tick first.
        public void beginTick(){used=false;}
        public boolean run(Runnable action){
            Objects.requireNonNull(action);
            if(used)return false;
            used=true;action.run();return true;
        }
        public void close(){used=true;}
    }
}
