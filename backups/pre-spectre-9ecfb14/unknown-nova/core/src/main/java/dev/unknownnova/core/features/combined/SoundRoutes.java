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
    private long nextId=1,now,revision;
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
        var rule=new Rule(nextId++,pattern,route,cooldownMillis);rules.add(rule);revision++;return rule;
    }
    public List<Rule> rules(){check();return List.copyOf(rules);}
    public boolean remove(long id){check();boolean removed=rules.removeIf(r->r.id()==id);if(removed){emitted.remove(id);revision++;}return removed;}
    public void resetCooldowns(){check();emitted.clear();}
    public void clear(){check();rules.clear();emitted.clear();revision++;} // IDs never reused
    public long revision(){check();return revision;}
    public record Draft(String pattern,Route route,int cooldownMillis){
        public Draft {pattern=SoundRoutes.pattern(pattern);Objects.requireNonNull(route);cooldown(cooldownMillis);}
    }
    /** Owner/revision-bound immutable append plan; never replace rules or cooldown state. */
    public static final class Import {
        private final SoundRoutes owner;private final long revision;private final List<Draft> entries;
        private Import(SoundRoutes owner,List<Draft> entries){this.owner=owner;this.revision=owner.revision;this.entries=List.copyOf(entries);}
        public List<Draft> entries(){return entries;}
        public boolean current(){owner.check();return revision==owner.revision;}
    }
    public Import prepareImport(List<Draft> entries){
        check();if(entries==null || entries.isEmpty() || entries.size()>LIMIT-rules.size() || nextId>Long.MAX_VALUE-entries.size())throw new IllegalArgumentException("Regelliste fehlt/voll (16)");
        var patterns=new HashSet<String>();for(var r:rules)patterns.add(r.pattern());
        for(var d:entries)if(d==null || !patterns.add(d.pattern()))throw new IllegalArgumentException("Doppeltes/fehlendes Muster");
        return new Import(this,entries);
    }
    public boolean append(Import plan){
        check();if(plan==null || plan.owner!=this)throw new IllegalArgumentException("Fremde/fehlende Regelvorschau");if(!plan.current())return false;
        prepareImport(plan.entries);for(var d:plan.entries)rules.add(new Rule(nextId++,d.pattern(),d.route(),d.cooldownMillis()));revision++;return true;
    }
    /** Captures stable rule ID and requested final priority, not a live moving row index. */
    public static final class Edit {
        private final SoundRoutes owner;private final long revision;private final Rule rule;private final int index;
        private Edit(SoundRoutes owner,Rule rule,int index){this.owner=owner;revision=owner.revision;this.rule=rule;this.index=index;}
        public Rule rule(){return rule;}public int index(){return index;}
        public boolean current(){owner.check();return owner.revision==revision;}
    }
    public Edit prepareEdit(long id,String pattern,Route route,int cooldownMillis,int index){
        check();var original=rules.stream().filter(r->r.id()==id).findFirst().orElseThrow(()->new IllegalArgumentException("Regel entfernt"));
        var changed=new Rule(original.id(),pattern,route,cooldownMillis);
        if(index<0 || index>=rules.size())throw new IllegalArgumentException("Priorität außerhalb Liste");
        if(rules.stream().anyMatch(r->r.id()!=id && r.pattern().equals(changed.pattern())))throw new IllegalArgumentException("Muster bereits vorhanden");
        return new Edit(this,changed,index);
    }
    public boolean apply(Edit plan){
        check();if(plan==null || plan.owner!=this)throw new IllegalArgumentException("Fremde/fehlende Regeländerung");if(!plan.current())return false;
        var desired=plan.rule;var previous=rules.stream().filter(r->r.id()==desired.id()).findFirst().orElseThrow();
        prepareEdit(desired.id(),desired.pattern(),desired.route(),desired.cooldownMillis(),plan.index);
        int before=rules.indexOf(previous);if(previous.equals(desired) && before==plan.index)return true;
        rules.remove(before);rules.add(plan.index,desired);
        // A pure reorder preserves every cooldown. Definition edits reset only this rule.
        if(!previous.equals(desired))emitted.remove(desired.id());revision++;return true;
    }
    /** Definition-only result. Never queries/advances time or reads/writes emitted cooldowns. */
    public record Inspection(String sound,int priority,Rule rule){
        public Route configuredRoute(){return rule==null?Route.BOTH:rule.route();}
    }
    private static boolean soundId(String sound){return sound!=null && sound.length()<=160 && sound.matches("[a-z0-9_.-]+:[a-z0-9_./-]+");}
    private int first(String sound){for(int i=0;i<rules.size();i++)if(rules.get(i).matches(sound))return i;return -1;}
    public Inspection inspect(String sound){
        check();if(!soundId(sound))throw new IllegalArgumentException("Exakte Sound-ID ohne * (max. 160)");
        int index=first(sound);return new Inspection(sound,index+1,index<0?null:rules.get(index));
    }
    public record Shadow(Rule rule,int priority,Rule covering,int coveringPriority){}
    private static boolean covers(Rule earlier,Rule later){
        String a=earlier.pattern(),b=later.pattern();
        if(!a.endsWith("*"))return a.equals(b);
        return (b.endsWith("*")?b.substring(0,b.length()-1):b).startsWith(a.substring(0,a.length()-1));
    }
    /** Only full coverage by a single earlier pattern; not partial overlap or sound existence.
     * First-match suppression (including cooldown/IGNORE) never falls through to later rules.
     */
    public List<Shadow> shadows(){
        check();var result=new ArrayList<Shadow>();
        for(int i=1;i<rules.size();i++)for(int j=0;j<i;j++)if(covers(rules.get(j),rules.get(i))){result.add(new Shadow(rules.get(i),i+1,rules.get(j),j+1));break;}
        return List.copyOf(result);
    }
    public static final class Removal {
        private final SoundRoutes owner;private final long revision;private final Rule rule;
        private Removal(SoundRoutes owner,Rule rule){this.owner=owner;revision=owner.revision;this.rule=rule;}
        public Rule rule(){return rule;}
        public boolean current(){owner.check();return owner.revision==revision;}
    }
    public Removal prepareRemoval(long id){
        check();return new Removal(this,rules.stream().filter(r->r.id()==id).findFirst().orElseThrow(()->new IllegalArgumentException("Regel entfernt")));
    }
    public boolean remove(Removal plan){
        check();if(plan==null || plan.owner!=this)throw new IllegalArgumentException("Fremde/fehlende Löschvorschau");
        if(!plan.current())return false;return remove(plan.rule.id());
    }
    public Route route(String sound){
        check();if(!soundId(sound))return Route.IGNORE;
        long tick=time();
        int index=first(sound);
        if(index>=0){
            var rule=rules.get(index);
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
