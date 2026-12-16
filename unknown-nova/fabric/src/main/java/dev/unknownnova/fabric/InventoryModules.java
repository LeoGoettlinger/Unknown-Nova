package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.InventoryRules;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Donut/Meteor/LiquidBounce inventory subsets, adapted onto one own vanilla SWAP coordinator.
 * See NOTICE_clients and provenance/inventory-features.json. No donor inventory manager imported.
 */
final class InventoryModules {
    static final List<String> IDS=List.of("auto-totem","auto-replenish");
    private final Minecraft mc=Minecraft.getInstance();
    private final ModuleRegistry registry;
    private final InventoryRules.Budget budget=new InventoryRules.Budget();
    private int attempts;
    InventoryModules(ModuleRegistry registry){
        this.registry=registry;
        // Priority: a totem action consumes the shared one-attempt budget before refill can act.
        registry.register(new AutoTotem()); registry.register(new Replenish());
    }
    void beginTick(){budget.beginTick();}
    int attempts(){return attempts;}
    void worldChanged(){
        budget.close();
        for(String id:IDS)if(registry.state(id)==ModuleRegistry.State.ENABLED)registry.disable(id);
    }
    private boolean allowed(){
        var player=mc.player;
        return new InventoryRules.Context(player!=null && mc.level!=null && mc.gameMode!=null && mc.getConnection()!=null,
            player!=null && player.isAlive(),player!=null && player.isSpectator(),mc.gui.screen()!=null,
            player!=null && player.containerMenu==player.inventoryMenu && player.inventoryMenu.containerId==0,
            player!=null && player.inventoryMenu.getCarried().isEmpty(),player!=null && player.isUsingItem(),
            mc.options.keyAttack.isDown(),mc.options.keyUse.isDown(),mc.isWindowActive(),mc.isPaused()).allowed();
    }
    static boolean sameStack(ItemStack first,ItemStack second){
        return first.isEmpty() && second.isEmpty() || first.getCount()==second.getCount() && compatible(first,second);
    }
    static boolean compatible(ItemStack first,ItemStack second){
        return !first.isEmpty() && !second.isEmpty() && ItemStack.isSameItemSameComponents(first,second);
    }
    private ItemStack target(InventoryRules.Swap swap){return swap.button()==40?mc.player.getOffhandItem():mc.player.getInventory().getItem(swap.button());}
    private boolean swap(InventoryRules.Swap swap,ItemStack expectedSource,ItemStack expectedTarget){
        if(!allowed())return false;
        var player=mc.player;
        var menu=player.inventoryMenu;
        // Check both inventory and vanilla-menu views, plus exact counts/components, right before commit.
        if(!sameStack(player.getInventory().getItem(swap.source()),expectedSource)
            || !sameStack(menu.getSlot(swap.menuSlot()).getItem(),expectedSource)
            || !sameStack(target(swap),expectedTarget)
            || !sameStack(menu.getSlot(swap.button()==40?45:36+swap.button()).getItem(),expectedTarget))return false;
        return budget.run(()->{
            attempts++;
            mc.gameMode.handleContainerInput(menu.containerId,swap.menuSlot(),swap.button(),ContainerInput.SWAP,player);
        });
    }
    private abstract static class Base implements ClientModule {
        private final ModuleDefinition definition;
        final InventoryRules.Delay delay=new InventoryRules.Delay();
        Base(String id,String title,String description,Category category,Setting<?>...settings){definition=new ModuleDefinition(id,title,description,category,List.of(settings));}
        public ModuleDefinition definition(){return definition;}
        public void onEnable(ModuleScope scope){delay.reset();}
        public void onDisable(){delay.reset();}
    }
    private final class AutoTotem extends Base {
        private final Setting<Boolean> replace,hotbar;
        private final Setting<Integer> wait;
        AutoTotem(){this(Setting.flag("replace-offhand","Belegte Offhand ersetzen",false),Setting.flag("include-hotbar","Andere Hotbar-Slots nutzen",true),Setting.integer("delay-ticks","Wartezeit in Ticks (1–100)",10,1,100));}
        AutoTotem(Setting<Boolean> replace,Setting<Boolean> hotbar,Setting<Integer> wait){
            super("auto-totem","Auto Totem","Donut/Meteor/LiquidBounce: normales Offhand-SWAP; pausiert bei GUI, Kampf-/Benutzereingabe. Kein Smart-/Paket-/Bypassmodus.",Category.COMBAT,replace,hotbar,wait);
            this.replace=replace;this.hotbar=hotbar;this.wait=wait;
        }
        public void onTick(){
            InventoryRules.Swap action=null;
            if(allowed()){
                var offhand=mc.player.getOffhandItem();
                if(InventoryRules.needsTotem(offhand.is(Items.TOTEM_OF_UNDYING),offhand.isEmpty(),replace.value())){
                    boolean[] matches=new boolean[36];
                    for(int i=0;i<36;i++)matches[i]=mc.player.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING);
                    int from=InventoryRules.totemSource(matches,mc.player.getInventory().getSelectedSlot(),hotbar.value());
                    if(from>=0)action=new InventoryRules.Swap(from,40);
                }
            }
            if(!delay.ready(action,wait.value()))return;
            ItemStack source=mc.player.getInventory().getItem(action.source()).copy(),destination=target(action).copy();
            // Keep a warmed-up request ready if the other module consumed this tick's budget.
            // Next tick replans/revalidates; lifecycle faults still reset in onDisable.
            if(swap(action,source,destination))delay.reset();
        }
    }
    private final class Replenish extends Base {
        private final Setting<Integer> threshold,wait;
        private final Setting<Boolean> skipSelected;
        Replenish(){this(Setting.integer("threshold","Restmenge (1–63)",8,1,63),Setting.integer("delay-ticks","Wartezeit in Ticks (1–100)",10,1,100),Setting.flag("skip-selected","Aktiven Hotbar-Slot auslassen",true));}
        Replenish(Setting<Integer> threshold,Setting<Integer> wait,Setting<Boolean> skipSelected){
            super("auto-replenish","Auto Replenish","Meteor/LiquidBounce: kleine vorhandene Hotbar-Stapel gegen größere identische Reserven tauschen. Keine leeren Slots, Offhand oder Merge-Klickfolgen.",Category.PLAYER,threshold,wait,skipSelected);
            this.threshold=threshold;this.wait=wait;this.skipSelected=skipSelected;
        }
        public void onTick(){
            InventoryRules.Swap action=null;
            if(allowed()){
                var inventory=mc.player.getInventory();
                for(int target=0;target<9;target++){
                    if(skipSelected.value() && target==inventory.getSelectedSlot())continue;
                    var stack=inventory.getItem(target);
                    if(stack.isEmpty() || !stack.isStackable())continue;
                    boolean[] matches=new boolean[36];int[] counts=new int[36];
                    for(int i=9;i<36;i++){var reserve=inventory.getItem(i);matches[i]=compatible(stack,reserve);counts[i]=reserve.getCount();}
                    int from=InventoryRules.replenishSource(stack.getCount(),stack.getMaxStackSize(),threshold.value(),matches,counts);
                    if(from>=0){action=new InventoryRules.Swap(from,target);break;}
                }
            }
            if(!delay.ready(action,wait.value()))return;
            ItemStack source=mc.player.getInventory().getItem(action.source()).copy(),destination=target(action).copy();
            // Keep a warmed-up request ready if the other module consumed this tick's budget.
            // Next tick replans/revalidates; lifecycle faults still reset in onDisable.
            if(swap(action,source,destination))delay.reset();
        }
    }
}
