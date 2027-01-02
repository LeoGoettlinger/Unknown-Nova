package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import java.util.*;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.LightLayer;

/** Disposable actual production ticks, container actions and authoritative server assertions.
 * Server commands/item writes only arrange fixtures; never substitute for the module's actions.
 */
final class WorldInventorySmokeParity {
    private final ClientGameTestContext context;
    private final TestSingleplayerContext world;
    private final NovaClient nova;
    private final BiConsumer<Boolean,String> check;
    WorldInventorySmokeParity(ClientGameTestContext context,TestSingleplayerContext world,NovaClient nova,BiConsumer<Boolean,String> check){this.context=context;this.world=world;this.nova=nova;this.check=check;}
    @SuppressWarnings("unchecked") private <T> void setting(String module,String id,T value){((Setting<T>)nova.registry().definitions().stream().filter(d->d.id().equals(module)).findFirst().orElseThrow().settings().stream().filter(s->s.id().equals(id)).findFirst().orElseThrow()).set(value);}
    private void set(String m,String id,Object v){context.runOnClient(client->setting(m,id,v));}
    private void enable(String id){context.runOnClient(client->nova.registry().enable(id));}
    private void disable(String id){context.runOnClient(client->{if(nova.registry().state(id)==ModuleRegistry.State.ENABLED)nova.registry().disable(id);});}
    void run(){
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());var values=dev.unknownnova.core.profiles.ProfileCodec.decode(profile);
        var states=context.computeOnClient(client->{var out=new ArrayList<String>();for(var d:nova.registry().definitions())if(nova.registry().state(d.id())==ModuleRegistry.State.ENABLED){out.add(d.id());nova.registry().disable(d.id());}return out;});
        var mode=context.computeOnClient(client->client.gameMode.getPlayerMode());int selected=context.computeOnClient(client->client.player.getInventory().getSelectedSlot());
        var savedEffects=new ArrayList<MobEffectInstance>();float[] health=new float[2];
        var saved=new ArrayList<ItemStack>();var offhand=new ItemStack[1];var night=new MobEffectInstance[1];
        world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();for(int i=0;i<36;i++){saved.add(p.getInventory().getItem(i).copy());p.getInventory().setItem(i,ItemStack.EMPTY);}offhand[0]=p.getOffhandItem().copy();health[0]=p.getHealth();health[1]=p.getAbsorptionAmount();for(var effect:p.getActiveEffects())savedEffects.add(new MobEffectInstance(effect));var e=p.getEffect(MobEffects.NIGHT_VISION);night[0]=e==null?null:new MobEffectInstance(e);p.removeEffect(MobEffects.NIGHT_VISION);p.inventoryMenu.broadcastChanges();});
        world.getServer().runCommand("gamemode survival @a");context.setScreen(()->null);context.waitFor(client->!client.player.isCreative());
        try{totems();fullbright();}
        finally{
            disable("auto-totem");disable("fullbright");context.setScreen(()->null);
            world.getServer().runCommand("gamemode "+mode.getName()+" @a");world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();for(int i=0;i<36;i++)p.getInventory().setItem(i,saved.get(i));p.setItemSlot(EquipmentSlot.OFFHAND,offhand[0]);p.removeAllEffects();for(var effect:savedEffects)p.addEffect(new MobEffectInstance(effect));p.setHealth(health[0]);p.setAbsorptionAmount(health[1]);p.inventoryMenu.broadcastChanges();});
            context.runOnClient(client->{client.player.getInventory().setSelectedSlot(selected);for(var d:nova.registry().definitions())if(d.id().equals("fullbright")||d.id().equals("auto-totem"))for(var s:d.settings()){String v=values.get("setting."+d.id()+"."+s.id()).substring(2);if(s.value() instanceof Boolean)setting(d.id(),s.id(),Boolean.parseBoolean(v));else if(s.value() instanceof Integer)setting(d.id(),s.id(),Integer.parseInt(v));else setting(d.id(),s.id(),Double.parseDouble(v));}check.accept(Arrays.equals(profile,nova.profileFeatures().snapshot()),"totem/fullbright exact profile restoration");for(String id:states)nova.registry().enable(id);});context.waitTicks(3);
        }
    }
    private void command(String text){world.getServer().runCommand(text);}
    private void arm(){command("item replace entity @a weapon.offhand with minecraft:totem_of_undying");context.waitFor(client->client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)&&nova.inventoryFeatures().totemSequence().armed());}
    private boolean serverItems(){return world.getServer().computeOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();return p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)&&p.getInventory().getItem(4).is(Items.TOTEM_OF_UNDYING);});}
    private void totems(){
        var sequence=nova.inventoryFeatures().totemSequence();
        command("item replace entity @a inventory.0 with minecraft:totem_of_undying");command("item replace entity @a inventory.1 with minecraft:totem_of_undying");command("item replace entity @a hotbar.4 with minecraft:iron_sword");command("item replace entity @a weapon.offhand with minecraft:shield");
        context.waitFor(client->client.player.getOffhandItem().is(Items.SHIELD)&&client.player.getInventory().getItem(9).is(Items.TOTEM_OF_UNDYING)&&client.player.getInventory().getItem(10).is(Items.TOTEM_OF_UNDYING));
        set("auto-totem","mode",1);set("auto-totem","reaction-delay",4);set("auto-totem","close-delay",3);enable("auto-totem");context.waitTicks(8);
        check.accept(context.computeOnClient(client->client.gui.screen()==null&&!sequence.armed()),"Donut mode never arms by guessing a pop or replacing the initial shield");
        arm();set("auto-totem","hotbar-refill",true);set("auto-totem","hotbar-slot",5);command("item replace entity @a weapon.offhand with minecraft:shield");context.waitFor(client->client.player.getOffhandItem().is(Items.SHIELD));
        context.waitFor(client->client.gui.screen() instanceof InventoryScreen&&sequence.ownsInventory());context.waitFor(client->client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)&&client.player.getInventory().getItem(4).is(Items.TOTEM_OF_UNDYING));
        // Container SWAP predicts the client immediately. Allow the real server thread to
        // process both packets before asserting; never equate prediction with acceptance.
        for(int tick=0;tick<80&&!serverItems();tick++)context.waitTick();
        check.accept(serverItems(),"inventory sequence sends both actual offhand/reserve SWAPs to server");
        check.accept(world.getServer().computeOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();return p.getInventory().getItem(9).is(Items.SHIELD)&&p.getInventory().getItem(10).is(Items.IRON_SWORD);}),"both displaced items conserved in actual source slots");
        context.waitFor(client->client.gui.screen()==null&&!sequence.ownsInventory());
        command("item replace entity @a inventory.0 with minecraft:totem_of_undying");command("item replace entity @a weapon.offhand with minecraft:shield");context.runOnClient(client->{client.gui.setScreen(new InventoryScreen(client.player));client.player.inventoryMenu.setCarried(new ItemStack(Items.STICK));});context.waitTicks(10);
        check.accept(world.getServer().computeOnServer(server->server.getPlayerList().getPlayers().getFirst().getOffhandItem().is(Items.SHIELD)),"carried cursor blocks inventory sequence without touching server items");context.runOnClient(client->client.player.inventoryMenu.setCarried(ItemStack.EMPTY));context.waitFor(client->client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING));context.waitTicks(12);
        check.accept(context.computeOnClient(client->client.gui.screen() instanceof InventoryScreen&&!sequence.ownsInventory()),"user-opened inventory is never closed by finish");context.setScreen(()->null);disable("auto-totem");
        set("auto-totem","mode",2);set("auto-totem","swap-delay",2);set("auto-totem","switch-back-delay",4);set("auto-totem","hotbar-refill",false);
        command("item replace entity @a hotbar.2 with minecraft:totem_of_undying");command("item replace entity @a hotbar.0 with minecraft:blaze_rod");context.runOnClient(client->client.player.getInventory().setSelectedSlot(0));enable("auto-totem");arm();command("item replace entity @a weapon.offhand with minecraft:shield");
        context.waitFor(client->client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)&&client.player.getInventory().getItem(2).is(Items.SHIELD));context.waitFor(client->client.player.getInventory().getSelectedSlot()==0&&!sequence.ownsInventory());
        check.accept(world.getServer().computeOnServer(server->server.getPlayerList().getPlayers().getFirst().getOffhandItem().is(Items.TOTEM_OF_UNDYING)),"hotbar mode uses authoritative Vanilla swap-hands action");
        int attempts=context.computeOnClient(client->nova.inventoryFeatures().attempts());context.waitTicks(15);check.accept(context.computeOnClient(client->nova.inventoryFeatures().attempts())==attempts,"confirmation window prevents a duplicate swap-back");
        command("item replace entity @a hotbar.4 with minecraft:air");command("item replace entity @a hotbar.2 with minecraft:totem_of_undying");context.waitFor(client->client.player.getInventory().getItem(2).is(Items.TOTEM_OF_UNDYING));
        check.accept(world.getServer().computeOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.setHealth(20);p.hurtServer(server.overworld(),p.damageSources().generic(),40);return p.isAlive()&&p.getOffhandItem().isEmpty();}),"actual lethal damage consumes the offhand totem and saves the player");
        context.waitFor(client->client.player.isAlive()&&client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)&&client.player.getInventory().getItem(2).isEmpty());context.waitFor(client->!sequence.ownsInventory());
        check.accept(world.getServer().computeOnServer(server->server.getPlayerList().getPlayers().getFirst().getOffhandItem().is(Items.TOTEM_OF_UNDYING)),"normal production ticks refill after a real server-confirmed totem pop");
        command("item replace entity @a hotbar.2 with minecraft:totem_of_undying");command("item replace entity @a weapon.offhand with minecraft:shield");context.waitFor(client->sequence.state().equals("HOTBAR_RETURN"));context.runOnClient(client->client.player.getInventory().setSelectedSlot(7));context.waitTicks(8);
        check.accept(context.computeOnClient(client->client.player.getInventory().getSelectedSlot()==7&&!sequence.ownsInventory()),"manual slot supersedes pending return lease");disable("auto-totem");check.accept(!context.computeOnClient(client->sequence.ownsInventory()),"disable clears donor inventory ownership");
        System.out.println("UNKNOWN_NOVA_TOTEM_PARITY_WORLD_PASS: actual production ticking; manual arming, inventory open/two SWAPs/reserve/displaced-item conservation/owned close, user-inventory retention, carried-cursor gate, real lethal-damage totem pop/refill, hotbar swap/confirmation/return/manual selection cancellation, disable cleanup. Fixture commands arrange items only; no external-server/physical-input acceptance.");
    }
    private void fullbright(){
        var gamma=context.computeOnClient(client->client.options.gamma().get());
        var position=context.computeOnClient(client->client.player.blockPosition());int block=context.computeOnClient(client->client.level.getBrightness(LightLayer.BLOCK,position)),sky=context.computeOnClient(client->client.level.getBrightness(LightLayer.SKY,position));
        set("fullbright","mode",0);set("fullbright","gamma",1000d);enable("fullbright");context.waitTicks(2);
        check.accept(context.computeOnClient(client->NovaRendering.gamma(.5f))==1000f,"Donut full gamma available without editing saved brightness");
        set("fullbright","mode",3);set("fullbright","brightness",3);context.waitTicks(1);float first=context.computeOnClient(client->NovaRendering.gamma(.1f));context.waitTicks(35);float last=context.computeOnClient(client->NovaRendering.gamma(.1f));check.accept(first<3&&last==3,"LiquidBounce upward ramp reaches exact configured bound");
        set("fullbright","mode",2);set("fullbright","minimum-light-level",15);set("fullbright","light-type",0);long reads=context.computeOnClient(client->nova.visualFeatures().lightReads());context.waitTicks(3);context.waitFor(client->nova.visualFeatures().lightReads()>reads);
        check.accept(context.computeOnClient(client->NovaRendering.luminance(LightLayer.BLOCK,0)==15&&NovaRendering.luminance(LightLayer.SKY,0)==0&&NovaRendering.gamma(.5f)==.5f),"block Luminance floor does not activate Gamma or alter other channel");set("fullbright","light-type",1);context.waitTicks(2);check.accept(context.computeOnClient(client->NovaRendering.luminance(LightLayer.SKY,0)==15&&NovaRendering.luminance(LightLayer.BLOCK,0)==0),"sky Luminance independently selected");
        check.accept(context.computeOnClient(client->client.level.getBrightness(LightLayer.BLOCK,position)==block&&client.level.getBrightness(LightLayer.SKY,position)==sky&&client.options.gamma().get().equals(gamma)),"render modes preserve stored world light and exact option");disable("fullbright");
        world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,200,2,true,false)));
        context.waitFor(client->client.player.hasEffect(MobEffects.NIGHT_VISION)&&client.player.getEffect(MobEffects.NIGHT_VISION).getAmplifier()==2);set("fullbright","mode",1);enable("fullbright");context.waitFor(client->client.player.getEffect(MobEffects.NIGHT_VISION).getDuration()>=419);
        check.accept(world.getServer().computeOnServer(server->server.getPlayerList().getPlayers().getFirst().getEffect(MobEffects.NIGHT_VISION).getDuration()<=200),"Potion renewal never mutates server effects");disable("fullbright");
        check.accept(context.computeOnClient(client->{var e=client.player.getEffect(MobEffects.NIGHT_VISION);return e!=null&&e.getAmplifier()==2&&e.getDuration()>0&&e.getDuration()<=200&&e.isAmbient()&&!e.isVisible();}),"Potion cleanup preserves aged real effect and attributes");
        world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().removeEffect(MobEffects.NIGHT_VISION));context.waitFor(client->!client.player.hasEffect(MobEffects.NIGHT_VISION));set("fullbright","mode",4);enable("fullbright");context.waitFor(client->client.player.getEffect(MobEffects.NIGHT_VISION)!=null&&client.player.getEffect(MobEffects.NIGHT_VISION).getDuration()>=1336);
        world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,1337,3)));
        context.waitFor(client->client.player.getEffect(MobEffects.NIGHT_VISION).getAmplifier()==3);context.waitTicks(2);disable("fullbright");check.accept(context.computeOnClient(client->client.player.getEffect(MobEffects.NIGHT_VISION)!=null&&client.player.getEffect(MobEffects.NIGHT_VISION).getAmplifier()==3),"same-duration authoritative amplifier replacement is not removed by local lease cleanup");
        System.out.println("UNKNOWN_NOVA_FULLBRIGHT_PARITY_WORLD_PASS: fixed/ramped Gamma, real required Vanilla luminance hook reads and independent sky/block policy, unchanged saved option/stored light, actual420/1337 client Potion modes, authoritative effect isolation, aged real-effect restoration and server replacement retention. No Sodium/GPU pixel equivalence claim.");
    }
}
