package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.AimAssistRules;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** Donut Aim Assist (MIT), not an auto-attack module. See provenance/aim-fly.json.
 * Runs before camera extraction, not on a fixed tick. Missing donor builders/Triggerbot
 * are not imported; preferTarget/setCombatBusy remain integration seams for those ports.
 */
public final class AimAssistModule implements ClientModule {
    private static AimAssistModule owner;
    private final Minecraft mc=Minecraft.getInstance();
    private final ModuleRegistry registry;
    private final BooleanSupplier automationBusy;
    private final Setting<Integer> mode=Setting.choice("target-mode","Zielauswahl",0,List.of("FOV","Closest")),part=Setting.choice("aim-part","Zielpunkt",1,List.of("Head","Torso","Legs"));
    private final Setting<Double> range=Setting.decimal("range","Reichweite",3.2,0,10),fov=Setting.decimal("fov","Sichtwinkel",90,0,360),speed=Setting.decimal("speed","Zielhilfe-Stärke",.18,.01,1);
    private final Setting<Boolean> walls=Setting.flag("through-walls","Durch Wände",false),swords=Setting.flag("swords","Schwerter",true),axes=Setting.flag("axes","Äxte",true),mace=Setting.flag("mace","Streitkolben",true),spears=Setting.flag("spears-and-tridents","Speere und Dreizack",true),everything=Setting.flag("everything","Alle Items / leere Hand",false);
    private final ModuleDefinition definition=new ModuleDefinition("aim-assist","Aim Assist","Donut-Zielhilfe für Spieler: FOV/Nähe, Kopf/Torso/Beine, Reichweite, Sichtlinie, Waffenfilter und zeitbasierte sanfte Blickbewegung. Kein automatischer Angriff; GUI, Benutzung und Freecam pausieren die Hilfe.",Category.COMBAT,List.of(mode,part,range,fov,speed,walls,swords,axes,mace,spears,everything));
    private ClientLevel level;private LocalPlayer player;private Player target;
    private long lastFrame;private boolean running,combatBusy;private int frames,turns;
    AimAssistModule(ModuleRegistry registry,BooleanSupplier automationBusy){this.registry=registry;this.automationBusy=automationBusy;owner=this;registry.register(this);}
    public ModuleDefinition definition(){return definition;}
    public void onEnable(ModuleScope scope){clear();scope.own(this::clear);if(mc.player==null||mc.level==null||!mc.player.isAlive()||mc.player.isRemoved())return;player=mc.player;level=mc.level;running=true;}
    public void onDisable(){clear();}
    public void onTick(){if(running&&(mc.player!=player||mc.level!=level||!player.isAlive()||player.isRemoved()))clear();}
    void reconcile(){if(registry.state("aim-assist")==ModuleRegistry.State.ENABLED&&!running)registry.disable("aim-assist");}
    public void setCombatBusy(boolean busy){combatBusy=busy;}
    public void preferTarget(Player opponent){if(running&&mc.player==player&&mc.level==level)target=opponent;}
    public static void renderFrame(float partial){if(owner!=null)owner.update(partial);}
    private void update(float partial){
        if(!running)return;frames++;
        if(mc.level!=level||mc.player!=player||player==null||!player.isAlive()||player.isRemoved()){clear();return;}
        if(player.isSpectator()){clearTracking();return;}
        if(combatBusy||automationBusy.getAsBoolean()||FreecamModule.active()||mc.getCameraEntity()!=player||mc.gui.screen()!=null||mc.isPaused()||!mc.isWindowActive()){lastFrame=0;return;}
        if(player.isUsingItem()||mc.options.keyUse.isDown()||GLFW.glfwGetMouseButton(mc.getWindow().handle(),GLFW.GLFW_MOUSE_BUTTON_RIGHT)==GLFW.GLFW_PRESS||!allowsItem(player.getMainHandItem())||range.value()<=0){clearTracking();return;}
        long now=System.nanoTime();double seconds=AimAssistRules.frameSeconds(lastFrame,now);lastFrame=now;Vec3 eye=player.getEyePosition(partial);
        double retain=range.value()+1;var aim=eligible(target,retain*retain)?delta(target,eye,partial):null;
        if(aim==null)aim=acquire(eye,partial);
        if(aim==null)return;double fraction=AimAssistRules.fraction(aim.angle(),speed.value(),seconds);
        if(fraction>0){player.turn(aim.yaw()*fraction/.15,aim.pitch()*fraction/.15);turns++;}
    }
    private AimAssistRules.Delta acquire(Vec3 eye,float partial){
        target=null;AimAssistRules.Delta best=null;double score=Double.POSITIVE_INFINITY,limit=range.value()*range.value();
        for(Player candidate:level.players()){
            if(!eligible(candidate,limit))continue;var aim=delta(candidate,eye,partial);if(aim==null)continue;
            double next=mode.value()==0?aim.angle():player.distanceToSqr(candidate);if(next<score){score=next;target=candidate;best=aim;}
        }return best;
    }
    private boolean eligible(Player candidate,double distance){return candidate!=null&&candidate!=player&&candidate.level()==level&&!candidate.isRemoved()&&candidate.isAlive()&&player.distanceToSqr(candidate)<=distance;}
    private AimAssistRules.Delta delta(Player candidate,Vec3 eye,float partial){
        Vec3 point=candidate.getPosition(partial).add(0,candidate.getBbHeight()*AimAssistRules.height(part.value()),0),offset=point.subtract(eye);
        var aim=AimAssistRules.delta(offset.x,offset.y,offset.z,player.getYRot(),player.getXRot(),fov.value());
        if(aim==null||!walls.value()&&level.clip(new ClipContext(eye,point,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player)).getType()!=HitResult.Type.MISS)return null;
        return aim;
    }
    boolean allowsItem(ItemStack item){return everything.value()||swords.value()&&item.is(ItemTags.SWORDS)||axes.value()&&item.is(ItemTags.AXES)||mace.value()&&item.is(Items.MACE)||spears.value()&&(item.is(ItemTags.SPEARS)||item.is(Items.TRIDENT));}
    private void clearTracking(){target=null;lastFrame=0;}
    private void clear(){running=false;combatBusy=false;player=null;level=null;clearTracking();}
    void worldChanged(){if(registry.state("aim-assist")==ModuleRegistry.State.ENABLED)registry.disable("aim-assist");else clear();}
    void close(){clear();if(owner==this)owner=null;}
    Player target(){return target;}int frames(){return frames;}int turns(){return turns;}
}
