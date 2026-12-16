package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.ViewRules;
import dev.unknownnova.core.features.combined.LightSurvey;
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
    static final List<String> IDS=List.of("zoom","world-info");
    private final Minecraft mc=Minecraft.getInstance();
    private final ModuleRegistry registry;
    private final Zoom zoom=new Zoom();
    private final WorldInfo info=new WorldInfo();
    private final KeyMapping zoomKey;
    private static volatile ViewModules owner;
    private int zoomSamples,hudFrames;
    ViewModules(ModuleRegistry registry) {
        this.registry=registry;
        zoomKey=KeyMappingHelper.registerKeyMapping(PlatformKeys.zoom());
        registry.register(zoom);registry.register(info);
    }
    void installRendering() {
        owner=this;
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,Identifier.fromNamespaceAndPath("unknown-nova","world-info"),(g,delta)->{
            List<String> lines=info.lines;
            if(!info.enabled || mc.level==null || mc.player==null || lines.isEmpty())return;
            hudFrames++;
            int y=mc.getWindow().getGuiScaledHeight()-48-lines.size()*12;
            int width=0;for(String line:lines)width=Math.max(width,mc.font.width(line));
            NovaTheme.rounded(g,6,y-5,width+16,lines.size()*12+10,5,NovaTheme.PANEL);
            for(String line:lines){g.text(mc.font,line,12,y,NovaTheme.TEXT);y+=12;}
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
        public void onTick(){
            if(mc.player==null || mc.level==null){lines=List.of();survey.clear();return;}
            var p=mc.player;var level=mc.level;var pos=p.blockPosition();
            var result=new ArrayList<String>();
            result.add("UNKNOWN NOVA / "+level.dimension().identifier());
            result.add(ViewRules.position(p.getX(),p.getY(),p.getZ()));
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
