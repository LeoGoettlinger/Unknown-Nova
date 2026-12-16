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
    private final ModuleDefinition definition=new ModuleDefinition("time-changer","Time Changer",
        "Nur Kamera-Himmel/Lichtfarben im Overworld-Himmel; keine Welt-/Serverzeit ändern. Feste Dimensionen unverändert.",Category.VISUAL,List.of(time));
    private boolean enabled;
    private ClientLevel world;
    private EnvironmentAttributeSystem environment;
    private long gameTime,visualTime;
    private int samples;
    TimeChangerModule(ModuleRegistry registry){this.registry=registry;registry.register(this);}
    public ModuleDefinition definition(){return definition;}
    void installRendering(){owner=this;}
    void closeRendering(){if(owner==this)owner=null;clear();}
    public void onEnable(ModuleScope scope){clear();enabled=true;}
    public void onDisable(){enabled=false;clear();}
    private void clear(){world=null;environment=null;}
    void worldChanged(){if(registry.state("time-changer")==ModuleRegistry.State.ENABLED)registry.disable("time-changer");clear();}
    boolean cached(){return environment!=null;}
    int samples(){return samples;}
    public interface Clock { void nova$clock(LongSupplier clock); }
    public static <V> V sample(EnvironmentAttributeProbe probe,Level level,Vec3 position,SpatialAttributeInterpolator biomes,EnvironmentAttribute<V> attribute){
        TimeChangerModule self=owner;
        if(self==null || !self.mc.isSameThread() || !self.enabled || !VISUAL.contains(attribute) || position==null || !(level instanceof ClientLevel clientLevel))return null;
        if(self.mc.level!=level || self.mc.player==null || self.mc.gameRenderer.mainCamera().attributeProbe()!=probe
            || level.dimensionType().hasFixedTime() || level.dimensionType().skybox()!=DimensionType.Skybox.OVERWORLD)return null;
        V value=self.environment(clientLevel).getValue(attribute,position,biomes);self.samples++;return value;
    }
    private EnvironmentAttributeSystem environment(ClientLevel level){
        // Preserve timeline day index without ever changing the synchronized world clock.
        long next=dev.unknownnova.core.features.combined.VisualClock.at(level.getDefaultClockTime(),time.value());
        if(world!=level){
            visualTime=next;
            var builder=EnvironmentAttributeSystem.builder();((Clock)builder).nova$clock(()->visualTime);
            environment=((VisualEnvironmentAccessor)level).nova$addLayers(builder).build();world=level;
        }else if(gameTime!=level.getGameTime() || visualTime!=next){visualTime=next;environment.invalidateTickCache();}
        gameTime=level.getGameTime();return environment;
    }
}
