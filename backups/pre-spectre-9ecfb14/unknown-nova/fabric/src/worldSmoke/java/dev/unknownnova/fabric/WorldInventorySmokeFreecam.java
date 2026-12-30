package dev.unknownnova.fabric;

import dev.unknownnova.core.Setting;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Disposable server-established observations and actual normal client ticks/rendering.
 * No forced module ticks, fake received packets or successful direct camera-hook calls.
 * Mouse callback invocation is synthetic, not physical input or GPU pixel proof. */
final class WorldInventorySmokeFreecam {
    private final ClientGameTestContext context;
    private final TestSingleplayerContext world;
    private final NovaClient nova;
    private final BiConsumer<Boolean,String> check;
    WorldInventorySmokeFreecam(ClientGameTestContext context,TestSingleplayerContext world,NovaClient nova,BiConsumer<Boolean,String> check){this.context=context;this.world=world;this.nova=nova;this.check=check;}
    @SuppressWarnings("unchecked") private <T> void setting(String key,T value){var d=nova.freecamFeature().definition();((Setting<T>)d.settings().stream().filter(v->v.id().equals(key)).findFirst().orElseThrow()).set(value);}
    private void set(String key,Object value){context.runOnClient(client->setting(key,value));}
    private void enable(){context.runOnClient(client->nova.registry().enable("freecam"));context.waitFor(client->FreecamModule.active());}
    private void disable(){context.runOnClient(client->nova.registry().disable("freecam"));}
    private void tp(double x,double y,double z){world.getServer().runCommand("tp @a "+x+" "+y+" "+z+" 0 0");context.waitFor(client->client.player.position().distanceToSqr(new Vec3(x,y,z))<.001);context.waitTicks(3);}
    private void health(float value){world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().setHealth(value));context.waitFor(client->client.player.getHealth()==value);context.waitTicks(2);}
    private static void wheel(net.minecraft.client.Minecraft client,double delta){
        try{var m=client.mouseHandler.getClass().getDeclaredMethod("onScroll",long.class,double.class,double.class);m.setAccessible(true);m.invoke(client.mouseHandler,client.getWindow().handle(),0d,delta);}catch(ReflectiveOperationException failure){throw new AssertionError("Actual Vanilla wheel callback signature or hook failed",failure);}
    }
    private static boolean same(ItemStack a,ItemStack b){return a.getCount()==b.getCount() && ItemStack.isSameItemSameComponents(a,b);}
    private static List<ItemStack> inventory(net.minecraft.world.entity.player.Player p){var stacks=new java.util.ArrayList<ItemStack>();for(int i=0;i<36;i++)stacks.add(p.getInventory().getItem(i).copy());stacks.add(p.getOffhandItem().copy());return stacks;}
    private void continuation(){
        var camera=nova.freecamFeature();disable();
        var input=context.computeOnClient(client->client.player.input);
        BlockPos floor=new BlockPos(114,219,114),wall=new BlockPos(114,221,120);
        var blocks=world.getServer().computeOnServer(server->List.of(server.overworld().getBlockState(floor),server.overworld().getBlockState(wall)));
        boolean bob=context.computeOnClient(client->client.options.bobView().get());
        try{
            // 1. Normal input ticks retain only entry sneak, never new sneak presses or flight descent.
            world.getServer().runOnServer(server->{server.overworld().setBlockAndUpdate(floor,Blocks.STONE.defaultBlockState());server.overworld().setBlockAndUpdate(wall,Blocks.STONE.defaultBlockState());});
            context.waitFor(client->client.level.getBlockState(floor).is(Blocks.STONE)&&client.level.getBlockState(wall).is(Blocks.STONE));
            tp(114.5,220,114.5);world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getAbilities().flying=false;p.onUpdateAbilities();p.setDeltaMovement(Vec3.ZERO);});
            context.waitFor(client->!client.player.getAbilities().flying&&client.player.onGround());
            context.getInput().holdKey(o->o.keyShift);set("stay-sneaking",true);enable();context.getInput().releaseKey(o->o.keyShift);context.waitTicks(3);
            context.runOnClient(client->{check.accept(client.player.input.keyPresses.equals(new net.minecraft.world.entity.player.Input(false,false,false,false,false,true,false)),"retained entry sneak is the only nonneutral input on ordinary grounded ticks");check.accept(client.player.position().distanceToSqr(new Vec3(114.5,220,114.5))<1e-6,"retained sneak never injects lateral body motion");});
            set("stay-sneaking",false);context.waitTicks(2);context.runOnClient(client->check.accept(client.player.input.keyPresses.equals(net.minecraft.world.entity.player.Input.EMPTY),"live disabling entry-sneak restores neutral lease"));
            disable();set("stay-sneaking",true);enable();context.getInput().holdKey(o->o.keyShift);context.waitTicks(2);context.runOnClient(client->check.accept(client.player.input.keyPresses.equals(net.minecraft.world.entity.player.Input.EMPTY),"sneak pressed after entry moves camera only"));context.getInput().releaseKey(o->o.keyShift);disable();set("stay-sneaking",false);
            // Reset the camera at a received stable eye position, aim toward a received test wall.
            tp(114.5,220,114.5);enable();
            // 2. Require actual render consumers, not direct successful helper calls. Options are fixture-only.
            context.runOnClient(client->client.options.bobView().set(true));set("static-view",true);
            int fov=context.computeOnClient(client->camera.continuationCounters()[2]),bobReads=context.computeOnClient(client->camera.continuationCounters()[3]);
            context.waitFor(client->camera.continuationCounters()[2]>fov&&camera.continuationCounters()[3]>bobReads);
            context.runOnClient(client->check.accept(client.options.bobView().get(),"static Freecam rendering leaves saved bob option untouched"));
            set("static-view",false);context.waitTicks(3);int[] rendered=context.computeOnClient(client->camera.continuationCounters());context.waitTicks(3);
            context.runOnClient(client->check.accept(camera.continuationCounters()[2]==rendered[2]&&camera.continuationCounters()[3]==rendered[3],"disabled static-view delegates normal render hooks"));context.runOnClient(client->client.options.bobView().set(bob));
            // 5. Synthetic look delta plus normal mandatory alignWithEntity render; never body yaw/pitch.
            var bodyAngles=context.computeOnClient(client->new float[]{client.player.getYRot(),client.player.getXRot()});int rotations=context.computeOnClient(client->camera.continuationCounters()[6]);
            set("interpolate-rotation",true);context.runOnClient(client->FreecamModule.turn(client.player,100,30));context.waitFor(client->camera.continuationCounters()[6]>rotations);
            context.runOnClient(client->check.accept(client.player.getYRot()==bodyAngles[0]&&client.player.getXRot()==bodyAngles[1],"normal interpolated detached rendering never rotates the real player"));set("interpolate-rotation",false);
            // 6. Real bound pick callback, loaded wall hit and body/server isolation; then default-off control.
            disable();enable();set("camera-jump-range",8d);set("middle-click-camera-jump",true);
            var eye=context.computeOnClient(client->camera.position());var body=context.computeOnClient(client->client.player.position());var serverBody=world.getServer().computeOnServer(server->server.getPlayerList().getPlayers().getFirst().position());
            int jumps=context.computeOnClient(client->camera.continuationCounters()[4]);context.getInput().pressKey(o->o.keyPickItem);context.waitFor(client->camera.continuationCounters()[4]>jumps);
            context.runOnClient(client->{check.accept(camera.position().z()>eye.z+3&&camera.position().z()<120&&Math.abs(camera.position().x()-eye.x)<1e-6,"pick moves only camera ninety percent toward received wall, not through it");check.accept(camera.continuationCounters()[5]<=4*129&&client.player.position().distanceToSqr(body)<1e-6&&FreecamModule.blockAction(),"camera jump bounded chunk probes preserve body and action isolation");});
            world.getServer().runOnServer(server->check.accept(server.getPlayerList().getPlayers().getFirst().position().distanceToSqr(serverBody)<1e-6,"camera jump never teleports authoritative server player"));
            set("middle-click-camera-jump",false);var stopped=context.computeOnClient(client->camera.position());context.getInput().pressKey(o->o.keyPickItem);context.waitTicks(3);context.runOnClient(client->check.accept(camera.position().equals(stopped)&&camera.continuationCounters()[4]==jumps+1,"disabled camera-jump still blocks Vanilla pick without moving camera"));
            // 3. Actual received own-player correction, including Y-only; packet is fully applied.
            int corrections=context.computeOnClient(client->camera.continuationCounters()[0]);set("exit-teleport",true);context.setScreen(()->new NovaScreen(nova.registry(),nova.timerFeature()));tp(114.5,221,114.5);
            context.waitFor(client->nova.registry().state("freecam")==dev.unknownnova.core.ModuleRegistry.State.DISABLED);
            context.runOnClient(client->check.accept(camera.continuationCounters()[0]==corrections+1&&client.player.input==input&&client.player.getY()>=220&&client.player.getY()<=221,"received correction applies unchanged, exits in GUI, permits normal gravity and restores exact input"));context.setScreen(()->null);set("exit-teleport",false);
            // 4. Requested movement observes pre-collision delta, not key intent or observed displacement.
            // Grounded neutral camera key motion/Y-only gravity must not exit; actual authoritative push must.
            tp(114.5,220,114.5);world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getAbilities().flying=false;p.onUpdateAbilities();p.setDeltaMovement(Vec3.ZERO);});context.waitFor(client->!client.player.getAbilities().flying&&client.player.onGround());
            enable();set("exit-requested-move",true);context.getInput().holdKey(o->o.keyUp);context.waitTicks(3);
            context.runOnClient(client->check.accept(FreecamModule.active(),"camera key intent and Y-only gravity do not count as requested body X/Z motion"));
            int requested=context.computeOnClient(client->camera.continuationCounters()[1]);
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.setDeltaMovement(new Vec3(.2,0,0));p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));});
            context.waitFor(client->nova.registry().state("freecam")==dev.unknownnova.core.ModuleRegistry.State.DISABLED);
            context.runOnClient(client->check.accept(camera.continuationCounters()[1]==requested+1&&client.player.input==input&&!client.options.keyUp.isDown(),"actual received push reaches pre-collision move hook, exits and drains held camera movement"));context.getInput().releaseKey(o->o.keyUp);set("exit-requested-move",false);
            System.out.println("UNKNOWN_NOVA_FREECAM_CONTINUATION_WORLD_PASS: retained entry sneak from ordinary input ticks, actual static movement-FOV/bob and interpolated camera render hooks, applied Y-only correction in GUI, actual received XZ push, bound pick camera-only wall jump and disabled control; core covers shortest arc/range/invalid data; synthetic input, integrated server, no physical/GPU/external-server/full parity claim");
        }finally{
            context.getInput().releaseKey(o->o.keyShift);context.getInput().releaseKey(o->o.keyUp);context.getInput().releaseKey(o->o.keyPickItem);context.setScreen(()->null);disable();
            context.runOnClient(client->{client.options.bobView().set(bob);for(String id:List.of("stay-sneaking","static-view","exit-teleport","exit-requested-move","interpolate-rotation","middle-click-camera-jump"))setting(id,false);setting("camera-jump-range",64d);});
            world.getServer().runOnServer(server->{server.overworld().setBlockAndUpdate(floor,blocks.get(0));server.overworld().setBlockAndUpdate(wall,blocks.get(1));var p=server.getPlayerList().getPlayers().getFirst();p.setDeltaMovement(Vec3.ZERO);});
            tp(114.5,224,114.5);world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getAbilities().flying=true;p.onUpdateAbilities();});
            context.waitFor(client->client.player.getAbilities().flying);tp(114.5,220,114.5);world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().setDeltaMovement(Vec3.ZERO));context.runOnClient(client->client.player.setDeltaMovement(Vec3.ZERO));
        }
    }
    void run(){
        var camera=nova.freecamFeature();byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        Vec3 original=context.computeOnClient(client->client.player.position());float[] angles=context.computeOnClient(client->new float[]{client.player.getYRot(),client.player.getXRot()});
        var mode=context.computeOnClient(client->client.gameMode.getPlayerMode());boolean[] flags=context.computeOnClient(client->new boolean[]{client.player.getAbilities().mayfly,client.player.getAbilities().flying});
        float[] physiology=world.getServer().computeOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();return new float[]{p.getHealth(),p.getFoodData().getFoodLevel(),p.getFoodData().getSaturationLevel(),p.getRemainingFireTicks(),p.getAirSupply()};});
        int actions=context.computeOnClient(client->nova.inventoryFeatures().attempts());var localItems=context.computeOnClient(client->inventory(client.player));var serverItems=world.getServer().computeOnServer(server->inventory(server.getPlayerList().getPlayers().getFirst()));
        var options=context.computeOnClient(client->List.of(client.options.bobView().get(),client.options.fov().get(),client.options.fovEffectScale().get(),client.options.sensitivity().get(),client.options.getCameraType()));
        int selected=context.computeOnClient(client->client.player.getInventory().getSelectedSlot());String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        var basin=new java.util.LinkedHashMap<BlockPos,BlockState>();
        world.getServer().runOnServer(server->{for(int x=113;x<=115;x++)for(int y=210;y<=212;y++)for(int z=113;z<=115;z++){var p=new BlockPos(x,y,z);basin.put(p,server.overworld().getBlockState(p));}});
        try{
            context.setScreen(()->null);context.runOnClient(client->{nova.registry().disable("freecam");for(var option:camera.definition().settings())option.reset();});
            // Receive the game-mode transition and airborne teleport BEFORE the final flying grant.
            // An early abilities=true observation can be superseded by the pending mode/ground state.
            world.getServer().runCommand("gamemode creative @a");context.waitFor(client->client.gameMode.getPlayerMode()==net.minecraft.world.level.GameType.CREATIVE && client.player.getAbilities().mayfly);context.waitTicks(3);
            tp(114.5,220,114.5);world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getAbilities().flying=true;p.onUpdateAbilities();p.setDeltaMovement(Vec3.ZERO);p.getFoodData().setFoodLevel(0);});
            context.waitFor(client->client.player.getAbilities().flying && client.gameMode.getPlayerMode()==net.minecraft.world.level.GameType.CREATIVE);health(20);
            // Teleport receipt is not a stationary baseline: inherited flying momentum can persist.
            // Establish this controlled fixture on BOTH sides before Freecam takes input.
            world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().setDeltaMovement(Vec3.ZERO));
            context.runOnClient(client->client.player.setDeltaMovement(Vec3.ZERO));context.waitTicks(3);
            var body=context.computeOnClient(client->client.player.position());var serverBody=world.getServer().computeOnServer(server->server.getPlayerList().getPlayers().getFirst().position());
            context.runOnClient(client->check.accept(client.player.getDeltaMovement().lengthSqr()<1e-12,"fixture client flying momentum settled before activation"));
            world.getServer().runOnServer(server->check.accept(server.getPlayerList().getPlayers().getFirst().getDeltaMovement().lengthSqr()<1e-12,"fixture server flying momentum settled before activation"));
            var input=context.computeOnClient(client->client.player.input);enable();
            // 1. Both horizontal donors ignore camera pitch; diagonal X/Z normalized separately from Y.
            context.runOnClient(client->FreecamModule.turn(client.player,0,400));set("boost",9d);
            for(int model:new int[]{1,2})for(boolean sprint:new boolean[]{false,true}){
                set("motion-model",model);context.getInput().holdKey(o->o.keyUp);context.getInput().holdKey(o->o.keyRight);context.getInput().holdKey(o->o.keyJump);if(sprint)context.getInput().holdKey(o->o.keySprint);
                context.waitTicks(3);double step=model==1&&!sprint?.5:1;
                context.runOnClient(client->{Vec3 delta=FreecamModule.cameraPosition(1).subtract(FreecamModule.cameraPosition(0));check.accept(Math.abs(Math.hypot(delta.x,delta.z)-step)<1e-7 && Math.abs(delta.y-step)<1e-7,"ordinary donor movement tick has independent normalized horizontal/Y distance, ignores pitch and Donut boost");check.accept(client.player.position().distanceToSqr(body)<1e-6,"donor camera movement leaves local body unchanged: actual="+client.player.position()+" baseline="+body);});
                context.getInput().releaseKey(o->o.keyUp);context.getInput().releaseKey(o->o.keyRight);context.getInput().releaseKey(o->o.keyJump);context.getInput().releaseKey(o->o.keySprint);
            }
            world.getServer().runOnServer(server->check.accept(server.getPlayerList().getPlayers().getFirst().position().distanceToSqr(serverBody)<1e-6,"all donor movement models leave authoritative server body unchanged"));
            // 2. Invoke the real MouseHandler callback: no hotbar selection, no profile mutation.
            set("scroll-sensitivity",1d);byte[] configured=context.computeOnClient(client->nova.profileFeatures().snapshot());
            context.runOnClient(client->{wheel(client,1);check.accept(camera.sessionSpeed()==1.25 && client.player.getInventory().getSelectedSlot()==selected,"actual wheel hook changes transient proportional speed, never hotbar");check.accept(Arrays.equals(configured,nova.profileFeatures().snapshot()),"scroll speed is session-only, never a profile write");wheel(client,-1);check.accept(camera.sessionSpeed()==.9375,"actual negative wheel follows Meteor proportional law");wheel(client,Double.MAX_VALUE);check.accept(camera.sessionSpeed()==5,"huge finite wheel clamps session speed upper bound");wheel(client,-Double.MAX_VALUE);check.accept(camera.sessionSpeed()==.1,"huge negative wheel clamps session speed lower bound");wheel(client,Double.NaN);check.accept(camera.sessionSpeed()==.1,"nonfinite wheel consumed without corrupting session speed");setting("speed",2d);setting("speed",1d);wheel(client,0);check.accept(camera.sessionSpeed()==1,"speed setting ABA resets transient speed by revision");});
            set("scroll-sensitivity",0d);context.runOnClient(client->{wheel(client,1);check.accept(camera.sessionSpeed()==1 && client.player.getInventory().getSelectedSlot()==selected,"disabled scroll adjustment still consumes detached hotbar wheel");});
            context.setScreen(()->new NovaScreen(nova.registry(),nova.timerFeature()));context.runOnClient(client->check.accept(!FreecamModule.scroll(1) && camera.sessionSpeed()==1,"GUI wheel delegates without changing session speed"));context.setScreen(()->null);
            set("scroll-sensitivity",1d);context.runOnClient(client->wheel(client,1));disable();context.runOnClient(client->check.accept(camera.sessionSpeed()==0 && !FreecamModule.scroll(1),"disable clears session speed and delegates wheel"));enable();context.runOnClient(client->check.accept(camera.sessionSpeed()==1,"reactivation starts configured speed, not prior wheel state"));
            // 5/6. Require actual normal render callbacks for optional hands and terrain delegation.
            int handBefore=context.computeOnClient(client->camera.policyCounters()[3]);set("show-hands",true);context.waitFor(client->camera.policyCounters()[3]>handBefore);
            context.runOnClient(client->check.accept(!FreecamModule.blockHand() && FreecamModule.blockOverlays() && FreecamModule.blockAction(),"visible hand never re-enables overlays/actions"));
            int hiddenBefore=context.computeOnClient(client->camera.counters()[1]);set("show-hands",false);context.waitFor(client->camera.counters()[1]>hiddenBefore);
            int terrainBefore=context.computeOnClient(client->camera.policyCounters()[4]);set("terrain-through-walls",false);context.waitFor(client->camera.policyCounters()[4]>terrainBefore);
            context.runOnClient(client->check.accept(!FreecamModule.terrainSpectator(false) && FreecamModule.terrainSpectator(true),"terrain disabled delegates original spectator value exactly"));
            set("terrain-through-walls",true);context.runOnClient(client->check.accept(FreecamModule.terrainSpectator(false),"terrain selected supplies camera-only spectator extraction"));
            disable();set("reload-terrain",true);int refreshed=context.computeOnClient(client->camera.policyCounters()[5]);enable();
            context.runOnClient(client->check.accept(camera.policyCounters()[5]==refreshed+1,"opt-in terrain rebuild invokes actual loaded-mesh invalidation at entry"));set("reload-terrain",false);disable();
            context.runOnClient(client->check.accept(camera.policyCounters()[5]==refreshed+2,"terrain rebuild entry lease pairs exactly once on exit even after flag edit"));enable();
            // 3. Observed health decrease, not absorption/prediction; heal/unchanged never exits.
            health(19);context.runOnClient(client->check.accept(FreecamModule.active(),"default-off health guard does not cancel on received loss"));set("exit-damage",true);health(20);context.runOnClient(client->check.accept(FreecamModule.active(),"healing does not count as damage"));
            int damageBefore=context.computeOnClient(client->camera.policyCounters()[0]);context.setScreen(()->new NovaScreen(nova.registry(),nova.timerFeature()));health(18);
            context.waitFor(client->nova.registry().state("freecam")==dev.unknownnova.core.ModuleRegistry.State.DISABLED);
            context.runOnClient(client->check.accept(camera.policyCounters()[0]==damageBefore+1 && client.player.input==input && camera.sessionSpeed()==0 && !FreecamModule.active(),"GUI health loss exits via ordinary tick, restores exact input and clears camera session"));context.setScreen(()->null);set("exit-damage",false);
            // 4. Observed body X/Z and liquid guards; ignore vertical gravity/teleport alone.
            enable();set("exit-move",true);tp(114.5,221,114.5);context.runOnClient(client->check.accept(FreecamModule.active(),"body movement guard ignores Y-only movement"));
            int moveBefore=context.computeOnClient(client->camera.policyCounters()[1]);context.getInput().holdKey(o->o.keyUp);tp(115.5,221,114.5);context.waitFor(client->!FreecamModule.active());
            context.runOnClient(client->check.accept(camera.policyCounters()[1]==moveBefore+1 && client.player.input==input && !client.options.keyUp.isDown() && nova.registry().state("freecam")==dev.unknownnova.core.ModuleRegistry.State.DISABLED,"observed X/Z body motion exits and drains held camera movement before exact input handoff"));context.getInput().releaseKey(o->o.keyUp);set("exit-move",false);
            for(var fluid:List.of(Blocks.WATER,Blocks.LAVA)){
                tp(114.5,220,114.5);world.getServer().runOnServer(server->{server.overworld().setBlockAndUpdate(new BlockPos(114,211,114),Blocks.AIR.defaultBlockState());server.overworld().setBlockAndUpdate(new BlockPos(114,212,114),Blocks.AIR.defaultBlockState());for(var pos:basin.keySet())server.overworld().setBlockAndUpdate(pos,pos.getY()==210||pos.getX()!=114||pos.getZ()!=114?Blocks.STONE.defaultBlockState():fluid.defaultBlockState());});tp(114.5,211.2,114.5);
                context.waitFor(client->fluid==Blocks.WATER?client.player.isInWater():client.player.isInLava());set("exit-liquid",false);enable();context.waitTicks(2);context.runOnClient(client->check.accept(FreecamModule.active(),"default-off liquid guard permits detached camera with body in received fluid"));
                int liquidBefore=context.computeOnClient(client->camera.policyCounters()[2]);set("exit-liquid",true);context.waitFor(client->nova.registry().state("freecam")==dev.unknownnova.core.ModuleRegistry.State.DISABLED);
                context.runOnClient(client->check.accept(camera.policyCounters()[2]==liquidBefore+1 && client.player.input==input && !camera.ownsInput(),"actual received water/lava body state exits and returns exact input lease"));set("exit-liquid",false);
            }
            continuation();
            tp(114.5,220,114.5);context.runOnClient(client->{check.accept(nova.inventoryFeatures().attempts()==actions && client.player.getInventory().getSelectedSlot()==selected && client.player.inventoryMenu.getCarried().isEmpty(),"all six Freecam areas preserve action budget, selected slot and empty cursor");var after=inventory(client.player);for(int i=0;i<localItems.size();i++)check.accept(same(localItems.get(i),after.get(i)),"camera policies preserve exact received inventory stack "+i);check.accept(clipboard.equals(client.keyboardHandler.getClipboard()),"camera policies never export positions or clipboard");check.accept(options.equals(List.of(client.options.bobView().get(),client.options.fov().get(),client.options.fovEffectScale().get(),client.options.sensitivity().get(),client.options.getCameraType())) && client.player.getAbilities().flying,"camera policies leave exact saved options/perspective and fixture abilities unchanged");});
            world.getServer().runOnServer(server->{var after=inventory(server.getPlayerList().getPlayers().getFirst());for(int i=0;i<serverItems.size();i++)check.accept(same(serverItems.get(i),after.get(i)),"camera policies preserve exact authoritative inventory stack "+i);});
            System.out.println("UNKNOWN_NOVA_FREECAM_EXPANSION_WORLD_PASS: donor horizontal movement models, actual wheel/session speed and ABA/reset, observed health/XZ/water/lava exits and exact input handoff, normal-render optional hand and terrain delegation, mandatory action/overlay/input/inventory isolation; synthetic callback and controlled integrated server fixtures, not physical mouse/GPU/external-server or complete donor parity");
        }catch(RuntimeException|Error failure){failure.printStackTrace();throw failure;}finally{
            context.getInput().releaseKey(o->o.keyUp);context.getInput().releaseKey(o->o.keyRight);context.getInput().releaseKey(o->o.keyJump);context.getInput().releaseKey(o->o.keySprint);context.setScreen(()->null);disable();
            context.runOnClient(client->{var saved=dev.unknownnova.core.profiles.ProfileCodec.decode(profile);for(var option:camera.definition().settings()){
                String value=saved.get("setting.freecam."+option.id()).substring(2);if(option.value() instanceof Boolean)setting(option.id(),Boolean.parseBoolean(value));else if(option.value() instanceof Integer)setting(option.id(),Integer.parseInt(value));else setting(option.id(),Double.parseDouble(value));
            }check.accept(Arrays.equals(profile,nova.profileFeatures().snapshot()) && camera.sessionSpeed()==0 && !camera.ownsInput(),"Freecam expansion restores exact profile and clears all session/input state");});
            world.getServer().runOnServer(server->{for(var entry:basin.entrySet())server.overworld().setBlockAndUpdate(entry.getKey(),entry.getValue());var p=server.getPlayerList().getPlayers().getFirst();p.setHealth(physiology[0]);p.getFoodData().setFoodLevel((int)physiology[1]);p.getFoodData().setSaturation(physiology[2]);p.setDeltaMovement(Vec3.ZERO);p.setRemainingFireTicks((int)physiology[3]);p.setAirSupply((int)physiology[4]);});
            world.getServer().runCommand("tp @a "+original.x+" "+original.y+" "+original.z+" "+angles[0]+" "+angles[1]);world.getServer().runCommand("gamemode "+mode.getName()+" @a");world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getAbilities().mayfly=flags[0];p.getAbilities().flying=flags[1];p.onUpdateAbilities();});context.waitTicks(3);
        }
    }
}
