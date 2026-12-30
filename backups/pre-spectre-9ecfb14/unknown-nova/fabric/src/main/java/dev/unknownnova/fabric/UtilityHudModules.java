package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.HudRules;
import dev.unknownnova.core.features.combined.UtilityHudRules;
import dev.unknownnova.core.features.combined.UtilitySessions;
import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Six original separately toggleable local utility modules. No gameplay actions or extra hooks. */
final class UtilityHudModules {
    static final List<String> IDS=List.of("inventory-summary","keystrokes","session-timer","world-clock","fps-hud","connection-hud");
    private static UtilityHudModules owner;
    static UtilityHudModules forRegistry(ModuleRegistry registry){return owner!=null && owner.registry==registry?owner:null;}
    void closeTools(){if(owner==this)owner=null;}
    private List<Integer> stackCounts=List.of();
    private final UtilitySessions.Keys keyTotals=new UtilitySessions.Keys();
    private final UtilitySessions.Laps laps=new UtilitySessions.Laps();
    private final UtilitySessions.Reports fpsDistribution=new UtilitySessions.Reports(),latencyDistribution=new UtilitySessions.Reports();
    private long clockTicks;private boolean clockAvailable,clockFixed;
    private final Minecraft mc=Minecraft.getInstance();private final ModuleRegistry registry;
    private final UtilityHudRules.Elapsed elapsed=new UtilityHudRules.Elapsed();
    private final UtilityHudRules.FpsReports reports=new UtilityHudRules.FpsReports();
    private final Setting<Boolean> split=Setting.flag("slot-breakdown","Hotbar/Hauptinventar aufschlüsseln",false);
    private final Setting<Boolean> movement=Setting.flag("movement-state","Lokalen Spielerzustand anzeigen",false);
    private final Setting<Boolean> countMenus=Setting.flag("count-menus","Unpausierte Menüs mitzählen",true),onlyFocused=Setting.flag("only-focused","Zeit nur bei Fensterfokus zählen",false);
    private final Setting<Boolean> cycle=Setting.flag("cycle-details","Nominalen Weltzyklus anzeigen",false);
    private final Setting<Boolean> statistics=Setting.flag("statistics","Letzte FPS-Tickreports auswerten",false);
    private final Setting<Integer> warning=Setting.integer("warning-ms","Latenzwarnung ab ms (0 = aus)",0,0,5000);
    private UtilityHudRules.InventorySplit inventorySplit;private boolean counting;private long reportsRevision=-1;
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
        for(var panel:panels)registry.register(panel);owner=this;
    }
    private final class Panel implements ClientModule {
        private final ModuleDefinition definition;private final Setting<Double> x,y;
        private boolean active;private List<String> lines=List.of();private int frames;private HudRules.Panel lastPanel;
        Panel(String id,String title,String description,double x,double y){
            this.x=Setting.decimal("hud-x","HUD X %",x,0,100);this.y=Setting.decimal("hud-y","HUD Y %",y,0,100);
            var settings=new ArrayList<Setting<?>>();settings.add(this.x);settings.add(this.y);
            switch(id){case "inventory-summary"->settings.add(split);case "keystrokes"->settings.add(movement);case "session-timer"->settings.addAll(List.of(countMenus,onlyFocused));case "world-clock"->settings.add(cycle);case "fps-hud"->settings.add(statistics);case "connection-hud"->settings.add(warning);default->throw new IllegalArgumentException("Unknown utility module");}
            definition=new ModuleDefinition(id,title,description,Category.UTILITY,settings);
        }
        public ModuleDefinition definition(){return definition;}
        public void onEnable(ModuleScope scope){active=true;clear();}
        public void onDisable(){active=false;clear();}
        private void clear(){lines=List.of();lastPanel=null;if(definition.id().equals("inventory-summary")){inventory=null;inventorySplit=null;inventoryReads=0;stackCounts=List.of();}if(definition.id().equals("keystrokes")){keyMask=0;keyTotals.clear();}if(definition.id().equals("session-timer")){elapsed.reset();counting=false;laps.reset();}if(definition.id().equals("fps-hud")){reports.clear();reportsRevision=-1;fpsDistribution.clear();}if(definition.id().equals("connection-hud"))latencyDistribution.clear();if(definition.id().equals("world-clock")){clockAvailable=false;clockTicks=0;clockFixed=false;}}
        public void onTick(){
            if(mc.level==null || mc.player==null){clear();return;}
            var result=new ArrayList<String>();result.add("NOVA / "+definition.title().toUpperCase(Locale.ROOT));
            switch(definition.id()){
                case "inventory-summary"->{
                    var counts=new ArrayList<Integer>(36);inventoryReads=0;
                    for(int slot=0;slot<36;slot++){var stack=mc.player.getInventory().getItem(slot);counts.add(stack.isEmpty()?0:stack.getCount());inventoryReads++;}
                    maxInventoryReads=Math.max(maxInventoryReads,inventoryReads);inventory=UtilityHudRules.inventory(counts);stackCounts=List.copyOf(counts);
                    result.add(inventory.occupied()+" / 36 Slots belegt · "+inventory.free()+" frei");result.add(inventory.items()+" Items · nur Hauptinventar");
                    inventorySplit=split.value()?UtilityHudRules.splitInventory(counts):null;
                    if(inventorySplit!=null){var hotbar=inventorySplit.hotbar();var main=inventorySplit.main();result.add("Hotbar: "+hotbar.occupied()+"/9 belegt · "+hotbar.items()+" Items");result.add("Hauptteil: "+main.occupied()+"/27 belegt · "+main.items()+" Items");}
                }
                case "keystrokes"->{
                    var o=mc.options;keyMask=0;boolean[] keys={o.keyUp.isDown(),o.keyLeft.isDown(),o.keyDown.isDown(),o.keyRight.isDown(),o.keyJump.isDown(),o.keyShift.isDown(),o.keySprint.isDown()};
                    // A GUI/focus loss is not active gameplay input; never show stale held mappings there.
                    if(mc.gui.screen()==null && mc.isWindowActive() && !mc.isPaused())for(int i=0;i<keys.length;i++)if(keys[i])keyMask|=1<<i;
                    if(mc.gui.screen()==null && mc.isWindowActive() && !mc.isPaused())keyTotals.observe(keyMask);else keyTotals.gap();
                    result.addAll(UtilityHudRules.keys(keyMask));result.add("Vanilla-Zustand · keine Hardwaremessung");
                    if(movement.value())result.add(UtilityHudRules.movementState(mc.player.isSprinting(),mc.player.isCrouching(),mc.player.onGround()));
                }
                case "session-timer"->{counting=UtilityHudRules.timerEligible(mc.isPaused(),mc.gui.screen()!=null,mc.isWindowActive(),countMenus.value(),onlyFocused.value());elapsed.tick(counting);laps.observe(elapsed.seconds());result.add(UtilityHudRules.duration(elapsed.seconds()));result.add(counting?"Aktive Weltzeit · lokal/monoton":"Pausiert · lokale Modulzeit");}
                case "world-clock"->{long ticks=mc.level.getDefaultClockTime();boolean fixed=mc.level.dimensionType().hasFixedTime();clockTicks=ticks;clockFixed=fixed;clockAvailable=true;result.add(UtilityHudRules.worldClock(ticks));result.add(fixed?"Feste Dimension · keine Sonnenprognose":"Empfangene Weltuhr · nicht visueller Override");
                    if(cycle.value()){if(fixed)result.add("Zyklusphase: feste Dimension");else{var current=UtilityHudRules.cycle(ticks);result.add("Zyklus "+current.day()+" · Tick "+current.tick());result.add(current.phase()+" (nominal, keine Licht-/Schlafprognose)");}}}
                case "fps-hud"->{int fps=mc.getFps();fpsDistribution.add(fps);result.add(UtilityHudRules.fps(fps));result.add("Clientwert · keine Server-TPS");
                    if(reportsRevision!=statistics.revision()){reports.clear();reportsRevision=statistics.revision();}
                    if(statistics.value()){reports.add(fps);var stats=reports.stats();if(stats.isPresent()){var sample=stats.get();result.add(String.format(Locale.ROOT,"Min %d · Ø %.1f · Max %d",sample.minimum(),sample.mean(),sample.maximum()));result.add(sample.valid()+" gültig / "+sample.observations()+" Tickreports (max.60)");}else result.add("Keine gültigen FPS-Tickreports");}else reports.clear();}
                case "connection-hud"->{var connection=mc.getConnection();var info=connection==null?null:connection.getPlayerInfo(mc.player.getUUID());Integer latency=info==null?null:info.getLatency();latencyDistribution.add(latency);boolean alert=UtilityHudRules.latencyWarning(latency,warning.value());result.add((alert?"! ":"")+UtilityHudRules.latency(latency));result.add("Eigener empfangener Wert · keine TPS");if(alert)result.add("! Empfangene Latenz ≥ "+warning.value()+" ms");}
                default->throw new IllegalStateException("Unknown utility panel");
            }
            lines=List.copyOf(result);
        }
    }
    List<String> toolLines(String id){
        if(!IDS.contains(id))throw new IllegalArgumentException("Unknown utility tool");var result=new ArrayList<String>();result.add(id+" · erfasste lokale Beobachtungen");
        if(registry.state(id)!=ModuleRegistry.State.ENABLED)result.add("Modul nicht aktiviert · keine gesammelten Live-Daten");
        switch(id){
            case "inventory-summary"->{if(stackCounts.isEmpty())result.add("Noch keine36-Slot-Beobachtung");else result.addAll(UtilitySessions.stacks(stackCounts));}
            case "keystrokes"->result.addAll(keyTotals.lines());
            case "session-timer"->{result.add("Erfasste Modulzeit: "+UtilityHudRules.duration(elapsed.seconds()));result.addAll(laps.lines());}
            case "world-clock"->{if(clockAvailable)result.addAll(UtilitySessions.clock(clockTicks,clockFixed));else result.add("Noch keine empfangene Weltuhr");}
            case "fps-hud"->result.addAll(fpsDistribution.lines("FPS"));
            case "connection-hud"->result.addAll(latencyDistribution.lines("ms"));
        }
        result.add("Nur Aktivierungsfenster · Disable/Weltwechsel/Disconnect leert · kein Export/Profilzugriff");return List.copyOf(result);
    }
    UtilitySessions.Laps laps(){return laps;}
    long timerRulesRevision(){return countMenus.revision()+onlyFocused.revision();}
    boolean lapAllowed(){return forRegistry(registry)==this && registry.state("session-timer")==ModuleRegistry.State.ENABLED && mc.level!=null && mc.player!=null && mc.getConnection()!=null && mc.isWindowActive();}
    long keyTicks(){return keyTotals.ticks();}long heldTicks(int index){return keyTotals.held(index);}
    int fpsReportCount(){return fpsDistribution.size();}int latencyReportCount(){return latencyDistribution.size();}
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
    UtilityHudRules.Inventory inventory(){return inventory;}UtilityHudRules.InventorySplit inventorySplit(){return inventorySplit;}
    int fpsObservations(){return reports.observations();}Optional<UtilityHudRules.FpsStats> fpsStats(){return reports.stats();}
    boolean counting(){return counting;}long elapsedSeconds(){return elapsed.seconds();}
}
