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
    private int attempts,attemptsAtTickStart;
    private final Replenish replenish;
    private final AutoTotem totem;
    TotemSequence totemSequence(){return totem.sequence;}
    InventoryModules(ModuleRegistry registry){
        this.registry=registry;
        // Priority: a totem action consumes the shared one-attempt budget before refill can act.
        registry.register(totem=new AutoTotem()); replenish=new Replenish();registry.register(replenish);
    }
    void beginTick(){budget.beginTick();attemptsAtTickStart=attempts;}
    boolean busyThisTick(){return attempts!=attemptsAtTickStart || totem.sequence.ownsInventory();}
    int attempts(){return attempts;}
    int rememberedSlots(){return replenish.rememberedSlots();}
    void worldChanged(){
        budget.close();
        for(String id:IDS)if(registry.state(id)==ModuleRegistry.State.ENABLED)registry.disable(id);
    }
    private InventoryRules.Context context(){
        var player=mc.player;
        return new InventoryRules.Context(player!=null && mc.level!=null && mc.gameMode!=null && mc.getConnection()!=null,
            player!=null && player.isAlive(),player!=null && player.isSpectator(),mc.gui.screen()!=null,
            player!=null && player.containerMenu==player.inventoryMenu && player.inventoryMenu.containerId==0,
            player!=null && player.inventoryMenu.getCarried().isEmpty(),player!=null && player.isUsingItem(),
            mc.options.keyAttack.isDown(),mc.options.keyUse.isDown(),mc.isWindowActive(),mc.isPaused());
    }
    private boolean manualInventoryKey(){return mc.options.keyDrop.isDown() || mc.options.keySwapOffhand.isDown();}
    private boolean allowed(){return !FreecamModule.active() && context().allowed() && !manualInventoryKey();}
    static boolean sameStack(ItemStack first,ItemStack second){
        return first.isEmpty() && second.isEmpty() || first.getCount()==second.getCount() && compatible(first,second);
    }
    static boolean compatible(ItemStack first,ItemStack second){
        return !first.isEmpty() && !second.isEmpty() && ItemStack.isSameItemSameComponents(first,second);
    }
    private ItemStack target(InventoryRules.Swap swap){return swap.button()==40?mc.player.getOffhandItem():mc.player.getInventory().getItem(swap.button());}
    private boolean swap(InventoryRules.Swap swap,ItemStack expectedSource,ItemStack expectedTarget){
        return allowed() && commitSwap(swap,expectedSource,expectedTarget);
    }
    private boolean commitSwap(InventoryRules.Swap swap,ItemStack expectedSource,ItemStack expectedTarget){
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
    boolean toolContextAllowed(){
        return !FreecamModule.active() && !AnchorMacroModule.busy() && !TotemSequence.busy()
            && context().toolAllowed() && mc.player!=null && !mc.player.isCreative() && !manualInventoryKey();
    }
    /** Last-priority tool SWAP using the very same one-attempt budget as Totem/Replenish. */
    boolean toolSwap(int source,int button,ItemStack expectedSource,ItemStack expectedTarget){
        if(!toolContextAllowed() || busyThisTick())return false;
        return commitSwap(new InventoryRules.Swap(source,button),expectedSource,expectedTarget);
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
        private final TotemSequence sequence;
        private final Setting<Integer> wait;
        AutoTotem(){this(Setting.flag("replace-offhand","Belegte Offhand ersetzen",false),Setting.flag("include-hotbar","Andere Hotbar-Slots nutzen",true),Setting.integer("delay-ticks","Wartezeit in Ticks (1–100)",10,1,100),new TotemSequence(budget,()->attempts++));}
        AutoTotem(Setting<Boolean> replace,Setting<Boolean> hotbar,Setting<Integer> wait,TotemSequence sequence){
            super("auto-totem","Auto Totem","Konservativer SWAP oder vollständige Donut Inventar-/Hotbar-Sequenz mit manuellem Offhand-Arming, Reserve, Reaktion/Jitter und Sicht-/Slot-Eigentum. Kein Server-Bypass.",Category.COMBAT,replace,hotbar,wait,sequence.options().mode,sequence.options().hotbarRefill,sequence.options().hotbarSlot,sequence.options().reactionDelay,sequence.options().swapDelay,sequence.options().closeDelay,sequence.options().switchBackDelay,sequence.options().jitter);
            this.replace=replace;this.hotbar=hotbar;this.wait=wait;this.sequence=sequence;
        }
        public void onDisable(){sequence.disconnect(mc);super.onDisable();}
        public void onTick(){
            if(sequence.options().mode.value()!=0){delay.reset();sequence.tick(mc,true);return;}
            sequence.tick(mc,false);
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
        private final Setting<Boolean> skipSelected,emptyHotbar,offhand;
        private final ItemStack[] templates=new ItemStack[9];
        private net.minecraft.client.player.LocalPlayer player;
        Replenish(){this(Setting.integer("threshold","Restmenge (1–63)",8,1,63),Setting.integer("delay-ticks","Wartezeit in Ticks (1–100)",10,1,100),Setting.flag("skip-selected","Aktiven Hotbar-Slot auslassen",true),Setting.flag("empty-hotbar","Leere Hotbar aus RAM-Vorlage",false),Setting.flag("offhand-stacks","Vorhandene Offhand-Stapel",false));}
        Replenish(Setting<Integer> threshold,Setting<Integer> wait,Setting<Boolean> skipSelected,Setting<Boolean> emptyHotbar,Setting<Boolean> offhand){
            super("auto-replenish","Auto Replenish","Identische größere Reserven per SWAP; optional leere Hotbar aus beobachteter RAM-Vorlage und vorhandene Offhand-Stapel. Keine Merge-Klickfolgen, keine Ursachen-/Serverannahmen.",Category.PLAYER,threshold,wait,skipSelected,emptyHotbar,offhand);
            this.threshold=threshold;this.wait=wait;this.skipSelected=skipSelected;this.emptyHotbar=emptyHotbar;this.offhand=offhand;forget();
        }
        private void forget(){java.util.Arrays.fill(templates,ItemStack.EMPTY);}
        int rememberedSlots(){int count=0;for(var stack:templates)if(!stack.isEmpty())count++;return count;}
        public void onEnable(ModuleScope scope){super.onEnable(scope);forget();player=null;}
        public void onDisable(){forget();player=null;super.onDisable();}
        private int reserve(ItemStack template,int current){
            if(template.isEmpty() || !template.isStackable())return -1;
            boolean[] matches=new boolean[36];int[] counts=new int[36];
            for(int i=9;i<36;i++){var stack=mc.player.getInventory().getItem(i);matches[i]=compatible(template,stack);counts[i]=stack.getCount();}
            return current==0?InventoryRules.emptySource(template.getMaxStackSize(),threshold.value(),matches,counts)
                :InventoryRules.replenishSource(current,template.getMaxStackSize(),threshold.value(),matches,counts);
        }
        public void onTick(){
            if(AnchorMacroModule.busy() || TotemSequence.busy() || ToolInventoryController.busy()){forget();delay.reset();return;}
            if(player!=mc.player){forget();delay.reset();player=mc.player;}
            if(!emptyHotbar.value() || !context().retainTemplates(manualInventoryKey()))forget();
            else for(int slot=0;slot<9;slot++){
                var stack=player.getInventory().getItem(slot);
                // An observed nonstackable replacement cancels the old slot type too.
                // Empty slots preserve only an already learned template, never infer one.
                if(!stack.isEmpty())templates[slot]=stack.isStackable()?stack.copyWithCount(1):ItemStack.EMPTY;
            }
            InventoryRules.Swap action=null;
            if(allowed()){
                var inventory=mc.player.getInventory();
                for(int target=0;target<9;target++){
                    if(skipSelected.value() && target==inventory.getSelectedSlot())continue;
                    var stack=inventory.getItem(target);
                    var template=stack.isEmpty() && emptyHotbar.value()?templates[target]:stack;
                    int from=reserve(template,stack.getCount());
                    if(from>=0){action=new InventoryRules.Swap(from,target);break;}
                }
                // Hotbar first, then nonempty offhand; Auto Totem retains the first
                // shared-budget opportunity. Never remember/refill an empty offhand.
                if(action==null && offhand.value()){
                    var stack=mc.player.getOffhandItem();int from=reserve(stack,stack.getCount());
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
}
