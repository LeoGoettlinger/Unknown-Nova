package dev.unknownnova.fabric;

import dev.unknownnova.core.Setting;
import dev.unknownnova.core.ModuleRegistry;
import java.util.*;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;

/** Received content and ordinary HUD extraction, no forged render state/direct successful
 * hide bridge/forced module ticking. Spyglass hold is synthetic Vanilla input, not physical. */
final class WorldInventorySmokePrivacyDetails {
    private static final List<String> KEYS=List.of("crosshair","potion-icons","vignette","spyglass-overlay","titles-only","held-item-name");
    private final ClientGameTestContext context;
    private final TestSingleplayerContext world;
    private final NovaClient nova;
    private final BiConsumer<Boolean,String> check;
    WorldInventorySmokePrivacyDetails(ClientGameTestContext context,TestSingleplayerContext world,NovaClient nova,BiConsumer<Boolean,String> check){this.context=context;this.world=world;this.nova=nova;this.check=check;}
    private dev.unknownnova.core.ModuleDefinition definition(){return nova.registry().definitions().stream().filter(v->v.id().equals("hud-privacy")).findFirst().orElseThrow();}
    @SuppressWarnings("unchecked") private void setting(String key,boolean value){((Setting<Boolean>)definition().settings().stream().filter(v->v.id().equals(key)).findFirst().orElseThrow()).set(value);}
    private void set(int i,boolean value){context.runOnClient(client->setting(KEYS.get(i),value));context.waitTicks(2);}
    private long hidden(int i){return context.computeOnClient(client->nova.visualFeatures().detailSuppressed(i));}
    private long delegated(int i){return context.computeOnClient(client->nova.visualFeatures().detailDelegated(i));}
    private void exercise(int i){
        long before=delegated(i);context.waitFor(client->nova.visualFeatures().detailDelegated(i)>before);
        check.accept(hidden(i)==0,"new detail remains Vanilla by default in ordinary HUD extraction: "+KEYS.get(i));
        long[] peers=context.computeOnClient(client->{long[] v=new long[6];for(int n=0;n<6;n++)v[n]=nova.visualFeatures().detailSuppressed(n);return v;});
        set(i,true);long selected=hidden(i);context.waitFor(client->nova.visualFeatures().detailSuppressed(i)>selected);
        context.runOnClient(client->{for(int n=0;n<6;n++)if(n!=i)check.accept(nova.visualFeatures().detailSuppressed(n)==peers[n],"detail selector never suppresses peer "+KEYS.get(n)+" while selecting "+KEYS.get(i));});
        set(i,false);long stopped=hidden(i),resume=delegated(i);context.waitFor(client->nova.visualFeatures().detailDelegated(i)>resume);context.waitTicks(2);
        check.accept(hidden(i)==stopped,"unselected ordinary HUD detail delegates without latching suppression: "+KEYS.get(i));
    }
    private void held(ItemStack stack,int slot){world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setItem(slot,stack.copy());p.inventoryMenu.broadcastChanges();});context.waitFor(client->InventoryModules.sameStack(stack,client.player.getMainHandItem()));}
    void run(){
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());var saved=dev.unknownnova.core.profiles.ProfileCodec.decode(profile);
        boolean enabled=context.computeOnClient(client->nova.registry().state("hud-privacy")==ModuleRegistry.State.ENABLED);
        var perspective=context.computeOnClient(client->client.options.getCameraType());float[] angles=context.computeOnClient(client->new float[]{client.player.getYRot(),client.player.getXRot()});
        int slot=context.computeOnClient(client->client.player.getInventory().getSelectedSlot()),actions=context.computeOnClient(client->nova.inventoryFeatures().attempts());
        var original=world.getServer().computeOnServer(server->server.getPlayerList().getPlayers().getFirst().getInventory().getItem(slot).copy());var off=context.computeOnClient(client->client.player.getOffhandItem().copy());
        var speed=world.getServer().computeOnServer(server->{var e=server.getPlayerList().getPlayers().getFirst().getEffect(MobEffects.SPEED);return e==null?null:new MobEffectInstance(e);});
        var savedOptions=context.computeOnClient(client->List.of(client.options.fov().get(),client.options.bobView().get(),client.options.screenEffectScale().get(),client.options.sensitivity().get()));String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        int effectAt=world.getServer().computeOnServer(server->server.getPlayerList().getPlayers().getFirst().tickCount);
        try{
            context.setScreen(()->null);context.runOnClient(client->{nova.registry().disable("hud-privacy");for(var option:definition().settings())setting(option.id(),false);client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);client.player.setXRot(-80);client.player.xRotO=-80;});
            context.runOnClient(client->check.accept(!client.gui.hud.isHidden(),"detail fixture begins with actual Vanilla F1 HUD visible"));context.runOnClient(client->nova.registry().enable("hud-privacy"));context.waitTicks(2);
            // 1. Ordinary crosshair, independent from hotbar/chat/Nova wrappers and saved F1 state.
            exercise(0);
            context.runOnClient(client->check.accept(!client.gui.hud.isHidden(),"crosshair-only filter never toggles Vanilla F1 state"));
            // 2. Real server effect with visible icons remains active and counted down underneath hiding.
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.removeEffect(MobEffects.SPEED);p.addEffect(new MobEffectInstance(MobEffects.SPEED,1200,0,false,true,true));});
            context.waitFor(client->client.player.hasEffect(MobEffects.SPEED)&&client.player.getEffect(MobEffects.SPEED).showIcon());exercise(1);
            context.runOnClient(client->check.accept(client.player.hasEffect(MobEffects.SPEED)&&client.player.getEffect(MobEffects.SPEED).showIcon(),"potion icon filter preserves actual received effect and its showIcon flag"));
            // 3. Vanilla vignette path, not replacement lighting/fog, world border or pixel proof.
            exercise(2);
            // 4. Titles only: actionbar/message outer layer still delegates independently.
            world.getServer().runCommand("title @a times 0 200 0");world.getServer().runCommand("title @a subtitle {\"text\":\"Nova detail subtitle\"}");world.getServer().runCommand("title @a title {\"text\":\"Nova detail title\"}");world.getServer().runCommand("title @a actionbar {\"text\":\"Nova detail actionbar remains\"}");exercise(4);
            set(4,true);long messages=context.computeOnClient(client->nova.visualFeatures().delegated(VisualModules.Surface.MESSAGES));context.waitFor(client->nova.visualFeatures().delegated(VisualModules.Surface.MESSAGES)>messages);check.accept(hidden(4)>0,"title-only suppression coexists with ordinary delegated message/actionbar layers");set(4,false);
            // 5. Received held-item change starts Vanilla tooltip presentation; hotbar remains delegated.
            held(new ItemStack(Items.DIAMOND_PICKAXE),slot);exercise(5);set(5,true);long hotbar=context.computeOnClient(client->nova.visualFeatures().delegated(VisualModules.Surface.HOTBAR));context.waitFor(client->nova.visualFeatures().delegated(VisualModules.Surface.HOTBAR)>hotbar);check.accept(hidden(5)>0,"held-name-only filter leaves ordinary hotbar layer delegation intact");set(5,false);
            // 6. Real received spyglass + normal held-use path; no forged scoping flag.
            held(new ItemStack(Items.SPYGLASS),slot);context.getInput().holdKey(options->options.keyUse);context.waitFor(client->client.player.isScoping());exercise(3);
            context.runOnClient(client->check.accept(client.player.isScoping()&&client.player.isUsingItem()&&client.player.getUseItem().is(Items.SPYGLASS),"scope border filter never cancels actual Vanilla spyglass use/scoping"));context.getInput().releaseKey(options->options.keyUse);context.waitFor(client->!client.player.isScoping());
            // Original broad settings remain a stronger independent outer gate, not overwritten by details.
            context.runOnClient(client->setting("messages",true));context.waitTicks(2);long broad=context.computeOnClient(client->nova.visualFeatures().suppressed(VisualModules.Surface.MESSAGES));context.waitFor(client->nova.visualFeatures().suppressed(VisualModules.Surface.MESSAGES)>broad);context.runOnClient(client->setting("messages",false));context.waitTicks(2);
            // Disable must delegate an actual still-active crosshair callback immediately.
            set(0,true);long last=hidden(0);context.waitFor(client->nova.visualFeatures().detailSuppressed(0)>last);context.runOnClient(client->nova.registry().disable("hud-privacy"));long stopped=hidden(0),resume=delegated(0);context.waitFor(client->nova.visualFeatures().detailDelegated(0)>resume);context.waitTicks(2);check.accept(hidden(0)==stopped,"disable immediately delegates actual crosshair without sticky hiding");
            held(original,slot);context.runOnClient(client->{check.accept(savedOptions.equals(List.of(client.options.fov().get(),client.options.bobView().get(),client.options.screenEffectScale().get(),client.options.sensitivity().get()))&&!client.gui.hud.isHidden(),"all six details leave saved FOV/bob/effect/sensitivity and F1 state unchanged");check.accept(nova.inventoryFeatures().attempts()==actions&&client.player.getInventory().getSelectedSlot()==slot&&InventoryModules.sameStack(original,client.player.getMainHandItem())&&InventoryModules.sameStack(off,client.player.getOffhandItem())&&client.player.inventoryMenu.getCarried().isEmpty(),"HUD-only details never spend inventory action budget or move held/offhand/selected slot/cursor");check.accept(clipboard.equals(client.keyboardHandler.getClipboard()),"HUD detail selectors never export content or identities");});
            System.out.println("UNKNOWN_NOVA_PRIVACY_DETAIL_WORLD_PASS: six independent ordinary crosshair/effects/vignette/spyglass/title/item-name hooks with actual received effect/title/equipment and synthetic Vanilla scope use, default/reversal/peer isolation/outer-group coexistence/disable, no effect/item/scoping/F1/options/inventory writes by filters; software extraction, not physical/GPU pixels/anonymity/external server/full NoRender parity");
        }catch(RuntimeException|Error failure){failure.printStackTrace();throw failure;}finally{
            context.getInput().releaseKey(options->options.keyUse);context.setScreen(()->null);context.runOnClient(client->{nova.registry().disable("hud-privacy");for(var option:definition().settings())setting(option.id(),Boolean.parseBoolean(saved.get("setting.hud-privacy."+option.id()).substring(2)));client.options.setCameraType(perspective);client.player.setYRot(angles[0]);client.player.yRotO=angles[0];client.player.setXRot(angles[1]);client.player.xRotO=angles[1];check.accept(Arrays.equals(profile,nova.profileFeatures().snapshot()),"detail fixture restores exact owned privacy settings/profile");if(enabled)nova.registry().enable("hud-privacy");});
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setItem(slot,original.copy());p.removeEffect(MobEffects.SPEED);if(speed!=null){int duration=speed.isInfiniteDuration()?-1:speed.getDuration()-Math.max(0,p.tickCount-effectAt);if(speed.isInfiniteDuration()||duration>0)p.addEffect(new MobEffectInstance(MobEffects.SPEED,duration,speed.getAmplifier(),speed.isAmbient(),speed.isVisible(),speed.showIcon()));}p.inventoryMenu.broadcastChanges();});world.getServer().runCommand("title @a clear");context.waitTicks(3);
        }
    }
}
