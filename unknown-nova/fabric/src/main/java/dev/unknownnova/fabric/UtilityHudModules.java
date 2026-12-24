package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.HudRules;
import dev.unknownnova.core.features.combined.UtilityHudRules;
import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Six original separately toggleable local utility modules. No gameplay actions or extra hooks. */
final class UtilityHudModules {
    static final List<String> IDS=List.of("inventory-summary","keystrokes","session-timer","world-clock","fps-hud","connection-hud");
    private final Minecraft mc=Minecraft.getInstance();private final ModuleRegistry registry;
    private final UtilityHudRules.Elapsed elapsed=new UtilityHudRules.Elapsed();
    private final List<Panel> panels;
    private int inventoryReads,maxInventoryReads,keyMask;private UtilityHudRules.Inventory inventory;
    UtilityHudModules(ModuleRegistry registry){
        this.registry=registry;
        panels=List.of(
            new Panel(IDS.get(0),"Inventory Summary","Nur eigene36 Hauptinventar-/Hotbar-Slots: belegt, frei und Itemanzahl. Keine Container-/Rüstungs-/Shulker-Inhalte oder Verschiebung.",0,60),
            new Panel(IDS.get(1),"Keystrokes","Aktuelle Vanilla-Bewegungstasten, auch automatisierte Holds. Keine physischen Tastenereignisse, Maus-/Texteingaben oder Aufzeichnung.",50,100),
            new Panel(IDS.get(2),"Session Timer","Monotone Zeit dieses aktivierten Moduls in einer geladenen, nicht pausierten Welt. Kein Konto-/Servertracking; Neustart bei Disable/Weltwechsel.",0,35),
            new Panel(IDS.get(3),"World Clock","Empfangene Default-Weltuhr als Minecraft-Uhrzeit. Visueller Time Changer getrennt; feste Dimensionen ausdrücklich gekennzeichnet.",100,35),
            new Panel(IDS.get(4),"FPS HUD","Aktuell von Vanilla gemeldete Client-FPS. Kein Frametime-/GPU-Benchmark oder Server-TPS.",0,0),
            new Panel(IDS.get(5),"Connection HUD","Empfangene Latenz des eigenen PlayerInfo-Eintrags. Unbekannt bleibt unbekannt; keine Pings, Serverliste, IPs oder TPS-Schätzung.",50,0));
        for(var panel:panels)registry.register(panel);
    }
    private final class Panel implements ClientModule {
        private final ModuleDefinition definition;private final Setting<Double> x,y;
        private boolean active;private List<String> lines=List.of();private int frames;private HudRules.Panel lastPanel;
        Panel(String id,String title,String description,double x,double y){
            this.x=Setting.decimal("hud-x","HUD X %",x,0,100);this.y=Setting.decimal("hud-y","HUD Y %",y,0,100);
            definition=new ModuleDefinition(id,title,description,Category.UTILITY,List.of(this.x,this.y));
        }
        public ModuleDefinition definition(){return definition;}
        public void onEnable(ModuleScope scope){active=true;clear();}
        public void onDisable(){active=false;clear();}
        private void clear(){lines=List.of();lastPanel=null;if(definition.id().equals("inventory-summary")){inventory=null;inventoryReads=0;}if(definition.id().equals("keystrokes"))keyMask=0;if(definition.id().equals("session-timer"))elapsed.reset();}
        public void onTick(){
            if(mc.level==null || mc.player==null){clear();return;}
            var result=new ArrayList<String>();result.add("NOVA / "+definition.title().toUpperCase(Locale.ROOT));
            switch(definition.id()){
                case "inventory-summary"->{
                    var counts=new ArrayList<Integer>(36);inventoryReads=0;
                    for(int slot=0;slot<36;slot++){var stack=mc.player.getInventory().getItem(slot);counts.add(stack.isEmpty()?0:stack.getCount());inventoryReads++;}
                    maxInventoryReads=Math.max(maxInventoryReads,inventoryReads);inventory=UtilityHudRules.inventory(counts);
                    result.add(inventory.occupied()+" / 36 Slots belegt · "+inventory.free()+" frei");result.add(inventory.items()+" Items · nur Hauptinventar");
                }
                case "keystrokes"->{
                    var o=mc.options;keyMask=0;boolean[] keys={o.keyUp.isDown(),o.keyLeft.isDown(),o.keyDown.isDown(),o.keyRight.isDown(),o.keyJump.isDown(),o.keyShift.isDown(),o.keySprint.isDown()};
                    // A GUI/focus loss is not active gameplay input; never show stale held mappings there.
                    if(mc.gui.screen()==null && mc.isWindowActive() && !mc.isPaused())for(int i=0;i<keys.length;i++)if(keys[i])keyMask|=1<<i;
                    result.addAll(UtilityHudRules.keys(keyMask));result.add("Vanilla-Zustand · keine Hardwaremessung");
                }
                case "session-timer"->{elapsed.tick(!mc.isPaused());result.add(UtilityHudRules.duration(elapsed.seconds()));result.add(mc.isPaused()?"Pausiert · lokale Modulzeit":"Aktive Weltzeit · lokal/monoton");}
                case "world-clock"->{result.add(UtilityHudRules.worldClock(mc.level.getDefaultClockTime()));result.add(mc.level.dimensionType().hasFixedTime()?"Feste Dimension · keine Sonnenprognose":"Empfangene Weltuhr · nicht visueller Override");}
                case "fps-hud"->{result.add(UtilityHudRules.fps(mc.getFps()));result.add("Clientwert · keine Server-TPS");}
                case "connection-hud"->{var connection=mc.getConnection();var info=connection==null?null:connection.getPlayerInfo(mc.player.getUUID());result.add(UtilityHudRules.latency(info==null?null:info.getLatency()));result.add("Eigener empfangener Wert · keine TPS");}
                default->throw new IllegalStateException("Unknown utility panel");
            }
            lines=List.copyOf(result);
        }
    }
    void installHud(){
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,Identifier.fromNamespaceAndPath("unknown-nova","utility-panels"),VisualModules.novaHud((g,delta)->{
            if(mc.level==null || mc.player==null)return;
            for(var panel:panels)if(panel.active && !panel.lines.isEmpty()){
                var box=HudRules.panel(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),HudCards.width(mc.font,panel.lines,true),HudCards.height(panel.lines),panel.x.value(),panel.y.value());
                HudCards.draw(g,mc.font,box,panel.lines,true);panel.lastPanel=box;panel.frames++;
            }
        }));
    }
    void worldChanged(){for(String id:IDS)if(registry.state(id)==ModuleRegistry.State.ENABLED)registry.disable(id);}
    List<String> lines(String id){return panels.stream().filter(p->p.definition.id().equals(id)).findFirst().orElseThrow().lines;}
    int frames(String id){return panels.stream().filter(p->p.definition.id().equals(id)).findFirst().orElseThrow().frames;}
    HudRules.Panel panel(String id){return panels.stream().filter(p->p.definition.id().equals(id)).findFirst().orElseThrow().lastPanel;}
    int inventoryReads(){return inventoryReads;}int maxInventoryReads(){return maxInventoryReads;}int keyMask(){return keyMask;}
    UtilityHudRules.Inventory inventory(){return inventory;}long elapsedSeconds(){return elapsed.seconds();}
}
