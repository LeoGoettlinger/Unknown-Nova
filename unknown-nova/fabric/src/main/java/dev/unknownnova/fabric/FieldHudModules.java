package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.FieldHudRules;
import dev.unknownnova.core.features.combined.FieldSessions;
import dev.unknownnova.core.features.combined.HudRules;
import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;

/** Six independent passive field instruments; no scans, inputs, packets or gameplay writes. */
final class FieldHudModules {
    static final List<String> IDS=List.of("target-hud","held-cooldowns","fall-monitor","glide-hud","inventory-delta","fishing-hud");
    private static FieldHudModules owner;
    static FieldHudModules forRegistry(ModuleRegistry registry){return owner!=null && owner.registry==registry?owner:null;}
    private final FieldSessions sessions=new FieldSessions();
    List<String> sessionLines(String id){var p=find(id);var rows=new ArrayList<String>();rows.add("Erfasster lokaler Stand · "+p.definition.title());rows.add("Sitzungsoption: "+p.summary.value()+" · Modul: "+registry.state(id));rows.addAll(sessions.lines(id));rows.add("Nur RAM seit Aktivierung/Optionswechsel · kein Export, keine Automatik");return List.copyOf(rows);}
    FieldSessions sessions(){return sessions;}
    void closeSessions(){if(owner==this)owner=null;}
    private final Minecraft mc=Minecraft.getInstance();private final ModuleRegistry registry;
    private final Setting<Boolean> targetHealth=Setting.flag("health","Empfangene Ziellebenswerte anzeigen",true),offhand=Setting.flag("offhand","Nebenhand-Cooldown anzeigen",false),airborne=Setting.flag("only-airborne","Nur außerhalb Bodenkontakt anzeigen",true),glideDetails=Setting.flag("ratio","Lokales Horizontal/Sink-Verhältnis",false),hotbar=Setting.flag("hotbar","Hotbar in Mengenbilanz einschließen",true),fishDetails=Setting.flag("details","Hakenkontext und lokale Beobachtungsticks",false);
    private final Setting<Integer> warning=Setting.integer("warning-blocks","Fallwarnung ab Blöcken (0 aus)",0,0,64);
    private final FieldHudRules.InventoryDelta changes=new FieldHudRules.InventoryDelta();
    private Object deltaPlayer,hook;private long hotbarRevision=-1;private int fishTicks,inventoryReads,maxInventoryReads,heldReads;
    private final List<Panel> panels;
    FieldHudModules(ModuleRegistry registry){
        this.registry=registry;panels=List.of(
            new Panel(IDS.get(0),"Target HUD","Nur das empfangene Vanilla-Fadenkreuzziel innerhalb eigener Entity-Reichweite: Typ, Trefferpunktdistanz und optionale Lebenswerte. Keine Namen, Entitysuche, Zielwahl oder Angriffe.",0,35,targetHealth),
            new Panel(IDS.get(1),"Held Cooldowns","Lokales Cooldown-Restsignal eigener gehaltener Items; optional Nebenhand. Kein Abfragen, Benutzen, Umschalten oder Serverbereitschaftsversprechen.",100,35,offhand),
            new Panel(IDS.get(2),"Fall Monitor","Eigene lokale Fallstrecke und vertikale Bewegung, optionale inklusive Blockwarnung. Nicht während Fahrzeugen; keine Schadens-/Landungsprognose, Rettung oder Bewegungsänderung.",50,45,airborne,warning),
            new Panel(IDS.get(3),"Glide HUD","Nur im eigenen manuellen Gleitflug: lokale Horizontal-/Vertikalbewegung und Neigung, optional Horizontal/Sink-Verhältnis. Keine Flugsteuerung, Raketen oder Reichweitenprognose.",50,75,glideDetails),
            new Panel(IDS.get(4),"Inventory Delta","Registry-Mengenbilanz des eigenen36-Slot-Inventars, optional ohne Hotbar. Vier letzte Änderungen nur im RAM. Verschieben identischer Typen zählt nicht; keine Pickup-/Verbrauchszuordnung oder Container-/Komponentenlesung. Aus/An setzt zurück.",0,55,hotbar),
            new Panel(IDS.get(5),"Fishing HUD","Nur eigener empfangener Angelhaken: Distanz und optional Wasserzustand/lokale Beobachtungsticks. Keine Bisserkennung, Beutevorhersage, Suche, Würfe oder Auto-Einholen.",100,85,fishDetails));
        for(var panel:panels)registry.register(panel);
    }
    private boolean gameplay(){return mc.level!=null && mc.player!=null && mc.gui.screen()==null && mc.isWindowActive() && !mc.isPaused() && mc.player.isAlive() && !mc.player.isSpectator();}
    private final class Panel implements ClientModule {
        private final ModuleDefinition definition;private final Setting<Double> x,y;private final Setting<Boolean> summary=Setting.flag("session-summary","Lokale Sitzungsstatistik sammeln",false);private long summaryRevision=-1;private Object sessionPlayer;
        private boolean active;private List<String> lines=List.of();private HudRules.Panel bounds;private int frames;
        Panel(String id,String title,String description,double x,double y,Setting<?>...options){
            this.x=Setting.decimal("hud-x","HUD X %",x,0,100);this.y=Setting.decimal("hud-y","HUD Y %",y,0,100);
            var settings=new ArrayList<Setting<?>>(List.of(options));settings.add(summary);settings.add(this.x);settings.add(this.y);definition=new ModuleDefinition(id,title,description,Category.UTILITY,settings);
        }
        public ModuleDefinition definition(){return definition;}
        private void clear(){
            sessions.gap(definition.id());
            lines=List.of();bounds=null;
            switch(definition.id()){
                case "inventory-delta"->{changes.clear();deltaPlayer=null;hotbarRevision=-1;inventoryReads=0;}
                case "fishing-hud"->{hook=null;fishTicks=0;}
                case "held-cooldowns"->heldReads=0;
                default->{}
            }
        }
        public void onEnable(ModuleScope scope){clear();sessions.clear(definition.id());summaryRevision=-1;sessionPlayer=null;active=true;}
        public void onDisable(){active=false;clear();sessions.clear(definition.id());sessionPlayer=null;}
        public void onTick(){
            if(mc.level==null || mc.player==null || !mc.player.isAlive() || mc.player.isSpectator()){clear();sessions.clear(definition.id());sessionPlayer=null;return;}
            var p=mc.player;
            if(sessionPlayer!=p || summaryRevision!=summary.revision()){sessions.clear(definition.id());sessionPlayer=p;summaryRevision=summary.revision();}
            boolean collect=summary.value();
            var result=new ArrayList<String>();result.add("NOVA / "+definition.title().toUpperCase(Locale.ROOT));
            switch(definition.id()){
                case "target-hud"->{
                    if(!gameplay() || !(mc.hitResult instanceof EntityHitResult hit)){clear();return;}
                    var e=hit.getEntity();double distance=p.getEyePosition().distanceTo(hit.getLocation()),range=p.entityInteractionRange();
                    if(e==p || e.level()!=mc.level || !e.isAlive() || !Double.isFinite(distance) || !Double.isFinite(range) || range<0 || distance>Math.min(128,range)){clear();return;}
                    if(collect)sessions.target(e,distance);
                    result.addAll(FieldHudRules.target(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(),distance,e instanceof LivingEntity living?(double)living.getHealth():null,e instanceof LivingEntity living?(double)living.getMaxHealth():null,targetHealth.value()));
                }
                case "held-cooldowns"->{
                    heldReads=1;var main=p.getMainHandItem();if(!main.isEmpty()){double fraction=p.getCooldowns().getCooldownPercent(main,0f);result.add(FieldHudRules.cooldown("Haupthand",fraction));if(collect && Double.isFinite(fraction) && fraction>=0 && fraction<=1)sessions.cooldown(0,fraction);}else if(collect)sessions.cooldown(0,0);
                    if(offhand.value()){heldReads++;var other=p.getOffhandItem();if(!other.isEmpty()){double fraction=p.getCooldowns().getCooldownPercent(other,0f);result.add(FieldHudRules.cooldown("Nebenhand",fraction));if(collect && Double.isFinite(fraction) && fraction>=0 && fraction<=1)sessions.cooldown(1,fraction);}else if(collect)sessions.cooldown(1,0);}
                    if(collect && !offhand.value())sessions.cooldown(1,0);
                    if(result.size()==1){clear();return;}result.add("Nur Clientsignal · keine Serverbereitschaft");
                }
                case "fall-monitor"->{
                    if(collect){if(!gameplay() || p.isPassenger() || p.isInWater() || p.isFallFlying() || !Double.isFinite(p.fallDistance) || !Double.isFinite(p.getDeltaMovement().y))sessions.gap(definition.id());else sessions.fall(!p.onGround(),p.fallDistance,p.getDeltaMovement().y);}
                    if(!gameplay() || p.isPassenger() || airborne.value() && p.onGround()){clear();return;}
                    result.addAll(FieldHudRules.fall(p.fallDistance,p.getDeltaMovement().y,p.onGround(),p.isInWater(),p.isFallFlying(),warning.value()));
                }
                case "glide-hud"->{
                    if(!gameplay() || !p.isFallFlying() || p.isPassenger()){clear();return;}
                    if(collect)sessions.glide(true,p.getX(),p.getY(),p.getZ());
                    var v=p.getDeltaMovement();result.addAll(FieldHudRules.glide(v.x,v.y,v.z,p.getXRot(),glideDetails.value()));
                }
                case "inventory-delta"->{
                    if(deltaPlayer!=p || hotbarRevision!=hotbar.revision()){changes.clear();sessions.clear(definition.id());deltaPlayer=p;hotbarRevision=hotbar.revision();}
                    var slots=new ArrayList<FieldHudRules.Stack>();inventoryReads=0;
                    for(int slot=hotbar.value()?0:9;slot<36;slot++){var stack=p.getInventory().getItem(slot);slots.add(stack.isEmpty()?new FieldHudRules.Stack("",0):new FieldHudRules.Stack(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),stack.getCount()));inventoryReads++;}
                    maxInventoryReads=Math.max(maxInventoryReads,inventoryReads);changes.sample(slots);if(collect){sessions.inventoryScope(slots.size());for(var entry:new TreeMap<>(changes.deltas()).entrySet())sessions.inventory(entry.getKey(),entry.getValue(),slots.size());}result.addAll(changes.lines());
                }
                case "fishing-hud"->{
                    var current=p.fishing;
                    if(collect && gameplay() && current==null)sessions.fishing(null,0,false);
                    if(!gameplay() || current==null || !current.isAlive() || current.level()!=mc.level || current.getOwner()!=p){clear();return;}
                    if(hook!=current){hook=current;fishTicks=0;}if(fishTicks<Integer.MAX_VALUE)fishTicks++;
                    if(collect){double distance=p.getEyePosition().distanceTo(current.position());if(Double.isFinite(distance) && distance>=0)sessions.fishing(current,distance,current.isInWater());else sessions.gap(definition.id());}
                    result.addAll(FieldHudRules.fishing(p.getEyePosition().distanceTo(current.position()),fishTicks,current.isInWater(),fishDetails.value()));
                }
                default->throw new IllegalStateException("Unknown field instrument");
            }
            if(collect)result.add("Sitzung: "+sessions.lines(definition.id()).getFirst());
            lines=List.copyOf(result);
        }
    }
    void installHud(){
        owner=this;
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,Identifier.fromNamespaceAndPath("unknown-nova","field-panels"),VisualModules.novaHud((g,delta)->{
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
    FieldHudRules.InventoryDelta changes(){return changes;}int inventoryReads(){return inventoryReads;}int maxInventoryReads(){return maxInventoryReads;}int heldReads(){return heldReads;}int fishTicks(){return fishTicks;}
}
