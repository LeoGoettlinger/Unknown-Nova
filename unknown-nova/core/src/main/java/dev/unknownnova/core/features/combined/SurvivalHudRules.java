package dev.unknownnova.core.features.combined;

import java.util.*;

/** Original bounded own-player display rules; no IO, game APIs or gameplay actions. */
public final class SurvivalHudRules {
    public static final List<String> IDS=List.of("armor-condition","air-supply","effect-timers","heading-hud","recovery-position","attack-cooldown");
    private SurvivalHudRules(){}
    public static List<String> armor(String slot,String item,int damage,int maximum,int warning){
        if(warning<0||warning>100)throw new IllegalArgumentException("Warning percent");FieldHudRules.identifier(item);
        if(!List.of("Kopf","Brust","Beine","Füße").contains(slot))throw new IllegalArgumentException("Armor slot");
        if(maximum<=0)return List.of(slot+": "+item+" · keine Haltbarkeit");
        if(damage<0||damage>maximum)return List.of(slot+": "+item+" · Haltbarkeit unbekannt");
        long left=(long)maximum-damage;int percent=(int)(100L*left/maximum);
        return List.of(slot+": "+item, "Rest "+left+" / "+maximum+" · "+percent+" %"+(warning>0 && 100L*left<=(long)maximum*warning?" · WARNUNG":""));
    }
    public static List<String> air(int current,int maximum,boolean submerged,boolean details){
        var lines=new ArrayList<String>();lines.add(submerged?"Augen in Wasser":"Augen außerhalb Wasser");
        if(maximum<=0)lines.add("Luftvorrat unbekannt");else{lines.add("Luft "+current+" / "+maximum+" · "+Math.max(0,Math.min(100,100L*current/maximum))+" %");if(details)lines.add("Nominale Blasen "+Math.max(0,Math.min(10,(long)Math.ceil(current*10d/maximum)))+" / 10 · negativer Vorrat bleibt sichtbar");}
        lines.add("Nur eigener Zustand · keine Ertrinkenszeit-/Schadensprognose");return List.copyOf(lines);
    }
    public record Effect(String id,int amplifier,int ticks,boolean infinite){public Effect{FieldHudRules.identifier(id);if(amplifier<0||ticks<0&&!infinite)throw new IllegalArgumentException("Effect values");}}
    public static List<String> effects(List<Effect> captured,boolean more,int rows){
        if(captured==null||captured.size()>32||rows<1||rows>6)throw new IllegalArgumentException("Effect bounds");
        var sorted=captured.stream().sorted(Comparator.comparing(Effect::infinite).thenComparingInt(e->e.infinite()?Integer.MAX_VALUE:e.ticks()).thenComparing(Effect::id)).toList();var lines=new ArrayList<String>();
        lines.add("Eigene Effekte · kürzeste empfangene Dauer zuerst");for(var e:sorted.stream().limit(rows).toList())lines.add(e.id()+" · Stufe "+((long)e.amplifier()+1)+" · "+(e.infinite()?"unbegrenzt":e.ticks()+" Ticks (~"+e.ticks()/20+" s)"));
        if(sorted.isEmpty())lines.add("Keine empfangenen Effekte");if(more||sorted.size()>rows)lines.add("Weitere Effekte ausgeblendet"+(more?" · Erfassung auf32 begrenzt":""));lines.add("Keine Wirksamkeits-/Ablauf-/Servergarantie");return List.copyOf(lines);
    }
    public static List<String> heading(double yaw,double pitch,boolean vector){
        if(!Double.isFinite(yaw)||!Double.isFinite(pitch)||pitch< -90||pitch>90)return List.of("Blickrichtung unbekannt");double normalized=((yaw%360)+360)%360;String[] directions={"Süden","Südwest","Westen","Nordwest","Norden","Nordost","Osten","Südost"};var lines=new ArrayList<String>();lines.add(String.format(Locale.ROOT,"Blick %s · %.1f°",directions[(int)Math.floor((normalized+22.5)/45)%8],normalized));lines.add(String.format(Locale.ROOT,"Neigung %.1f° · + abwärts / - aufwärts",pitch));
        if(vector){double y=Math.toRadians(normalized),p=Math.toRadians(pitch);lines.add(String.format(Locale.ROOT,"Einheitsvektor XYZ %.3f / %.3f / %.3f",-Math.sin(y)*Math.cos(p),-Math.sin(p),Math.cos(y)*Math.cos(p)));}lines.add("Nur eigener Blick · keine Zielwahl oder Bewegung");return List.copyOf(lines);
    }
    public static List<String> recovery(String dimension,int x,int y,int z,String ownDimension,double px,double py,double pz,boolean horizontal){
        FieldHudRules.identifier(dimension);FieldHudRules.identifier(ownDimension);var lines=new ArrayList<String>();lines.add("Letzter empfangener Todesort · "+dimension);lines.add("Block XYZ "+x+" / "+y+" / "+z);
        if(!dimension.equals(ownDimension))lines.add("Andere Dimension · keine vergleichbare Distanz");else if(!Double.isFinite(px)||!Double.isFinite(py)||!Double.isFinite(pz))lines.add("Distanz unbekannt");else{double dx=(double)x+.5-px,dy=(double)y+.5-py,dz=(double)z+.5-pz;lines.add(String.format(Locale.ROOT,"%s zum Blockzentrum %.1f Blöcke",horizontal?"Horizontal":"XYZ-Distanz",horizontal?Math.hypot(dx,dz):Math.hypot(Math.hypot(dx,dz),dy)));}
        lines.add("Kein Grab-/Itemnachweis, Wegpunkt, Routing oder gespeicherter Verlauf");return List.copyOf(lines);
    }
    public static List<String> attack(double fraction,int threshold){
        if(threshold<0||threshold>100)throw new IllegalArgumentException("Threshold");if(!Double.isFinite(fraction)||fraction<0||fraction>1)return List.of("Lokales Angriffssignal unbekannt");
        return List.of(String.format(Locale.ROOT,"Lokale Angriffsstärke %.1f %%",fraction*100),"Marke "+threshold+" % · "+(fraction*100>=threshold?"erreicht":"nicht erreicht"),"Kein Schaden, Ziel, Serverbereitschaft oder automatischer Angriff");
    }
    public static List<String> sample(String id,boolean flag,int value){return switch(id){
        case "armor-condition"->armor("Kopf","minecraft:diamond_helmet",330,363,value);
        case "air-supply"->air(150,300,true,flag);
        case "effect-timers"->effects(List.of(new Effect("minecraft:speed",1,120,false),new Effect("minecraft:strength",0,800,false)),false,value);
        case "heading-hud"->heading(-90,-15,flag);
        case "recovery-position"->recovery("minecraft:overworld",-20,64,40,"minecraft:overworld",.5,70,.5,flag);
        case "attack-cooldown"->attack(.75,value);
        default->throw new IllegalArgumentException("Unknown survival HUD");};}
}
