package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.ViewRules;
import dev.unknownnova.core.features.combined.LightSurvey;
import dev.unknownnova.core.features.combined.HudRules;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

/** Display-only Nova adapters. Zoom behavior reviewed against Meteor/CCBlueX GPLv3 sources.
 * No donor event bus, option mutation, chunk loads or second HUD framework.
 */
final class ViewModules {
    static final List<String> IDS=List.of("zoom","world-info","camera-comfort");
    private final Minecraft mc=Minecraft.getInstance();
    private final ModuleRegistry registry;
    private final Comfort comfort=new Comfort();
    private int hurtSuppressed,bobSuppressed;
    int hurtSuppressed(){return hurtSuppressed;}
    int bobSuppressed(){return bobSuppressed;}
    private final Zoom zoom=new Zoom();
    private final WorldInfo info=new WorldInfo();
    private final KeyMapping zoomKey;
    private static volatile ViewModules owner;
    private int zoomSamples,hudFrames;
    ViewModules(ModuleRegistry registry) {
        this.registry=registry;
        zoomKey=KeyMappingHelper.registerKeyMapping(PlatformKeys.zoom());
        registry.register(zoom);registry.register(info);registry.register(comfort);
    }
    void installRendering() {
        owner=this;
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,Identifier.fromNamespaceAndPath("unknown-nova","world-info"),(g,delta)->{
            List<String> lines=info.lines;
            if(!info.enabled || mc.level==null || mc.player==null || lines.isEmpty())return;
            hudFrames++;
            int width=0;for(String line:lines)width=Math.max(width,mc.font.width(line));
            var bounds=HudRules.panel(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),Math.min(320,width+16),lines.size()*12+16,info.x.value(),info.y.value());
            g.enableScissor(bounds.x(),bounds.y(),bounds.x()+bounds.width(),bounds.y()+bounds.height());
            try{
                NovaTheme.rounded(g,bounds.x(),bounds.y(),bounds.width(),bounds.height(),5,NovaTheme.PANEL);
                int y=bounds.y()+8;
                for(String line:lines){g.text(mc.font,mc.font.plainSubstrByWidth(line,Math.max(1,bounds.width()-16)),bounds.x()+8,y,NovaTheme.TEXT);y+=12;}
            }finally{g.disableScissor();}
        });
    }
    void closeRendering(){if(owner==this)owner=null;}
    void worldChanged(){for(String id:IDS)if(registry.state(id)==ModuleRegistry.State.ENABLED)registry.disable(id);}
    KeyMapping zoomBinding(){return zoomKey;}
    int zoomSamples(){return zoomSamples;}
    int hudFrames(){return hudFrames;}
    List<String> infoLines(){return info.lines;}
    LightSurvey.Result lightResult(){return info.survey.result();}
    int lightReads(){return info.lightReads;}
    int maxLightReads(){return info.maxReads;}
    static float fov(float vanilla) {
        ViewModules active=owner;
        if(active==null)return vanilla;
        // Render-time gate gives immediate key release/screen/focus handling, no one-tick latch.
        boolean apply=active.zoom.enabled && active.mc.level!=null && active.mc.player!=null
            && active.mc.gui.screen()==null && active.mc.isWindowActive() && !active.mc.isPaused()
            && (!active.zoom.hold.value() || active.zoomKey.isDown());
        if(apply)active.zoomSamples++;
        return ViewRules.zoom(vanilla,apply,active.zoom.factor.value());
    }
    static boolean suppressMotion(boolean hurt){
        var active=owner;if(active==null)return false;
        boolean selected=hurt?active.comfort.hurt.value():active.comfort.bob.value();
        boolean result=ViewRules.suppressMotion(active.comfort.enabled,selected,active.mc.level!=null,active.mc.player!=null);
        if(result){if(hurt)active.hurtSuppressed++;else active.bobSuppressed++;}
        return result;
    }
    private final class Comfort extends Base {
        final Setting<Boolean> hurt,bob;
        Comfort(){this(Setting.flag("damage-tilt","Schadens-/Todestaumeln aus",true),Setting.flag("walking-bob","Gehwackeln aus (auch Hände)",true));}
        Comfort(Setting<Boolean> hurt,Setting<Boolean> bob){
            super("camera-comfort","Camera Comfort","Eigene Kamera-Ruhe: Schadens-/Todestaumeln und Geh-/Handwackeln getrennt ausblenden. Nur Rendertransformationen, kein Schadensschutz, keine gespeicherten Optionsänderungen.",hurt,bob);this.hurt=hurt;this.bob=bob;
        }
    }
    private abstract static class Base implements ClientModule {
        private final ModuleDefinition definition;
        boolean enabled;
        Base(String id,String title,String description,Setting<?>...settings){definition=new ModuleDefinition(id,title,description,Category.VISUAL,List.of(settings));}
        public ModuleDefinition definition(){return definition;}
        public void onEnable(ModuleScope scope){enabled=true;}
        public void onDisable(){enabled=false;}
    }
    private final class Zoom extends Base {
        final Setting<Double> factor;
        final Setting<Boolean> hold;
        Zoom(){this(Setting.decimal("factor","Zoom-Faktor",4,1,16),Setting.flag("hold-key","Nur bei gehaltener C-Taste",true));}
        Zoom(Setting<Double> factor,Setting<Boolean> hold){
            super("zoom","Zoom","Meteor + LiquidBounce: Kamera-Zoom. C halten; Taste in Steuerung änderbar. Keine Maus-/Optionsänderung.",factor,hold);
            this.factor=factor;this.hold=hold;
        }
    }
    private final class WorldInfo extends Base {
        final Setting<Boolean> linked,light;
        final Setting<Boolean> heading=Setting.flag("heading","Blickrichtung",true),speed=Setting.flag("horizontal-speed","Lokale Horizontalbewegung (nominal)",false),biome=Setting.flag("biome","Geladene Biom-ID",false);
        final Setting<Double> x=Setting.decimal("hud-x","HUD X %",0,0,100),y=Setting.decimal("hud-y","HUD Y %",100,0,100);
        final Setting<Boolean> diagnostics;
        final Setting<Integer> radius;
        final Setting<Integer> threshold;
        final LightSurvey survey=new LightSurvey();
        int cooldown,lightReads,maxReads;
        List<String> lines=List.of();
        WorldInfo(){this(Setting.flag("linked-position","Overworld-/Nether-Umrechnung",true),Setting.flag("light","Lokale Lichtwerte",true),Setting.flag("light-survey","Lichtraster (keine Spawnprognose)",false),Setting.integer("survey-radius","Lichtraster-Radius",2,1,4),Setting.integer("low-block-light","Blocklicht bis einschließlich",0,0,15));}
        WorldInfo(Setting<Boolean> linked,Setting<Boolean> light,Setting<Boolean> diagnostics,Setting<Integer> radius,Setting<Integer> threshold){
            super("world-info","World Info","Nova-HUD: Koordinaten und lokale Lichtwerte. Sichtbar in Aufnahmen; Lichtraster nur geladene Bereiche, keine Quellen-/Spawnprognose.",linked,light,diagnostics,radius,threshold);this.linked=linked;this.light=light;this.diagnostics=diagnostics;this.radius=radius;this.threshold=threshold;
        }
        public ModuleDefinition definition(){var base=super.definition();var settings=new ArrayList<Setting<?>>(base.settings());settings.addAll(List.of(heading,speed,biome,x,y));return new ModuleDefinition(base.id(),base.title(),base.description(),base.category(),settings);}
        public void onTick(){
            if(mc.player==null || mc.level==null){lines=List.of();survey.clear();return;}
            var p=mc.player;var level=mc.level;var pos=p.blockPosition();
            var result=new ArrayList<String>();
            result.add("UNKNOWN NOVA / "+level.dimension().identifier());
            result.add(ViewRules.position(p.getX(),p.getY(),p.getZ()));
            if(heading.value())result.add(ViewRules.heading(p.getYRot()));
            if(speed.value())result.add(ViewRules.horizontalSpeed(p.getDeltaMovement().x,p.getDeltaMovement().z));
            if(biome.value())result.add("Biom: "+(level.hasChunkAt(pos)?level.getBiome(pos).unwrapKey().map(key->key.identifier().toString()).orElse("unbekannt"):"nicht geladen"));
            if(linked.value() && (level.dimension().equals(Level.OVERWORLD)||level.dimension().equals(Level.NETHER)))
                result.add(ViewRules.linkedPosition(p.getX(),p.getZ(),level.dimension().equals(Level.NETHER)));
            // Never load/request a chunk for a HUD read; values are raw client light, not spawn prediction.
            if(light.value() && level.hasChunkAt(pos))result.add(ViewRules.light(level.getBrightness(LightLayer.BLOCK,pos),level.getBrightness(LightLayer.SKY,pos)));
            if(diagnostics.value()){
                if(!survey.centeredAt(pos.getX(),pos.getY(),pos.getZ(),radius.value())){survey.begin(pos.getX(),pos.getY(),pos.getZ(),radius.value());cooldown=0;}
                else if(!survey.collecting() && ++cooldown>=20){survey.begin(pos.getX(),pos.getY(),pos.getZ(),radius.value());cooldown=0;}
                int reads=survey.step((x,y,z)->{
                    var sample=new net.minecraft.core.BlockPos(x,y,z);
                    if(level.isOutsideBuildHeight(sample) || !level.hasChunkAt(sample))return -1;
                    return level.getBrightness(LightLayer.BLOCK,sample)*16+level.getBrightness(LightLayer.SKY,sample);
                });
                lightReads+=reads;maxReads=Math.max(maxReads,reads);
                var snapshot=survey.result();
                result.add("NOVA / LICHTRASTER · nur geladene Werte");
                if(snapshot==null)result.add("Messung läuft · max. 27 Positionen/Tick");
                else{
                    result.add("Blocklicht ≤ "+threshold.value()+": "+snapshot.lowBlock(threshold.value())+" / "+snapshot.available());
                    result.add("Nicht verfügbar: "+snapshot.unavailable()+" · Y ±1 · R "+snapshot.radius());
                }
                result.add("Keine Lichtquellen-/Spawn-/Basiserkennung");
            }else survey.clear();
            lines=List.copyOf(result);
        }
        public void onDisable(){lines=List.of();survey.clear();cooldown=0;super.onDisable();}
    }
}
