package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.HudRules;
import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.item.PrimedTnt;

/** Original Nova displays inspired by general Raven behavior; no Raven code/assets/dependencies copied.
 * Passive game data only. No actions, packets, shader, option changes or server timing claims.
 */
final class TelemetryModules {
    static final List<String> IDS=List.of("status-hud","tnt-timer","break-progress");
    static final int ENTITY_BUDGET=256;
    private final Minecraft mc=Minecraft.getInstance();
    private final ModuleRegistry registry;
    private final Status status=new Status();
    private final Tnt tnt=new Tnt();
    private final Breaking breaking=new Breaking();
    private final List<Base> panels=List.of(status,tnt,breaking);
    record TntSample(int id,int ticks,double distanceSquared) {}
    TelemetryModules(ModuleRegistry registry){this.registry=registry;for(var panel:panels)registry.register(panel);}
    void installHud(){
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,Identifier.fromNamespaceAndPath("unknown-nova","telemetry"),VisualModules.novaHud((g,delta)->{
            if(mc.level==null || mc.player==null)return;
            for(var panel:panels){
                var lines=panel.lines;if(!panel.active || lines.isEmpty())continue;
                var b=HudRules.panel(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),HudCards.width(mc.font,lines,false),HudCards.height(lines),panel.x.value(),panel.y.value());
                panel.frames++;
                HudCards.draw(g,mc.font,b,lines,false);
            }
        }));
    }
    void worldChanged(){for(String id:IDS)if(registry.state(id)==ModuleRegistry.State.ENABLED)registry.disable(id);}
    List<String> statusLines(){return status.lines;}
    List<String> tntLines(){return tnt.lines;}
    List<String> breakLines(){return breaking.lines;}
    List<TntSample> tntSamples(){return tnt.samples;}
    int frames(String id){return panels.stream().filter(p->p.definition().id().equals(id)).findFirst().orElseThrow().frames;}
    int maxEntityReads(){return tnt.maxReads;}
    int breakStage(){return breaking.stage;}
    private boolean ready(){return mc.level!=null && mc.player!=null;}
    private abstract static class Base implements ClientModule {
        private final ModuleDefinition definition;
        final Setting<Double> x,y;
        boolean active;
        int frames;
        List<String> lines=List.of();
        Base(String id,String title,String description,double x,double y,Setting<?>...settings){
            this.x=Setting.decimal("hud-x","HUD X %",x,0,100);this.y=Setting.decimal("hud-y","HUD Y %",y,0,100);
            var list=new ArrayList<Setting<?>>(List.of(settings));list.add(this.x);list.add(this.y);
            definition=new ModuleDefinition(id,title,description,Category.VISUAL,list);
        }
        public ModuleDefinition definition(){return definition;}
        public void onEnable(ModuleScope scope){active=true;lines=List.of();}
        public void onDisable(){active=false;lines=List.of();}
    }
    private final class Status extends Base {
        private final Setting<Boolean> effects,durability;
        private final Setting<Boolean> ambient=Setting.flag("ambient-effects","Umgebungseffekte anzeigen",true);
        private final Setting<Integer> rows;
        private final Setting<Boolean> equipment=Setting.flag("equipment-durability","Rüstung/Nebenhand-Haltbarkeit",false);
        private final Setting<Integer> warning=Setting.integer("equipment-warning-percent","Haltbarkeitswarnung bis % (0 = aus)",10,0,100);
        private final Setting<Boolean> survival=Setting.flag("survival-status","Luft-/Feuerticks anzeigen",false);
        private final Setting<Integer> lowFood=Setting.integer("low-food-warning","Hungerwarnung bis (0 = aus)",0,0,20);
        Status(){this(Setting.flag("effects","Aktive Effekte anzeigen",true),Setting.flag("held-durability","Haltbarkeit in Haupthand",true),Setting.integer("effect-rows","Max. Effektzeilen",4,1,8));}
        Status(Setting<Boolean> effects,Setting<Boolean> durability,Setting<Integer> rows){
            super("status-hud","Status HUD","Eigene Statuskarte: Leben, Hunger/Sättigung, Rüstung und aktive Effekte. Nur Clientwerte; keine fremden Spielerzustände oder Raven-Fonts/Shader.",100,100,effects,durability,rows);this.effects=effects;this.durability=durability;this.rows=rows;
        }
        public ModuleDefinition definition(){var base=super.definition();var settings=new ArrayList<Setting<?>>(base.settings());settings.addAll(List.of(ambient,equipment,warning,survival,lowFood));return new ModuleDefinition(base.id(),base.title(),base.description(),base.category(),settings);}
        public void onTick(){
            if(!ready()){lines=List.of();return;}
            var p=mc.player;var food=p.getFoodData();var result=new ArrayList<String>();
            result.add("NOVA / STATUS");
            result.add(String.format(Locale.ROOT,"Leben %.1f / %.1f · Abs. %.1f",p.getHealth(),p.getMaxHealth(),p.getAbsorptionAmount()));
            result.add((HudRules.foodWarning(food.getFoodLevel(),lowFood.value())?"! ":"")+String.format(Locale.ROOT,"Hunger %d / 20 · Sättigung %.1f",food.getFoodLevel(),food.getSaturationLevel()));
            if(survival.value())result.addAll(HudRules.survival(p.getAirSupply(),p.getMaxAirSupply(),p.getRemainingFireTicks()));
            result.add("Rüstung: "+p.getArmorValue());
            var held=p.getMainHandItem();
            if(durability.value() && !held.isEmpty() && held.isDamageableItem())result.add("Haupthand: "+HudRules.durability(held.getDamageValue(),held.getMaxDamage())+" % Haltbarkeit");
            if(equipment.value()){
                var slots=List.of(net.minecraft.world.entity.EquipmentSlot.HEAD,net.minecraft.world.entity.EquipmentSlot.CHEST,net.minecraft.world.entity.EquipmentSlot.LEGS,net.minecraft.world.entity.EquipmentSlot.FEET,net.minecraft.world.entity.EquipmentSlot.OFFHAND);
                String[] labels={"Kopf","Brust","Beine","Füße","Nebenhand"};
                for(int i=0;i<slots.size();i++){
                    var stack=p.getItemBySlot(slots.get(i));if(stack.isEmpty() || !stack.isDamageableItem())continue;
                    String line=HudRules.equipment(labels[i],stack.getDamageValue(),stack.getMaxDamage(),warning.value());if(!line.isEmpty())result.add(line);
                }
            }
            if(effects.value()){
                int count=0;
                var sorted=p.getActiveEffects().stream().filter(effect->ambient.value() || !effect.isAmbient())
                    .sorted(Comparator.comparingLong((net.minecraft.world.effect.MobEffectInstance effect)->effect.isInfiniteDuration()?Long.MAX_VALUE:Math.max(0,effect.getDuration()))
                        .thenComparing(effect->effect.getEffect().value().getDisplayName().getString()).thenComparingInt(net.minecraft.world.effect.MobEffectInstance::getAmplifier)).toList();
                for(var effect:sorted){
                    if(count++>=rows.value())break;
                    result.add(effect.getEffect().value().getDisplayName().getString()+" "+((long)effect.getAmplifier()+1)+" · "+HudRules.duration(effect.getDuration(),effect.isInfiniteDuration()));
                }
            }
            lines=List.copyOf(result);
        }
    }
    private final class Tnt extends Base {
        private final Setting<Double> range;
        private final Setting<Integer> rows;
        List<TntSample> samples=List.of();
        int maxReads;
        private final Setting<Boolean> fuseFirst=Setting.flag("fuse-first","Kurze Restzündzeit zuerst",false);
        private final Setting<Integer> warning=Setting.integer("warning-ticks","Zündwarnung bis Ticks (0 = aus)",0,0,2000);
        Tnt(){this(Setting.decimal("range","Reichweite in Blöcken",64,1,128),Setting.integer("rows","Max. TNT-Zeilen",4,1,8));}
        Tnt(Setting<Double> range,Setting<Integer> rows){
            super("tnt-timer","TNT Timer","Geladene gezündete TNTs: lokale Spielticks, nominale Sekunden. Max. 256 Entities/Tick, nächste 1–8 Funde. Keine Server-/Lag-/BedWars-Prognose.",50,0,range,rows);this.range=range;this.rows=rows;
        }
        public ModuleDefinition definition(){var base=super.definition();var settings=new ArrayList<Setting<?>>(base.settings());settings.addAll(List.of(fuseFirst,warning));return new ModuleDefinition(base.id(),base.title(),base.description(),base.category(),settings);}
        public void onTick(){
            if(!ready()){samples=List.of();lines=List.of();return;}
            var nearest=new ArrayList<TntSample>();var iterator=mc.level.entitiesForRendering().iterator();int reads=0;
            while(reads<ENTITY_BUDGET && iterator.hasNext()){
                var entity=iterator.next();reads++;
                if(!(entity instanceof PrimedTnt primed) || !entity.isAlive() || entity.level()!=mc.level)continue;
                double distance=mc.player.distanceToSqr(entity);
                if(!HudRules.near(distance,range.value()))continue;
                nearest.add(new TntSample(entity.getId(),Math.max(0,primed.getFuse()),distance));
                nearest.sort((a,b)->HudRules.compareTnt(a.ticks(),a.distanceSquared(),a.id(),b.ticks(),b.distanceSquared(),b.id(),fuseFirst.value()));
                if(nearest.size()>rows.value())nearest.removeLast();
            }
            boolean truncated=iterator.hasNext();maxReads=Math.max(maxReads,reads);samples=List.copyOf(nearest);
            if(nearest.isEmpty() && !truncated){lines=List.of();return;}
            var result=new ArrayList<String>();result.add(fuseFirst.value()?"NOVA / TNT · Zündzeit (lokal)":"NOVA / TNT · lokale Spielticks");
            for(var sample:nearest)result.add(warning.value()==0?Math.round(Math.sqrt(sample.distanceSquared()))+" m · "+HudRules.fuse(sample.ticks()):HudRules.fuseLine(sample.ticks(),warning.value())+" · "+Math.round(Math.sqrt(sample.distanceSquared()))+" m");
            if(truncated)result.add("Suchlimit 256 · Liste unvollständig");
            lines=List.copyOf(result);
        }
        public void onDisable(){samples=List.of();super.onDisable();}
    }
    private final class Breaking extends Base {
        int stage=-1;
        Breaking(){super("break-progress","Break Progress","Nur lokale Vanilla-Abbaustufe, grobe Zehn-Prozent-Bänder. Kein FastMine, kein Restzeit-/Servererfolgsversprechen oder BedAura.",50,85);}
        public void onTick(){
            stage=-1;lines=List.of();
            if(!ready() || mc.gameMode==null || mc.gui.screen()!=null || mc.player.isCreative() || mc.player.isSpectator() || !mc.gameMode.isDestroying())return;
            int value=mc.gameMode.getDestroyStage();if(value<0 || value>9)return;
            stage=value;lines=List.of("NOVA / ABBAU",HudRules.breaking(stage));
        }
        public void onDisable(){stage=-1;super.onDisable();}
    }
}
