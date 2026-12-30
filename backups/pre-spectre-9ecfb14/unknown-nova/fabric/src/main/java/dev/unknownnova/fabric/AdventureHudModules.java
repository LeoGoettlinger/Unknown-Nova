package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.AdventureHudRules;
import dev.unknownnova.core.features.combined.AdventureTools;
import dev.unknownnova.core.features.combined.HudRules;
import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

/** Six original separately toggled instruments; no inputs, actions, scans or network requests. */
final class AdventureHudModules {
    static final List<String> IDS=List.of("item-counter","experience-hud","weather-hud","mount-hud","bow-charge","movement-odometer");
    static final List<net.minecraft.world.item.Item> WATCHED=List.of(Items.TOTEM_OF_UNDYING,Items.ENDER_PEARL,Items.FIREWORK_ROCKET,Items.EXPERIENCE_BOTTLE,Items.OBSIDIAN,Items.END_CRYSTAL);
    private static AdventureHudModules owner;
    static AdventureHudModules forRegistry(ModuleRegistry registry){return owner!=null && owner.registry==registry?owner:null;}
    void closeTools(){if(owner==this)owner=null;}
    private final Setting<Boolean> allItems=Setting.flag("all-items","Alle sechs Itemtypen anzeigen",false),weatherHistory=Setting.flag("signal-history","Lokales Signaljournal",false),mountTrip=Setting.flag("trip-meter","Lokalen Fahrzeugweg sammeln",false),bowGuide=Setting.flag("draw-guide","Nominale Ziehhilfe anzeigen",false);
    private final Setting<Integer> reserve=Setting.integer("reserve-minimum","Mindestreserve (0 aus)",0,0,4096),xpAhead=Setting.integer("goal-levels","Zusätzliche Ziellevel (0 aus)",0,0,100),bowGoal=Setting.integer("guide-percent","Ziehhilfe Kurvenziel %",100,1,100);
    private final AdventureTools.WeatherLog weatherLog=new AdventureTools.WeatherLog();
    private final AdventureTools.MountTrip mountMeter=new AdventureTools.MountTrip();
    private final AdventureTools.Checkpoints checkpoints=new AdventureTools.Checkpoints();
    private long weatherRevision=-1,mountRevision=-1;
    private final long[] itemTotals=new long[6];
    private final Minecraft mc=Minecraft.getInstance();private final ModuleRegistry registry;
    private final Setting<Integer> item=Setting.integer("item-index","Itemtyp (0..5, siehe Beschreibung)",0,0,5);
    private final Setting<Boolean> offhand=Setting.flag("include-offhand","Nebenhand mitzählen",true),points=Setting.flag("approximate-points","Ungefähre Levelpunkte anzeigen",false),mountSpeed=Setting.flag("motion","Fahrzeugbewegung anzeigen",true);
    private final Setting<Integer> bowWarning=Setting.integer("warning-percent","Bogenwarnung ab % (0 aus)",0,0,100);
    private final Setting<Double> maxStep=Setting.decimal("max-step","Max. Wegintervall in Blöcken",8,0.5,64);
    private final AdventureHudRules.Odometer odometer=new AdventureHudRules.Odometer();
    private Object odometerPlayer;private long stepRevision=-1;private int itemReads,maxItemReads;private AdventureHudRules.Items counts;
    private final List<Panel> panels;
    AdventureHudModules(ModuleRegistry registry){
        this.registry=registry;panels=List.of(
            new Panel(IDS.get(0),"Item Counter","Itemtyp: 0 Totem, 1 Enderperle, 2 Feuerwerksrakete, 3 XP-Flasche, 4 Obsidian, 5 Endkristall. Zählt im eigenen36-Slot-Inventar und optional Nebenhand. Nur Registrytyp, keine Komponenten-/Containerinhalte oder Inventaraktion.",0,20,item,offhand,allItems,reserve),
            new Panel(IDS.get(1),"XP HUD","Eigener empfangener Level/Fortschritt. Optionale Punkte aus Floatwert gerundet und ausdrücklich ungefähr; keine Lebenszeit-XP, Abfragen oder Aktionen.",100,20,points,xpAhead),
            new Panel(IDS.get(2),"Weather HUD","Vanilla-Clientsignale für Regen/Gewitter, keine Vorhersage oder Aussage über Niederschlag am Spieler. Keine Biome-/Chunkabfragen oder Wetteränderung.",100,55,weatherHistory),
            new Panel(IDS.get(3),"Mount HUD","Nur das eigene aktuelle Fahrzeug: Registrytyp, empfangene Lebenswerte falls lebend und optionale lokale Bewegung. Keine Namen, fremden Tiere, Scans oder Steuerung.",100,75,mountSpeed,mountTrip),
            new Panel(IDS.get(4),"Bow Charge","Lokale Ziehzeit und nominale Vanilla-Bogenkurve während manuellem Bogengebrauch. Kein Auto-Release, Zielen, Schuss oder Treffer-/Serverversprechen.",50,65,bowWarning,bowGuide,bowGoal),
            new Panel(IDS.get(5),"Movement Odometer","Begrenzte lokale Positionsintervalle, nicht Schritte. GUI/Fokus/Pause/Tod/Spectator/Fahrzeug unterbrechen, große Sprünge verwerfen. Nur Aktivierungsfenster, kein Export oder Persistieren.",0,80,maxStep));
        for(var panel:panels)registry.register(panel);
    }
    private final class Panel implements ClientModule {
        private final ModuleDefinition definition;private final Setting<Double> x,y;
        private boolean active;private Object seenPlayer;private List<String> lines=List.of();private int frames;private HudRules.Panel bounds;
        Panel(String id,String title,String description,double x,double y,Setting<?>...options){
            this.x=Setting.decimal("hud-x","HUD X %",x,0,100);this.y=Setting.decimal("hud-y","HUD Y %",y,0,100);
            var settings=new ArrayList<Setting<?>>(List.of(options));settings.add(this.x);settings.add(this.y);
            definition=new ModuleDefinition(id,title,description,Category.UTILITY,settings);
        }
        public ModuleDefinition definition(){return definition;}
        private void clear(){seenPlayer=null;lines=List.of();bounds=null;if(definition.id().equals("weather-hud"))weatherLog.clear();if(definition.id().equals("mount-hud"))mountMeter.clear();if(definition.id().equals("item-counter")){counts=null;Arrays.fill(itemTotals,0);itemReads=0;}if(definition.id().equals("movement-odometer")){odometer.clear();checkpoints.clear();odometerPlayer=null;stepRevision=-1;}}
        public void onEnable(ModuleScope scope){clear();active=true;}
        public void onDisable(){active=false;clear();}
        public void onTick(){
            if(mc.level==null || mc.player==null){clear();return;}
            var p=mc.player;
            if(seenPlayer!=p){clear();seenPlayer=p;}
            if(!p.isAlive() || p.isSpectator()){clear();return;}
            var result=new ArrayList<String>();result.add("NOVA / "+definition.title().toUpperCase(Locale.ROOT));
            switch(definition.id()){
                case "item-counter"->{
                    var watched=WATCHED.get(item.value());var values=new ArrayList<Integer>(36);itemReads=0;Arrays.fill(itemTotals,0);
                    for(int slot=0;slot<36;slot++){
                        var stack=p.getInventory().getItem(slot);values.add(stack.is(watched)?stack.getCount():0);itemReads++;
                        if(allItems.value())for(int type=0;type<WATCHED.size();type++)if(stack.is(WATCHED.get(type)))itemTotals[type]+=stack.getCount();
                    }
                    int extra=0;if(offhand.value()){
                        var stack=p.getOffhandItem();extra=stack.is(watched)?stack.getCount():0;itemReads++;
                        if(allItems.value())for(int type=0;type<WATCHED.size();type++)if(stack.is(WATCHED.get(type)))itemTotals[type]+=stack.getCount();
                    }
                    maxItemReads=Math.max(maxItemReads,itemReads);counts=AdventureHudRules.items(values,extra);
                    result.add(BuiltInRegistries.ITEM.getKey(watched).toString());result.add("Gesamt "+counts.total()+" · Hotbar "+counts.hotbar());result.add("Hauptteil "+counts.main()+" · Nebenhand "+counts.offhand());result.add("Nur Itemtyp · keine Komponentenprüfung");
                    if(allItems.value())for(int type=0;type<WATCHED.size();type++){
                        String stock=AdventureTools.reserve(itemTotals[type],reserve.value());result.add(BuiltInRegistries.ITEM.getKey(WATCHED.get(type))+": "+itemTotals[type]+(stock.isEmpty()?"":" · "+stock));
                    }else if(reserve.value()>0)result.add(AdventureTools.reserve(counts.total(),reserve.value()));
                }
                case "experience-hud"->{result.addAll(AdventureHudRules.experience(p.experienceLevel,p.experienceProgress,p.getXpNeededForNextLevel(),points.value()));if(xpAhead.value()>0)result.add(AdventureTools.xpPlan(p.experienceLevel,p.experienceProgress,xpAhead.value()));}
                case "weather-hud"->{
                    if(weatherRevision!=weatherHistory.revision()){weatherLog.clear();weatherRevision=weatherHistory.revision();}
                    float rain=mc.level.getRainLevel(1f),thunder=mc.level.getThunderLevel(1f);
                    result.addAll(AdventureHudRules.weather(rain,thunder,mc.level.dimensionType().hasSkyLight()));
                    if(weatherHistory.value()){
                        if(gameplay() && Float.isFinite(rain) && rain>=0 && rain<=1 && Float.isFinite(thunder) && thunder>=0 && thunder<=1)weatherLog.sample(rain,thunder);else weatherLog.gap();
                        result.add(weatherLog.summary());
                    }
                }
                case "mount-hud"->{
                    if(mountRevision!=mountTrip.revision()){mountMeter.clear();mountRevision=mountTrip.revision();}
                    var vehicle=p.getVehicle();
                    if(vehicle==null || !vehicle.isAlive() || vehicle.level()!=mc.level){mountMeter.gap();lines=List.of();bounds=null;return;}
                    result.add(AdventureHudRules.mountType(BuiltInRegistries.ENTITY_TYPE.getKey(vehicle.getType()).toString()));
                    result.add(vehicle instanceof LivingEntity living?AdventureHudRules.mountHealth(living.getHealth(),living.getMaxHealth()):"Fahrzeug ohne Lebenswerte");
                    if(mountSpeed.value()){var velocity=vehicle.getDeltaMovement();result.add(AdventureHudRules.mountMotion(velocity.x,velocity.z));}
                    result.add("Eigenes aktuelles Fahrzeug · keine Steuerung");
                    if(mountTrip.value()){if(gameplay())mountMeter.sample(vehicle,vehicle.getX(),vehicle.getY(),vehicle.getZ());else mountMeter.gap();result.add(mountMeter.summary());}
                }
                case "bow-charge"->{
                    if(!gameplay() || !p.isUsingItem() || !p.getUseItem().is(Items.BOW)){lines=List.of();bounds=null;return;}
                    result.addAll(AdventureHudRules.bow(p.getTicksUsingItem(),bowWarning.value()));if(bowGuide.value())result.add(AdventureTools.bowGuide(p.getTicksUsingItem(),bowGoal.value()));
                }
                case "movement-odometer"->{
                    if(odometerPlayer!=p){odometer.clear();checkpoints.clear();odometerPlayer=p;}if(stepRevision!=maxStep.revision()){odometer.rebase();stepRevision=maxStep.revision();}
                    odometer.sample(gameplay() && !p.isPassenger(),p.getX(),p.getY(),p.getZ(),maxStep.value());result.addAll(odometer.lines());result.add("Sprünge > "+maxStep.value()+" B verworfen");
                }
                default->throw new IllegalStateException("Unknown adventure instrument");
            }
            lines=List.copyOf(result);
        }
    }
    private boolean gameplay(){return mc.gui.screen()==null && mc.isWindowActive() && !mc.isPaused() && mc.player!=null && mc.player.isAlive() && !mc.player.isSpectator();}
    void installHud(){
        owner=this;
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,Identifier.fromNamespaceAndPath("unknown-nova","adventure-panels"),VisualModules.novaHud((g,delta)->{
            if(mc.level==null || mc.player==null)return;
            for(var panel:panels)if(panel.active && !panel.lines.isEmpty()){
                var bounds=HudRules.panel(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),HudCards.width(mc.font,panel.lines,true),HudCards.height(panel.lines),panel.x.value(),panel.y.value());
                HudCards.draw(g,mc.font,bounds,panel.lines,true);panel.bounds=bounds;panel.frames++;
            }
        }));
    }
    void worldChanged(){for(String id:IDS)if(registry.state(id)==ModuleRegistry.State.ENABLED)registry.disable(id);}
    private Panel find(String id){return panels.stream().filter(p->p.definition.id().equals(id)).findFirst().orElseThrow();}
    List<String> lines(String id){return find(id).lines;}int frames(String id){return find(id).frames;}HudRules.Panel bounds(String id){return find(id).bounds;}
    int itemReads(){return itemReads;}int maxItemReads(){return maxItemReads;}AdventureHudRules.Items counts(){return counts;}
    AdventureHudRules.Odometer odometer(){return odometer;}
    AdventureTools.WeatherLog weatherLog(){return weatherLog;}AdventureTools.MountTrip mountMeter(){return mountMeter;}AdventureTools.Checkpoints checkpoints(){return checkpoints;}
    long itemTotal(int type){return itemTotals[type];}
    boolean checkpointAllowed(){return registry.state("movement-odometer")==ModuleRegistry.State.ENABLED && mc.level!=null && mc.player!=null && mc.player==odometerPlayer && mc.player.isAlive() && !mc.player.isSpectator() && mc.isWindowActive();}
    long stepRevision(){return maxStep.revision();}
    List<String> toolLines(String id){
        var result=new ArrayList<String>();result.add("Erfasster Stand · "+find(id).definition.title()+" · "+registry.state(id));
        switch(id){
            case "item-counter"->{for(int i=0;i<WATCHED.size();i++)result.add(BuiltInRegistries.ITEM.getKey(WATCHED.get(i))+": "+itemTotals[i]);result.add("Alle-Typen-Zahlen nur bei aktiver Option · eigene36/37 Stacklesungen");}
            case "experience-hud"->{result.addAll(lines(id));result.add("Empfangener Floatfortschritt gerundet · nominale Vanilla-XP-Kurve · keine Lebenszeit-XP");}
            case "weather-hud"->result.addAll(weatherLog.lines());
            case "mount-hud"->result.addAll(mountMeter.lines());
            case "bow-charge"->{result.addAll(lines(id));result.add("Zielkurve "+bowGoal.value()+" % ab "+AdventureTools.bowTicks(bowGoal.value())+" lokalen Ziehticks · kein Auto-Release");}
            case "movement-odometer"->{result.addAll(odometer.lines());result.addAll(checkpoints.lines());}
            default->throw new IllegalArgumentException("Adventure tool");
        }
        result.add("Nur RAM · keine Namen, Koordinaten, Dateien, Automatik oder Export");return List.copyOf(result);
    }
}
