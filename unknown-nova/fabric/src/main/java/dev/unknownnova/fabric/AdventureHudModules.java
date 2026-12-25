package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.AdventureHudRules;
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
            new Panel(IDS.get(0),"Item Counter","Itemtyp: 0 Totem, 1 Enderperle, 2 Feuerwerksrakete, 3 XP-Flasche, 4 Obsidian, 5 Endkristall. Zählt im eigenen36-Slot-Inventar und optional Nebenhand. Nur Registrytyp, keine Komponenten-/Containerinhalte oder Inventaraktion.",0,20,item,offhand),
            new Panel(IDS.get(1),"XP HUD","Eigener empfangener Level/Fortschritt. Optionale Punkte aus Floatwert gerundet und ausdrücklich ungefähr; keine Lebenszeit-XP, Abfragen oder Aktionen.",100,20,points),
            new Panel(IDS.get(2),"Weather HUD","Vanilla-Clientsignale für Regen/Gewitter, keine Vorhersage oder Aussage über Niederschlag am Spieler. Keine Biome-/Chunkabfragen oder Wetteränderung.",100,55),
            new Panel(IDS.get(3),"Mount HUD","Nur das eigene aktuelle Fahrzeug: Registrytyp, empfangene Lebenswerte falls lebend und optionale lokale Bewegung. Keine Namen, fremden Tiere, Scans oder Steuerung.",100,75,mountSpeed),
            new Panel(IDS.get(4),"Bow Charge","Lokale Ziehzeit und nominale Vanilla-Bogenkurve während manuellem Bogengebrauch. Kein Auto-Release, Zielen, Schuss oder Treffer-/Serverversprechen.",50,65,bowWarning),
            new Panel(IDS.get(5),"Movement Odometer","Begrenzte lokale Positionsintervalle, nicht Schritte. GUI/Fokus/Pause/Tod/Spectator/Fahrzeug unterbrechen, große Sprünge verwerfen. Nur Aktivierungsfenster, kein Export oder Persistieren.",0,80,maxStep));
        for(var panel:panels)registry.register(panel);
    }
    private final class Panel implements ClientModule {
        private final ModuleDefinition definition;private final Setting<Double> x,y;
        private boolean active;private List<String> lines=List.of();private int frames;private HudRules.Panel bounds;
        Panel(String id,String title,String description,double x,double y,Setting<?>...options){
            this.x=Setting.decimal("hud-x","HUD X %",x,0,100);this.y=Setting.decimal("hud-y","HUD Y %",y,0,100);
            var settings=new ArrayList<Setting<?>>(List.of(options));settings.add(this.x);settings.add(this.y);
            definition=new ModuleDefinition(id,title,description,Category.UTILITY,settings);
        }
        public ModuleDefinition definition(){return definition;}
        private void clear(){lines=List.of();bounds=null;if(definition.id().equals("item-counter")){counts=null;itemReads=0;}if(definition.id().equals("movement-odometer")){odometer.clear();odometerPlayer=null;stepRevision=-1;}}
        public void onEnable(ModuleScope scope){clear();active=true;}
        public void onDisable(){active=false;clear();}
        public void onTick(){
            if(mc.level==null || mc.player==null){clear();return;}
            var p=mc.player;var result=new ArrayList<String>();result.add("NOVA / "+definition.title().toUpperCase(Locale.ROOT));
            switch(definition.id()){
                case "item-counter"->{
                    var watched=WATCHED.get(item.value());var values=new ArrayList<Integer>(36);itemReads=0;
                    for(int slot=0;slot<36;slot++){var stack=p.getInventory().getItem(slot);values.add(stack.is(watched)?stack.getCount():0);itemReads++;}
                    int extra=0;if(offhand.value()){var stack=p.getOffhandItem();extra=stack.is(watched)?stack.getCount():0;itemReads++;}
                    maxItemReads=Math.max(maxItemReads,itemReads);counts=AdventureHudRules.items(values,extra);
                    result.add(BuiltInRegistries.ITEM.getKey(watched).toString());result.add("Gesamt "+counts.total()+" · Hotbar "+counts.hotbar());result.add("Hauptteil "+counts.main()+" · Nebenhand "+counts.offhand());result.add("Nur Itemtyp · keine Komponentenprüfung");
                }
                case "experience-hud"->result.addAll(AdventureHudRules.experience(p.experienceLevel,p.experienceProgress,p.getXpNeededForNextLevel(),points.value()));
                case "weather-hud"->result.addAll(AdventureHudRules.weather(mc.level.getRainLevel(1f),mc.level.getThunderLevel(1f),mc.level.dimensionType().hasSkyLight()));
                case "mount-hud"->{
                    var vehicle=p.getVehicle();
                    if(vehicle==null || !vehicle.isAlive() || vehicle.level()!=mc.level){lines=List.of();bounds=null;return;}
                    result.add(AdventureHudRules.mountType(BuiltInRegistries.ENTITY_TYPE.getKey(vehicle.getType()).toString()));
                    result.add(vehicle instanceof LivingEntity living?AdventureHudRules.mountHealth(living.getHealth(),living.getMaxHealth()):"Fahrzeug ohne Lebenswerte");
                    if(mountSpeed.value()){var velocity=vehicle.getDeltaMovement();result.add(AdventureHudRules.mountMotion(velocity.x,velocity.z));}
                    result.add("Eigenes aktuelles Fahrzeug · keine Steuerung");
                }
                case "bow-charge"->{
                    if(!gameplay() || !p.isUsingItem() || !p.getUseItem().is(Items.BOW)){lines=List.of();bounds=null;return;}
                    result.addAll(AdventureHudRules.bow(p.getTicksUsingItem(),bowWarning.value()));
                }
                case "movement-odometer"->{
                    if(odometerPlayer!=p || stepRevision!=maxStep.revision()){odometer.rebase();odometerPlayer=p;stepRevision=maxStep.revision();}
                    odometer.sample(gameplay() && !p.isPassenger(),p.getX(),p.getY(),p.getZ(),maxStep.value());result.addAll(odometer.lines());result.add("Sprünge > "+maxStep.value()+" B verworfen");
                }
                default->throw new IllegalStateException("Unknown adventure instrument");
            }
            lines=List.copyOf(result);
        }
    }
    private boolean gameplay(){return mc.gui.screen()==null && mc.isWindowActive() && !mc.isPaused() && mc.player!=null && mc.player.isAlive() && !mc.player.isSpectator();}
    void installHud(){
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
}
