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
    private final WaypointService waypoints;
    private final Comfort comfort=new Comfort();
    // Fixed-size scalar diagnostics of actual overlay hooks; no frames, entities or textures retained.
    private final long[] overlaySuppressed=new long[6],overlayDelegated=new long[6];
    long overlaySuppressed(int surface){return overlaySuppressed[surface];}
    long overlayDelegated(int surface){return overlayDelegated[surface];}
    static boolean suppressOverlay(int surface){
        var active=owner;if(active==null || !active.mc.isSameThread())return false;
        boolean world=active.mc.level!=null,player=active.mc.player!=null;
        boolean first=active.mc.options.getCameraType().isFirstPerson(),own=player && active.mc.getCameraEntity()==active.mc.player && !FreecamModule.active();
        boolean result=ViewRules.suppressOverlay(active.comfort.enabled,world,player,first,own,active.comfort.overlayMask,surface);
        if(world && player){if(result)active.overlaySuppressed[surface]++;else active.overlayDelegated[surface]++;}
        return result;
    }
    private long nauseaOverlayHidden,nauseaOverlayVanilla,nauseaWarpHidden,nauseaWarpVanilla;
    long nauseaOverlay(boolean hidden){return hidden?nauseaOverlayHidden:nauseaOverlayVanilla;}
    long nauseaWarp(boolean hidden){return hidden?nauseaWarpHidden:nauseaWarpVanilla;}
    static boolean nauseaOverlay(){
        boolean hidden=suppressEffect(0,true);var active=owner;
        if(active!=null && active.mc.isSameThread() && active.mc.level!=null && active.mc.player!=null){if(hidden)active.nauseaOverlayHidden++;else active.nauseaOverlayVanilla++;}return hidden;
    }
    static float nauseaWarp(float original){
        boolean hidden=suppressEffect(0,original>0);var active=owner;
        if(original>0 && active!=null && active.mc.isSameThread() && active.mc.level!=null && active.mc.player!=null){if(hidden)active.nauseaWarpHidden++;else active.nauseaWarpVanilla++;}return hidden?0:original;
    }
    private final long[] effectSuppressed=new long[6],effectDelegated=new long[6];
    long effectSuppressed(int surface){return effectSuppressed[surface];}
    long effectDelegated(int surface){return effectDelegated[surface];}
    static boolean suppressEffect(int surface,boolean original){
        var active=owner;if(active==null || !active.mc.isSameThread())return false;
        boolean world=active.mc.level!=null,player=active.mc.player!=null;
        boolean own=player && active.mc.getCameraEntity()==active.mc.player && !FreecamModule.active();
        boolean result=ViewRules.suppressEffect(active.comfort.enabled,world,player,own,active.comfort.effectMask,surface,original);
        if(world && player && original){if(result)active.effectSuppressed[surface]++;else active.effectDelegated[surface]++;}
        return result;
    }
    private int hurtSuppressed,bobSuppressed;
    int hurtSuppressed(){return hurtSuppressed;}
    int bobSuppressed(){return bobSuppressed;}
    private final Zoom zoom=new Zoom();
    private final WorldInfo info=new WorldInfo();
    private final KeyMapping zoomKey;
    private static volatile ViewModules owner;
    private int zoomSamples,hudFrames;
    private HudRules.Panel lastInfoBounds;
    HudRules.Panel infoBounds(){return lastInfoBounds;}
    ViewModules(ModuleRegistry registry,WaypointService waypoints) {
        this.registry=registry;this.waypoints=waypoints;
        zoomKey=KeyMappingHelper.registerKeyMapping(PlatformKeys.zoom());
        registry.register(zoom);registry.register(info);registry.register(comfort);
    }
    void installRendering() {
        owner=this;
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,Identifier.fromNamespaceAndPath("unknown-nova","world-info"),VisualModules.novaHud((g,delta)->{
            List<String> lines=info.lines;
            if(!info.enabled || mc.level==null || mc.player==null || lines.isEmpty())return;
            hudFrames++;
            var bounds=HudRules.panel(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),HudCards.width(mc.font,lines,true),HudCards.height(lines),info.x.value(),info.y.value());
            lastInfoBounds=bounds;HudCards.draw(g,mc.font,bounds,lines,true);
        }));
    }
    void closeRendering(){zoom.dynamics.reset();if(owner==this)owner=null;}
    void worldChanged(){zoom.dynamics.reset();for(String id:IDS)if(registry.state(id)==ModuleRegistry.State.ENABLED)registry.disable(id);}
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
        if(active.zoom.model.value()==0){
            active.zoom.dynamics.reset();
            double factor=active.zoom.transition.sample(apply,active.zoom.factor.value(),active.zoom.millis.value());
            return ViewRules.zoom(vanilla,apply,factor);
        }
        active.zoom.transition.reset();
        double ratio=active.zoom.dynamics.sample(active.zoom.model.value(),apply,active.zoomContext(),
            active.mc.options.fov().get(),active.zoom.model.value()==1?active.zoom.meteorFactor.value():active.zoom.angle.value(),
            active.zoom.smooth.value(),active.zoom.easing.value(),active.zoom.duration.value(),System.nanoTime());
        if(ratio==1)return vanilla; // Disabled/finished donor modes delegate bit-for-bit, even outside normal FOV bounds.
        return Float.isFinite(vanilla)?(float)Math.max(.00001,Math.min(179,vanilla*ratio)):vanilla;
    }
    private boolean zoomContext(){return mc.level!=null && mc.player!=null && mc.gui.screen()==null && mc.isWindowActive() && !mc.isPaused();}
    private boolean zoomHeld(){return zoom.enabled && zoom.model.value()!=0 && zoomContext() && (!zoom.hold.value() || zoomKey.isDown());}
    private boolean meteorMouse(){return zoom.model.value()==1 && zoomContext() && (zoomHeld() || zoom.dynamics.tail());}
    static boolean scrollZoom(double vertical){return scrollZoom(vertical,false);}
    static boolean scrollHotbarZoom(int steps){return scrollZoom(steps,true);}
    private static boolean scrollZoom(double vertical,boolean hotbar){
        var active=owner;if(active==null || FreecamModule.active() || !active.zoomHeld() || (active.zoom.model.value()==2)!=hotbar)return false;
        // Sample before scroll so press/setting changes are observed even before the next rendered frame.
        fov(active.mc.options.fov().get());
        if(active.zoom.model.value()==2 && !active.zoom.scroll.value())return false;
        return active.zoom.dynamics.scroll(vertical,active.zoom.scrollSensitivity.value(),active.zoom.scrollSpeed.value(),active.zoom.duration.value(),System.nanoTime());
    }
    static double mouseScale(){
        var active=owner;if(active==null || FreecamModule.active() || !active.meteorMouse() || active.zoom.cinematic.value())return 1;
        return dev.unknownnova.core.features.combined.ZoomDynamics.mouseScale(active.mc.options.sensitivity().get(),active.zoom.dynamics.scaling());
    }
    static boolean smoothCamera(boolean original){
        var active=owner;return active!=null && !FreecamModule.active() && active.meteorMouse()?active.zoom.cinematic.value():original;
    }
    static boolean scopedZoom(){var active=owner;return active!=null && !FreecamModule.active() && active.zoom.model.value()==2 && active.zoomHeld();}
    static boolean hideZoomHud(){var active=owner;return active!=null && active.zoomHeld() && active.zoom.hideHud.value();}
    static boolean hideZoomHands(){var active=owner;return active!=null && active.zoomHeld() && (active.zoom.hideHud.value() || !active.zoom.showHands.value());}
    static boolean suppressMotion(boolean hurt){
        var active=owner;if(active==null)return false;
        boolean selected=hurt?active.comfort.hurt.value():active.comfort.bob.value();
        boolean result=ViewRules.suppressMotion(active.comfort.enabled,selected,active.mc.level!=null,active.mc.player!=null);
        if(result){if(hurt)active.hurtSuppressed++;else active.bobSuppressed++;}
        return result;
    }
    private final class Comfort extends Base {
        final Setting<Boolean> hurt,bob;
        private volatile int overlayMask,effectMask;
        Comfort(){this(Setting.flag("damage-tilt","Schadens-/Todestaumeln aus",true),Setting.flag("walking-bob","Gehwackeln aus (auch Hände)",true),
            Setting.flag("fire-overlay","Meteor: Feuer-Overlay aus",false),Setting.flag("liquid-overlay","Meteor: Unterwasser-Overlay aus",false),
            Setting.flag("in-wall-overlay","Meteor: Im-Block-Overlay aus",false),Setting.flag("portal-overlay","Meteor: Portal-Overlay aus",false),
            Setting.flag("pumpkin-overlay","Meteor: Kürbis-Overlay aus",false),Setting.flag("powdered-snow-overlay","Meteor: Pulverschnee-Rand aus",false),
            Setting.flag("nausea","Meteor: Übelkeitsbild und Verzerrung aus",false),Setting.flag("totem-animation","Meteor: Totem-Aktivierungsbild aus",false),
            Setting.flag("weather","Meteor: Regen-/Schnee-Darstellung aus",false),Setting.flag("blindness-fog","Meteor: Blindheitsnebel aus (Effekt bleibt)",false),
            Setting.flag("darkness-fog","Meteor: Dunkelheitsnebel aus (Effekt bleibt)",false),Setting.flag("distance-fog","Meteor: Distanznebel aus (Vanilla)",false));}
        @SafeVarargs Comfort(Setting<Boolean>... options){
            super("camera-comfort","Camera Comfort","Kamera-Ruhe und sechs getrennte Meteor-Overlay-Filter, nur eigene Ego-Kamera. Kein Feuer-/Wasser-/Erfrier-/Schadensschutz, keine Sicht durch Weltblöcke oder Optionsänderung. Verzerrung, Totem-Bild und Wetter/Nebel separat wählbar; Effekte, Wetter und Gameplay bleiben.",options);hurt=options[0];bob=options[1];
        }
        public void onEnable(ModuleScope scope){onTick();super.onEnable(scope);}
        public void onTick(){int mask=0;var settings=definition().settings();for(int i=0;i<6;i++)if(Boolean.TRUE.equals(settings.get(i+2).value()))mask|=1<<i;overlayMask=mask;mask=0;for(int i=0;i<6;i++)if(Boolean.TRUE.equals(settings.get(i+8).value()))mask|=1<<i;effectMask=mask;}
        public void onDisable(){super.onDisable();overlayMask=effectMask=0;}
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
        final Setting<Integer> millis=Setting.integer("transition-millis","Legacy: Hineinzoomen in ms (0 = sofort)",0,0,1000);
        final Setting<Integer> model=Setting.choice("zoom-model","Zoom-Modell",0,List.of("Nova Legacy","Meteor Faktor","LiquidBounce FOV"));
        final Setting<Double> meteorFactor=Setting.decimal("meteor-factor","Meteor: Faktor (Nova-Grenze 1 Mio.)",6,1,1000000);
        final Setting<Double> angle=Setting.decimal("target-fov","LiquidBounce: Ziel-FOV",30,10,150);
        final Setting<Double> scrollSensitivity=Setting.decimal("scroll-sensitivity","Meteor: Scroll-Empfindlichkeit (0 = aus)",1,0,100);
        final Setting<Double> scrollSpeed=Setting.decimal("scroll-speed","LiquidBounce: Scroll-Geschwindigkeit",2,.5,8);
        final Setting<Double> duration=Setting.decimal("duration-factor","LiquidBounce: ms pro FOV-Grad",2,0,10);
        final Setting<Boolean> smooth=Setting.flag("smooth","Meteor: weicher Ein-/Ausstieg",true),scroll=Setting.flag("scroll","LiquidBounce: Mausrad-Zoom",true);
        final Setting<Boolean> cinematic=Setting.flag("cinematic","Meteor: filmische Maus",false),hideHud=Setting.flag("hide-hud","Donor-Modi: HUD ausblenden",false),showHands=Setting.flag("show-hands","Donor-Modi: Hände anzeigen",false);
        final Setting<Integer> easing=Setting.choice("easing","LiquidBounce: Übergang",1,List.of("Linear","Quad In","Quad Out","Quad In Out (Quelle)","Exponential In","Exponential Out","None"));
        final dev.unknownnova.core.features.combined.ZoomTransition transition=new dev.unknownnova.core.features.combined.ZoomTransition();
        final dev.unknownnova.core.features.combined.ZoomDynamics dynamics=new dev.unknownnova.core.features.combined.ZoomDynamics();
        Zoom(){this(Setting.decimal("factor","Zoom-Faktor",4,1,16),Setting.flag("hold-key","Nur bei gehaltener C-Taste",true));}
        Zoom(Setting<Double> factor,Setting<Boolean> hold){
            super("zoom","Zoom","Ein Zoom-ID: Nova Legacy, Meteor-Faktor oder LiquidBounce-Ziel-FOV. C halten; Taste änderbar. Donor-Modi mit Mausrad, weichem Ausstieg und eigener Maussteuerung; keine gespeicherten Optionsänderungen.",factor,hold);
            this.factor=factor;this.hold=hold;
        }
        public ModuleDefinition definition(){var base=super.definition();var settings=new ArrayList<Setting<?>>(base.settings());settings.addAll(List.of(millis,model,meteorFactor,angle,scrollSensitivity,scrollSpeed,duration,smooth,scroll,cinematic,hideHud,showHands,easing));return new ModuleDefinition(base.id(),base.title(),base.description(),base.category(),settings);}
        public void onEnable(ModuleScope scope){transition.reset();super.onEnable(scope);}
        public void onDisable(){transition.reset();super.onDisable();}
    }
    private final class WorldInfo extends Base {
        final Setting<Boolean> linked,light;
        final Setting<Boolean> heading=Setting.flag("heading","Blickrichtung",true),speed=Setting.flag("horizontal-speed","Lokale Horizontalbewegung (nominal)",false),biome=Setting.flag("biome","Geladene Biom-ID",false);
        final Setting<Double> x=Setting.decimal("hud-x","HUD X %",0,0,100),y=Setting.decimal("hud-y","HUD Y %",100,0,100);
        final Setting<Boolean> diagnostics;
        final Setting<Integer> radius;
        final Setting<Integer> threshold;
        final LightSurvey survey=new LightSurvey();
        final Setting<Boolean> chunkDetails=Setting.flag("chunk-details","Chunk-/Abschnittskoordinaten",false);
        final Setting<Boolean> targetBlock=Setting.flag("target-block","Anvisierten Block anzeigen",false),extrema=Setting.flag("light-extrema","Lichtraster-Minimum/Maximum",false);
        int cooldown,lightReads,maxReads;
        List<String> lines=List.of();
        WorldInfo(){this(Setting.flag("linked-position","Overworld-/Nether-Umrechnung",true),Setting.flag("light","Lokale Lichtwerte",true),Setting.flag("light-survey","Lichtraster (keine Spawnprognose)",false),Setting.integer("survey-radius","Lichtraster-Radius",2,1,4),Setting.integer("low-block-light","Blocklicht bis einschließlich",0,0,15));}
        WorldInfo(Setting<Boolean> linked,Setting<Boolean> light,Setting<Boolean> diagnostics,Setting<Integer> radius,Setting<Integer> threshold){
            super("world-info","World Info","Nova-HUD: Koordinaten und lokale Lichtwerte. Sichtbar in Aufnahmen; Lichtraster nur geladene Bereiche, keine Quellen-/Spawnprognose.",linked,light,diagnostics,radius,threshold);this.linked=linked;this.light=light;this.diagnostics=diagnostics;this.radius=radius;this.threshold=threshold;
        }
        public ModuleDefinition definition(){var base=super.definition();var settings=new ArrayList<Setting<?>>(base.settings());settings.addAll(List.of(heading,speed,biome,x,y,targetBlock,extrema,chunkDetails));return new ModuleDefinition(base.id(),base.title(),base.description(),base.category(),settings);}
        public void onTick(){
            if(mc.player==null || mc.level==null){lines=List.of();survey.clear();return;}
            var p=mc.player;var level=mc.level;var pos=p.blockPosition();
            var result=new ArrayList<String>();
            result.add("UNKNOWN NOVA / "+level.dimension().identifier());
            result.add(ViewRules.position(p.getX(),p.getY(),p.getZ()));
            if(chunkDetails.value())result.addAll(ViewRules.chunkLines(pos.getX(),pos.getY(),pos.getZ()));
            if(heading.value())result.add(ViewRules.heading(p.getYRot()));
            if(speed.value())result.add(ViewRules.horizontalSpeed(p.getDeltaMovement().x,p.getDeltaMovement().z));
            if(biome.value())result.add("Biom: "+(level.hasChunkAt(pos)?level.getBiome(pos).unwrapKey().map(key->key.identifier().toString()).orElse("unbekannt"):"nicht geladen"));
            if(linked.value() && (level.dimension().equals(Level.OVERWORLD)||level.dimension().equals(Level.NETHER)))
                result.add(ViewRules.linkedPosition(p.getX(),p.getZ(),level.dimension().equals(Level.NETHER)));
            // Never load/request a chunk for a HUD read; values are raw client light, not spawn prediction.
            if(light.value() && level.hasChunkAt(pos))result.add(ViewRules.light(level.getBrightness(LightLayer.BLOCK,pos),level.getBrightness(LightLayer.SKY,pos)));
            if(targetBlock.value() && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit && hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK
                && ViewRules.targetContext(mc.gui.screen()!=null,mc.isWindowActive(),mc.isPaused(),p.isAlive(),p.isSpectator(),p.getEyePosition().distanceToSqr(hit.getLocation()),p.blockInteractionRange())){
                var target=hit.getBlockPos();
                if(!level.isOutsideBuildHeight(target) && level.hasChunkAt(target)){
                    var state=level.getBlockState(target);
                    if(!state.isAir())result.addAll(ViewRules.target(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(),target.getX(),target.getY(),target.getZ()));
                }
            }
            result.addAll(waypoints.hud());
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
                    if(extrema.value()){result.add(ViewRules.extremum("Minimum",snapshot.minimum()));result.add(ViewRules.extremum("Maximum",snapshot.maximum()));}
                }
                result.add("Keine Lichtquellen-/Spawn-/Basiserkennung");
            }else survey.clear();
            lines=List.copyOf(result);
        }
        public void onDisable(){lines=List.of();survey.clear();cooldown=0;lastInfoBounds=null;super.onDisable();}
    }
}
