package dev.unknownnova.core.features.combined;

import java.util.*;

/** Six owner-thread, bounded, RAM-only observation summaries. No IO, clock or game dependencies. */
public final class FieldSessions {
    private final Thread owner=Thread.currentThread();
    private static long increment(long n){return n==Long.MAX_VALUE?n:n+1;}
    private static long add(long a,long b){return b>Long.MAX_VALUE-a?Long.MAX_VALUE:a+b;}
    private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Field sessions owner thread");}
    private Object target,cast;private long targetTicks,targetWindows;private double targetMin=Double.POSITIVE_INFINITY,targetMax;
    private final boolean[] cooling=new boolean[2];private final long[] cooldownTicks=new long[2],cooldownWindows=new long[2];private final double[] cooldownPeak=new double[2];
    private boolean falling;private long fallWindows,falls,fallTicks,fallGaps;private double currentFall,currentDescent,peakFall,peakDescent;
    private boolean gliding,anchored;private long glideTicks,glideWindows,glideRejected;private double gx,gy,gz,glideHorizontal,glideDown;
    private long casts,castTicks,wetTicks,endedCasts,castGaps;private double castDistance;
    private final TreeMap<String,long[]> inventory=new TreeMap<>();private long gained,lost,untracked;private int inventorySlots;
    public void clear(String id){check();switch(id){
        case "target-hud"->{target=null;targetTicks=targetWindows=0;targetMin=Double.POSITIVE_INFINITY;targetMax=0;}
        case "held-cooldowns"->{Arrays.fill(cooling,false);Arrays.fill(cooldownTicks,0);Arrays.fill(cooldownWindows,0);Arrays.fill(cooldownPeak,0);}
        case "fall-monitor"->{falling=false;fallWindows=falls=fallTicks=fallGaps=0;currentFall=currentDescent=peakFall=peakDescent=0;}
        case "glide-hud"->{gliding=anchored=false;glideTicks=glideWindows=glideRejected=0;gx=gy=gz=glideHorizontal=glideDown=0;}
        case "inventory-delta"->{inventory.clear();gained=lost=untracked=0;inventorySlots=0;}
        case "fishing-hud"->{cast=null;casts=castTicks=wetTicks=endedCasts=castGaps=0;castDistance=0;}
        default->throw new IllegalArgumentException("Unknown instrument");
    }}
    /** Context interruption is not a landing/reel/completion. Release all live entity references. */
    public void gap(String id){check();switch(id){
        case "target-hud"->target=null;
        case "held-cooldowns"->Arrays.fill(cooling,false);
        case "fall-monitor"->{if(falling)fallGaps=increment(fallGaps);falling=false;currentFall=currentDescent=0;}
        case "glide-hud"->{gliding=anchored=false;}
        case "fishing-hud"->{if(cast!=null)castGaps=increment(castGaps);cast=null;}
        case "inventory-delta"->{}
        default->throw new IllegalArgumentException("Unknown instrument");
    }}
    public void target(Object entity,double distance){check();if(entity==null){target=null;return;}if(!Double.isFinite(distance)||distance<0||distance>128)throw new IllegalArgumentException("Target distance");if(target!=entity)targetWindows=increment(targetWindows);target=entity;targetTicks=increment(targetTicks);targetMin=Math.min(targetMin,distance);targetMax=Math.max(targetMax,distance);}
    public void cooldown(int hand,double fraction){check();if(hand<0||hand>1||!Double.isFinite(fraction)||fraction<0||fraction>1)throw new IllegalArgumentException("Cooldown observation");boolean active=fraction>0;if(active){if(!cooling[hand])cooldownWindows[hand]=increment(cooldownWindows[hand]);cooldownTicks[hand]=increment(cooldownTicks[hand]);cooldownPeak[hand]=Math.max(cooldownPeak[hand],fraction);}cooling[hand]=active;}
    public void fall(boolean airborne,double distance,double vertical){check();if(!Double.isFinite(distance)||distance<0||!Double.isFinite(vertical))throw new IllegalArgumentException("Fall observation");if(airborne && distance>0){if(!falling)fallWindows=increment(fallWindows);falling=true;fallTicks=increment(fallTicks);currentFall=Math.max(currentFall,distance);currentDescent=Math.max(currentDescent,Math.max(0,-vertical));peakFall=Math.max(peakFall,currentFall);peakDescent=Math.max(peakDescent,currentDescent);}else if(!airborne && falling){falls=increment(falls);falling=false;currentFall=currentDescent=0;}}
    /** Only contiguous eligible glide positions. Reject jumps >8 blocks; re-anchor without distance. */
    public void glide(boolean active,double x,double y,double z){check();if(!active){gliding=anchored=false;return;}if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)){glideRejected=increment(glideRejected);gliding=anchored=false;return;}if(!gliding)glideWindows=increment(glideWindows);gliding=true;glideTicks=increment(glideTicks);
        if(anchored){double h=Math.hypot(x-gx,z-gz),down=Math.max(0,gy-y),step=Math.hypot(h,y-gy);if(!Double.isFinite(step)||step>8||glideHorizontal+h>1_000_000_000d||glideDown+down>1_000_000_000d){glideRejected=increment(glideRejected);glideWindows=increment(glideWindows);}else{glideHorizontal+=h;glideDown+=down;}}
        gx=x;gy=y;gz=z;anchored=true;
    }
    public void fishing(Object hook,double distance,boolean water){check();if(hook==null){if(cast!=null)endedCasts=increment(endedCasts);cast=null;return;}if(!Double.isFinite(distance)||distance<0)throw new IllegalArgumentException("Hook distance");if(cast!=hook){if(cast!=null)castGaps=increment(castGaps);casts=increment(casts);}cast=hook;castTicks=increment(castTicks);if(water)wetTicks=increment(wetTicks);castDistance=Math.max(castDistance,distance);}
    /** Deltas are already aggregated from a coherent own-inventory sample; no cause attribution. */
    public void inventoryScope(int slots){check();if(slots!=27&&slots!=36)throw new IllegalArgumentException("Inventory scope");inventorySlots=slots;}
    public void inventory(String type,long delta,int slots){check();FieldHudRules.identifier(type);if((slots!=27&&slots!=36)||delta==Long.MIN_VALUE)throw new IllegalArgumentException("Inventory observation");inventorySlots=slots;if(delta==0)return;long amount=Math.abs(delta);if(delta>0)gained=add(gained,amount);else lost=add(lost,amount);var totals=inventory.get(type);if(totals==null){if(inventory.size()==64){untracked=increment(untracked);return;}totals=new long[2];inventory.put(type,totals);}int index=delta>0?0:1;totals[index]=add(totals[index],amount);}
    public long targetWindows(){check();return targetWindows;}public long cooldownWindows(int hand){check();return cooldownWindows[hand];}public long cooldownTicks(int hand){check();return cooldownTicks[hand];}public long glideTicks(){check();return glideTicks;}public long fallWindows(){check();return fallWindows;}public long glideWindows(){check();return glideWindows;}public long falls(){check();return falls;}public long fallGaps(){check();return fallGaps;}public long glideRejected(){check();return glideRejected;}public double glideHorizontal(){check();return glideHorizontal;}public long casts(){check();return casts;}public long endedCasts(){check();return endedCasts;}public long castGaps(){check();return castGaps;}public long gained(){check();return gained;}public long lost(){check();return lost;}public int inventoryTypes(){check();return inventory.size();}
    public List<String> lines(String id){check();var lines=new ArrayList<String>();switch(id){
        case "target-hud"->{lines.add("Beobachtungsfenster "+targetWindows+" · Ticks "+targetTicks);lines.add(targetTicks==0?"Noch keine Zielentfernung":String.format(Locale.ROOT,"Trefferpunkt min/max %.2f / %.2f B",targetMin,targetMax));lines.add("Fenster nach Lücke zählt neu · keine eindeutigen Spieler/Entitäten");}
        case "held-cooldowns"->{for(int i=0;i<2;i++){lines.add((i==0?"Haupt":"Neben")+"hand: "+cooldownWindows[i]+" aktive Fenster · "+cooldownTicks[i]+" Ticks");lines.add(String.format(Locale.ROOT,"Max. Restsignal %.1f %%",cooldownPeak[i]*100));}lines.add("Beobachtete Signale · keine Benutzungen oder Serverbereitschaft");}
        case "fall-monitor"->{lines.add("Fallfenster "+fallWindows+" · beobachtete Bodenenden "+falls+" · Lücken "+fallGaps+" · Fallticks "+fallTicks);lines.add(String.format(Locale.ROOT,"Max. Fallstrecke %.2f B · Abwärts %.3f B/Tick",peakFall,peakDescent));lines.add("Keine Schadenszuordnung · Wasser/Flug/GUI unterbrechen nur");}
        case "glide-hud"->{lines.add("Gleitfenster "+glideWindows+" · beobachtete Ticks "+glideTicks);lines.add(String.format(Locale.ROOT,"Horizontal %.2f B · Sinkweg %.2f B",glideHorizontal,glideDown));lines.add("Verworfene Positionsintervalle "+glideRejected);lines.add("Nur zusammenhängende Beobachtungen · kein Flug-/Reichweitenzähler");}
        case "inventory-delta"->{lines.add("Mengen: +"+gained+" / -"+lost+" · letzte Scopegröße "+inventorySlots);lines.add(inventory.size()+" / 64 Registrytypen · "+untracked+" nicht einzeln erfasste Änderungen");for(var e:inventory.entrySet())lines.add(e.getKey()+" +"+e.getValue()[0]+" / -"+e.getValue()[1]);lines.add("Summen sättigen bei Long.MAX_VALUE · keine Pickup-/Verbrauchszuordnung");}
        case "fishing-hud"->{lines.add("Beobachtete Hakenfenster "+casts+" · verschwunden "+endedCasts+" · Lücken "+castGaps);lines.add("Beobachtungsticks "+castTicks+" · im Wasser "+wetTicks);lines.add(String.format(Locale.ROOT,"Max. eigener Hakenabstand %.2f B",castDistance));lines.add("Kein Nachweis von Würfen, Einholen, Bissen oder Beute");}
        default->throw new IllegalArgumentException("Unknown instrument");
    }return List.copyOf(lines);}
}
