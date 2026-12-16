package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.SoundHistory;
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
    private final SoundHistory history=new SoundHistory();
    private final Setting<Double> range=Setting.decimal("range","Reichweite in Blöcken",64,1,128);
    private final Setting<Integer> lifetime=Setting.integer("lifetime-seconds","Verlauf/Ablauf Sekunden",8,1,30);
    private final Setting<Boolean> blocks=Setting.flag("blocks","Blockgeräusche",true);
    private final Setting<Boolean> entities=Setting.flag("entities","Entitygeräusche inkl. eigener",true);
    private final ModuleDefinition definition=new ModuleDefinition(ID,"Sound Detector",
        "Lokale räumliche Audiowiedergabe. Keine Spieler-/Basis-Erkennung; eigene Geräusche möglich. Verlauf nur im RAM.",Category.WORLD,List.of(range,lifetime,blocks,entities));
    private boolean active,registered;
    private int accepted,hudFrames;
    SoundDetectorModule(ModuleRegistry registry){this.registry=registry;registry.register(this);}
    public ModuleDefinition definition(){return definition;}
    public void onEnable(ModuleScope scope){
        history.clear();
        mc.getSoundManager().addListener(this);registered=true;
        scope.own(()->{mc.getSoundManager().removeListener(this);registered=false;});active=true;
    }
    public void onDisable(){active=false;history.clear();}
    public void onTick(){history.snapshot(lifetime.value());}
    void worldChanged(){if(registry.state(ID)==ModuleRegistry.State.ENABLED)registry.disable(ID);}
    @Override public void onPlaySound(SoundInstance sound,WeighedSoundEvents event,float audibleRange){
        // Vanilla dispatches normally on the client thread. Never queue arbitrary off-thread floods.
        if(!mc.isSameThread() || !active || mc.level==null || mc.player==null || sound==null || sound.isRelative()
            || sound.getAttenuation()!=SoundInstance.Attenuation.LINEAR || !Float.isFinite(audibleRange) || audibleRange<=0)return;
        SoundSource source=sound.getSource();
        boolean selected=source==SoundSource.BLOCKS?blocks.value():
            (source==SoundSource.PLAYERS || source==SoundSource.HOSTILE || source==SoundSource.NEUTRAL) && entities.value();
        if(!selected || !SoundHistory.inRange(sound.getX(),sound.getY(),sound.getZ(),mc.player.getX(),mc.player.getY(),mc.player.getZ(),Math.min(range.value(),audibleRange)))return;
        if(history.add(sound.getIdentifier().toString(),sound.getX(),sound.getY(),sound.getZ(),lifetime.value()))accepted++;
    }
    List<SoundHistory.Entry> observations(){return history.snapshot(lifetime.value());}
    void clearHistory(){history.clear();}
    long age(SoundHistory.Entry entry){return history.ageSeconds(entry);}
    int accepted(){return accepted;}
    int hudFrames(){return hudFrames;}
    boolean registered(){return registered;}
    String summary(SoundHistory.Entry entry){
        if(mc.player==null)return "";
        double dx=entry.x()-mc.player.getX(),dy=entry.y()-mc.player.getY(),dz=entry.z()-mc.player.getZ();
        return Math.round(Math.sqrt(dx*dx+dy*dy+dz*dz))+" m · "+entry.count()+"× · "+age(entry)+" s";
    }
    void installHud(){
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,Identifier.fromNamespaceAndPath("unknown-nova",ID),(g,delta)->{
            if(!active || mc.level==null || mc.player==null)return;
            var entries=observations();if(entries.isEmpty())return;
            hudFrames++;
            int width=Math.min(224,mc.getWindow().getGuiScaledWidth()-16),x=mc.getWindow().getGuiScaledWidth()-width-8;
            int height=25+Math.min(4,entries.size())*25;
            NovaTheme.rounded(g,x,8,width,height,6,NovaTheme.PANEL);
            g.text(mc.font,mc.font.plainSubstrByWidth("NOVA / SOUND · lokale Wiedergabe",width-12),x+6,14,NovaTheme.TEXT);
            for(int i=0;i<Math.min(4,entries.size());i++){
                var entry=entries.get(i);int y=31+i*25;
                g.text(mc.font,mc.font.plainSubstrByWidth(entry.id(),width-12),x+6,y,NovaTheme.TEXT);
                g.text(mc.font,summary(entry),x+6,y+11,NovaTheme.MUTED);
            }
        });
    }
}
