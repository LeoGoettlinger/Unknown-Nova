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
    boolean ownsOffhand(){return totem.lease>=0;}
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
        private final Setting<Integer> policy=Setting.choice("offhand-policy","Offhand-Strategie (konservativer Modus)",0,List.of("Legacy","Strict","Smart")),
            preferred=Setting.choice("preferred-item","Sicheres Offhand-Item",0,List.of("Unverändert","Goldapfel","Verzauberter Goldapfel","Kristall","Schild")),
            returnDelay=Setting.integer("restore-delay","Rückgabe-Wartezeit in Ticks",10,0,100);
        private final Setting<Double> health=Setting.decimal("smart-health","Smart Lebenspunkte inkl. Absorption",10,0,36);
        private final Setting<Boolean> elytra=Setting.flag("smart-elytra","Smart bei Elytra-Flug",false),
            armor=Setting.flag("missing-armor","Smart bei fehlender Rüstung",false),
            swordGapple=Setting.flag("sword-gapple","Goldapfel bei Schwert/Axt",false),
            restore=Setting.flag("restore-offhand","Original-Offhand zurückgeben",false);
        private ModuleDefinition expanded;
        private net.minecraft.client.player.LocalPlayer policyPlayer;
        private Object policyLevel;
        private List<Long> policyRevisions=List.of();
        private int lease=-1,leaseSelected=-1;
        private boolean yieldedSafe;
        private ItemStack original=ItemStack.EMPTY,leasedTotem=ItemStack.EMPTY,
            pendingFrom=ItemStack.EMPTY,pendingTo=ItemStack.EMPTY;
        public ModuleDefinition definition(){return expanded;}
        private void clearLease(){lease=leaseSelected=-1;original=leasedTotem=ItemStack.EMPTY;}
        private void interruptPolicy(){delay.reset();pendingFrom=pendingTo=ItemStack.EMPTY;}
        private void resetPolicy(){clearLease();interruptPolicy();policyPlayer=null;policyLevel=null;policyRevisions=List.of();yieldedSafe=false;}
        private void leavePolicy(){if(policyPlayer!=null || !policyRevisions.isEmpty())resetPolicy();}
        public void onEnable(ModuleScope scope){super.onEnable(scope);resetPolicy();}

        private final Setting<Boolean> replace,hotbar;
        private final TotemSequence sequence;
        private final Setting<Integer> wait;
        AutoTotem(){this(Setting.flag("replace-offhand","Belegte Offhand ersetzen",false),Setting.flag("include-hotbar","Andere Hotbar-Slots nutzen",true),Setting.integer("delay-ticks","Wartezeit in Ticks (1–100)",10,1,100),new TotemSequence(budget,()->attempts++));}
        AutoTotem(Setting<Boolean> replace,Setting<Boolean> hotbar,Setting<Integer> wait,TotemSequence sequence){
            super("auto-totem","Auto Totem","Konservativer SWAP oder vollständige Donut Inventar-/Hotbar-Sequenz mit manuellem Offhand-Arming, Reserve, Reaktion/Jitter und Sicht-/Slot-Eigentum. Kein Server-Bypass.",Category.COMBAT,replace,hotbar,wait,sequence.options().mode,sequence.options().hotbarRefill,sequence.options().hotbarSlot,sequence.options().reactionDelay,sequence.options().swapDelay,sequence.options().closeDelay,sequence.options().switchBackDelay,sequence.options().jitter);
            this.replace=replace;this.hotbar=hotbar;this.wait=wait;this.sequence=sequence;
            var options=new java.util.ArrayList<Setting<?>>(super.definition().settings());
            options.addAll(List.of(policy,health,elytra,armor,preferred,swordGapple,restore,returnDelay));
            expanded=new ModuleDefinition("auto-totem","Auto Totem","Legacy/Donut bleiben erhalten; optionale Strict-/Smart-Offhand mit Gesundheit, Elytra, Rüstung, sicheren Items und exakt besitzgebundener Rückgabe. Keine Schadensprognose.",Category.COMBAT,options);
        }
        public void onDisable(){sequence.disconnect(mc);resetPolicy();super.onDisable();}
        private int source(net.minecraft.world.item.Item item){
            boolean[] matches=new boolean[36];for(int i=0;i<36;i++)matches[i]=mc.player.getInventory().getItem(i).is(item);
            return InventoryRules.totemSource(matches,mc.player.getInventory().getSelectedSlot(),hotbar.value());
        }
        private void policyTick(){
            var revisions=definition().settings().stream().map(Setting::revision).toList();
            if(policyPlayer!=mc.player || policyLevel!=mc.level || !revisions.equals(policyRevisions)){
                resetPolicy();policyPlayer=mc.player;policyLevel=mc.level;policyRevisions=revisions;
            }
            if(policyPlayer==null || !context().retainTemplates(manualInventoryKey()) || FreecamModule.active()
                || policyPlayer.isCreative() || AnchorMacroModule.busy() || TotemSequence.busy() || ToolInventoryController.busy()){
                boolean hadLease=lease>=0;clearLease();interruptPolicy();if(hadLease)yieldedSafe=true;return;
            }
            var inventory=policyPlayer.getInventory();var offhand=policyPlayer.getOffhandItem();
            if(lease>=0 && (inventory.getSelectedSlot()!=leaseSelected || !sameStack(inventory.getItem(lease),original) || !sameStack(offhand,leasedTotem))){clearLease();interruptPolicy();yieldedSafe=true;}
            boolean missing=false;
            for(var slot:List.of(net.minecraft.world.entity.EquipmentSlot.HEAD,net.minecraft.world.entity.EquipmentSlot.CHEST,net.minecraft.world.entity.EquipmentSlot.LEGS,net.minecraft.world.entity.EquipmentSlot.FEET))if(policyPlayer.getItemBySlot(slot).isEmpty())missing=true;
            boolean flying=policyPlayer.isFallFlying() && policyPlayer.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.ELYTRA);
            boolean danger=InventoryRules.wantsTotem(policy.value(),policyPlayer.getHealth(),policyPlayer.getAbsorptionAmount(),health.value(),elytra.value(),flying,armor.value(),missing);
            var main=policyPlayer.getMainHandItem();boolean weapon=main.is(net.minecraft.tags.ItemTags.SWORDS) || main.is(net.minecraft.tags.ItemTags.AXES);
            int choice=InventoryRules.offhandChoice(danger,preferred.value(),swordGapple.value(),weapon);
            if(danger)yieldedSafe=false;
            if(!allowed()){interruptPolicy();return;}
            boolean returning=!danger && choice==0 && restore.value() && lease>=0;
            int from=-1;
            if(returning)from=lease;
            else if(choice!=0 && (danger || !yieldedSafe)){
                if(!danger)clearLease(); // configured safe items supersede original-return ownership
                var item=switch(choice){case 1->Items.GOLDEN_APPLE;case 2->Items.ENCHANTED_GOLDEN_APPLE;case 3->Items.END_CRYSTAL;case 4->Items.SHIELD;default->Items.TOTEM_OF_UNDYING;};
                // Only the weapon override has regular-apple fallback; an explicitly
                // chosen enchanted apple stays exact if none is available.
                if(choice==2 && swordGapple.value() && weapon && !offhand.is(item) && source(item)<0)item=Items.GOLDEN_APPLE;
                if(!offhand.is(item))from=source(item);
            }
            if(from<0){interruptPolicy();return;}
            var action=new InventoryRules.Swap(from,40);var src=inventory.getItem(from).copy();var dst=offhand.copy();
            if(!sameStack(src,pendingFrom) || !sameStack(dst,pendingTo)){interruptPolicy();pendingFrom=src.copy();pendingTo=dst.copy();}
            if(!delay.ready(action,returning?Math.max(1,returnDelay.value()):wait.value()))return;
            if(!swap(action,src,dst))return;
            if(returning){clearLease();yieldedSafe=false;}
            else if(danger && restore.value() && preferred.value()==0){lease=from;leaseSelected=inventory.getSelectedSlot();original=dst.copy();leasedTotem=src.copy();}
            interruptPolicy();
        }
        public void onTick(){
            if(sequence.options().mode.value()!=0){leavePolicy();delay.reset();sequence.tick(mc,true);return;}
            sequence.tick(mc,false);
            if(policy.value()!=0){policyTick();return;}
            leavePolicy();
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
        private final Setting<Integer> threshold=Setting.integer("threshold","Restmenge (0 = nur leer)",8,0,63),
            wait=Setting.integer("delay-ticks","Wartezeit in Ticks (0–100)",10,0,100),
            order=Setting.choice("reserve-order","Reserve-Auswahl",0,List.of("Größte zuerst","Kleinste ausreichende zuerst")),
            timing=Setting.choice("timing-mode","Zeitbasis",0,List.of("Ticks","Millisekunden")),
            millis=Setting.integer("delay-millis","Stabile Wartezeit in ms",40,0,1000);
        private final Setting<Boolean> skipSelected=Setting.flag("skip-selected","Aktiven Hotbar-Slot auslassen",true),
            emptyHotbar=Setting.flag("empty-hotbar","Leere Hotbar aus RAM-Vorlage",false),
            offhand=Setting.flag("offhand-stacks","Vorhandene Offhand-Stapel",false),
            emptyOffhand=Setting.flag("empty-offhand","Leere Offhand aus RAM-Vorlage",false),
            unstackable=Setting.flag("unstackable","Unstapelbare Gegenstände ersetzen",false),
            sameEnchantments=Setting.flag("same-enchantments","Gleiche Verzauberungen verlangen",true),
            searchHotbar=Setting.flag("search-hotbar","Hotbar-Reserve für leere Ziele",false);
        private final Setting<String> excluded=new Setting<>("excluded-items","Ausgeschlossene Item-IDs (max.24)","",v->{try{return v.equals(dev.unknownnova.core.features.combined.ToolRules.cleanIds(v));}catch(IllegalArgumentException bad){return false;}});
        private final ItemStack[] templates=new ItemStack[10]; // nine hotbar slots + offhand
        private final dev.unknownnova.core.features.combined.ToolInventoryRules.Gate clock=new dev.unknownnova.core.features.combined.ToolInventoryRules.Gate();
        private ItemStack pendingSource=ItemStack.EMPTY,pendingTarget=ItemStack.EMPTY;
        private List<Long> revisions=List.of();
        private net.minecraft.client.player.LocalPlayer player;
        Replenish(){
            super("auto-replenish","Auto Replenish","Bewachte Vanilla-SWAPs, flüchtige Vorlagen für Hotbar/Offhand, optional unstapelbare Ersatzgegenstände, Filter, Hotbar-Reserve und stabile Tick-/ms-Wartezeit. Keine Cursor-Merges oder Container-Scheduler.",Category.PLAYER);
        }
        // Settings are instance fields so their original defaults remain explicit and independently validated.
        private final ModuleDefinition refillDefinition=new ModuleDefinition("auto-replenish","Auto Replenish","Bewachte Vanilla-SWAPs mit RAM-Vorlagen; keine Cursor-Merges oder Container-Scheduler.",Category.PLAYER,List.of(threshold,wait,skipSelected,emptyHotbar,offhand,emptyOffhand,unstackable,sameEnchantments,searchHotbar,excluded,order,timing,millis));
        public ModuleDefinition definition(){return refillDefinition;}
        private void forget(){java.util.Arrays.fill(templates,ItemStack.EMPTY);}
        private void interrupt(){delay.reset();clock.reset();pendingSource=pendingTarget=ItemStack.EMPTY;}
        int rememberedSlots(){int count=0;for(var stack:templates)if(stack!=null && !stack.isEmpty())count++;return count;}
        public void onEnable(ModuleScope scope){super.onEnable(scope);forget();interrupt();revisions=List.of();player=null;}
        public void onDisable(){forget();player=null;interrupt();super.onDisable();}
        private boolean excluded(ItemStack stack){return !stack.isEmpty() && dev.unknownnova.core.features.combined.ToolRules.member(excluded.value(),net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());}
        private boolean replacement(ItemStack template,ItemStack source){
            if(template.isEmpty() || source.isEmpty() || excluded(source))return false;
            if(template.isStackable())return compatible(template,source);
            if(!unstackable.value() || template.getItem()!=source.getItem() || source.isDamageableItem() && source.getDamageValue()>=source.getMaxDamage())return false;
            // Wear may differ for a broken-tool replacement; names/custom data and all
            // other components remain exact. Never weaken low-stack merge compatibility.
            var a=template.copy();var b=source.copy();
            if(a.isDamageableItem()){a.setDamageValue(0);b.setDamageValue(0);}
            if(!sameEnchantments.value()){a.remove(net.minecraft.core.component.DataComponents.ENCHANTMENTS);b.remove(net.minecraft.core.component.DataComponents.ENCHANTMENTS);}
            return compatible(a,b);
        }
        private int reserve(ItemStack template,int current,int destination){
            if(template.isEmpty() || excluded(template))return -1;
            boolean[] matches=new boolean[36];int[] counts=new int[36];
            var inventory=mc.player.getInventory();
            for(int i=0;i<36;i++){
                if(i==destination || i<9 && (i==inventory.getSelectedSlot() || !searchHotbar.value()))continue;
                var stack=inventory.getItem(i);matches[i]=replacement(template,stack);counts[i]=stack.getCount();
            }
            return InventoryRules.refillSource(current,template.getMaxStackSize(),threshold.value(),unstackable.value(),searchHotbar.value(),order.value(),matches,counts);
        }
        public void onTick(){
            if(AnchorMacroModule.busy() || TotemSequence.busy() || ToolInventoryController.busy()){forget();interrupt();return;}
            var stamp=definition().settings().stream().map(Setting::revision).toList();
            if(player!=mc.player || !stamp.equals(revisions)){forget();interrupt();player=mc.player;revisions=stamp;}
            if(!context().retainTemplates(manualInventoryKey()))forget();
            else for(int slot=0;slot<10;slot++){
                boolean enabled=slot==9?emptyOffhand.value():emptyHotbar.value();
                if(!enabled){templates[slot]=ItemStack.EMPTY;continue;}
                var stack=slot==9?player.getOffhandItem():player.getInventory().getItem(slot);
                if(!stack.isEmpty())templates[slot]=!excluded(stack) && (stack.isStackable() || unstackable.value())?stack.copyWithCount(1):ItemStack.EMPTY;
            }
            InventoryRules.Swap action=null;
            if(allowed()){
                var inventory=mc.player.getInventory();
                for(int destination=0;destination<9;destination++){
                    if(skipSelected.value() && destination==inventory.getSelectedSlot())continue;
                    var stack=inventory.getItem(destination);
                    var template=stack.isEmpty() && emptyHotbar.value()?templates[destination]:stack;
                    int from=reserve(template,stack.getCount(),destination);
                    if(from>=0){action=new InventoryRules.Swap(from,destination);break;}
                }
                if(action==null && (offhand.value() || emptyOffhand.value())){
                    var stack=mc.player.getOffhandItem();
                    // Auto Totem owns empty offhand even during its reaction delay.
                    boolean locked=stack.isEmpty() && registry.state("auto-totem")==ModuleRegistry.State.ENABLED;
                    var template=stack.isEmpty() && emptyOffhand.value()?templates[9]:offhand.value()?stack:ItemStack.EMPTY;
                    int from=locked?-1:reserve(template,stack.getCount(),40);
                    if(from>=0)action=new InventoryRules.Swap(from,40);
                }
            }
            if(action==null){interrupt();return;}
            ItemStack source=mc.player.getInventory().getItem(action.source()).copy(),destination=target(action).copy();
            // Exact counts/components changing in either slot restart BOTH time bases.
            if(!sameStack(source,pendingSource) || !sameStack(destination,pendingTarget)){interrupt();pendingSource=source.copy();pendingTarget=destination.copy();}
            boolean ready=timing.value()==0?delay.ready(action,Math.max(1,wait.value()))
                :clock.ready(action,System.nanoTime()/1_000_000,millis.value(),millis.value(),bound->0);
            if(!ready)return;
            if(swap(action,source,destination)){
                // Moving a hotbar reserve relinquishes its former template to prevent ping-pong.
                if(action.source()<9)templates[action.source()]=ItemStack.EMPTY;
                interrupt();
            }
        }
    }
}
