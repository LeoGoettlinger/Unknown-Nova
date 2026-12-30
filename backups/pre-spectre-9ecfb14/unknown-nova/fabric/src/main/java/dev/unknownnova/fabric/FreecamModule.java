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

/** Donut default plus selected Meteor/LiquidBounce Freecam policies; see provenance/freecam-expansion.json.
 * Only virtual camera state and an owned neutral input lease. No player transform/abilities/packet writes.
 */
public final class FreecamModule implements ClientModule {
    private static FreecamModule owner;
    private final Minecraft mc=Minecraft.getInstance();private final ModuleRegistry registry;
    private final Setting<Double> speed=Setting.decimal("speed","Kameratempo pro Tick",1,.1,5),boost=Setting.decimal("boost","Sprint-Boost",3,1,10);
    private final Setting<Integer> motion=Setting.choice("motion-model","Bewegungsmodell",0,java.util.List.of("Donut Blickrichtung","Meteor horizontal halb/voll","LiquidBounce horizontal"));
    private final Setting<Double> scroll=Setting.decimal("scroll-sensitivity","Sitzungstempo per Mausrad",0,0,2);
    private final Setting<Boolean> damage=Setting.flag("exit-damage","Bei beobachtetem Lebensverlust beenden",false),moved=Setting.flag("exit-move","Bei beobachteter X/Z-Körperbewegung beenden",false),liquid=Setting.flag("exit-liquid","Bei Körper in Wasser/Lava beenden",false),hands=Setting.flag("show-hands","Eigene Hand anzeigen (keine Interaktion)",false),terrain=Setting.flag("terrain-through-walls","Kamera-Terrain ohne Höhlenausblendung",true),reload=Setting.flag("reload-terrain","Geladene Terrain-Meshes bei Ein/Aus erneuern",false);
    private final Setting<Boolean> retainSneak=Setting.flag("stay-sneaking","Beim Aktivieren gehaltenes Schleichen behalten",false),
        staticView=Setting.flag("static-view","Statische Kamera: Bewegungs-FOV und Bob aus",false),
        teleportExit=Setting.flag("exit-teleport","Bei eigener Positionskorrektur beenden",false),
        requestedExit=Setting.flag("exit-requested-move","Bei angeforderter X/Z-Körperbewegung beenden",false),
        smoothRotation=Setting.flag("interpolate-rotation","Kameradrehung interpolieren",false),
        middleJump=Setting.flag("middle-click-camera-jump","Pick-Taste: nur Kamera zum Blickziel bewegen",false);
    private final Setting<Double> jumpRange=Setting.decimal("camera-jump-range","Kamera-Blickziel maximal/Blöcke",64,1,128);
    private boolean entrySneaking;
    private float previousYaw,previousPitch;
    private int teleportExits,requestedExits,staticFovReads,staticBobReads,cameraJumps,jumpChunkReads,rotationFrames;
    private double sessionSpeed;private long speedRevision;private float health;private FreecamMotion.Position body;
    private int damageExits,moveExits,liquidExits,handDelegations,terrainDelegations,terrainRefreshes;private boolean refreshedTerrain;
    private final ModuleDefinition definition=new ModuleDefinition("freecam","Freecam","Vollständiger Kamera-Freiflug nach Donut-Referenz: Blickrichtung, normierte Bewegung, Sprint-Boost, Sprung/Schleichen hoch/runter, Eingabeisolierung, keine Spielerteleports. Körper bleibt verwundbar; nur bereits empfangene Welt sichtbar. Aktive Itembenutzung zuerst beenden.",Category.VISUAL,java.util.List.of(speed,boost,motion,scroll,damage,moved,liquid,hands,terrain,reload,retainSneak,staticView,teleportExit,requestedExit,smoothRotation,middleJump,jumpRange));
    private final ClientInput neutral=new ClientInput(){
        @Override public void tick(){keyPresses=entrySneaking&&retainSneak.value()&&mc.player!=null&&!mc.player.getAbilities().flying?new Input(false,false,false,false,false,true,false):Input.EMPTY;moveVector=Vec2.ZERO;}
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
        if(mc.player.isUsingItem()){mc.gui.hud.setOverlayMessage(Component.literal("Freecam: Itembenutzung zuerst beenden."),false);return;}
        player=mc.player;level=mc.level;savedInput=player.input;entrySneaking=mc.options.keyShift.isDown();neutral.tick();player.input=neutral;
        Vec3 eye=player.getEyePosition();position=new FreecamMotion.Position(eye.x,eye.y,eye.z);previous=position;yaw=player.getYRot();pitch=player.getXRot();previousYaw=yaw;previousPitch=pitch;
        sessionSpeed=speed.value();speedRevision=speed.revision();health=player.getHealth();body=bodyPosition();
        if(reload.value()){mc.levelExtractor.allChanged();terrainRefreshes++;refreshedTerrain=true;}
        mc.gameMode.stopDestroyBlock();running=true;suppressActions();clearPick();
    }
    public void onDisable(){restore();}
    private boolean valid(){return running&&mc.player==player&&mc.level==level&&player!=null&&player.isAlive()&&!player.isRemoved()&&mc.getCameraEntity()==player&&player.input==neutral;}
    public static boolean active(){return owner!=null&&owner.valid();}
    public void onTick(){
        if(!valid()){restore();return;}
        var nextBody=bodyPosition();float nextHealth=player.getHealth();
        boolean lost=FreecamMotion.healthDropped(health,nextHealth),travelled=FreecamMotion.bodyMoved(body,nextBody);health=nextHealth;body=nextBody;
        // Safety observations apply even in a GUI, out of focus or paused, before camera input.
        if(damage.value()&&lost){damageExits++;exitObserved();return;}
        if(moved.value()&&travelled){moveExits++;exitObserved();return;}
        if(liquid.value()&&(player.isInWater()||player.isInLava())){liquidExits++;exitObserved();return;}
        synchronizeSpeed();drainActions();clearPick();previous=position;previousYaw=yaw;previousPitch=pitch;
        if(mc.gui.screen()!=null||mc.isPaused()||!mc.isWindowActive())return;
        position=FreecamMotion.move(motion.value(),position,yaw,pitch,axis(mc.options.keyUp,mc.options.keyDown),axis(mc.options.keyRight,mc.options.keyLeft),axis(mc.options.keyJump,mc.options.keyShift),sessionSpeed,boost.value(),mc.options.keySprint.isDown());
    }
    private FreecamMotion.Position bodyPosition(){return new FreecamMotion.Position(player.getX(),player.getY(),player.getZ());}
    private void synchronizeSpeed(){if(speed.revision()!=speedRevision){speedRevision=speed.revision();sessionSpeed=speed.value();}}
    /** Always consume world-view wheel while detached, even with speed adjustment disabled.
     * GUI wheel delegates; unfocused/paused wheel is consumed but cannot change session speed. */
    public static boolean scroll(double wheel){
        if(!active()||owner.mc.gui.screen()!=null)return false;var o=owner;o.synchronizeSpeed();
        if(o.mc.isWindowActive()&&!o.mc.isPaused()&&Double.isFinite(wheel))o.sessionSpeed=FreecamMotion.scroll(o.sessionSpeed,wheel,o.scroll.value());
        return true;
    }
    private void exitObserved(){
        // Do not turn camera-held movement into body movement at automatic handoff.
        for(var key:java.util.List.of(mc.options.keyUp,mc.options.keyDown,mc.options.keyLeft,mc.options.keyRight,mc.options.keyJump,mc.options.keyShift,mc.options.keySprint))release(key);
        restore();
    }
    double sessionSpeed(){return sessionSpeed;}
    int[] policyCounters(){return new int[]{damageExits,moveExits,liquidExits,handDelegations,terrainDelegations,terrainRefreshes};}
    /** Outside registry callbacks: rejected activation/context replacement returns to DISABLED, not a sticky enabled no-op. */
    void reconcile(){if(registry.state("freecam")==ModuleRegistry.State.ENABLED&&!valid())registry.disable("freecam");}
    private static int axis(KeyMapping positive,KeyMapping negative){return(positive.isDown()?1:0)-(negative.isDown()?1:0);}
    private void restore(){
        boolean refresh=refreshedTerrain && mc.level!=null && mc.level==level;refreshedTerrain=false;
        if(refresh){mc.levelExtractor.allChanged();terrainRefreshes++;}
        if(player!=null&&savedInput!=null&&player.input==neutral)player.input=savedInput;
        if(running)suppressActions();running=false;player=null;level=null;savedInput=null;
        position=new FreecamMotion.Position(0,0,0);previous=position;yaw=pitch=previousYaw=previousPitch=0;entrySneaking=false;sessionSpeed=0;speedRevision=-1;health=0;body=null;
    }
    void worldChanged(){if(registry.state("freecam")==ModuleRegistry.State.ENABLED)registry.disable("freecam");else restore();}
    void close(){restore();if(owner==this)owner=null;}
    public static void turn(LocalPlayer vanilla,double dx,double dy){
        if(!active()){vanilla.turn(dx,dy);return;}var o=owner;if(o.mc.gui.screen()!=null||o.mc.isPaused()||!o.mc.isWindowActive())return;
        var next=FreecamMotion.turn(o.yaw,o.pitch,dx,dy);o.yaw=next.yaw();o.pitch=next.pitch();
    }
    public static Vec3 cameraPosition(float partial){var p=FreecamMotion.interpolate(owner.previous,owner.position,partial);return new Vec3(p.x(),p.y(),p.z());}
    private static FreecamMotion.Rotation renderRotation(float partial){
        var o=owner;if(o.smoothRotation.value())o.rotationFrames++;return o.smoothRotation.value()?FreecamMotion.interpolateRotation(o.previousYaw,o.previousPitch,o.yaw,o.pitch,partial):new FreecamMotion.Rotation(o.yaw,o.pitch);
    }
    public static float cameraYaw(){return owner.yaw;}public static float cameraPitch(){return owner.pitch;}
    public static float cameraYaw(float partial){return renderRotation(partial).yaw();}
    public static float cameraPitch(float partial){return renderRotation(partial).pitch();}
    public static float staticFov(net.minecraft.client.player.AbstractClientPlayer target,float original){
        var o=owner;if(o==null||!o.mc.isSameThread()||target!=o.mc.player||!active()||!o.staticView.value())return original;
        o.staticFovReads++;return 1; // Same movement/using-item modifier as FOV-effects=0; no Options writes.
    }
    public static boolean staticBob(){var o=owner;boolean result=o!=null&&o.mc.isSameThread()&&active()&&o.staticView.value();if(result)o.staticBobReads++;return result;}
    public static void receivedCorrection(net.minecraft.client.multiplayer.ClientPacketListener listener){
        var o=owner;if(o==null||!o.mc.isSameThread()||o.mc.getConnection()!=listener||!active()||!o.teleportExit.value())return;
        o.teleportExits++;o.exitObserved(); // Observe, never cancel or rewrite the actual correction/acknowledgement.
    }
    public static void requestedMove(LocalPlayer target,Vec3 delta){
        var o=owner;if(o==null||!o.mc.isSameThread()||target!=o.mc.player||!active()||!o.requestedExit.value()||delta==null)return;
        if(FreecamMotion.requestedHorizontal(delta.x,delta.z)){o.requestedExits++;o.exitObserved();}
    }
    private void jumpCamera(){
        if(!middleJump.value()||!valid()||mc.gui.screen()!=null||mc.isPaused()||!mc.isWindowActive())return;
        Vec3 start=new Vec3(position.x(),position.y(),position.z()),end=start.add(Vec3.directionFromRotation(pitch,yaw).normalize().scale(jumpRange.value()));
        jumpChunkReads=0;
        // Client received chunks only, checked along a bounded <=128-block ray. Never request a chunk.
        for(int i=0;i<=Math.ceil(jumpRange.value());i++){
            var sample=start.lerp(end,Math.min(1,i/jumpRange.value()));
            // A one-block halo also covers short diagonal chunk-corner crossings between samples.
            for(int x:new int[]{-1,1})for(int z:new int[]{-1,1}){
                jumpChunkReads++;if(!level.hasChunkAt(net.minecraft.core.BlockPos.containing(sample.x+x,sample.y,sample.z+z)))return;
            }
        }
        var hit=level.clip(new net.minecraft.world.level.ClipContext(start,end,net.minecraft.world.level.ClipContext.Block.OUTLINE,net.minecraft.world.level.ClipContext.Fluid.NONE,player));
        Vec3 point=hit.getLocation();
        position=FreecamMotion.cameraJump(position,new FreecamMotion.Position(point.x,point.y,point.z),jumpRange.value());
        previous=position;cameraJumps++;clearPick(); // Camera-only; keep body, inventory and blocked interactions untouched.
    }
    int[] continuationCounters(){return new int[]{teleportExits,requestedExits,staticFovReads,staticBobReads,cameraJumps,jumpChunkReads,rotationFrames};}
    public static void cameraApplied(){if(active())owner.cameraFrames++;}
    public static boolean blockHand(){if(!active())return false;if(owner.hands.value()){owner.handDelegations++;return false;}owner.handBlocks++;return true;}
    public static boolean blockOverlays(){if(!active())return false;owner.overlayBlocks++;return true;}
    public static boolean blockAction(){if(!active())return false;owner.actionBlocks++;return true;}
    public static boolean terrainSpectator(boolean vanilla){if(!active())return vanilla;owner.terrainFrames++;if(!owner.terrain.value()){owner.terrainDelegations++;return vanilla;}return true;}
    public static boolean hideBody(Entity e,double x,double y,double z){
        if(!active()||e!=owner.player)return false;var camera=new Vec3(x,y,z);boolean hide=e.getBoundingBox().inflate(.1).contains(camera)||e.getEyePosition().distanceToSqr(camera)<.65*.65;if(hide)owner.bodyBlocks++;return hide;
    }
    public static boolean clearPick(){
        if(!active())return false;var o=owner;var p=o.position;o.mc.hitResult=net.minecraft.world.phys.BlockHitResult.miss(new Vec3(p.x(),p.y(),p.z()),net.minecraft.core.Direction.DOWN,net.minecraft.core.BlockPos.containing(p.x(),p.y(),p.z()));o.mc.crosshairPickEntity=null;o.pickBlocks++;return true;
    }
    public static void drainActions(){if(active()){if(owner.mc.options.keyPickItem.consumeClick())owner.jumpCamera();owner.suppressActions();}}
    private void suppressActions(){
        var options=mc.options;release(options.keyAttack);release(options.keyUse);release(options.keyPickItem);release(options.keyDrop);release(options.keySwapOffhand);for(var slot:options.keyHotbarSlots)release(slot);
    }
    private static void release(KeyMapping key){key.setDown(false);while(key.consumeClick()){};}
    Vec3 position(){return new Vec3(position.x(),position.y(),position.z());}
    boolean ownsInput(){return savedInput!=null&&player!=null&&player.input==neutral;}
    int[] counters(){return new int[]{cameraFrames,handBlocks,overlayBlocks,pickBlocks,actionBlocks,bodyBlocks,terrainFrames};}
}
