package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.SurvivalHudRules;
import dev.unknownnova.core.features.combined.HudRules;
import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.tags.FluidTags;

/** Six independently toggled own-player instruments; no scans, IO, packets or input writes. */
final class SurvivalHudModules {
    static final List<String> IDS=SurvivalHudRules.IDS;
    private final Minecraft mc=Minecraft.getInstance();private final ModuleRegistry registry;private final List<Panel> panels;
    SurvivalHudModules(ModuleRegistry registry){
        this.registry=registry;panels=List.of(
            new Panel(IDS.get(0),"Armor Condition","Vier eigene Rüstungsslots: Registry-ID und exakte Resthaltbarkeit. Inklusive Warnmarke; keine Reparatur, Schutz-/Schadensrechnung oder Ausrüstungsaktion.",0,25,Setting.integer("warning-percent","Warnmarke % (0 aus)",10,0,100)),
            new Panel(IDS.get(1),"Air Supply","Eigener Luftvorrat und Augen-im-Wasser-Signal. Nominale Blasen optional; keine Zeit-bis-Schaden-Prognose oder Auftauchautomatik.",100,25,Setting.flag("bubbles","Nominale Blasen anzeigen",true)),
            new Panel(IDS.get(2),"Effect Timers","Erste32 eigene empfangene Effekte plus1 Abbruchprüfung, nach endlicher Restdauer sortiert. Registry-ID, Stufe, Ticks; keine Wirkungs- oder Serverablaufgarantie.",0,65,Setting.integer("rows","Effektzeilen (max.6)",4,1,6)),
            new Panel(IDS.get(3),"Heading HUD","Eigener normalisierter Blickwinkel, acht Richtungen und Neigung; optional mathematischer Einheitsvektor. Keine Zielwahl, Bewegung oder Kompass-Weltabfrage.",50,35,Setting.flag("vector","Einheitsvektor anzeigen",false)),
            new Panel(IDS.get(4),"Recovery Position","Letzter vom Server empfangener eigener Todesort, sofern vorhanden. Distanz zum Blockzentrum nur in gleicher Dimension, keine Ortsgarantie, Grabsuche, Wegpunkte oder Speicherung.",100,65,Setting.flag("horizontal","Horizontale statt XYZ-Distanz",true)),
            new Panel(IDS.get(5),"Attack Cooldown","Eigenes lokales Angriffsstärkesignal mit frei wählbarer inklusiver Prozentmarke. Keine Ziele, Schadensrechnung, Eingaben oder Serverbereitschaftsgarantie.",50,85,Setting.integer("threshold-percent","Lokale Signalmarke %",100,0,100)));
        for(var panel:panels)registry.register(panel);
    }
    private final class Panel implements ClientModule {
        final ModuleDefinition definition;final Setting<?> option;final Setting<Double> x,y;boolean active;List<String> lines=List.of();HudRules.Panel bounds;int reads,frames;
        Panel(String id,String title,String description,double x,double y,Setting<?> option){this.option=option;this.x=Setting.decimal("hud-x","HUD X %",x,0,100);this.y=Setting.decimal("hud-y","HUD Y %",y,0,100);definition=new ModuleDefinition(id,title,description,Category.UTILITY,List.of(option,this.x,this.y));}
        public ModuleDefinition definition(){return definition;}
        void clear(){lines=List.of();bounds=null;reads=0;}
        public void onEnable(ModuleScope scope){active=true;clear();}public void onDisable(){active=false;clear();}
        public void onTick(){
            reads=0;if(mc.player==null||mc.level==null){clear();return;}var p=mc.player;var out=new ArrayList<String>();out.add("NOVA / "+definition.title().toUpperCase(Locale.ROOT));
            switch(definition.id()){
                case "armor-condition"->{var slots=List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET);String[] labels={"Kopf","Brust","Beine","Füße"};for(int i=0;i<4;i++){var stack=p.getItemBySlot(slots.get(i));reads++;if(stack.isEmpty())out.add(labels[i]+": leer");else out.addAll(SurvivalHudRules.armor(labels[i],BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),stack.getDamageValue(),stack.getMaxDamage(),(Integer)option.value()));}out.add("Nur eigene Ausrüstung · kein Schutz-/Reparaturversprechen");}
                case "air-supply"->out.addAll(SurvivalHudRules.air(p.getAirSupply(),p.getMaxAirSupply(),p.isEyeInFluid(FluidTags.WATER),(Boolean)option.value()));
                case "effect-timers"->{var effects=new ArrayList<SurvivalHudRules.Effect>();boolean more=false;for(var e:p.getActiveEffects()){reads++;if(reads>32){more=true;break;}effects.add(new SurvivalHudRules.Effect(BuiltInRegistries.MOB_EFFECT.getKey(e.getEffect().value()).toString(),e.getAmplifier(),e.getDuration(),e.isInfiniteDuration()));}out.addAll(SurvivalHudRules.effects(effects,more,(Integer)option.value()));}
                case "heading-hud"->out.addAll(SurvivalHudRules.heading(p.getYRot(),p.getXRot(),(Boolean)option.value()));
                case "recovery-position"->{var death=p.getLastDeathLocation();if(death.isEmpty())out.add("Kein eigener Todesort empfangen");else{var d=death.orElseThrow();var pos=d.pos();out.addAll(SurvivalHudRules.recovery(d.dimension().identifier().toString(),pos.getX(),pos.getY(),pos.getZ(),mc.level.dimension().identifier().toString(),p.getX(),p.getY(),p.getZ(),(Boolean)option.value()));}}
                case "attack-cooldown"->out.addAll(SurvivalHudRules.attack(p.getAttackStrengthScale(0f),(Integer)option.value()));
                default->throw new IllegalStateException("Unknown survival module");
            }
            lines=List.copyOf(out);
        }
    }
    void installHud(){HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,Identifier.fromNamespaceAndPath("unknown-nova","survival-panels"),VisualModules.novaHud((g,delta)->{
        if(mc.level==null||mc.player==null)return;for(var panel:panels)if(panel.active&&!panel.lines.isEmpty()){var bounds=HudRules.panel(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),HudCards.width(mc.font,panel.lines,true),HudCards.height(panel.lines),panel.x.value(),panel.y.value());HudCards.draw(g,mc.font,bounds,panel.lines,true);panel.bounds=bounds;panel.frames++;}
    }));}
    void worldChanged(){for(String id:IDS)if(registry.state(id)==ModuleRegistry.State.ENABLED)registry.disable(id);}
    private Panel find(String id){return panels.stream().filter(p->p.definition.id().equals(id)).findFirst().orElseThrow();}
    List<String> lines(String id){return find(id).lines;}HudRules.Panel bounds(String id){return find(id).bounds;}int reads(String id){return find(id).reads;}int frames(String id){return find(id).frames;}
}
