package dev.unknownnova.fabric;

import dev.unknownnova.core.Setting;
import dev.unknownnova.core.ModuleRegistry;
import java.util.*;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Authoritative effect/weather/lethal totem-pop fixtures and normal rendering callbacks.
 * Temporary fixture-only screen-effect settings exercise both Vanilla nausea paths and
 * are restored explicitly. Never substitutes successful direct bridge calls for rendering. */
final class WorldInventorySmokeComfortEffects {
    private static final List<String> KEYS=List.of("nausea","totem-animation","weather","blindness-fog","darkness-fog","distance-fog");
    private final ClientGameTestContext context;
    private final TestSingleplayerContext world;
    private final NovaClient nova;
    private final BiConsumer<Boolean,String> check;
    WorldInventorySmokeComfortEffects(ClientGameTestContext context,TestSingleplayerContext world,NovaClient nova,BiConsumer<Boolean,String> check){this.context=context;this.world=world;this.nova=nova;this.check=check;}
    private dev.unknownnova.core.ModuleDefinition definition(){return nova.registry().definitions().stream().filter(v->v.id().equals("camera-comfort")).findFirst().orElseThrow();}
    @SuppressWarnings("unchecked") private void setting(String key,boolean value){((Setting<Boolean>)definition().settings().stream().filter(v->v.id().equals(key)).findFirst().orElseThrow()).set(value);}
    private void set(int i,boolean value){context.runOnClient(client->setting(KEYS.get(i),value));context.waitTicks(2);}
    private long hidden(int i){return context.computeOnClient(client->nova.viewFeatures().effectSuppressed(i));}
    private long delegated(int i){return context.computeOnClient(client->nova.viewFeatures().effectDelegated(i));}
    private void exercise(int i){
        long before=delegated(i);context.waitFor(client->nova.viewFeatures().effectDelegated(i)>before);
        check.accept(hidden(i)==0,"render effect retains default Vanilla behavior in actual condition: "+KEYS.get(i));
        long[] peers=context.computeOnClient(client->{long[] v=new long[6];for(int n=0;n<6;n++)v[n]=nova.viewFeatures().effectSuppressed(n);return v;});
        set(i,true);long selected=hidden(i);context.waitFor(client->nova.viewFeatures().effectSuppressed(i)>selected);
        context.runOnClient(client->{for(int n=0;n<6;n++)if(n!=i)check.accept(nova.viewFeatures().effectSuppressed(n)==peers[n],"effect selector never suppresses peer "+KEYS.get(n)+" while selecting "+KEYS.get(i));});
        set(i,false);long stopped=hidden(i),resume=delegated(i);context.waitFor(client->nova.viewFeatures().effectDelegated(i)>resume);context.waitTicks(2);
        check.accept(hidden(i)==stopped,"unselected ordinary render effect delegates without latching: "+KEYS.get(i));
    }
    private void pop(){
        context.runOnClient(client->check.accept(client.player.isAlive() && !client.isPaused() && client.gui.screen()==null,"totem fixture requires living unpaused world before waiting for server cooldown"));
        int serverTick=world.getServer().computeOnServer(server->server.getTickCount());
        for(int i=0;i<200 && world.getServer().computeOnServer(server->server.getTickCount())-serverTick<22;i++)context.waitTick();
        check.accept(world.getServer().computeOnServer(server->server.getTickCount())-serverTick>=22,"totem fixture observes22 actual server ticks of ordinary damage cooldown, not client render ticks");
        world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.removeAllEffects();p.setAbsorptionAmount(0);p.setHealth(20);p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.TOTEM_OF_UNDYING));p.inventoryMenu.broadcastChanges();});
        context.waitFor(client->client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING));
        world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();check.accept(!p.getAbilities().invulnerable && !p.isSpectator(),"actual server survival fixture is damageable before lethal pop");boolean damaged=p.hurtServer(server.overworld(),p.damageSources().generic(),1000);System.out.println("NOVA_COMFORT_TOTEM_FIXTURE: accepted="+damaged+" health="+p.getHealth()+" offhand="+p.getOffhandItem()+" serverTick="+server.getTickCount()+" playerTick="+p.tickCount);check.accept(p.isAlive() && p.getOffhandItem().isEmpty(),"actual authoritative lethal damage consumes totem and saves player regardless of render switch");});
        context.waitFor(client->client.player.getOffhandItem().isEmpty() && client.player.isAlive());
    }
    void run(){
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());var saved=dev.unknownnova.core.profiles.ProfileCodec.decode(profile);
        boolean enabled=context.computeOnClient(client->nova.registry().state("camera-comfort")==ModuleRegistry.State.ENABLED);
        var originalPosition=context.computeOnClient(client->client.player.position());
        float[] originalAngles=context.computeOnClient(client->new float[]{client.player.getYRot(),client.player.getXRot()});
        boolean[] originalFlight=world.getServer().computeOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();return new boolean[]{p.getAbilities().mayfly,p.getAbilities().flying};});
        var arena=new LinkedHashMap<net.minecraft.core.BlockPos,net.minecraft.world.level.block.state.BlockState>();
        world.getServer().runOnServer(server->{for(int x=199;x<=203;x++)for(int y=200;y<=204;y++)for(int z=199;z<=203;z++){var pos=new net.minecraft.core.BlockPos(x,y,z);arena.put(pos,server.overworld().getBlockState(pos));}});
        var perspective=context.computeOnClient(client->client.options.getCameraType());var mode=context.computeOnClient(client->client.gameMode.getPlayerMode());
        double screenScale=context.computeOnClient(client->client.options.screenEffectScale().get());
        var originalOptions=context.computeOnClient(client->List.of(client.options.fov().get(),client.options.bobView().get(),client.options.damageTiltStrength().get(),client.options.sensitivity().get()));
        var effects=world.getServer().computeOnServer(server->server.getPlayerList().getPlayers().getFirst().getActiveEffects().stream().map(MobEffectInstance::new).toList());int effectAt=world.getServer().computeOnServer(server->server.getPlayerList().getPlayers().getFirst().tickCount);
        var weather=world.getServer().computeOnServer(server->server.overworld().isThundering()?"thunder":server.overworld().isRaining()?"rain":"clear");
        float[] physiology=world.getServer().computeOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();return new float[]{p.getHealth(),p.getAbsorptionAmount(),p.getFoodData().getFoodLevel(),p.getFoodData().getSaturationLevel()};});
        int slot=context.computeOnClient(client->client.player.getInventory().getSelectedSlot());
        var held=world.getServer().computeOnServer(server->server.getPlayerList().getPlayers().getFirst().getInventory().getItem(slot).copy());var off=world.getServer().computeOnServer(server->server.getPlayerList().getPlayers().getFirst().getOffhandItem().copy());
        var automation=context.computeOnClient(client->List.of("auto-totem","auto-replenish").stream().filter(id->nova.registry().state(id)==ModuleRegistry.State.ENABLED).toList());
        String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        try{
            context.setScreen(()->null);context.runOnClient(client->{for(String id:automation)nova.registry().disable(id);nova.registry().disable("camera-comfort");for(var option:definition().settings())option.reset();client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);});
            world.getServer().runCommand("fill 199 200 199 203 200 203 minecraft:stone");world.getServer().runCommand("fill 199 201 199 203 204 203 minecraft:air");
            world.getServer().runCommand("tp @a 201.5 201 201.5 0 0");context.waitFor(client->client.player.position().distanceToSqr(new net.minecraft.world.phys.Vec3(201.5,201,201.5))<.01);
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.resetFallDistance();p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);});context.runOnClient(client->{client.player.resetFallDistance();client.player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);});
            int attempts=context.computeOnClient(client->nova.inventoryFeatures().attempts());world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().removeAllEffects());
            context.runOnClient(client->nova.registry().enable("camera-comfort"));context.waitTicks(2);
            // 1. Actual Nausea; prove HUD overlay AND positive-strength world warp separately.
            world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().addEffect(new MobEffectInstance(MobEffects.NAUSEA,1200,0,false,true,true)));context.waitFor(client->client.player.hasEffect(MobEffects.NAUSEA));context.waitTicks(100);
            context.runOnClient(client->client.options.screenEffectScale().set(0d));long overlay=context.computeOnClient(client->nova.viewFeatures().nauseaOverlay(false));context.waitFor(client->nova.viewFeatures().nauseaOverlay(false)>overlay);
            set(0,true);long overlayHidden=context.computeOnClient(client->nova.viewFeatures().nauseaOverlay(true));context.waitFor(client->nova.viewFeatures().nauseaOverlay(true)>overlayHidden);
            context.runOnClient(client->client.options.screenEffectScale().set(1d));long warpHidden=context.computeOnClient(client->nova.viewFeatures().nauseaWarp(true));context.waitFor(client->nova.viewFeatures().nauseaWarp(true)>warpHidden);
            set(0,false);long warp=context.computeOnClient(client->nova.viewFeatures().nauseaWarp(false));context.waitFor(client->nova.viewFeatures().nauseaWarp(false)>warp);
            context.runOnClient(client->client.options.screenEffectScale().set(0d));final long resumed=context.computeOnClient(client->nova.viewFeatures().nauseaOverlay(false));context.waitFor(client->nova.viewFeatures().nauseaOverlay(false)>resumed);
            context.runOnClient(client->{check.accept(client.player.hasEffect(MobEffects.NAUSEA),"both nausea draw suppressions retain actual received Nausea effect");check.accept(nova.viewFeatures().nauseaOverlay(true)>0&&nova.viewFeatures().nauseaWarp(true)>0,"actual separate nausea overlay and positive warp callbacks both suppressed and resumed");client.options.screenEffectScale().set(screenScale);});world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().removeEffect(MobEffects.NAUSEA));
            // 2. Actual server pop packets, never a manually triggered successful activation bridge.
            world.getServer().runCommand("gamemode creative @a");context.waitFor(client->client.gameMode.getPlayerMode()==net.minecraft.world.level.GameType.CREATIVE);world.getServer().runCommand("gamemode survival @a");context.waitFor(client->client.gameMode.getPlayerMode()==net.minecraft.world.level.GameType.SURVIVAL);world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setItem(slot,new ItemStack(Items.STICK));p.inventoryMenu.broadcastChanges();});
            long totem=delegated(1);pop();context.waitFor(client->nova.viewFeatures().effectDelegated(1)>totem);check.accept(hidden(1)==0,"totem activation animation remains Vanilla by default");set(1,true);long hidden=hidden(1);pop();context.waitFor(client->nova.viewFeatures().effectSuppressed(1)>hidden);set(1,false);long returnTotem=delegated(1);pop();context.waitFor(client->nova.viewFeatures().effectDelegated(1)>returnTotem);
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.removeAllEffects();p.setHealth(20);p.setAbsorptionAmount(0);});
            // 3. Received rain intensity; no server/weather-level/particle/sound edits by module.
            world.getServer().runCommand("weather rain");context.waitFor(client->client.level.getRainLevel(1f)>0);exercise(2);
            check.accept(world.getServer().computeOnServer(server->server.overworld().isRaining()),"precipitation renderer filter leaves authoritative rain active");
            // 4/5. Ordinary fog-environment applicability, with each real effect isolated.
            world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().addEffect(new MobEffectInstance(MobEffects.BLINDNESS,1200,0,false,true,true)));context.waitFor(client->client.player.hasEffect(MobEffects.BLINDNESS));exercise(3);
            context.runOnClient(client->check.accept(client.player.hasEffect(MobEffects.BLINDNESS),"blindness-fog selection retains received effect; not lightmap/sky/gameplay immunity"));world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.removeEffect(MobEffects.BLINDNESS);p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,1200,0,false,true,true));});context.waitFor(client->client.player.hasEffect(MobEffects.DARKNESS)&&!client.player.hasEffect(MobEffects.BLINDNESS));exercise(4);
            context.runOnClient(client->check.accept(client.player.hasEffect(MobEffects.DARKNESS),"darkness-fog selection retains received effect and independent lightmap pulsation"));world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().removeEffect(MobEffects.DARKNESS));context.waitFor(client->!client.player.hasEffect(MobEffects.DARKNESS));
            // 6. Actual Vanilla fog buffer flag reads; static original flag is never written.
            exercise(5);set(5,true);long last=hidden(5);context.waitFor(client->nova.viewFeatures().effectSuppressed(5)>last);context.runOnClient(client->nova.registry().disable("camera-comfort"));long stopped=hidden(5),resume=delegated(5);context.waitFor(client->nova.viewFeatures().effectDelegated(5)>resume);context.waitTicks(2);check.accept(hidden(5)==stopped,"disable immediately delegates ordinary fog buffer without sticky global fog flag");
            context.runOnClient(client->{check.accept(originalOptions.equals(List.of(client.options.fov().get(),client.options.bobView().get(),client.options.damageTiltStrength().get(),client.options.sensitivity().get()))&&client.options.screenEffectScale().get()==screenScale,"all render controls preserve saved options; temporary fixture-only nausea scale restored");check.accept(nova.inventoryFeatures().attempts()==attempts&&client.player.getInventory().getSelectedSlot()==slot&&client.player.inventoryMenu.getCarried().isEmpty(),"render filters never spend inventory automation budget or alter slot/cursor");check.accept(clipboard.equals(client.keyboardHandler.getClipboard()),"render effect controls never export data");});
            System.out.println("UNKNOWN_NOVA_COMFORT_EFFECT_WORLD_PASS: actual separate nausea HUD/positive-warp callbacks, three real server-confirmed lethal totem pops, received rain, separate received blindness/darkness fog applicability and ordinary Vanilla fog-buffer selection/reversal/disable; underlying gameplay/effects/weather/options/inventory remain, temporary fixture setup restored; software extraction not pixels/physical/external server/full NoRender parity");
        }catch(RuntimeException|Error failure){failure.printStackTrace();throw failure;}finally{
            context.setScreen(()->null);context.runOnClient(client->{nova.registry().disable("camera-comfort");for(var option:definition().settings())setting(option.id(),Boolean.parseBoolean(saved.get("setting.camera-comfort."+option.id()).substring(2)));client.options.setCameraType(perspective);client.options.screenEffectScale().set(screenScale);check.accept(Arrays.equals(profile,nova.profileFeatures().snapshot()),"render effect fixture restores exact owned comfort profile");if(enabled)nova.registry().enable("camera-comfort");});
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setItem(slot,held.copy());p.setItemSlot(EquipmentSlot.OFFHAND,off.copy());p.removeAllEffects();for(var original:effects){int duration=original.isInfiniteDuration()?-1:original.getDuration()-Math.max(0,p.tickCount-effectAt);if(original.isInfiniteDuration()||duration>0){var restore=new MobEffectInstance(original);((dev.unknownnova.fabric.mixin.FullbrightEffectAccessor)(Object)restore).nova$duration(duration);p.addEffect(restore);}}p.setHealth(physiology[0]);p.setAbsorptionAmount(physiology[1]);p.getFoodData().setFoodLevel((int)physiology[2]);p.getFoodData().setSaturation(physiology[3]);p.inventoryMenu.broadcastChanges();});world.getServer().runCommand("gamemode "+mode.getName()+" @a");world.getServer().runCommand("weather "+weather);world.getServer().runCommand("tp @a "+originalPosition.x+" "+originalPosition.y+" "+originalPosition.z+" "+originalAngles[0]+" "+originalAngles[1]);world.getServer().runOnServer(server->{for(var entry:arena.entrySet())server.overworld().setBlockAndUpdate(entry.getKey(),entry.getValue());var p=server.getPlayerList().getPlayers().getFirst();p.resetFallDistance();p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);p.getAbilities().mayfly=originalFlight[0];p.getAbilities().flying=originalFlight[1];p.onUpdateAbilities();});context.waitTicks(3);context.runOnClient(client->{for(String id:automation)nova.registry().enable(id);});
        }
    }
}
