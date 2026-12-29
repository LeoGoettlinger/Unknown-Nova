// SPDX-License-Identifier: AGPL-3.0-only
package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.fabric.mixin.VisualEnvironmentAccessor;
import java.util.List;
import java.util.Set;
import java.util.function.LongSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.attribute.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.Vec3;

/** Camera-only environment sampling adapted from Donut TimeChanger (MIT), see NOTICE_clients.
 * Separate environment/time supplier; never edit level time or server packets.
 */
public final class TimeChangerModule implements ClientModule {
    private static final Set<EnvironmentAttribute<?>> VISUAL=Set.of(
        EnvironmentAttributes.SUN_ANGLE,EnvironmentAttributes.MOON_ANGLE,EnvironmentAttributes.STAR_ANGLE,
        EnvironmentAttributes.STAR_BRIGHTNESS,EnvironmentAttributes.SUNRISE_SUNSET_COLOR,EnvironmentAttributes.SKY_COLOR,
        EnvironmentAttributes.CLOUD_COLOR,EnvironmentAttributes.FOG_COLOR,EnvironmentAttributes.SKY_LIGHT_COLOR,EnvironmentAttributes.SKY_LIGHT_FACTOR);
    private static volatile TimeChangerModule owner;
    private final Minecraft mc=Minecraft.getInstance();
    private final ModuleRegistry registry;
    private final Setting<Integer> time=Setting.integer("time","Visuelle Tageszeit (0–23999)",6000,0,23999);
    private final Setting<Integer> clockMode=Setting.choice("clock-mode","Visuelle Uhr",0,List.of("Legacy Phase","LiquidBounce Vorgaben","Meteor Absolut","Server unverändert")),
        preset=Setting.choice("time-preset","Zeitvorgabe",0,List.of("Unverändert","Morgengrauen","Tag","Mittag","Dämmerung","Nacht","Mitternacht")),
        absolute=Setting.integer("absolute-time","Absolute visuelle Ticks",0,-2000000000,2000000000);
    private final Setting<Boolean> skyColor=Setting.flag("sky-color","Eigene Himmelsfarbe",false),
        cloudColor=Setting.flag("cloud-color","Eigene Wolkenfarbe",false),
        fogColor=Setting.flag("fog-color","Eigene Basis-Nebelfarbe",false),
        skylightColor=Setting.flag("skylight-color","Eigene Himmelslichtfarbe",false);
    private final Setting<Integer> skyRed=channel("sky-red","Himmel Rot",0),skyGreen=channel("sky-green","Himmel Grün",125),skyBlue=channel("sky-blue","Himmel Blau",255),
        cloudRed=channel("cloud-red","Wolken Rot",102),cloudGreen=channel("cloud-green","Wolken Grün",0),cloudBlue=channel("cloud-blue","Wolken Blau",0),
        fogRed=channel("fog-red","Nebel Rot",65),fogGreen=channel("fog-green","Nebel Grün",30),fogBlue=channel("fog-blue","Nebel Blau",90),
        lightRed=channel("skylight-red","Himmelslicht Rot",255),lightGreen=channel("skylight-green","Himmelslicht Grün",255),lightBlue=channel("skylight-blue","Himmelslicht Blau",255);
    private static Setting<Integer> channel(String id,String title,int value){return Setting.integer(id,title,value,0,255);}
    private static int rgb(Setting<Integer> red,Setting<Integer> green,Setting<Integer> blue){return dev.unknownnova.core.features.combined.VisualClock.rgb(red.value(),green.value(),blue.value());}
    private final ModuleDefinition definition=new ModuleDefinition("time-changer","Time Changer",
        "Nur Kamera-Umgebung im dynamischen Overworld-Himmel: Zeitmodelle und optionale RGB-Farben. Keine Welt-/Serverzeit, Wetter oder GPU-Lightmap ersetzen.",Category.VISUAL,
        List.of(time,clockMode,preset,absolute,skyColor,skyRed,skyGreen,skyBlue,cloudColor,cloudRed,cloudGreen,cloudBlue,fogColor,fogRed,fogGreen,fogBlue,skylightColor,lightRed,lightGreen,lightBlue));
    private boolean enabled;
    private ClientLevel world;
    private EnvironmentAttributeSystem environment;
    private long gameTime,visualTime;
    private int samples,colorSamples,builds;
    private final int[] colorReads=new int[4];
    private List<Long> revisions=List.of();
    TimeChangerModule(ModuleRegistry registry){this.registry=registry;registry.register(this);}
    public ModuleDefinition definition(){return definition;}
    void installRendering(){owner=this;}
    void closeRendering(){if(owner==this)owner=null;clear();}
    public void onEnable(ModuleScope scope){clear();enabled=true;}
    public void onDisable(){enabled=false;clear();}
    private void clear(){world=null;environment=null;revisions=List.of();}
    private void synchronizeRules(){
        var next=definition.settings().stream().map(Setting::revision).toList();
        if(!next.equals(revisions)){clear();revisions=next;}
    }
    public void onTick(){if(enabled)synchronizeRules();}
    int colorSamples(){return colorSamples;}
    int colorSamples(int index){return colorReads[index];}
    void worldChanged(){if(registry.state("time-changer")==ModuleRegistry.State.ENABLED)registry.disable("time-changer");clear();}
    boolean cached(){return environment!=null;}
    int builds(){return builds;}
    long sampledTime(){return visualTime;}
    int samples(){return samples;}
    public interface Clock { void nova$clock(LongSupplier clock); }
    public static <V> V sample(EnvironmentAttributeProbe probe,Level level,Vec3 position,SpatialAttributeInterpolator biomes,EnvironmentAttribute<V> attribute){
        TimeChangerModule self=owner;
        if(self==null || !self.mc.isSameThread() || !self.enabled || !VISUAL.contains(attribute) || position==null || !(level instanceof ClientLevel clientLevel))return null;
        if(self.mc.level!=level || self.mc.player==null || self.mc.gameRenderer.mainCamera().attributeProbe()!=probe
            || level.dimensionType().hasFixedTime() || level.dimensionType().skybox()!=DimensionType.Skybox.OVERWORLD)return null;
        self.synchronizeRules();
        boolean clock=dev.unknownnova.core.features.combined.VisualClock.overrides(self.clockMode.value(),self.preset.value());
        int color=-1,index=-1;
        if(attribute==EnvironmentAttributes.SKY_COLOR && self.skyColor.value()){color=rgb(self.skyRed,self.skyGreen,self.skyBlue);index=0;}
        else if(attribute==EnvironmentAttributes.CLOUD_COLOR && self.cloudColor.value()){color=rgb(self.cloudRed,self.cloudGreen,self.cloudBlue);index=1;}
        else if(attribute==EnvironmentAttributes.FOG_COLOR && self.fogColor.value()){color=rgb(self.fogRed,self.fogGreen,self.fogBlue);index=2;}
        else if(attribute==EnvironmentAttributes.SKY_LIGHT_COLOR && self.skylightColor.value()){color=rgb(self.lightRed,self.lightGreen,self.lightBlue);index=3;}
        // No-change delegates exactly unless this particular color is opted in.
        if(!clock && color<0)return null;
        V value=clock?self.environment(clientLevel).getValue(attribute,position,biomes):clientLevel.environmentAttributes().getValue(attribute,position,biomes);
        if(color>=0){value=recolor(value,color);self.colorSamples++;self.colorReads[index]++;}
        self.samples++;return value;
    }
    /** Retain each Vanilla attribute's actual value shape and alpha. Never mutate
     * shared timeline/biome vectors or infer a type from the requested setting.
     */
    @SuppressWarnings("unchecked") private static <V> V recolor(V original,int rgb){
        float r=dev.unknownnova.core.features.combined.VisualClock.channel(rgb,0),g=dev.unknownnova.core.features.combined.VisualClock.channel(rgb,1),b=dev.unknownnova.core.features.combined.VisualClock.channel(rgb,2);
        if(original instanceof Integer packed)return (V)Integer.valueOf((packed & 0xff000000)|rgb);
        if(original instanceof org.joml.Vector3fc)return (V)new org.joml.Vector3f(r,g,b);
        if(original instanceof org.joml.Vector4fc vector)return (V)new org.joml.Vector4f(r,g,b,vector.w());
        if(original instanceof Vec3)return (V)new Vec3(r,g,b);
        throw new IllegalStateException("Unsupported Vanilla camera color shape: "+original.getClass().getName());
    }
    private EnvironmentAttributeSystem environment(ClientLevel level){
        // Legacy preserves day index; donor modes use exact selected absolute ticks.
        // The synchronized world clock is never changed.
        long next=dev.unknownnova.core.features.combined.VisualClock.select(level.getDefaultClockTime(),time.value(),clockMode.value(),preset.value(),absolute.value());
        if(world!=level){
            visualTime=next;
            var builder=EnvironmentAttributeSystem.builder();((Clock)builder).nova$clock(()->visualTime);
            environment=((VisualEnvironmentAccessor)level).nova$addLayers(builder).build();world=level;builds++;
        }else if(gameTime!=level.getGameTime() || visualTime!=next){visualTime=next;environment.invalidateTickCache();}
        gameTime=level.getGameTime();return environment;
    }
}
