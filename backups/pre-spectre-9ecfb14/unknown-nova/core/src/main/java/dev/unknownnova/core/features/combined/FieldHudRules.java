package dev.unknownnova.core.features.combined;

import java.util.*;

/** Original bounded passive observations. No Minecraft, clock, IO or network dependencies. */
public final class FieldHudRules {
    private FieldHudRules(){}
    public static String identifier(String id){
        if(id==null || id.length()>256 || !id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))throw new IllegalArgumentException("Registry identifier");
        return id;
    }
    public static List<String> target(String type,double distance,Double health,Double maximum,boolean showHealth){
        identifier(type);
        if(!Double.isFinite(distance) || distance<0 || distance>128)throw new IllegalArgumentException("Target distance");
        var lines=new ArrayList<String>();lines.add(type);lines.add(String.format(Locale.ROOT,"Trefferpunkt %.2f B entfernt",distance));
        if(showHealth && health!=null && maximum!=null)lines.add(AdventureHudRules.mountHealth(health,maximum).replace("Fahrzeugleben","Leben"));
        lines.add("Nur Vanilla-Fadenkreuzziel · keine Namen");return List.copyOf(lines);
    }
    public static String cooldown(String hand,double progress){
        if(!Double.isFinite(progress) || progress<0 || progress>1)return hand+": Cooldown unbekannt";
        return hand+": "+Math.round(progress*100)+" % Restsignal";
    }
    public static List<String> fall(double distance,double vertical,boolean ground,boolean water,boolean flying,int warning){
        if(warning<0 || warning>64)throw new IllegalArgumentException("Fall threshold");
        if(!Double.isFinite(distance) || distance<0 || !Double.isFinite(vertical))return List.of("Fallwerte unbekannt");
        return List.of((warning>0 && distance>=warning?"! ":"")+String.format(Locale.ROOT,"Lokale Fallstrecke %.2f B",distance),
            String.format(Locale.ROOT,"Vertikal %.3f B/Tick",vertical),ground?"Am Boden":water?"Im Wasser":flying?"Gleitflug":"Nicht am Boden",
            "Keine Schadens-/Landungsprognose");
    }
    public static List<String> glide(double x,double y,double z,double pitch,boolean details){
        double horizontal=Math.hypot(x,z),speed=Math.hypot(horizontal,y);
        if(!Double.isFinite(speed) || !Double.isFinite(pitch))return List.of("Gleitwerte unbekannt");
        var lines=new ArrayList<String>();lines.add(String.format(Locale.ROOT,"Horizontal %.3f · Vertikal %.3f B/Tick",horizontal,y));
        lines.add(String.format(Locale.ROOT,"Bewegung %.3f B/Tick · Neigung %.1f°",speed,pitch));
        if(details)lines.add(y<-.0001 && Double.isFinite(horizontal/-y)?String.format(Locale.ROOT,"Lokal H/Ab %.2f",horizontal/-y):"Lokal H/Ab: kein stabiler Sinkwert");
        lines.add("Nur aktuelle Bewegung · keine Reichweitenprognose");return List.copyOf(lines);
    }
    public static List<String> fishing(double distance,int ticks,boolean water,boolean details){
        if(!Double.isFinite(distance) || distance<0 || ticks<0)return List.of("Angelwerte unbekannt");
        var lines=new ArrayList<String>();lines.add(String.format(Locale.ROOT,"Eigener Haken %.2f B entfernt",distance));
        if(details){lines.add("Beobachtet "+ticks+" lokale Ticks");lines.add(water?"Haken im Wasser":"Haken nicht im Wasser");}
        lines.add("Keine Bisserkennung · kein Einholen");return List.copyOf(lines);
    }
    public record Stack(String item,int count){
        public Stack{if(count<0 || item==null || count==0 && !item.isEmpty() || count>0 && item.isEmpty())throw new IllegalArgumentException("Stack observation");if(count>0)identifier(item);}
    }
    /** Aggregate registry-type changes, not slot moves, component changes, pickups or item actions. */
    public static final class InventoryDelta {
        public static final int LIMIT=4;
        private final Thread owner=Thread.currentThread();private Map<String,Long> previous;
        private final Deque<String> recent=new ArrayDeque<>();private long changes;private Map<String,Long> deltas=Map.of();
        private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Inventory delta owner thread");}
        public void clear(){check();previous=null;recent.clear();changes=0;deltas=Map.of();}
        public void sample(List<Stack> slots){
            check();if(slots==null || slots.size()!=36 && slots.size()!=27)throw new IllegalArgumentException("Exactly36 or27 slots");
            var now=new TreeMap<String,Long>();for(var slot:slots){Objects.requireNonNull(slot);if(slot.count()>0)now.merge(slot.item(),(long)slot.count(),Long::sum);}
            var observed=new TreeMap<String,Long>();
            if(previous!=null){
                var ids=new TreeSet<String>(previous.keySet());ids.addAll(now.keySet());boolean changed=false;
                for(String id:ids){long delta=now.getOrDefault(id,0L)-previous.getOrDefault(id,0L);if(delta==0)continue;observed.put(id,delta);changed=true;if(recent.size()==LIMIT)recent.removeFirst();recent.addLast((delta>0?"+":"")+delta+" "+id);}
                if(changed && changes<Long.MAX_VALUE)changes++;
            }
            previous=Map.copyOf(now);deltas=Map.copyOf(observed);
        }
        public Map<String,Long> deltas(){check();return deltas;}
        public long changes(){check();return changes;}public int trackedTypes(){check();return previous==null?0:previous.size();}
        public List<String> recent(){check();return List.copyOf(recent);}
        public List<String> lines(){check();var lines=new ArrayList<String>();lines.add(changes+" beobachtete Änderungsintervalle");if(recent.isEmpty())lines.add("Noch keine Typ-/Mengenänderung");else lines.addAll(recent);lines.add("Keine Pickup-/Verbrauchszuordnung");return List.copyOf(lines);}
    }
}
