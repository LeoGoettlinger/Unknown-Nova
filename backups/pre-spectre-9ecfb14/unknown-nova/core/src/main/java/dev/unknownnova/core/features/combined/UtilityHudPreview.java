package dev.unknownnova.core.features.combined;

import java.util.ArrayList;
import java.util.List;

/** Deterministic representative editor content only. Never consumes live player/world/report data.
 * Widths reflect these explicit samples, not a prediction of variable live labels or values.
 */
public final class UtilityHudPreview {
    private UtilityHudPreview(){}
    public static final List<String> IDS=List.of("inventory-summary","keystrokes","session-timer","world-clock","fps-hud","connection-hud");
    public record Options(boolean slotBreakdown,boolean movementState,boolean countMenus,boolean onlyFocused,boolean cycleDetails,boolean statistics,int warningMs){
        public Options{if(warningMs<0 || warningMs>5000)throw new IllegalArgumentException("Preview warning threshold");}
    }
    public static final Options DEFAULT=new Options(false,false,true,false,false,false,0);
    public static List<String> lines(String id,Options options){
        if(id==null || options==null)throw new IllegalArgumentException("Preview definition");
        var result=new ArrayList<String>();
        switch(id){
            case "inventory-summary"->{
                result.add("NOVA / INVENTORY SUMMARY · MUSTER");result.add("12 / 36 Slots belegt · 24 frei");result.add("320 Items · nur Hauptinventar");
                if(options.slotBreakdown()){result.add("Hotbar: 4/9 belegt · 128 Items");result.add("Hauptteil: 8/27 belegt · 192 Items");}
            }
            case "keystrokes"->{
                result.add("NOVA / KEYSTROKES · MUSTER");result.addAll(UtilityHudRules.keys(1));result.add("Vanilla-Zustand · keine Hardwaremessung");
                if(options.movementState())result.add(UtilityHudRules.movementState(false,false,true));
            }
            case "session-timer"->{
                result.add("NOVA / SESSION TIMER · MUSTER");result.add(UtilityHudRules.duration(3723));
                result.add("Menüs: "+(options.countMenus()?"mitzählen":"auslassen")+" · Fokus: "+(options.onlyFocused()?"nötig":"optional"));
            }
            case "world-clock"->{
                result.add("NOVA / WORLD CLOCK · MUSTER");result.add(UtilityHudRules.worldClock(30000));result.add("Empfangene Weltuhr · nicht visueller Override");
                if(options.cycleDetails()){result.add("Zyklus 1 · Tick 6000");result.add("Tag (nominal, keine Licht-/Schlafprognose)");}
            }
            case "fps-hud"->{
                result.add("NOVA / FPS HUD · MUSTER");result.add(UtilityHudRules.fps(144));result.add("Clientwert · keine Server-TPS");
                if(options.statistics()){result.add("Min 120 · Ø 144.0 · Max 165");result.add("60 gültig / 60 Tickreports (max.60)");}
            }
            case "connection-hud"->{
                boolean alert=UtilityHudRules.latencyWarning(150,options.warningMs());
                result.add("NOVA / CONNECTION HUD · MUSTER");result.add((alert?"! ":"")+UtilityHudRules.latency(150));result.add("Eigener empfangener Wert · keine TPS");
                if(alert)result.add("! Empfangene Latenz ≥ "+options.warningMs()+" ms");
            }
            default->throw new IllegalArgumentException("Unknown utility preview");
        }
        return List.copyOf(result);
    }
}
