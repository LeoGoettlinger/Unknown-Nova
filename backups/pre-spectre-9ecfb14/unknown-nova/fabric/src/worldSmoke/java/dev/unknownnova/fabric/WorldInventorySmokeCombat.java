package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import java.util.*;
import java.util.function.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** Disposable production-controller tests. Never included in the default client JAR.
 * Server writes below are fixture setup only. Attacks/uses come from actual module/Vanilla paths.
 */
final class WorldInventorySmokeCombat {
    private final ClientGameTestContext context;
    private final TestSingleplayerContext world;
    private final NovaClient nova;
    private final BiConsumer<Boolean,String> check;
    private final BlockPos support=new BlockPos(160,200,161),anchor=support.above(),guarded=new BlockPos(160,201,160),cover=new BlockPos(160,201,162);
    WorldInventorySmokeCombat(ClientGameTestContext context,TestSingleplayerContext world,NovaClient nova,BiConsumer<Boolean,String> check){this.context=context;this.world=world;this.nova=nova;this.check=check;}
    private ModuleRegistry modules(){return nova.registry();}
    @SuppressWarnings("unchecked") private <T> void setting(String module,String id,T value){((Setting<T>)modules().definitions().stream().filter(d->d.id().equals(module)).findFirst().orElseThrow().settings().stream().filter(s->s.id().equals(id)).findFirst().orElseThrow()).set(value);}
    private void set(String module,String id,Object value){context.runOnClient(client->setting(module,id,value));}
    private void enabled(String id,boolean enabled){context.runOnClient(client->{if(enabled)modules().enable(id);else if(modules().state(id)==ModuleRegistry.State.ENABLED)modules().disable(id);});}
    void run(){
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());var values=dev.unknownnova.core.profiles.ProfileCodec.decode(profile);
        var position=context.computeOnClient(client->client.player.position());var mode=context.computeOnClient(client->client.gameMode.getPlayerMode());
        int selected=context.computeOnClient(client->client.player.getInventory().getSelectedSlot());
        float[] angles=context.computeOnClient(client->new float[]{client.player.getYRot(),client.player.getXRot()});
        var paused=context.computeOnClient(client->{var active=new HashSet<String>();for(String id:List.of("auto-totem","auto-replenish","auto-tool","sprint","aim-assist","freecam","fly"))if(modules().state(id)==ModuleRegistry.State.ENABLED){active.add(id);modules().disable(id);}return active;});
        var saved=new ArrayList<ItemStack>();double[] resistance=new double[1];boolean[] invulnerable=new boolean[1];int[] target={-1};
        world.getServer().runOnServer(server->{for(int x=9;x<=10;x++)for(int z=9;z<=10;z++)server.overworld().getChunk(x,z);var p=server.getPlayerList().getPlayers().getFirst();for(int slot=0;slot<9;slot++)saved.add(p.getInventory().getItem(slot).copy());invulnerable[0]=p.getAbilities().invulnerable;resistance[0]=p.getAttribute(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE).getBaseValue();});
        world.getServer().runCommand("gamemode survival @a");world.getServer().runCommand("fill 155 200 155 165 200 166 minecraft:obsidian");
        try{
            resetArena();world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getAbilities().invulnerable=true;p.getAttribute(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE).setBaseValue(1);p.onUpdateAbilities();});
            triggerbot(target);anchors();
        }finally{
            context.getInput().releaseKey(options->options.keyAttack);context.getInput().releaseKey(options->options.keyUse);context.setScreen(()->null);enabled("triggerbot",false);enabled("anchor-macro",false);
            world.getServer().runOnServer(server->{if(target[0]>=0&&server.overworld().getEntity(target[0])!=null)server.overworld().getEntity(target[0]).discard();var p=server.getPlayerList().getPlayers().getFirst();for(int slot=0;slot<9;slot++)p.getInventory().setItem(slot,saved.get(slot));p.getAttribute(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE).setBaseValue(resistance[0]);p.inventoryMenu.broadcastChanges();});
            world.getServer().runCommand("gamemode "+mode.getName()+" @a");world.getServer().runCommand("tp @a "+position.x+" "+position.y+" "+position.z);world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getAbilities().invulnerable=invulnerable[0];p.onUpdateAbilities();});
            context.runOnClient(client->{client.options.keyAttack.setDown(false);client.player.getInventory().setSelectedSlot(selected);client.player.setYRot(angles[0]);client.player.setXRot(angles[1]);for(var d:modules().definitions())if(d.id().equals("triggerbot")||d.id().equals("anchor-macro"))for(var s:d.settings()){String value=values.get("setting."+d.id()+"."+s.id()).substring(2);if(s.value() instanceof Boolean)setting(d.id(),s.id(),Boolean.parseBoolean(value));else if(s.value() instanceof Integer)setting(d.id(),s.id(),Integer.parseInt(value));else setting(d.id(),s.id(),value.equals("-")?"":value.replace(".",", "));}check.accept(Arrays.equals(profile,nova.profileFeatures().snapshot()),"combat fixtures restore exact profile without loading unrelated timers");for(String id:paused)modules().enable(id);});context.waitTicks(3);
        }
    }
    private void resetArena(){world.getServer().runCommand("fill 155 201 155 165 204 166 minecraft:air");world.getServer().runCommand("tp @a 160.5 201 163.5 180 0");context.waitTicks(3);context.waitFor(client->client.player.onGround()&&client.player.position().distanceToSqr(new Vec3(160.5,201,163.5))<.01);}
    private void aim(Vec3 point){context.runOnClient(client->{Vec3 d=point.subtract(client.player.getEyePosition());float yaw=(float)Math.toDegrees(Math.atan2(-d.x,d.z)),pitch=(float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance()));client.player.setYRot(yaw);client.player.yRotO=yaw;client.player.setXRot(pitch);client.player.xRotO=pitch;});}
    private void until(BooleanSupplier condition,String description){for(int tick=0;tick<100&&!condition.getAsBoolean();tick++)context.waitTick();check.accept(condition.getAsBoolean(),description);}
    private void triggerbot(int[] target){
        var bot=nova.triggerbotFeature();world.getServer().runCommand("item replace entity @a hotbar.0 with minecraft:iron_sword");context.waitFor(client->client.player.getInventory().getItem(0).is(Items.IRON_SWORD));context.runOnClient(client->client.player.getInventory().setSelectedSlot(0));
        world.getServer().runCommand("summon minecraft:cow 160.5 201 161.25 {Tags:[\"nova_combat_target\"],NoAI:1b}");
        world.getServer().runOnServer(server->{var cow=server.overworld().getEntitiesOfClass(net.minecraft.world.entity.Mob.class,new AABB(159,201,160,162,204,162),entity->entity.position().distanceToSqr(new Vec3(160.5,201,161.25))<.01).getFirst();cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);cow.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);cow.setHealth(100);target[0]=cow.getId();});
        aim(new Vec3(160.5,202,161.25));context.waitFor(client->client.hitResult instanceof EntityHitResult hit&&hit.getEntity().getId()==target[0]);
        int count=context.computeOnClient(client->bot.attacks());context.waitTicks(5);check.accept(context.computeOnClient(client->bot.attacks())==count,"disabled triggerbot never attacks");set("triggerbot","jitter",0);set("triggerbot","reaction",6);enabled("triggerbot",true);context.waitTicks(8);check.accept(context.computeOnClient(client->bot.attacks())==count,"default passive filter prevents real attack");
        set("triggerbot","passives",true);context.waitTicks(2);check.accept(context.computeOnClient(client->bot.attacks())==count,"actual target reaction delay is observed");until(()->context.computeOnClient(client->bot.attacks()>count),"charged crosshair acquisition attacks through normal gameMode");
        until(()->world.getServer().computeOnServer(server->((LivingEntity)Objects.requireNonNull(server.overworld().getEntity(target[0]))).getHealth()<100),"triggerbot attack causes authoritative server damage");
        int first=context.computeOnClient(client->bot.attacks());context.waitTicks(3);check.accept(context.computeOnClient(client->bot.attacks())==first,"no early cooldown repeat");set("triggerbot","hold-attack",true);context.waitTicks(20);check.accept(context.computeOnClient(client->bot.attacks())==first,"hold attack waits for held binding");
        set("triggerbot","crits",2);context.runOnClient(client->client.options.keyAttack.setDown(true));context.waitTicks(6);check.accept(context.computeOnClient(client->bot.attacks())==first,"Only critical mode refuses grounded attack");set("triggerbot","crits",1);until(()->context.computeOnClient(client->bot.attacks()>first),"Smart critical mode allows fully charged grounded attack");context.runOnClient(client->client.options.keyAttack.setDown(false));enabled("triggerbot",false);
        context.runOnClient(client->{
            var friend=new net.minecraft.client.player.RemotePlayer(client.level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"NovaFriend"));setting("triggerbot","friends","NovaFriend");check.accept(!bot.isTarget(client.player,friend),"named friends filter works independently of absent CrystalAura");setting("triggerbot","skip-friends",false);check.accept(bot.isTarget(client.player,friend),"skip friends switch is honored");setting("triggerbot","players",false);check.accept(!bot.isTarget(client.player,friend),"player category switch honored");
            for(var item:List.of(Items.IRON_SWORD,Items.IRON_AXE,Items.MACE))check.accept(bot.weaponAllowed(new ItemStack(item)),"default weapon families allowed");check.accept(!bot.weaponAllowed(ItemStack.EMPTY),"any-item defaults false");setting("triggerbot","any-item",true);check.accept(bot.weaponAllowed(ItemStack.EMPTY),"any-item includes empty hand");
        });
        world.getServer().runOnServer(server->Objects.requireNonNull(server.overworld().getEntity(target[0])).discard());target[0]=-1;
        System.out.println("UNKNOWN_NOVA_TRIGGERBOT_WORLD_PASS: production ticking, fresh Vanilla raycast, reaction delay, real cooldown/hold/Smart/Only critical gates, vanilla attack and authoritative server damage; named friends/category/weapon bridge probes; synthetic input, not external-server combat/physical mouse acceptance");
    }
    private void use(Vec3 point,BlockPos expected){aim(point);context.waitFor(client->client.hitResult instanceof BlockHitResult hit&&hit.getType()==HitResult.Type.BLOCK&&hit.getBlockPos().equals(expected));context.getInput().pressKey(options->options.keyUse);}
    private boolean consumed(int remaining){return world.getServer().computeOnServer(server->{var inventory=server.getPlayerList().getPlayers().getFirst().getInventory();return inventory.getItem(0).getCount()==remaining&&inventory.getItem(1).getCount()==remaining&&!server.overworld().getBlockState(anchor).is(Blocks.RESPAWN_ANCHOR);});}
    private void anchors(){
        var macro=nova.anchorFeature();resetArena();world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();for(int slot=0;slot<9;slot++)p.getInventory().setItem(slot,ItemStack.EMPTY);p.getInventory().setItem(0,new ItemStack(Items.RESPAWN_ANCHOR,7));p.getInventory().setItem(1,new ItemStack(Items.GLOWSTONE,7));p.getInventory().setItem(2,new ItemStack(Items.IRON_SWORD));p.inventoryMenu.broadcastChanges();});context.waitFor(client->client.player.getInventory().getItem(0).getCount()==7&&client.player.getInventory().getItem(1).is(Items.GLOWSTONE));context.runOnClient(client->client.player.getInventory().setSelectedSlot(0));set("anchor-macro","safety-slot",3);set("anchor-macro","switch-back",true);enabled("anchor-macro",true);
        Vec3 aim=new Vec3(160.5,200.98,161.5);int before=context.computeOnClient(client->macro.uses());use(aim,support);until(()->consumed(6),"single anchor placed/charged/detonated on server with inventory conservation");context.waitFor(client->!macro.ownsInteraction()&&client.player.getInventory().getSelectedSlot()==0);check.accept(context.computeOnClient(client->macro.uses())>=before+3,"three actual Vanilla uses, not local fake block mutation");
        resetArena();set("anchor-macro","mode",1);use(aim,support);until(()->consumed(4),"Double mode completes two server-confirmed anchor cycles");context.waitFor(client->!macro.ownsInteraction()&&client.player.getInventory().getSelectedSlot()==0);
        resetArena();set("anchor-macro","double-anchor",true);set("anchor-macro","cycle-delay",20);use(aim,support);until(()->consumed(2),"Double Anchor fast refill completes with long ordinary cycle delay");context.waitFor(client->!macro.ownsInteraction()&&client.player.getInventory().getSelectedSlot()==0);
        resetArena();set("anchor-macro","mode",0);set("anchor-macro","safe-anchor",true);set("anchor-macro","if-unguarded",1);world.getServer().runCommand("item replace entity @a hotbar.1 with minecraft:air");world.getServer().runCommand("setblock 160 201 160 minecraft:respawn_anchor[charges=1]");context.waitFor(client->client.player.getInventory().getItem(1).isEmpty()&&client.level.getBlockState(guarded).is(Blocks.RESPAWN_ANCHOR));Vec3 guardAim=new Vec3(160.5,201.88,160.85);use(guardAim,guarded);context.waitTicks(20);check.accept(world.getServer().computeOnServer(server->server.overworld().getBlockState(guarded).is(Blocks.RESPAWN_ANCHOR)),"unguarded Cancel preserves server anchor");
        world.getServer().runCommand("item replace entity @a hotbar.8 with minecraft:obsidian");context.waitFor(client->client.player.getInventory().getItem(8).is(Items.OBSIDIAN));use(guardAim,guarded);until(()->world.getServer().computeOnServer(server->server.overworld().getBlockState(cover).is(Blocks.OBSIDIAN)&&!server.overworld().getBlockState(guarded).is(Blocks.RESPAWN_ANCHOR)),"safe anchor actually places confirmed cover before detonation");context.waitFor(client->!macro.ownsInteraction()&&client.player.getInventory().getSelectedSlot()==0);
        resetArena();set("anchor-macro","safe-anchor",false);set("anchor-macro","charge-delay",10);world.getServer().runCommand("item replace entity @a hotbar.1 with minecraft:glowstone 2");world.getServer().runCommand("setblock 160 201 160 minecraft:respawn_anchor");context.waitFor(client->client.player.getInventory().getItem(1).is(Items.GLOWSTONE)&&client.level.getBlockState(guarded).is(Blocks.RESPAWN_ANCHOR));use(guardAim,guarded);context.waitFor(client->macro.ownsInteraction()&&client.player.getInventory().getSelectedSlot()==1);context.runOnClient(client->client.player.getInventory().setSelectedSlot(7));context.waitTicks(2);check.accept(context.computeOnClient(client->!macro.ownsInteraction()&&client.player.getInventory().getSelectedSlot()==7),"manual slot choice cancels without stale switch-back overwrite");
        enabled("anchor-macro",false);check.accept(!context.computeOnClient(client->macro.ownsInteraction()),"disabled macro cannot keep a sticky last-use ownership lease");
        System.out.println("UNKNOWN_NOVA_ANCHOR_WORLD_PASS: real Use hook, actual server-confirmed place/charge/detonation, single/double/fast refill, exact hotbar consumption, safe-cover placement and unguarded cancel, switch-back and manual slot ownership cancellation; synthetic hosted survival fixture, no explosion survival/server bypass guarantee");
    }
}
