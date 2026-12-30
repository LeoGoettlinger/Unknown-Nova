package dev.unknownnova.core.features.combined;

import java.util.*;

/** Original own-item/position display arithmetic. No game APIs, IO, inputs or world scanning. */
public final class ItemHudRules {
    public static final List<String> IDS=List.of("food-info","enchantment-hud","container-summary","ammo-reserve","item-use-hud","chunk-position");
    private ItemHudRules(){}
    public static List<String> food(String id,Integer nutrition,Double saturation,boolean detail){
        FieldHudRules.identifier(id);if(nutrition==null)return List.of(id,"Keine empfangene Nahrungskomponente");
        if(nutrition<0||saturation==null||!Double.isFinite(saturation)||saturation<0)return List.of(id,"Nahrungswerte unbekannt");
        var lines=new ArrayList<String>();lines.add(id);lines.add("Nominale Nahrung: "+nutrition+" Punkte");if(detail)lines.add(String.format(Locale.ROOT,"Nominale Sättigung: %.3f",saturation));lines.add("Nur Itemkomponente · keine Essbarkeit-/Heil-/Serverprognose");return List.copyOf(lines);
    }
    public record Enchantment(String id,int level){public Enchantment{FieldHudRules.identifier(id);if(level<0)throw new IllegalArgumentException("Enchantment level");}}
    public static List<String> enchantments(String item,List<Enchantment> sampled,boolean more,int rows,boolean stored){
        FieldHudRules.identifier(item);if(sampled==null||sampled.size()>32||rows<1||rows>6)throw new IllegalArgumentException("Enchantment bounds");
        var ordered=sampled.stream().sorted(Comparator.comparing(Enchantment::id)).toList();var lines=new ArrayList<String>();lines.add(item+" · "+(stored?"gespeicherte Buchwerte":"Itemverzauberungen"));
        for(var e:ordered.stream().limit(rows).toList())lines.add(e.id()+" · Stufe "+e.level());
        if(ordered.isEmpty())lines.add("Keine empfangenen Verzauberungen");if(ordered.size()>rows||more)lines.add("Weitere Werte ausgeblendet"+(more?" · Erfassung auf32 begrenzt":""));
        lines.add("Nur empfangene IDs/Stufen · keine Wirkungs-/Kompatibilitätsberechnung");return List.copyOf(lines);
    }
    public static List<String> container(List<FieldHudRules.Stack> slots,boolean types){
        if(slots==null||slots.size()!=27)throw new IllegalArgumentException("Exactly27 component slots");
        int occupied=0;long total=0;var totals=new TreeMap<String,Long>();for(var s:slots){Objects.requireNonNull(s);if(s.count()>0){occupied++;total+=s.count();totals.merge(s.item(),(long)s.count(),Long::sum);}}
        var lines=new ArrayList<String>();lines.add("Erste27 Komponentenslots: "+occupied+" belegt · "+total+" Items");
        if(types){for(var e:totals.entrySet().stream().limit(4).toList())lines.add(e.getKey()+": "+e.getValue());if(totals.size()>4)lines.add("Weitere Registrytypen ausgeblendet");}
        lines.add("Keine verschachtelten Inhalte/Komponenten · kein Containeröffnen");lines.add("Nur empfangene erste27 Slots, keine Gesamtkapazitätsgarantie");return List.copyOf(lines);
    }
    public static List<String> ammo(long ordinary,long spectral,long tipped,boolean offhand){
        for(long value:new long[]{ordinary,spectral,tipped})if(value<0||value>37L*Integer.MAX_VALUE)throw new IllegalArgumentException("Ammo bounds");
        return List.of("Pfeile "+ordinary+" · Spektral "+spectral,"Effektpfeile "+tipped+" · Gesamt "+(ordinary+spectral+tipped),offhand?"Eigene36 Slots + Nebenhand":"Eigene36 Slots · ohne Nebenhand","Registrytypen, keine Komponentenprüfung · kein Infinity-/Schussversprechen");
    }
    public static List<String> use(String id,int elapsed,int duration,boolean remaining){
        FieldHudRules.identifier(id);if(elapsed<0||duration<0)return List.of(id,"Benutzungsdauer unbekannt");
        var lines=new ArrayList<String>();lines.add(id+" · lokale Benutzung");lines.add("Beobachtet: "+elapsed+" Ticks");if(remaining)lines.add("Nominale Dauer "+duration+" · Rest "+Math.max(0L,(long)duration-elapsed)+" Ticks");lines.add("Keine automatische Benutzung/Freigabe oder Abschluss-/Servergarantie");return List.copyOf(lines);
    }
    public static List<String> chunk(int x,int y,int z,boolean region){
        long cx=Math.floorDiv(x,16),cz=Math.floorDiv(z,16);int lx=Math.floorMod(x,16),lz=Math.floorMod(z,16);var lines=new ArrayList<String>();
        lines.add("Chunk X/Z "+cx+" / "+cz+" · Abschnitt Y "+Math.floorDiv(y,16));lines.add("Lokaler Block X/Z "+lx+" / "+lz);
        lines.add("Chunkgrenzen X "+(cx*16)+".."+(cx*16+15)+" · Z "+(cz*16)+".."+(cz*16+15));lines.add("Blockschritte zum Rand W/O/N/S: "+lx+" / "+(15-lx)+" / "+lz+" / "+(15-lz));
        if(region)lines.add("Nominale Region r."+Math.floorDiv(cx,32)+"."+Math.floorDiv(cz,32)+".mca");lines.add("Nur Koordinatenarithmetik · keine Chunk-/Datei-/Grenzvisualisierung");return List.copyOf(lines);
    }
    /** Pure representative samples for shared HUD editing; never capture live player/items. */
    public static List<String> sample(String id,boolean flag,int rows){return switch(id){
        case "food-info"->food("minecraft:bread",5,6d,flag);
        case "enchantment-hud"->enchantments("minecraft:diamond_pickaxe",List.of(new Enchantment("minecraft:efficiency",4),new Enchantment("minecraft:unbreaking",3)),false,rows,false);
        case "container-summary"->container(java.util.stream.IntStream.range(0,27).mapToObj(i->new FieldHudRules.Stack(i==0?"minecraft:stone":"",i==0?64:0)).toList(),flag);
        case "ammo-reserve"->ammo(64,8,4,flag);
        case "item-use-hud"->use("minecraft:bread",12,32,flag);
        case "chunk-position"->chunk(-17,64,31,flag);
        default->throw new IllegalArgumentException("Unknown item HUD");};}
}
