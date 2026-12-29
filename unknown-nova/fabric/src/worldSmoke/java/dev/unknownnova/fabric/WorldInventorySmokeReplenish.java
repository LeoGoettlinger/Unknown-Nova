package dev.unknownnova.fabric;

import dev.unknownnova.core.ModuleRegistry;
import dev.unknownnova.core.Setting;
import java.util.Arrays;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Controlled inventory edits are fixture setup, NOT natural break/consumption proof.
 * Only ordinary END_CLIENT_TICK callbacks produce actions, via vanilla accepted SWAPs.
 * Check client receipt AND authoritative server results; never force ticks/cursor/acks. */
final class WorldInventorySmokeReplenish {
    private final ClientGameTestContext context;
    private final TestSingleplayerContext world;
    private final NovaClient nova;
    private final BiConsumer<Boolean,String> check;
    WorldInventorySmokeReplenish(ClientGameTestContext context,TestSingleplayerContext world,NovaClient nova,BiConsumer<Boolean,String> check){this.context=context;this.world=world;this.nova=nova;this.check=check;}
    @SuppressWarnings("unchecked") private <T> void set(String key,T value){context.runOnClient(client->{var d=nova.registry().definitions().stream().filter(v->v.id().equals("auto-replenish")).findFirst().orElseThrow();((Setting<T>)d.settings().stream().filter(v->v.id().equals(key)).findFirst().orElseThrow()).set(value);});}
    private void disable(){context.runOnClient(client->{for(String id:InventoryModules.IDS)nova.registry().disable(id);});}
    private void enable(){context.runOnClient(client->nova.registry().enable("auto-replenish"));context.waitTicks(2);}
    private int attempts(){return context.computeOnClient(client->nova.inventoryFeatures().attempts());}
    private void server(Consumer<ServerPlayer> edit){world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();edit.accept(p);p.inventoryMenu.broadcastChanges();});}
    private void base(){
        disable();context.setScreen(()->null);
        context.runOnClient(client->{var d=nova.registry().definitions().stream().filter(v->v.id().equals("auto-replenish")).findFirst().orElseThrow();for(var s:d.settings())s.reset();client.player.getInventory().setSelectedSlot(0);});
        server(p->{for(int i=0;i<36;i++)p.getInventory().setItem(i,ItemStack.EMPTY);p.getInventory().setItem(0,new ItemStack(Items.BLAZE_ROD));p.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);});
        context.waitFor(client->client.player.getInventory().getItem(9).isEmpty() && client.player.getInventory().getItem(1).isEmpty() && client.player.getOffhandItem().isEmpty());context.waitTicks(2);
        set("delay-ticks",1);
    }
    private void empty(int slot){server(p->{if(slot==40)p.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);else p.getInventory().setItem(slot,ItemStack.EMPTY);});}
    private void settled(){context.waitTicks(4);server(p->check.accept(p.inventoryMenu.getCarried().isEmpty(),"refill union leaves server cursor empty"));}
    void run(){
        byte[] before=context.computeOnClient(client->nova.profileFeatures().snapshot());
        try{
            // 1. Empty offhand templates, unknown-empty denial and priority during Totem warm-up.
            base();set("empty-offhand",true);server(p->{p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.STONE,32));p.getInventory().setItem(9,new ItemStack(Items.STONE,64));});
            context.waitFor(client->client.player.getOffhandItem().getCount()==32);enable();int start=attempts();empty(40);
            context.waitFor(client->client.player.getOffhandItem().getCount()==64);settled();
            check.accept(attempts()==start+1,"empty offhand uses exactly one accepted SWAP");server(p->check.accept(p.getOffhandItem().getCount()==64 && p.getInventory().getItem(9).isEmpty(),"authoritative empty offhand refill conserves all64 remaining items"));
            base();set("empty-offhand",true);server(p->p.getInventory().setItem(9,new ItemStack(Items.STONE,64)));enable();start=attempts();context.waitTicks(6);check.accept(attempts()==start,"unobserved empty offhand cannot infer reserve type");
            base();set("empty-offhand",true);server(p->{p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.STONE,32));p.getInventory().setItem(9,new ItemStack(Items.STONE,64));});context.waitFor(client->client.player.getOffhandItem().getCount()==32);enable();
            context.runOnClient(client->nova.registry().enable("auto-totem"));start=attempts();empty(40);context.waitTicks(4);check.accept(attempts()==start,"enabled Auto Totem owns empty offhand even without an available totem");

            // 2. Worn/unstackable exact components, optional enchant equivalence.
            for(boolean same:new boolean[]{true,false}){
                base();set("empty-hotbar",true);set("unstackable",true);set("same-enchantments",same);
                world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();var ench=server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);var old=new ItemStack(Items.DIAMOND_PICKAXE);old.enchant(ench.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY),2);old.setDamageValue(old.getMaxDamage()-1);p.getInventory().setItem(1,old);p.getInventory().setItem(9,new ItemStack(Items.DIAMOND_PICKAXE));var exact=old.copy();exact.setDamageValue(0);p.getInventory().setItem(10,exact);p.inventoryMenu.broadcastChanges();});
                context.waitFor(client->client.player.getInventory().getItem(1).isDamageableItem());enable();start=attempts();empty(1);context.waitFor(client->!client.player.getInventory().getItem(1).isEmpty());settled();
                final boolean strict=same;server(p->check.accept(p.getInventory().getItem(1).getDamageValue()==0 && p.getInventory().getItem(strict?10:9).isEmpty() && !p.getInventory().getItem(strict?9:10).isEmpty(),"unstackable replacement ignores wear, obeys enchant policy and keeps unused reserve"));check.accept(attempts()==start+1,"unstackable replacement uses one swap, never cursor sequence");
            }
            base();set("empty-hotbar",true);set("unstackable",true);set("same-enchantments",false);
            server(p->{p.getInventory().setItem(1,new ItemStack(Items.DIAMOND_PICKAXE));var named=new ItemStack(Items.DIAMOND_PICKAXE);named.set(DataComponents.CUSTOM_NAME,Component.literal("Do not replace"));p.getInventory().setItem(9,named);});context.waitFor(client->client.player.getInventory().getItem(1).is(Items.DIAMOND_PICKAXE));enable();start=attempts();empty(1);context.waitTicks(6);check.accept(attempts()==start,"ignoring enchantments never ignores custom-name components");

            // 3. Main first, selected source excluded, no hotbar source template ping-pong.
            base();set("empty-hotbar",true);set("search-hotbar",true);
            server(p->{p.getInventory().setItem(1,new ItemStack(Items.STONE,32));p.getInventory().setItem(2,new ItemStack(Items.STONE,64));p.getInventory().setItem(9,new ItemStack(Items.STONE,16));});context.waitFor(client->client.player.getInventory().getItem(1).getCount()==32);enable();start=attempts();empty(1);context.waitFor(client->client.player.getInventory().getItem(1).getCount()==16);settled();
            server(p->check.accept(p.getInventory().getItem(9).isEmpty() && p.getInventory().getItem(2).getCount()==64,"main inventory reserve wins over larger hotbar fallback"));check.accept(attempts()==start+1,"main first has one action");
            disable();server(p->{p.getInventory().setItem(1,new ItemStack(Items.STONE,32));p.getInventory().setItem(2,new ItemStack(Items.STONE,64));});context.waitFor(client->client.player.getInventory().getItem(1).getCount()==32);enable();start=attempts();empty(1);context.waitFor(client->client.player.getInventory().getItem(1).getCount()==64);context.waitTicks(8);settled();
            check.accept(attempts()==start+1,"hotbar fallback does not ping-pong back into former source template");server(p->check.accept(p.getInventory().getItem(1).getCount()==64 && p.getInventory().getItem(2).isEmpty(),"authoritative hotbar fallback conserves remaining64"));
            base();set("empty-hotbar",true);set("search-hotbar",true);server(p->{p.getInventory().setItem(0,new ItemStack(Items.STONE,64));p.getInventory().setItem(1,new ItemStack(Items.STONE,32));});context.waitFor(client->client.player.getInventory().getItem(0).is(Items.STONE));enable();start=attempts();empty(1);context.waitTicks(6);check.accept(attempts()==start,"selected hotbar reserve is never stolen even with fallback enabled");

            // 4. Exclusions cover low targets AND remembered targets; settings ABA discards templates.
            base();set("empty-hotbar",true);set("excluded-items","minecraft:stone");server(p->{p.getInventory().setItem(1,new ItemStack(Items.STONE,4));p.getInventory().setItem(9,new ItemStack(Items.STONE,64));});context.waitFor(client->client.player.getInventory().getItem(1).getCount()==4);enable();start=attempts();context.waitTicks(6);empty(1);context.waitTicks(6);check.accept(attempts()==start,"excluded item neither refills low stack nor becomes empty template");
            base();set("empty-hotbar",true);set("delay-ticks",10);server(p->{p.getInventory().setItem(1,new ItemStack(Items.STONE,32));p.getInventory().setItem(9,new ItemStack(Items.STONE,64));});context.waitFor(client->client.player.getInventory().getItem(1).getCount()==32);enable();start=attempts();empty(1);
            // runOnServer/broadcast is not a client receipt barrier. Do not clear
            // templates while the old32 stack is still visible and can be relearned.
            context.waitFor(client->client.player.getInventory().getItem(1).isEmpty());context.waitTicks(1);
            check.accept(attempts()==start,"ABA fixture observes authoritative empty target during pending warm-up");
            context.runOnClient(client->{var d=nova.registry().definitions().stream().filter(v->v.id().equals("auto-replenish")).findFirst().orElseThrow();@SuppressWarnings("unchecked") var s=(Setting<String>)d.settings().stream().filter(v->v.id().equals("excluded-items")).findFirst().orElseThrow();s.set("minecraft:stone");s.set("");});context.waitTicks(15);check.accept(attempts()==start,"filter ABA invalidates observed-empty template and in-flight delay");

            // 5. Threshold0 is empty-only, both deterministic reserve orders have server acceptance.
            for(int order=0;order<2;order++){
                base();set("empty-hotbar",true);set("threshold",0);set("reserve-order",order);server(p->{p.getInventory().setItem(1,new ItemStack(Items.STONE,1));p.getInventory().setItem(9,new ItemStack(Items.STONE,16));p.getInventory().setItem(10,new ItemStack(Items.STONE,64));});context.waitFor(client->client.player.getInventory().getItem(1).getCount()==1);enable();start=attempts();context.waitTicks(6);check.accept(attempts()==start,"threshold zero does not refill a nonempty one-item stack");empty(1);final int count=order==0?64:16;context.waitFor(client->client.player.getInventory().getItem(1).getCount()==count);settled();check.accept(attempts()==start+1,"reserve-order accepted once");server(p->check.accept(p.getInventory().getItem(1).getCount()+p.getInventory().getItem(9).getCount()+p.getInventory().getItem(10).getCount()==80,"reserve-order swaps conserve all80 remaining items"));
            }

            // 6. Real milliseconds (including zero), stable count change restarts tick delay.
            for(int ms:new int[]{0,150}){
                base();set("timing-mode",1);set("delay-millis",ms);server(p->{p.getInventory().setItem(1,new ItemStack(Items.STONE,4));p.getInventory().setItem(9,new ItemStack(Items.STONE,64));});context.waitFor(client->client.player.getInventory().getItem(1).getCount()==4);start=attempts();enable();context.waitFor(client->client.player.getInventory().getItem(1).getCount()==64);settled();check.accept(attempts()==start+1,"monotonic millisecond mode eventually commits exactly once");
            }
            base();set("delay-ticks",10);server(p->{p.getInventory().setItem(1,new ItemStack(Items.STONE,4));p.getInventory().setItem(9,new ItemStack(Items.STONE,64));});context.waitFor(client->client.player.getInventory().getItem(1).getCount()==4);enable();start=attempts();context.waitTicks(3);server(p->p.getInventory().setItem(9,new ItemStack(Items.STONE,63)));context.waitFor(client->client.player.getInventory().getItem(9).getCount()==63);context.waitTicks(3);check.accept(attempts()==start,"changed source count restarts stable candidate delay");context.waitFor(client->client.player.getInventory().getItem(1).getCount()==63);settled();server(p->check.accept(p.getInventory().getItem(9).getCount()==4,"stable exact snapshot finally swaps without losing remainder"));
            System.out.println("UNKNOWN_NOVA_REPLENISH_UNION_WORLD_PASS: six selected areas, exact server SWAPs, cursor/conservation, offhand Totem ownership, worn tools/enchant/custom components, main-first protected hotbar/no ping-pong, exclusions/settings ABA, threshold0/order and monotonic timing; controlled emptying NOT natural consumption/break or external-server/physical-input proof");
        }finally{
            disable();context.setScreen(()->null);context.runOnClient(client->{nova.profileFeatures().apply(before);check.accept(Arrays.equals(before,nova.profileFeatures().snapshot()),"replenish union restores exact profile bytes");check.accept(nova.inventoryFeatures().rememberedSlots()==0,"replenish union lifecycle clears all ten transient templates");});
        }
    }
}
