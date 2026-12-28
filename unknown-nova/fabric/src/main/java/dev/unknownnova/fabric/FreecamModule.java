package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.FreecamMotion;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/** Donut Freecam behavior adapted into Nova lifecycle; MIT source references in provenance/freecam.json.
 * Only virtual camera state and an owned neutral input lease. No player transform/abilities/packet writes.
 */
public final class FreecamModule implements ClientModule {
    private static FreecamModule owner;
    private final Minecraft mc=Minecraft.getInstance();private final ModuleRegistry registry;
    private final Setting<Double> speed=Setting.decimal("speed","Kameratempo pro Tick",1,.1,5),boost=Setting.decimal("boost","Sprint-Boost",3,1,10);
    private final ModuleDefinition definition=new ModuleDefinition("freecam","Freecam","Vollständiger Kamera-Freiflug nach Donut-Referenz: Blickrichtung, normierte Bewegung, Sprint-Boost, Sprung/Schleichen hoch/runter, Eingabeisolierung, keine Spielerteleports. Körper bleibt verwundbar; nur bereits empfangene Welt sichtbar. Aktive Itembenutzung zuerst beenden.",Category.VISUAL,java.util.List.of(speed,boost));
    private final ClientInput neutral=new ClientInput(){
        @Override public void tick(){keyPresses=Input.EMPTY;moveVector=Vec2.ZERO;}
        @Override public void makeJump(){} // Vanilla auto-jump must not escape the input lease.
    };
    private LocalPlayer player;private ClientLevel level;private ClientInput savedInput;private boolean running;
    private FreecamMotion.Position position=new FreecamMotion.Position(0,0,0),previous=position;private float yaw,pitch;
    private int cameraFrames,handBlocks,overlayBlocks,pickBlocks,actionBlocks,bodyBlocks,terrainFrames;
    FreecamModule(ModuleRegistry registry){this.registry=registry;owner=this;registry.register(this);}
    public ModuleDefinition definition(){return definition;}
    public void onEnable(ModuleScope scope){
        restore();scope.own(this::restore);
        if(mc.player==null||mc.level==null||mc.gameMode==null||!mc.player.isAlive()||mc.player.isRemoved()||mc.getCameraEntity()!=mc.player)return;
        if(mc.player.isUsingItem()){mc.player.displayClientMessage(Component.literal("Freecam: Itembenutzung zuerst beenden."),true);return;}
        player=mc.player;level=mc.level;savedInput=player.input;neutral.tick();player.input=neutral;
        Vec3 eye=player.getEyePosition();position=new FreecamMotion.Position(eye.x,eye.y,eye.z);previous=position;yaw=player.getYRot();pitch=player.getXRot();
        mc.gameMode.stopDestroyBlock();running=true;suppressActions();clearPick();
    }
    public void onDisable(){restore();}
    private boolean valid(){return running&&mc.player==player&&mc.level==level&&player!=null&&player.isAlive()&&!player.isRemoved()&&mc.getCameraEntity()==player&&player.input==neutral;}
    public static boolean active(){return owner!=null&&owner.valid();}
    public void onTick(){
        if(!valid()){restore();return;}suppressActions();clearPick();previous=position;
        if(mc.gui.screen()!=null||mc.isPaused()||!mc.isWindowActive())return;
        position=FreecamMotion.move(position,yaw,pitch,axis(mc.options.keyUp,mc.options.keyDown),axis(mc.options.keyRight,mc.options.keyLeft),axis(mc.options.keyJump,mc.options.keyShift),speed.value(),boost.value(),mc.options.keySprint.isDown());
    }
    /** Outside registry callbacks: rejected activation/context replacement returns to DISABLED, not a sticky enabled no-op. */
    void reconcile(){if(registry.state("freecam")==ModuleRegistry.State.ENABLED&&!valid())registry.disable("freecam");}
    private static int axis(KeyMapping positive,KeyMapping negative){return(positive.isDown()?1:0)-(negative.isDown()?1:0);}
    private void restore(){
        if(player!=null&&savedInput!=null&&player.input==neutral)player.input=savedInput;
        if(running)suppressActions();running=false;player=null;level=null;savedInput=null;
        position=new FreecamMotion.Position(0,0,0);previous=position;yaw=pitch=0;
    }
    void worldChanged(){if(registry.state("freecam")==ModuleRegistry.State.ENABLED)registry.disable("freecam");else restore();}
    void close(){restore();if(owner==this)owner=null;}
    public static void turn(LocalPlayer vanilla,double dx,double dy){
        if(!active()){vanilla.turn(dx,dy);return;}var o=owner;if(o.mc.gui.screen()!=null||o.mc.isPaused()||!o.mc.isWindowActive())return;
        var next=FreecamMotion.turn(o.yaw,o.pitch,dx,dy);o.yaw=next.yaw();o.pitch=next.pitch();
    }
    public static Vec3 cameraPosition(float partial){var p=FreecamMotion.interpolate(owner.previous,owner.position,partial);return new Vec3(p.x(),p.y(),p.z());}
    public static float cameraYaw(){return owner.yaw;}public static float cameraPitch(){return owner.pitch;}
    public static void cameraApplied(){if(active())owner.cameraFrames++;}
    public static boolean blockHand(){if(!active())return false;owner.handBlocks++;return true;}
    public static boolean blockOverlays(){if(!active())return false;owner.overlayBlocks++;return true;}
    public static boolean blockAction(){if(!active())return false;owner.actionBlocks++;return true;}
    public static boolean terrainSpectator(boolean vanilla){if(!active())return vanilla;owner.terrainFrames++;return true;}
    public static boolean hideBody(Entity e,double x,double y,double z){
        if(!active()||e!=owner.player)return false;var camera=new Vec3(x,y,z);boolean hide=e.getBoundingBox().inflate(.1).contains(camera)||e.getEyePosition().distanceToSqr(camera)<.65*.65;if(hide)owner.bodyBlocks++;return hide;
    }
    public static boolean clearPick(){
        if(!active())return false;var o=owner;var p=o.position;o.mc.hitResult=net.minecraft.world.phys.BlockHitResult.miss(new Vec3(p.x(),p.y(),p.z()),net.minecraft.core.Direction.DOWN,net.minecraft.core.BlockPos.containing(p.x(),p.y(),p.z()));o.mc.crosshairPickEntity=null;o.pickBlocks++;return true;
    }
    public static void drainActions(){if(active())owner.suppressActions();}
    private void suppressActions(){
        var options=mc.options;release(options.keyAttack);release(options.keyUse);release(options.keyPickItem);release(options.keyDrop);release(options.keySwapOffhand);for(var slot:options.keyHotbarSlots)release(slot);
    }
    private static void release(KeyMapping key){key.setDown(false);while(key.consumeClick()){};}
    Vec3 position(){return new Vec3(position.x(),position.y(),position.z());}
    boolean ownsInput(){return savedInput!=null&&player!=null&&player.input==neutral;}
    int[] counters(){return new int[]{cameraFrames,handBlocks,overlayBlocks,pickBlocks,actionBlocks,bodyBlocks,terrainFrames};}
}
