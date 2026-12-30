package dev.unknownnova.fabric;

import dev.unknownnova.core.Setting;
import dev.unknownnova.core.ModuleRegistry;
import java.util.*;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Server-established overlay conditions, verified exclusively by ordinary render-hook
 * counters. No forced module tick, forged render state or successful direct bridge probe. */
final class WorldInventorySmokeComfortOverlays {
    private static final List<String> KEYS=List.of("fire-overlay","liquid-overlay","in-wall-overlay","portal-overlay","pumpkin-overlay","powdered-snow-overlay");
    private final ClientGameTestContext context;
    private final TestSingleplayerContext world;
    private final NovaClient nova;
    private final BiConsumer<Boolean,String> check;
    WorldInventorySmokeComfortOverlays(ClientGameTestContext context,TestSingleplayerContext world,NovaClient nova,BiConsumer<Boolean,String> check){this.context=context;this.world=world;this.nova=nova;this.check=check;}
    private dev.unknownnova.core.ModuleDefinition definition(){return nova.registry().definitions().stream().filter(v->v.id().equals("camera-comfort")).findFirst().orElseThrow();}
    @SuppressWarnings("unchecked") private void setting(String key,boolean value){((Setting<Boolean>)definition().settings().stream().filter(v->v.id().equals(key)).findFirst().orElseThrow()).set(value);}
    private void set(int i,boolean value){context.runOnClient(client->setting(KEYS.get(i),value));context.waitTicks(2);}
    private long hidden(int i){return context.computeOnClient(client->nova.viewFeatures().overlaySuppressed(i));}
    private long delegated(int i){return context.computeOnClient(client->nova.viewFeatures().overlayDelegated(i));}
    private void exercise(int i){
        long before=delegated(i);context.waitFor(client->nova.viewFeatures().overlayDelegated(i)>before);
        check.accept(hidden(i)==0,"new overlay remains Vanilla by default in actual received condition: "+KEYS.get(i));
        long[] peers=context.computeOnClient(client->{long[] v=new long[6];for(int n=0;n<6;n++)v[n]=nova.viewFeatures().overlaySuppressed(n);return v;});
        set(i,true);long selected=hidden(i);context.waitFor(client->nova.viewFeatures().overlaySuppressed(i)>selected);
        context.runOnClient(client->{for(int n=0;n<6;n++)if(n!=i)check.accept(nova.viewFeatures().overlaySuppressed(n)==peers[n],"overlay selector never suppresses peer "+KEYS.get(n)+" while selecting "+KEYS.get(i));});
        set(i,false);long stopped=hidden(i),resume=delegated(i);context.waitFor(client->nova.viewFeatures().overlayDelegated(i)>resume);context.waitTicks(2);
        check.accept(hidden(i)==stopped,"unselected actual overlay delegates without latching suppression: "+KEYS.get(i));
    }
    private void tp(double x,double y,double z){world.getServer().runCommand("tp @a "+x+" "+y+" "+z+" 0 0");context.waitFor(client->client.player.position().distanceToSqr(new Vec3(x,y,z))<.01);}
    private void interior(String block){world.getServer().runCommand("fill 178 201 178 182 205 182 minecraft:"+block);context.waitTicks(2);}
    void run(){
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());var saved=dev.unknownnova.core.profiles.ProfileCodec.decode(profile);
        boolean enabled=context.computeOnClient(client->nova.registry().state("camera-comfort")==ModuleRegistry.State.ENABLED);
        var position=context.computeOnClient(client->client.player.position());float[] angles=context.computeOnClient(client->new float[]{client.player.getYRot(),client.player.getXRot()});
        var perspective=context.computeOnClient(client->client.options.getCameraType());var mode=context.computeOnClient(client->client.gameMode.getPlayerMode());
        var options=context.computeOnClient(client->List.of(client.options.bobView().get(),client.options.damageTiltStrength().get(),client.options.fov().get(),client.options.screenEffectScale().get()));
        var head=world.getServer().computeOnServer(server->server.getPlayerList().getPlayers().getFirst().getItemBySlot(EquipmentSlot.HEAD).copy());
        float[] physiology=world.getServer().computeOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();return new float[]{p.getHealth(),p.getRemainingFireTicks(),p.getAirSupply(),p.getTicksFrozen(),p.getFoodData().getFoodLevel(),p.getFoodData().getSaturationLevel()};});
        int actions=context.computeOnClient(client->nova.inventoryFeatures().attempts()),slot=context.computeOnClient(client->client.player.getInventory().getSelectedSlot());
        var held=context.computeOnClient(client->client.player.getMainHandItem().copy());var off=context.computeOnClient(client->client.player.getOffhandItem().copy());String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        var blocks=new LinkedHashMap<BlockPos,BlockState>();world.getServer().runOnServer(server->{for(int x=177;x<=183;x++)for(int y=200;y<=206;y++)for(int z=177;z<=183;z++){var p=new BlockPos(x,y,z);blocks.put(p,server.overworld().getBlockState(p));}});
        try{
            context.setScreen(()->null);context.runOnClient(client->{nova.registry().disable("camera-comfort");for(var option:definition().settings())option.reset();client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);});
            world.getServer().runCommand("fill 177 200 177 183 206 183 minecraft:stone");interior("air");world.getServer().runCommand("gamemode survival @a");context.waitFor(client->client.gameMode.getPlayerMode()==net.minecraft.world.level.GameType.SURVIVAL);tp(180.5,201,180.5);
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.setHealth(20);p.getFoodData().setFoodLevel(20);p.setRemainingFireTicks(0);p.setTicksFrozen(0);p.setDeltaMovement(Vec3.ZERO);});context.runOnClient(client->nova.registry().enable("camera-comfort"));context.waitTicks(2);
            // 1. Received fire flag, not a forged renderer state. Hurt/fire damage remains authoritative.
            world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().setRemainingFireTicks(300));context.waitFor(client->client.player.isOnFire());exercise(0);
            context.runOnClient(client->check.accept(client.player.isOnFire(),"hiding actual fire texture never clears received fire flag"));world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().setRemainingFireTicks(0));context.waitFor(client->!client.player.isOnFire());
            // 2. Real water blocks above the eye generate ordinary underwater submissions.
            interior("water");tp(180.5,201,180.5);context.waitFor(client->client.player.isUnderWater());exercise(1);
            context.runOnClient(client->check.accept(client.player.isUnderWater(),"water overlay filter never changes actual fluid/air state"));tp(180.5,207,180.5);interior("air");tp(180.5,201,180.5);
            // 3. Solid eye-level block; cancellation does not remove occlusion/block collision.
            interior("stone");tp(180.5,201,180.5);exercise(2);
            world.getServer().runOnServer(server->check.accept(server.overworld().getBlockState(new BlockPos(180,202,180)).is(Blocks.STONE),"in-wall overlay filter never removes actual occluding world block"));tp(180.5,207,180.5);interior("air");tp(180.5,201,180.5);
            // 4. Actual equipped pumpkin and normal first-person camera texture extraction.
            world.getServer().runCommand("item replace entity @a armor.head with minecraft:carved_pumpkin");context.waitFor(client->client.player.getItemBySlot(EquipmentSlot.HEAD).is(net.minecraft.world.item.Items.CARVED_PUMPKIN));exercise(4);
            set(4,true);long pumpkin=hidden(4);context.runOnClient(client->client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));context.waitTicks(3);long third=hidden(4);context.waitTicks(3);check.accept(hidden(4)==third,"third-person camera never consumes own pumpkin overlay selection");context.runOnClient(client->client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));context.waitFor(client->nova.viewFeatures().overlaySuppressed(4)>pumpkin);set(4,false);
            world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().setItemSlot(EquipmentSlot.HEAD,head.copy()));context.waitFor(client->InventoryModules.sameStack(head,client.player.getItemBySlot(EquipmentSlot.HEAD)));
            // 5. Actual powder snow plus explicit authoritative frozen ticks, still received normally.
            interior("powder_snow");tp(180.5,201,180.5);world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().setTicksFrozen(120));context.waitFor(client->client.player.getTicksFrozen()>0);exercise(5);
            context.runOnClient(client->check.accept(client.player.getTicksFrozen()>0,"snow border suppression never clears received frozen ticks"));tp(180.5,207,180.5);interior("air");world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().setTicksFrozen(0));tp(180.5,201,180.5);
            // 6. Brief real portal contact before survival transfer; no forged portal/nausea values.
            world.getServer().runCommand("fill 179 201 180 182 205 180 minecraft:obsidian");world.getServer().runCommand("fill 180 202 180 181 204 180 minecraft:nether_portal[axis=x]");context.waitTicks(2);tp(180.5,202,180.5);exercise(3);tp(182.5,201,182.5);interior("air");
            context.runOnClient(client->{check.accept(client.level.dimension()==net.minecraft.world.level.Level.OVERWORLD,"short portal fixture does not transfer dimension or change overlay ownership");check.accept(options.equals(List.of(client.options.bobView().get(),client.options.damageTiltStrength().get(),client.options.fov().get(),client.options.screenEffectScale().get())),"all six filters leave saved bob/tilt/FOV/screen-effect options unchanged");check.accept(nova.inventoryFeatures().attempts()==actions && client.player.getInventory().getSelectedSlot()==slot && InventoryModules.sameStack(held,client.player.getMainHandItem()) && InventoryModules.sameStack(off,client.player.getOffhandItem()) && client.player.inventoryMenu.getCarried().isEmpty(),"six overlay filters leave shared action budget, held/offhand/selected slot and cursor unchanged");check.accept(clipboard.equals(client.keyboardHandler.getClipboard()),"overlay filtering does not export coordinates or names");});
            // Disabled delegate is proven with the actual pumpkin camera overlay still present.
            world.getServer().runCommand("item replace entity @a armor.head with minecraft:carved_pumpkin");context.waitFor(client->client.player.getItemBySlot(EquipmentSlot.HEAD).is(net.minecraft.world.item.Items.CARVED_PUMPKIN));set(4,true);long last=hidden(4);context.waitFor(client->nova.viewFeatures().overlaySuppressed(4)>last);context.runOnClient(client->nova.registry().disable("camera-comfort"));long stopped=hidden(4),resume=delegated(4);context.waitFor(client->nova.viewFeatures().overlayDelegated(4)>resume);context.waitTicks(2);check.accept(hidden(4)==stopped,"disable immediately delegates ordinary pumpkin hook without sticky suppression");
            System.out.println("UNKNOWN_NOVA_COMFORT_OVERLAY_WORLD_PASS: six independently selected real fire/water/in-wall/portal/pumpkin/powder-snow render hooks, default/reversal/peer isolation/third-person/disable, no underlying flag/block/equipment/option/inventory changes by filters; controlled server fixtures and software extraction, not physical/GPU pixels/external server/full NoRender parity");
        }catch(RuntimeException|Error failure){failure.printStackTrace();throw failure;}finally{
            context.setScreen(()->null);context.runOnClient(client->{nova.registry().disable("camera-comfort");for(var option:definition().settings())setting(option.id(),Boolean.parseBoolean(saved.get("setting.camera-comfort."+option.id()).substring(2)));client.options.setCameraType(perspective);check.accept(Arrays.equals(profile,nova.profileFeatures().snapshot()),"overlay fixture restores exact owned comfort settings/profile");if(enabled)nova.registry().enable("camera-comfort");});
            world.getServer().runOnServer(server->{for(var entry:blocks.entrySet())server.overworld().setBlockAndUpdate(entry.getKey(),entry.getValue());var p=server.getPlayerList().getPlayers().getFirst();p.setItemSlot(EquipmentSlot.HEAD,head.copy());p.setHealth(physiology[0]);p.setRemainingFireTicks((int)physiology[1]);p.setAirSupply((int)physiology[2]);p.setTicksFrozen((int)physiology[3]);p.getFoodData().setFoodLevel((int)physiology[4]);p.getFoodData().setSaturation(physiology[5]);p.setDeltaMovement(Vec3.ZERO);});
            world.getServer().runCommand("gamemode "+mode.getName()+" @a");world.getServer().runCommand("tp @a "+position.x+" "+position.y+" "+position.z+" "+angles[0]+" "+angles[1]);context.waitTicks(3);
        }
    }
}
