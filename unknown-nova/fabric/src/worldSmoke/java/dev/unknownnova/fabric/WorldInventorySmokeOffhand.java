package dev.unknownnova.fabric;

import dev.unknownnova.core.Setting;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Disposable controlled physiology/inventory fixtures, not damage prediction.
 * Only ordinary client callbacks perform real vanilla SWAP; server checks independently.
 * Flight is server-started and client-received, not physical launch/remote server proof. */
final class WorldInventorySmokeOffhand {
    private final ClientGameTestContext context;
    private final TestSingleplayerContext world;
    private final NovaClient nova;
    private final BiConsumer<Boolean,String> check;
    private static final List<EquipmentSlot> ARMOR=List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET);
    WorldInventorySmokeOffhand(ClientGameTestContext context,TestSingleplayerContext world,NovaClient nova,BiConsumer<Boolean,String> check){this.context=context;this.world=world;this.nova=nova;this.check=check;}
    @SuppressWarnings("unchecked") private <T> void setting(String key,T value){var d=nova.registry().definitions().stream().filter(v->v.id().equals("auto-totem")).findFirst().orElseThrow();((Setting<T>)d.settings().stream().filter(v->v.id().equals(key)).findFirst().orElseThrow()).set(value);}
    private void set(String key,Object value){context.runOnClient(client->setting(key,value));}
    private void server(Consumer<ServerPlayer> edit){world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();edit.accept(p);p.inventoryMenu.broadcastChanges();});}
    private void disable(){context.runOnClient(client->{for(String id:InventoryModules.IDS)nova.registry().disable(id);});}
    private void enable(){context.runOnClient(client->nova.registry().enable("auto-totem"));}
    private int attempts(){return context.computeOnClient(client->nova.inventoryFeatures().attempts());}
    private void health(float value,float absorption){
        server(p->{
            // Vanilla clamps bare absorption to its available attribute capacity.
            // Establish that capacity via a real effect, never client field writes.
            if(absorption>0 && !p.hasEffect(MobEffects.ABSORPTION))p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,12000,0,false,false));
            if(absorption==0)p.removeEffect(MobEffects.ABSORPTION);
            p.setHealth(value);p.setAbsorptionAmount(absorption);
            if(p.getHealth()!=value || p.getAbsorptionAmount()!=absorption)throw new AssertionError("Server physiology fixture rejected requested health/absorption: "+p.getHealth()+"/"+p.getAbsorptionAmount());
        });
        context.waitFor(client->client.player.getHealth()==value && client.player.getAbsorptionAmount()==absorption);
    }
    private void ground(){
        server(p->{p.stopFallFlying();p.resetFallDistance();p.setDeltaMovement(Vec3.ZERO);});
        world.getServer().runCommand("tp @a 110.5 201 110.5 0 0");
        context.waitFor(client->client.player.position().distanceToSqr(new Vec3(110.5,201,110.5))<.05);
        context.runOnClient(client->{client.player.resetFallDistance();client.player.setDeltaMovement(Vec3.ZERO);});server(p->{p.resetFallDistance();p.setDeltaMovement(Vec3.ZERO);});context.waitFor(client->client.player.onGround() && !client.player.isFallFlying());
    }
    private void base(){
        disable();context.setScreen(()->null);ground();
        context.runOnClient(client->{var d=nova.registry().definitions().stream().filter(v->v.id().equals("auto-totem")).findFirst().orElseThrow();for(var s:d.settings())s.reset();client.player.getInventory().setSelectedSlot(0);});
        server(p->{for(int i=0;i<36;i++)p.getInventory().setItem(i,ItemStack.EMPTY);p.getInventory().setItem(0,new ItemStack(Items.BLAZE_ROD));p.getInventory().setItem(9,new ItemStack(Items.TOTEM_OF_UNDYING));p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(Items.IRON_LEGGINGS));p.setItemSlot(EquipmentSlot.FEET,new ItemStack(Items.IRON_BOOTS));p.getFoodData().setFoodLevel(17);p.getFoodData().setSaturation(0);});
        context.waitFor(client->client.player.getInventory().getItem(9).is(Items.TOTEM_OF_UNDYING) && client.player.getOffhandItem().is(Items.SHIELD) && client.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE));health(20,0);set("offhand-policy",2);set("delay-ticks",1);
    }
    private void equipped(){context.waitFor(client->client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING));context.waitTicks(3);server(p->check.accept(p.getOffhandItem().is(Items.TOTEM_OF_UNDYING) && p.inventoryMenu.getCarried().isEmpty(),"server accepts Totem policy SWAP with empty cursor"));}
    void run(){
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        var position=context.computeOnClient(client->client.player.position());var angles=context.computeOnClient(client->new float[]{client.player.getYRot(),client.player.getXRot()});
        var saved=new ItemStack[41];var originalAbsorption=new MobEffectInstance[1];float[] physiology=new float[4];int selected=context.computeOnClient(client->client.player.getInventory().getSelectedSlot());
        server(p->{var effect=p.getEffect(MobEffects.ABSORPTION);originalAbsorption[0]=effect==null?null:new MobEffectInstance(effect);for(int i=0;i<36;i++)saved[i]=p.getInventory().getItem(i).copy();for(int i=0;i<4;i++)saved[36+i]=p.getItemBySlot(ARMOR.get(i)).copy();saved[40]=p.getOffhandItem().copy();physiology[0]=p.getHealth();physiology[1]=p.getAbsorptionAmount();physiology[2]=p.getFoodData().getFoodLevel();physiology[3]=p.getFoodData().getSaturationLevel();});
        world.getServer().runCommand("fill 106 200 106 115 200 115 minecraft:stone");world.getServer().runCommand("fill 106 201 106 115 260 115 minecraft:air");
        try{
            // 1. Inclusive own health+absorption, Strict replacement, Legacy preserved.
            base();set("offhand-policy",0);enable();int start=attempts();context.waitTicks(5);check.accept(attempts()==start,"Legacy still protects occupied offhand by default");disable();set("offhand-policy",1);enable();equipped();check.accept(attempts()==start+1,"Strict replaces occupied offhand with one accepted SWAP");
            base();health(10,1);start=attempts();enable();context.waitTicks(5);check.accept(attempts()==start,"Smart includes received absorption above inclusive threshold");health(10,0);equipped();check.accept(attempts()==start+1,"Smart inclusive health threshold equips once");server(p->check.accept(p.getInventory().getItem(9).is(Items.SHIELD) && p.getHealth()==10,"Smart preserves displaced shield and does not alter server health"));
            base();set("smart-health",0d);start=attempts();enable();context.waitTicks(5);check.accept(attempts()==start,"zero Smart threshold does not force a healthy player to hold Totem");

            // 2. Equipped Elytra alone is not flight; actual received server flight is.
            base();set("smart-health",0d);set("smart-elytra",true);server(p->p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.ELYTRA)));context.waitFor(client->client.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA));start=attempts();enable();context.waitTicks(4);check.accept(attempts()==start,"Elytra override requires actual flight, not just equipment");
            world.getServer().runCommand("tp @a 110.5 250 110.5 0 10");context.waitFor(client->!client.player.onGround() && client.player.fallDistance>1);server(ServerPlayer::startFallFlying);context.waitFor(client->client.player.isFallFlying());equipped();check.accept(attempts()==start+1,"server-started client-received Elytra flight overrides healthy threshold");disable();ground();

            // 3. Own four armor slots, no scanning of other players.
            base();set("missing-armor",true);start=attempts();enable();context.waitTicks(4);check.accept(attempts()==start,"full received armor does not trigger missing-armor override");server(p->p.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY));context.waitFor(client->client.player.getItemBySlot(EquipmentSlot.HEAD).isEmpty());equipped();check.accept(attempts()==start+1,"one missing armor slot triggers actual Totem SWAP");
            base();server(p->p.setItemSlot(EquipmentSlot.FEET,ItemStack.EMPTY));start=attempts();enable();context.waitTicks(5);check.accept(attempts()==start,"missing-armor behavior is default-off");

            // 4. Each safe preferred type, danger takes priority, selected source protected.
            var items=List.of(Items.GOLDEN_APPLE,Items.ENCHANTED_GOLDEN_APPLE,Items.END_CRYSTAL,Items.SHIELD);
            for(int preferred=1;preferred<=4;preferred++){
                base();set("preferred-item",preferred);var item=items.get(preferred-1);server(p->{p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.BLAZE_ROD));p.getInventory().setItem(10,new ItemStack(item));});context.waitFor(client->client.player.getInventory().getItem(10).is(item));start=attempts();enable();context.waitFor(client->client.player.getOffhandItem().is(item));context.waitTicks(3);check.accept(attempts()==start+1,"safe preferred offhand equips exactly once");server(p->check.accept(p.getOffhandItem().is(item) && p.getInventory().getItem(10).is(Items.BLAZE_ROD),"server confirms preferred swap and displaced item conservation"));health(5,0);equipped();check.accept(attempts()==start+2,"danger preempts every preferred item");
            }
            base();set("preferred-item",1);server(p->p.getInventory().setItem(0,new ItemStack(Items.GOLDEN_APPLE)));context.waitFor(client->client.player.getMainHandItem().is(Items.GOLDEN_APPLE));start=attempts();enable();context.waitTicks(5);check.accept(attempts()==start,"selected main-hand source never stolen for safe preference");

            // 5. Sword/axe override uses enchanted first, regular fallback, exact preference otherwise.
            for(var weapon:List.of(Items.DIAMOND_SWORD,Items.IRON_AXE)){
                base();set("preferred-item",3);set("sword-gapple",true);server(p->{p.getInventory().setItem(0,new ItemStack(weapon));p.getInventory().setItem(10,new ItemStack(Items.GOLDEN_APPLE,16));p.getInventory().setItem(11,new ItemStack(Items.ENCHANTED_GOLDEN_APPLE,2));p.getInventory().setItem(12,new ItemStack(Items.END_CRYSTAL,16));});context.waitFor(client->client.player.getMainHandItem().is(weapon));start=attempts();enable();context.waitFor(client->client.player.getOffhandItem().is(Items.ENCHANTED_GOLDEN_APPLE));context.waitTicks(3);check.accept(attempts()==start+1,"sword/axe enchanted apple override precedes crystal preference");
                server(p->{p.getInventory().setItem(0,new ItemStack(Items.BLAZE_ROD));});context.waitFor(client->client.player.getOffhandItem().is(Items.END_CRYSTAL));context.waitTicks(3);check.accept(attempts()==start+2,"release of sword/axe restores configured safe preference");
            }
            base();set("sword-gapple",true);server(p->{p.getInventory().setItem(0,new ItemStack(Items.DIAMOND_SWORD));p.getInventory().setItem(10,new ItemStack(Items.GOLDEN_APPLE,16));});context.waitFor(client->client.player.getMainHandItem().is(Items.DIAMOND_SWORD));enable();context.waitFor(client->client.player.getOffhandItem().is(Items.GOLDEN_APPLE));
            // Vanilla predicts the client SWAP before the server processes its click.
            // Use the same independent-server settle barrier as every other success case.
            context.waitTicks(3);server(p->check.accept(p.getOffhandItem().is(Items.GOLDEN_APPLE) && p.getOffhandItem().getCount()==16 && p.getInventory().getItem(10).is(Items.SHIELD) && p.inventoryMenu.getCarried().isEmpty(),"regular-apple fallback conserves original shield: source="+p.getInventory().getItem(10)+", offhand="+p.getOffhandItem()));

            // 6. Exact anchored original restoration, delay restart, stale/manual/GUI/ABA rejection.
            base();set("restore-offhand",true);set("restore-delay",10);server(p->{var shield=p.getOffhandItem();shield.set(DataComponents.CUSTOM_NAME,Component.literal("Owned original"));shield.setDamageValue(7);});context.waitFor(client->client.player.getOffhandItem().getDamageValue()==7);health(5,0);start=attempts();enable();equipped();
            check.accept(context.computeOnClient(client->nova.inventoryFeatures().ownsOffhand()),"accepted danger swap captures original source/offhand lease");health(20,0);context.waitTicks(3);check.accept(attempts()==start+1,"safe return waits consecutive eligible ticks");health(5,0);context.waitTicks(2);health(20,0);context.waitTicks(3);check.accept(attempts()==start+1,"renewed danger interrupts restoration warm-up");context.waitFor(client->client.player.getOffhandItem().is(Items.SHIELD));context.waitTicks(3);server(p->check.accept(p.getOffhandItem().getDamageValue()==7 && p.getOffhandItem().get(DataComponents.CUSTOM_NAME)!=null && p.getInventory().getItem(9).is(Items.TOTEM_OF_UNDYING),"return preserves exact original wear/name and reserve Totem"));check.accept(attempts()==start+2 && !context.computeOnClient(client->nova.inventoryFeatures().ownsOffhand()),"one ownership-guarded return releases lease");
            for(int change=0;change<5;change++){
                base();set("restore-offhand",true);health(5,0);enable();equipped();start=attempts();
                if(change==0){server(p->p.getInventory().setItem(9,new ItemStack(Items.DIAMOND)));context.waitFor(client->client.player.getInventory().getItem(9).is(Items.DIAMOND));}
                if(change==1)context.runOnClient(client->client.player.getInventory().setSelectedSlot(1));
                if(change==2){context.setScreen(()->new NovaScreen(nova.registry(),nova.timerFeature()));context.waitTicks(2);context.setScreen(()->null);}
                if(change==3)context.runOnClient(client->{setting("restore-offhand",false);setting("restore-offhand",true);});
                if(change==4){server(p->p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.DIAMOND)));context.waitFor(client->client.player.getOffhandItem().is(Items.DIAMOND));}
                context.waitTicks(2);health(20,0);context.waitTicks(15);check.accept(attempts()==start && !context.computeOnClient(client->nova.inventoryFeatures().ownsOffhand()),"source replacement/manual selection/GUI/settings ABA abandons return without stale writes");final int changed=change;server(p->check.accept(p.getOffhandItem().is(changed==4?Items.DIAMOND:Items.TOTEM_OF_UNDYING),"invalidated return never overwrites held Totem or manual offhand target"));
            }
            base();set("restore-offhand",true);server(p->p.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY));context.waitFor(client->client.player.getOffhandItem().isEmpty());health(5,0);start=attempts();enable();equipped();health(20,0);context.waitFor(client->client.player.getOffhandItem().isEmpty());context.waitTicks(3);check.accept(attempts()==start+2,"original empty offhand is restored via exact guarded empty-source SWAP");server(p->check.accept(p.getInventory().getItem(9).is(Items.TOTEM_OF_UNDYING) && p.inventoryMenu.getCarried().isEmpty(),"empty original return retains reserve Totem and cursor"));
            System.out.println("UNKNOWN_NOVA_OFFHAND_POLICY_WORLD_PASS: six selected areas; received health+absorption, Strict/Legacy, actual server-started Elytra flight, own armor, four safe preferences/weapon apples, danger precedence, exact named/worn/empty original restoration with delay and stale/manual/GUI/ABA invalidation; real server SWAP/conservation, controlled physiology NOT damage prediction/external-server/physical proof");
        }finally{
            disable();context.setScreen(()->null);ground();
            server(p->{for(int i=0;i<36;i++)p.getInventory().setItem(i,saved[i]);for(int i=0;i<4;i++)p.setItemSlot(ARMOR.get(i),saved[36+i]);p.setItemSlot(EquipmentSlot.OFFHAND,saved[40]);p.removeEffect(MobEffects.ABSORPTION);if(originalAbsorption[0]!=null)p.addEffect(new MobEffectInstance(originalAbsorption[0]));p.setHealth(physiology[0]);p.setAbsorptionAmount(physiology[1]);p.getFoodData().setFoodLevel((int)physiology[2]);p.getFoodData().setSaturation(physiology[3]);p.resetFallDistance();p.setDeltaMovement(Vec3.ZERO);});
            world.getServer().runCommand("tp @a "+position.x+" "+position.y+" "+position.z+" "+angles[0]+" "+angles[1]);context.waitFor(client->client.player.position().distanceToSqr(position)<.05);
            context.runOnClient(client->{client.player.resetFallDistance();client.player.setDeltaMovement(Vec3.ZERO);client.player.getInventory().setSelectedSlot(selected);nova.profileFeatures().apply(profile);check.accept(Arrays.equals(profile,nova.profileFeatures().snapshot()) && !nova.inventoryFeatures().ownsOffhand(),"offhand fixture restores exact profile and clears lease");});server(p->{p.resetFallDistance();p.setDeltaMovement(Vec3.ZERO);check.accept(p.isAlive(),"offhand fixture teleport cleanup preserves living authoritative player");});
        }
    }
}
