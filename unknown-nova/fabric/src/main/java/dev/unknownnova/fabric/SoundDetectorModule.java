package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.SoundHistory;
import dev.unknownnova.core.features.combined.SoundRoutes;
import dev.unknownnova.core.features.combined.HudRules;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;

/** Limited Donut-inspired observation via vanilla listener, not donor packet/evidence engine.
 * Local positional playback only; no cancellation, source attribution, chime or world scanning.
 */
final class SoundDetectorModule implements ClientModule,SoundEventListener {
    static final String ID="sound-detector";
    private final Minecraft mc=Minecraft.getInstance();
    private final ModuleRegistry registry;
    private final SoundHistory history=new SoundHistory(),hudHistory=new SoundHistory();
    private final SoundRoutes routes=new SoundRoutes();
    private final Setting<Boolean> hud=Setting.flag("hud","Sound-HUD anzeigen",true);
    private final Setting<Double> x=Setting.decimal("x-percent","HUD X %",100,0,100),y=Setting.decimal("y-percent","HUD Y %",0,0,100);
    private final Setting<Integer> rows=Setting.integer("hud-rows","Max. HUD-Ereignisse",4,1,6);
    private final Setting<Boolean> direction=Setting.flag("direction","Richtung relativ zum Blick",true),coordinates=Setting.flag("coordinates","Koordinaten im HUD (sichtbar!)",false);
    private HudRules.Panel lastPanel;
    private final Setting<Double> range=Setting.decimal("range","Reichweite in Blöcken",64,1,128);
    private final Setting<Integer> lifetime=Setting.integer("lifetime-seconds","Verlauf/Ablauf Sekunden",8,1,30);
    private final Setting<Boolean> blocks=Setting.flag("blocks","Blockgeräusche",true);
    private final Setting<Boolean> entities=Setting.flag("entities","Entitygeräusche inkl. eigener",true);
    private final ModuleDefinition definition=new ModuleDefinition(ID,"Sound Detector",
        "Lokale räumliche Audiowiedergabe. Keine Spieler-/Basis-Erkennung; eigene Geräusche möglich. Verlauf nur im RAM.",Category.WORLD,List.of(range,lifetime,blocks,entities,hud,x,y,rows,direction,coordinates));
    private boolean active,registered;
    private int accepted,hudFrames;
    SoundDetectorModule(ModuleRegistry registry){this.registry=registry;registry.register(this);}
    public ModuleDefinition definition(){return definition;}
    public void onEnable(ModuleScope scope){
        clearHistory();routes.resetCooldowns();
        mc.getSoundManager().addListener(this);registered=true;
        scope.own(()->{mc.getSoundManager().removeListener(this);registered=false;});active=true;
    }
    public void onDisable(){active=false;clearHistory();routes.resetCooldowns();lastPanel=null;}
    public void onTick(){history.snapshot(lifetime.value());hudHistory.snapshot(lifetime.value());}
    void worldChanged(){if(registry.state(ID)==ModuleRegistry.State.ENABLED)registry.disable(ID);clearHistory();routes.clear();}
    SoundRoutes routes(){return routes;}
    List<SoundHistory.Entry> hudObservations(){return hudHistory.snapshot(lifetime.value());}
    HudRules.Panel lastPanel(){return lastPanel;}
    @Override public void onPlaySound(SoundInstance sound,WeighedSoundEvents event,float audibleRange){
        // Vanilla dispatches normally on the client thread. Never queue arbitrary off-thread floods.
        if(!mc.isSameThread() || !active || mc.level==null || mc.player==null || sound==null || sound.isRelative()
            || sound.getAttenuation()!=SoundInstance.Attenuation.LINEAR || !Float.isFinite(audibleRange) || audibleRange<=0)return;
        SoundSource source=sound.getSource();
        boolean selected=source==SoundSource.BLOCKS?blocks.value():
            (source==SoundSource.PLAYERS || source==SoundSource.HOSTILE || source==SoundSource.NEUTRAL) && entities.value();
        if(!selected || !SoundHistory.inRange(sound.getX(),sound.getY(),sound.getZ(),mc.player.getX(),mc.player.getY(),mc.player.getZ(),Math.min(range.value(),audibleRange)))return;
        String id=sound.getIdentifier().toString();
        var route=routes.route(id);boolean kept=false;
        if(route.history())kept=history.add(id,sound.getX(),sound.getY(),sound.getZ(),lifetime.value());
        if(route.hud())kept=hudHistory.add(id,sound.getX(),sound.getY(),sound.getZ(),lifetime.value()) || kept;
        if(kept)accepted++;
    }
    List<SoundHistory.Entry> observations(){return history.snapshot(lifetime.value());}
    SoundHistory historyModel(){return history;}
    int historyLifetime(){return lifetime.value();}
    long historyLifetimeRevision(){return lifetime.revision();}
    void clearHistory(){history.clear();hudHistory.clear();lastPanel=null;}
    long age(SoundHistory.Entry entry){return history.ageSeconds(entry);}
    int accepted(){return accepted;}
    int hudFrames(){return hudFrames;}
    boolean registered(){return registered;}
    String summary(SoundHistory.Entry entry){
        if(mc.player==null)return "";
        double dx=entry.x()-mc.player.getX(),dy=entry.y()-mc.player.getY(),dz=entry.z()-mc.player.getZ();
        return Math.round(Math.sqrt(dx*dx+dy*dy+dz*dz))+" m · "+entry.count()+"× · "+age(entry)+" s";
    }
    String details(SoundHistory.Entry entry){
        String result=summary(entry);
        if(direction.value() && mc.player!=null)result+=" · "+SoundRoutes.direction(entry.x()-mc.player.getX(),entry.z()-mc.player.getZ(),mc.player.getYRot());
        if(coordinates.value())result+=" · "+coordinateText(entry);
        return result;
    }
    static String coordinateText(SoundHistory.Entry entry){return (int)Math.floor(entry.x())+" "+(int)Math.floor(entry.y())+" "+(int)Math.floor(entry.z());}
    void installHud(){
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,Identifier.fromNamespaceAndPath("unknown-nova",ID),VisualModules.novaHud((g,delta)->{
            if(!active || !hud.value() || mc.level==null || mc.player==null)return;
            var entries=hudObservations();if(entries.isEmpty())return;
            var lines=new java.util.ArrayList<String>();lines.add("NOVA / SOUND · lokale Wiedergabe");
            for(int i=0;i<Math.min(rows.value(),entries.size());i++){
                var entry=entries.get(i);lines.add(entry.id());lines.add(details(entry));
            }
            int viewportWidth=mc.getWindow().getGuiScaledWidth(),viewportHeight=mc.getWindow().getGuiScaledHeight();
            var panel=HudRules.panel(viewportWidth,viewportHeight,320,HudCards.height(lines),x.value(),y.value());
            HudCards.draw(g,mc.font,panel,lines,false);lastPanel=panel;hudFrames++;
        }));
    }
}
