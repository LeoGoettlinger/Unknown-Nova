package dev.unknownnova.core.features.combined;

import java.util.*;
import java.util.function.LongSupplier;

/** Own bounded, client-thread, RAM-only sound routing. First matching rule wins.
 * Patterns are exact identifiers or one trailing prefix '*', never regular expressions.
 * Cooldown is per rule (all its matches share it); unmatched sounds keep both routes.
 */
public final class SoundRoutes {
    public static final int LIMIT=16;
    public enum Route {
        BOTH(true,true,"HUD + Verlauf"), HISTORY(false,true,"Nur Verlauf"), HUD(true,false,"Nur HUD"), IGNORE(false,false,"Ignorieren");
        private final boolean hud,history;private final String label;
        Route(boolean hud,boolean history,String label){this.hud=hud;this.history=history;this.label=label;}
        public boolean hud(){return hud;}public boolean history(){return history;}public String label(){return label;}
    }
    public record Rule(long id,String pattern,Route route,int cooldownMillis){
        public Rule {if(id<1)throw new IllegalArgumentException("Regel-ID");pattern=SoundRoutes.pattern(pattern);Objects.requireNonNull(route);cooldown(cooldownMillis);}
        private boolean matches(String sound){return pattern.endsWith("*")?sound.startsWith(pattern.substring(0,pattern.length()-1)):sound.equals(pattern);}
    }
    private final Thread owner=Thread.currentThread();
    private final LongSupplier clock;
    private final List<Rule> rules=new ArrayList<>();
    private final Map<Long,Long> emitted=new HashMap<>();
    private long nextId=1,now;
    public SoundRoutes(){this(System::nanoTime);}
    public SoundRoutes(LongSupplier clock){this.clock=Objects.requireNonNull(clock);now=clock.getAsLong();}
    private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Wrong client thread");}
    private long time(){long next=clock.getAsLong();if(next-now>0)now=next;return now;}
    public static String pattern(String pattern){
        if(pattern==null || pattern.length()>160 || !pattern.matches("[a-z0-9_.-]+:[a-z0-9_./-]+\\*?"))throw new IllegalArgumentException("Sound-ID oder Präfix mit genau einem abschließenden * (max. 160)");
        return pattern;
    }
    private static void cooldown(int millis){if(millis<0 || millis>30000)throw new IllegalArgumentException("Regelabstand 0–30000 ms");}
    public Rule add(String pattern,Route route,int cooldownMillis){
        check();pattern=pattern(pattern);Objects.requireNonNull(route);cooldown(cooldownMillis);
        final String key=pattern;
        if(rules.stream().anyMatch(r->r.pattern().equals(key)))throw new IllegalArgumentException("Muster bereits vorhanden; alte Regel zuerst entfernen");
        if(rules.size()==LIMIT || nextId==Long.MAX_VALUE)throw new IllegalArgumentException("Regelliste voll (16)");
        var rule=new Rule(nextId++,pattern,route,cooldownMillis);rules.add(rule);return rule;
    }
    public List<Rule> rules(){check();return List.copyOf(rules);}
    public boolean remove(long id){check();emitted.remove(id);return rules.removeIf(r->r.id()==id);}
    public void resetCooldowns(){check();emitted.clear();}
    public void clear(){check();rules.clear();emitted.clear();} // IDs never reused
    public Route route(String sound){
        check();if(sound==null || sound.length()>160 || !sound.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))return Route.IGNORE;
        long tick=time();
        for(var rule:rules){
            if(!rule.matches(sound))continue;
            if(rule.route()==Route.IGNORE)return Route.IGNORE;
            Long previous=emitted.get(rule.id());
            if(previous!=null && tick-previous<rule.cooldownMillis()*1_000_000L)return Route.IGNORE;
            emitted.put(rule.id(),tick);return rule.route();
        }
        return Route.BOTH;
    }
    /** Relative Vanilla yaw, no entity attribution or automatic rotation. */
    public static String direction(double dx,double dz,double yaw){
        if(!Double.isFinite(dx)||!Double.isFinite(dz)||!Double.isFinite(yaw))return "Richtung unbekannt";
        if(Math.hypot(dx,dz)<.5)return "hier (XZ)";
        double bearing=Math.toDegrees(Math.atan2(-dx,dz));
        double turn=((bearing-(yaw%360)+540)%360)-180;
        return Math.abs(turn)<=5?"vorne":Math.round(Math.abs(turn))+"° "+(turn>0?"rechts":"links");
    }
}
