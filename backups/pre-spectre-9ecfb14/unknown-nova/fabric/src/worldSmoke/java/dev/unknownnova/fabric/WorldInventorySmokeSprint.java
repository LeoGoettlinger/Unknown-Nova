package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import java.util.*;
import java.util.function.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

/** Real held-input and actual Vanilla entrypoint tests in a disposable server.
 * Reflection below invokes existing private/protected Vanilla methods only. */
final class WorldInventorySmokeSprint {
    private final ClientGameTestContext context;
    private final TestSingleplayerContext world;
    private final NovaClient nova;
    private final BiConsumer<Boolean,String> check;
    WorldInventorySmokeSprint(ClientGameTestContext context,TestSingleplayerContext world,NovaClient nova,BiConsumer<Boolean,String> check){this.context=context;this.world=world;this.nova=nova;this.check=check;}
    @SuppressWarnings("unchecked") private <T> void setting(String id,T value){((Setting<T>)nova.registry().definitions().stream().filter(d->d.id().equals("sprint")).findFirst().orElseThrow().settings().stream().filter(s->s.id().equals(id)).findFirst().orElseThrow()).set(value);}
    private void set(String id,Object value){context.runOnClient(client->setting(id,value));}
    private void until(BooleanSupplier condition,String message){for(int tick=0;tick<100&&!condition.getAsBoolean();tick++)context.waitTick();check.accept(condition.getAsBoolean(),message);}
    private void sprint(boolean expected){context.waitFor(client->client.player.isSprinting()==expected);}
    private void resetPosition(){world.getServer().runCommand("tp @a 140.5 201 140.5 0 0");context.waitFor(client->client.player.position().distanceToSqr(new Vec3(140.5,201,140.5))<.05);context.runOnClient(client->{client.player.setYRot(0);client.player.setXRot(0);client.player.resetFallDistance();client.player.setDeltaMovement(Vec3.ZERO);});world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.resetFallDistance();p.setDeltaMovement(Vec3.ZERO);});}
    private void food(int value){world.getServer().runOnServer(server->{var player=server.getPlayerList().getPlayers().getFirst();player.getFoodData().setFoodLevel(value);});context.waitFor(client->client.player.getFoodData().getFoodLevel()==value);}
    private static Object vanilla(Object who,String name){
        try{
            java.lang.reflect.Method method=null;
            for(Class<?> type=who.getClass();type!=null&&method==null;type=type.getSuperclass()){
                try{method=type.getDeclaredMethod(name);}catch(NoSuchMethodException missing){/* look up the Vanilla declaring superclass */}
            }
            if(method==null)throw new IllegalStateException("Missing zero-argument Vanilla entrypoint: "+name);
            method.setAccessible(true);return method.invoke(who);
        }catch(Exception failure){throw new AssertionError("Actual sprint entrypoint "+name,failure);}
    }
    void run(){
        var module=context.computeOnClient(client->nova.utilityFeatures().sprintFeature());
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        int selected=context.computeOnClient(client->client.player.getInventory().getSelectedSlot());float[] angles=context.computeOnClient(client->new float[]{client.player.getYRot(),client.player.getXRot()});
        var position=context.computeOnClient(client->client.player.position());var mode=context.computeOnClient(client->client.gameMode.getPlayerMode());
        var paused=context.computeOnClient(client->{var active=new ArrayList<String>();for(String id:List.of("sprint","auto-tool","aim-assist","fly","freecam","triggerbot","anchor-macro"))if(nova.registry().state(id)==ModuleRegistry.State.ENABLED){active.add(id);nova.registry().disable(id);}return active;});
        float[] physiology=new float[3];var saved=new ItemStack[2];int[] originalFood={20},target={-1};var blind=new MobEffectInstance[1];
        world.getServer().runOnServer(server->{var player=server.getPlayerList().getPlayers().getFirst();saved[0]=player.getInventory().getItem(0).copy();saved[1]=player.getOffhandItem().copy();originalFood[0]=player.getFoodData().getFoodLevel();physiology[0]=player.getHealth();physiology[1]=player.getAbsorptionAmount();physiology[2]=player.getFoodData().getSaturationLevel();var effect=player.getEffect(MobEffects.BLINDNESS);blind[0]=effect==null?null:new MobEffectInstance(effect);player.removeEffect(MobEffects.BLINDNESS);player.getInventory().setItem(0,ItemStack.EMPTY);player.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);player.inventoryMenu.broadcastChanges();});
        world.getServer().runCommand("gamemode survival @a");world.getServer().runCommand("fill 130 200 130 155 200 155 minecraft:stone");world.getServer().runCommand("fill 130 201 130 155 205 155 minecraft:air");context.setScreen(()->null);food(20);resetPosition();
        try{
            context.runOnClient(client->{client.player.setSprinting(false);nova.registry().enable("sprint");});
            context.getInput().holdKey(options->options.keyLeft);context.waitTicks(3);context.runOnClient(client->check.accept(!client.player.isSprinting(),"Legacy retains its forward-only default"));
            set("omnidirectional",true);sprint(true);context.getInput().releaseKey(options->options.keyLeft);sprint(false);set("omnidirectional",false);
            set("sprint-model",1);context.getInput().holdKey(options->options.keyDown);context.waitTicks(3);context.runOnClient(client->check.accept(!client.player.isSprinting(),"Meteor Strict rejects backwards-only input"));context.getInput().releaseKey(options->options.keyDown);context.getInput().holdKey(options->options.keyUp);sprint(true);context.waitTicks(3);
            context.runOnClient(client->{check.accept(Boolean.TRUE.equals(vanilla(client.player,"canStartSprinting")),"actual required canStartSprinting hook accepts strict forward state");check.accept(Boolean.FALSE.equals(vanilla(client.player,"shouldStopRunSprinting")),"actual required shouldStopRunSprinting hook keeps eligible forward state");});
            context.getInput().releaseKey(options->options.keyUp);set("sprint-model",2);sprint(false);set("stationary",true);sprint(true);resetPosition();
            context.runOnClient(client->{client.player.setDeltaMovement(Vec3.ZERO);client.player.setOnGround(true);float yaw=client.player.getYRot();vanilla(client.player,"jumpFromGround");var motion=client.player.getDeltaMovement();check.accept(motion.y>0&&motion.horizontalDistance()<1e-8&&client.player.getYRot()==yaw,"actual stationary Rage jump remains vertical without fabricated horizontal boost or camera rotation");});
            resetPosition();context.waitFor(client->client.player.onGround());set("stationary",false);context.getInput().holdKey(options->options.keyLeft);context.waitFor(client->client.player.xxa>.8f&&Math.abs(client.player.zza)<1e-5f&&client.player.isSprinting());
            context.runOnClient(client->{client.player.setDeltaMovement(Vec3.ZERO);client.player.setOnGround(true);float yaw=client.player.getYRot();int before=module.jumpHooks();vanilla(client.player,"jumpFromGround");var motion=client.player.getDeltaMovement();check.accept(module.jumpHooks()>before&&motion.x>.1&&Math.abs(motion.z)<1e-6&&client.player.getYRot()==yaw,"actual Rage jump impulse follows sideways input while view yaw remains unchanged: motion="+motion+", input="+client.player.zza+"/"+client.player.xxa+", yaw="+yaw+"/"+client.player.getYRot()+", hooks="+before+"/"+module.jumpHooks());});context.getInput().releaseKey(options->options.keyLeft);resetPosition();context.waitFor(client->client.player.onGround());
            set("sprint-model",3);context.getInput().holdKey(options->options.keyUp);food(0);sprint(false);set("ignore-hunger",true);sprint(true);check.accept(world.getServer().computeOnServer(server->server.getPlayerList().getPlayers().getFirst().getFoodData().getFoodLevel()==0),"Hunger ignore changes sprint decision, not authoritative food");food(20);set("ignore-hunger",false);
            world.getServer().runCommand("effect give @a minecraft:blindness 60 0 true");context.waitFor(client->client.player.hasEffect(MobEffects.BLINDNESS));sprint(false);set("ignore-blindness",true);sprint(true);check.accept(world.getServer().computeOnServer(server->server.getPlayerList().getPlayers().getFirst().hasEffect(MobEffects.BLINDNESS)),"Blindness ignore never deletes the authoritative effect");world.getServer().runCommand("effect clear @a minecraft:blindness");context.waitFor(client->!client.player.hasEffect(MobEffects.BLINDNESS));set("ignore-blindness",false);
            context.getInput().releaseKey(options->options.keyUp);resetPosition();
            world.getServer().runCommand("fill 139 201 142 142 203 142 minecraft:stone");
            context.waitFor(client->client.level.getBlockState(new net.minecraft.core.BlockPos(140,201,142)).is(net.minecraft.world.level.block.Blocks.STONE));
            world.getServer().runCommand("tp @a 140.5 201 141.5 0 0");
            context.waitFor(client->client.player.position().distanceToSqr(new Vec3(140.5,201,141.5))<.01);
            context.getInput().holdKey(options->options.keyUp);context.waitFor(client->client.player.zza>.8f);
            context.runOnClient(client->{
                var player=client.player;player.move(MoverType.SELF,new Vec3(.4,0,.4));
                check.accept(player.horizontalCollision&&!player.minorHorizontalCollision,"actual oblique Vanilla move collides outside the minor-angle tolerance with the received server wall: pos="+player.position()+", collision="+player.horizontalCollision+"/"+player.minorHorizontalCollision);
                check.accept(Boolean.FALSE.equals(SprintModule.canStart(player))&&Boolean.TRUE.equals(SprintModule.shouldStop(player)),"received wall prevents start and continuation without collision ignore");
                setting("ignore-collision",true);
                check.accept(Boolean.TRUE.equals(SprintModule.canStart(player))&&Boolean.FALSE.equals(SprintModule.shouldStop(player)),"collision ignore affects both real movement decisions without changing collision flags");
                check.accept(player.horizontalCollision,"collision ignore preserves Vanilla physical collision");
            });sprint(true);context.getInput().releaseKey(options->options.keyUp);
            world.getServer().runCommand("fill 139 201 142 142 203 142 minecraft:air");set("ignore-collision",false);resetPosition();
            set("sprint-model",2);world.getServer().runCommand("fill 135 201 135 145 203 145 minecraft:water");resetPosition();context.waitFor(client->client.player.isInWater());set("stationary",true);sprint(false);set("donor-water-stop",false);sprint(true);world.getServer().runCommand("fill 135 201 135 145 204 145 minecraft:air");resetPosition();context.waitFor(client->!client.player.isInWater());set("donor-water-stop",true);set("stationary",false);
            set("sprint-model",4);context.getInput().holdKey(options->options.keyLeft);sprint(true);context.getInput().holdKey(options->options.keyShift);context.waitFor(client->client.player.isShiftKeyDown());sprint(false);set("stop-sneaking",false);sprint(true);context.getInput().releaseKey(options->options.keyShift);context.getInput().releaseKey(options->options.keyLeft);set("stop-sneaking",true);resetPosition();
            world.getServer().runCommand("item replace entity @a hotbar.0 with minecraft:shield");context.waitFor(client->client.player.getInventory().getItem(0).is(Items.SHIELD));context.runOnClient(client->client.player.getInventory().setSelectedSlot(0));set("sprint-model",3);context.getInput().holdKey(options->options.keyUp);context.getInput().holdKey(options->options.keyUse);context.waitFor(client->client.player.isUsingItem());sprint(false);set("stop-using-item",false);sprint(true);
            context.runOnClient(client->check.accept(client.player.isUsingItem(),"allowing sprint while using leaves the real manual use action intact"));context.getInput().releaseKey(options->options.keyUse);context.waitFor(client->!client.player.isUsingItem());set("stop-using-item",true);
            context.setScreen(()->new NovaScreen(nova.registry(),nova.timerFeature()));sprint(false);context.runOnClient(client->check.accept(!client.options.keySprint.isDown(),"GUI suspension never fabricates a held manual sprint key"));context.setScreen(()->null);context.getInput().releaseKey(options->options.keyUp);resetPosition();
            attackTests(module,target);
            context.runOnClient(client->{nova.registry().disable("sprint");client.player.setSprinting(true);check.accept(SprintModule.canStart(client.player)==null&&!SprintModule.keepAttack(client.player),"disabled hooks delegate and do not touch a manual sprint");client.player.setSprinting(false);check.accept(module.startHooks()>0&&module.stopHooks()>0&&module.jumpHooks()>0&&module.keptWrites()>=2,"all required Sprint movement/jump/attack hooks executed in real Vanilla entrypoints");});
            System.out.println("UNKNOWN_NOVA_SPRINT_WORLD_PASS: Legacy/Strict/Rage/Legit/Omni real held input, stationary and sideways Vanilla jump, water/collision/received hunger/blindness, real use/sneak/GUI, local attack slowdown writes, actual attack STOP/START and independent server damage; synthetic hosted scope, not packet-bypass/rotation-manager/physical-input proof");
        }finally{
            context.getInput().releaseKey(options->options.keyUp);context.getInput().releaseKey(options->options.keyDown);context.getInput().releaseKey(options->options.keyLeft);context.getInput().releaseKey(options->options.keyShift);context.getInput().releaseKey(options->options.keyUse);context.setScreen(()->null);
            context.runOnClient(client->{nova.registry().disable("sprint");nova.profileFeatures().apply(profile);check.accept(Arrays.equals(profile,nova.profileFeatures().snapshot()),"Sprint fixture restores the exact unrelated profile settings");});
            world.getServer().runOnServer(server->{if(target[0]>=0&&server.overworld().getEntity(target[0])!=null)server.overworld().getEntity(target[0]).discard();var player=server.getPlayerList().getPlayers().getFirst();player.getFoodData().setFoodLevel(originalFood[0]);player.getFoodData().setSaturation(physiology[2]);player.setHealth(physiology[0]);player.setAbsorptionAmount(physiology[1]);player.removeEffect(MobEffects.BLINDNESS);if(blind[0]!=null)player.addEffect(blind[0]);player.getInventory().setItem(0,saved[0]);player.setItemSlot(EquipmentSlot.OFFHAND,saved[1]);player.inventoryMenu.broadcastChanges();});
            world.getServer().runCommand("gamemode "+mode.getName()+" @a");world.getServer().runCommand("tp @a "+position.x+" "+position.y+" "+position.z);world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.resetFallDistance();p.setDeltaMovement(Vec3.ZERO);});context.runOnClient(client->{client.player.resetFallDistance();client.player.setDeltaMovement(Vec3.ZERO);client.player.getInventory().setSelectedSlot(selected);client.player.setYRot(angles[0]);client.player.setXRot(angles[1]);for(String id:paused)nova.registry().enable(id);});context.waitTicks(5);world.getServer().runOnServer(server->check.accept(server.getPlayerList().getPlayers().getFirst().isAlive(),"Sprint fixture returns an authoritative living player without carrying teleport fall state into following tests"));
        }
    }
    private void aimAt(int target){
        resetPosition();context.waitTicks(3);
        context.waitFor(client->client.level.getEntity(target)!=null&&client.level.getEntity(target).isAlive());
        context.runOnClient(client->{client.player.setDeltaMovement(Vec3.ZERO);var delta=client.level.getEntity(target).getBoundingBox().getCenter().subtract(client.player.getEyePosition());float yaw=(float)Math.toDegrees(Math.atan2(-delta.x,delta.z)),pitch=(float)-Math.toDegrees(Math.atan2(delta.y,delta.horizontalDistance()));client.player.setYRot(yaw);client.player.yRotO=yaw;client.player.setXRot(pitch);client.player.xRotO=pitch;});
        for(int tick=0;tick<100&&!context.computeOnClient(client->client.hitResult instanceof EntityHitResult hit&&hit.getEntity().getId()==target);tick++)context.waitTick();
        context.runOnClient(client->{var entity=client.level.getEntity(target);check.accept(client.hitResult instanceof EntityHitResult hit&&hit.getEntity().getId()==target,"fresh Vanilla combat raycast receives configured actor: player="+client.player.position()+", target="+(entity==null?"missing":entity.position())+", hit="+client.hitResult);});
    }
    private void spawnTarget(int[] target){
        if(target[0]>=0){int old=target[0];world.getServer().runOnServer(server->Objects.requireNonNull(server.overworld().getEntity(old)).discard());context.waitFor(client->client.level.getEntity(old)==null);target[0]=-1;}
        world.getServer().runCommand("summon minecraft:cow 140.5 201 142 {NoAI:1b,NoGravity:1b}");
        var area=new AABB(139,199,140,143,205,145);
        until(()->world.getServer().computeOnServer(server->!server.overworld().getEntitiesOfClass(Mob.class,area,e->net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString().equals("minecraft:cow")).isEmpty()),"server tracks the actual summoned cow before configuring its combat fixture");
        world.getServer().runOnServer(server->{var cows=server.overworld().getEntitiesOfClass(Mob.class,area,e->net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString().equals("minecraft:cow"));check.accept(cows.size()==1,"one authoritative cow in the isolated Sprint attack arena");var cow=cows.getFirst();cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);cow.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);cow.setHealth(100);cow.setNoAi(true);cow.setNoGravity(true);cow.setDeltaMovement(Vec3.ZERO);target[0]=cow.getId();});context.waitFor(client->client.level.getEntity(target[0])!=null);
    }
    private void attackTests(SprintModule module,int[] target){
        set("sprint-model",2);set("stationary",true);set("keep-sprint",false);sprint(true);resetPosition();world.getServer().runCommand("item replace entity @a hotbar.0 with minecraft:diamond_sword");context.waitFor(client->client.player.getMainHandItem().is(Items.DIAMOND_SWORD));
        world.getServer().runCommand("fill 130 201 130 155 205 155 minecraft:air");
        spawnTarget(target);
        context.runOnClient(client->{var entity=client.level.getEntity(target[0]);client.player.setSprinting(true);client.player.setDeltaMovement(new Vec3(.4,0,.2));client.player.causeExtraKnockback(entity,1f,entity.getDeltaMovement(),client.level.damageSources().playerAttack(client.player),1f,true);check.accept(!client.player.isSprinting()&&client.player.getDeltaMovement().horizontalDistance()<Math.hypot(.4,.2),"unmodified actual Vanilla knockback entrypoint stops sprint and slows local motion");});
        set("keep-sprint",true);sprint(true);context.runOnClient(client->{var entity=client.level.getEntity(target[0]);client.player.setSprinting(true);var motion=new Vec3(.4,0,.2);client.player.setDeltaMovement(motion);int before=module.keptWrites();client.player.causeExtraKnockback(entity,1f,entity.getDeltaMovement(),client.level.damageSources().playerAttack(client.player),1f,true);check.accept(client.player.isSprinting()&&client.player.getDeltaMovement().equals(motion)&&module.keptWrites()>=before+2,"KeepSprint suppresses both actual local slowdown writes, not just a later tick counter");client.player.setDeltaMovement(Vec3.ZERO);});
        spawnTarget(target); // Whole manual attacks must not reuse a raw-knockback component-test actor.
        set("unsprint-on-hit",true);set("keep-sprint",false);sprint(true);context.waitTicks(20);aimAt(target[0]);
        context.runOnClient(client->{int stop=module.attackStops(),start=module.attackStarts();vanilla(client,"startAttack");check.accept(module.attackStops()==stop+1&&module.attackStarts()==start&&!client.player.isSprinting(),"actual gameMode attack stops sprint before its packet and does not immediately restore when KeepSprint is off");nova.registry().disable("sprint");});
        until(()->world.getServer().computeOnServer(server->((LivingEntity)Objects.requireNonNull(server.overworld().getEntity(target[0]))).getHealth()<100),"unsprinted actual attack still causes authoritative server damage");
        set("keep-sprint",true);context.runOnClient(client->nova.registry().enable("sprint"));sprint(true);context.waitTicks(20);aimAt(target[0]);float health=world.getServer().computeOnServer(server->((LivingEntity)Objects.requireNonNull(server.overworld().getEntity(target[0]))).getHealth());
        context.runOnClient(client->{int stop=module.attackStops(),start=module.attackStarts();vanilla(client,"startAttack");check.accept(module.attackStops()==stop+1&&module.attackStarts()==start+1&&client.player.isSprinting(),"combined Unsprint/Keep sends owned START only after the actual attack returns");});
        until(()->world.getServer().computeOnServer(server->((LivingEntity)Objects.requireNonNull(server.overworld().getEntity(target[0]))).getHealth()<health&&server.getPlayerList().getPlayers().getFirst().isSprinting()),"combined attack reaches authoritative server and restores real server sprint state");
    }
}
