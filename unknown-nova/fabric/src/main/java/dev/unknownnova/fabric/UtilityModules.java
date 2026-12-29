package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.FeatureRules;
import dev.unknownnova.core.features.combined.VisualRules;
import dev.unknownnova.core.features.combined.ToolRules;
import dev.unknownnova.core.features.combined.CombatRules;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;

/** Consolidated subsets adapted from Meteor Development / CCBlueX (GPLv3).
 * See NOTICE_clients, LICENSE_meteor, LICENSE_liquidbounce and provenance/combined-features.json.
 * No donor event bus, Kotlin runtime, mixin tree, premium service or launcher is embedded.
 */
final class UtilityModules {
    static final List<String> IDS = List.of("sprint", "auto-tool", "auto-respawn", "player-esp");
    private final Minecraft mc = Minecraft.getInstance();
    private final ModuleRegistry registry;
    private final Outline outline;
    private final SprintModule sprint=new SprintModule();
    SprintModule sprintFeature(){return sprint;}
    private final AutoRespawn respawn=new AutoRespawn();
    private final AutoTool autoTool=new AutoTool();
    private final dev.unknownnova.core.features.combined.RespawnHistory respawns=new dev.unknownnova.core.features.combined.RespawnHistory();
    dev.unknownnova.core.features.combined.RespawnHistory respawns(){return respawns;}
    static dev.unknownnova.core.features.combined.RespawnHistory currentRespawns(){return java.util.Objects.requireNonNull(renderOwner,"Nova utilities not initialized").respawns;}
    private int toolSwitches,toolRestores,respawnRequests,screenRespawnRequests;
    int screenRespawnRequests(){return screenRespawnRequests;}
    int toolSwitches(){return toolSwitches;}int toolRestores(){return toolRestores;}int respawnRequests(){return respawnRequests;}
    private static volatile UtilityModules renderOwner;
    UtilityModules(ModuleRegistry registry) {
        this.registry = registry;
        registry.register(sprint); registry.register(autoTool); registry.register(respawn);
        outline = new Outline(); registry.register(outline);
    }
    void installRendering() { renderOwner = this; }
    void closeRendering() { respawns.clear();if (renderOwner == this) renderOwner = null; }
    void worldChanged() { respawns.clear();for (String id : IDS) if (registry.state(id) == ModuleRegistry.State.ENABLED) registry.disable(id); }
    static boolean respawnScreen(net.minecraft.client.gui.screens.Screen screen){
        var owner=renderOwner;
        if(owner==null || !owner.respawn.enabled || !owner.respawn.instant.value() || !(screen instanceof DeathScreen))return false;
        if(!owner.respawn.attempt(screen,0,true))return false;
        owner.screenRespawnRequests++;return true;
    }
    /** Tool inventory actions run after Totem/Replenish, never inside vanilla mining callbacks. */
    void afterInventoryTick(InventoryModules inventory){
        if(!autoTool.enabled)return;
        autoTool.onTick();
        if(autoTool.mode.value()==2 && autoTool.considerInventory.value())autoTool.inventoryTools.finish(inventory,autoTool.startMin.value(),autoTool.startMax.value(),autoTool.clickMin.value(),autoTool.clickMax.value(),autoTool.returnDelay.value(),autoTool.noMove.value(),autoTool.noRotate.value(),autoTool.notBreaking.value());
    }
    int toolInventoryAttempts(){return autoTool.inventoryTools.attempts();}
    int toolInventoryRestores(){return autoTool.inventoryTools.restores();}
    int toolBedReads(){return autoTool.nearBeds.reads();}
    static boolean protectMining(net.minecraft.core.BlockPos pos){
        var owner=renderOwner;
        if(owner==null || !owner.autoTool.enabled || owner.autoTool.mode.value()==0 || !(owner.mc.hitResult instanceof BlockHitResult hit) || !hit.getBlockPos().equals(pos))return false;
        owner.autoTool.onTick();
        if(owner.autoTool.blocked)owner.toolBlocks++;
        return owner.autoTool.blocked;
    }
    static void noteToolCombat(){var owner=renderOwner;if(owner!=null && owner.mc.player!=null){owner.autoTool.combatPlayer=owner.mc.player;owner.autoTool.lastCombat=owner.mc.player.tickCount;}}
    int toolBlocks(){return toolBlocks;}
    private int toolBlocks;
    static boolean shouldOutline(Entity entity) {
        var owner=renderOwner;
        if(owner==null||!owner.mc.isSameThread()||!owner.outline.enabled||owner.mc.player==null||owner.mc.level==null||entity==null||entity.level()!=owner.mc.level||entity.isRemoved())return false;
        var p=owner.outline.published;boolean self=entity==owner.mc.player,firstPerson=owner.mc.options.getCameraType().isFirstPerson();
        if(!FeatureRules.outlineSelf(self,(Boolean)p.get(Outline.SELF),firstPerson)||entity==owner.mc.getCameraEntity()&&firstPerson)return false;
        var kind=entity instanceof Player?FeatureRules.EntityKind.PLAYER:entity instanceof net.minecraft.world.entity.Mob?FeatureRules.EntityKind.MOB:
            entity instanceof net.minecraft.world.entity.item.ItemEntity?FeatureRules.EntityKind.ITEM:entity instanceof net.minecraft.world.entity.item.PrimedTnt?FeatureRules.EntityKind.TNT:FeatureRules.EntityKind.OTHER;
        boolean empty=entity instanceof net.minecraft.world.entity.item.ItemEntity item&&item.getItem().isEmpty();
        boolean legacy=FeatureRules.entityTarget(kind,(Boolean)p.get(Outline.PLAYERS),(Boolean)p.get(Outline.MOBS),(Boolean)p.get(Outline.ITEMS),(Boolean)p.get(Outline.TNT),empty);
        boolean object=(Boolean)p.get(Outline.CRYSTALS)&&entity instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal
            ||(Boolean)p.get(Outline.PROJECTILES)&&entity instanceof net.minecraft.world.entity.projectile.Projectile
            ||(Boolean)p.get(Outline.VEHICLES)&&entity instanceof net.minecraft.world.entity.vehicle.VehicleEntity;
        String id=net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        if(!FeatureRules.outlineSelection((Integer)p.get(Outline.FILTER)==1,ToolRules.member((String)p.get(Outline.TYPES),id),legacy,object,empty,entity==owner.mc.player.getVehicle()))return false;
        return FeatureRules.outline(owner.mc.player.distanceToSqr(entity),(Double)p.get(Outline.RANGE),false,entity.isAlive(),entity.isSpectator(),entity.isInvisible(),(Boolean)p.get(Outline.INVISIBLE));
    }
    /** Called only for transient EntityRenderState.outlineColor, never Entity#getTeamColor or flags. */
    static int outlineColor(Entity entity,int original){
        if(original==0||!shouldOutline(entity))return original;var owner=renderOwner;var p=owner.outline.published;
        int mode=(Integer)p.get(Outline.MODE),base=original&0xffffff,fallback=channels(p,Outline.RED);
        var living=entity instanceof net.minecraft.world.entity.LivingEntity l?l:null;
        if(mode==1)base=fallback;
        else if(mode==2){
            var category=entity.getType().getCategory();
            int palette=entity instanceof Player?0:category==net.minecraft.world.entity.MobCategory.CREATURE?1:
                category==net.minecraft.world.entity.MobCategory.WATER_AMBIENT||category==net.minecraft.world.entity.MobCategory.WATER_CREATURE||category==net.minecraft.world.entity.MobCategory.UNDERGROUND_WATER_CREATURE||category==net.minecraft.world.entity.MobCategory.AXOLOTLS?2:
                category==net.minecraft.world.entity.MobCategory.MONSTER?3:category==net.minecraft.world.entity.MobCategory.AMBIENT?4:5;
            base=VisualRules.outlineCategory(palette);
        }else if(mode==3||mode==5)base=living==null?fallback:VisualRules.outlineHealth(living.getHealth(),living.getMaxHealth(),mode==3,fallback);
        else if(mode==4)base=VisualRules.outlineDistance(entity.getEyePosition().distanceTo(owner.mc.gameRenderer.mainCamera().position()));
        boolean friend=entity instanceof Player player&&CombatRules.isFriend((String)p.get(Outline.FRIENDS),player.getGameProfile().name());
        boolean target=(Boolean)p.get(Outline.TARGET)&&owner.mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit&&hit.getEntity()==entity;
        int result=VisualRules.outlinePriority(original,base,(Integer)p.get(Outline.PRIORITY),living!=null,living!=null&&living.hurtTime>0,entity.isInvisible(),friend,target,channels(p,Outline.FRIEND_RED),channels(p,Outline.INVISIBLE_RED),channels(p,Outline.HURT_RED),channels(p,Outline.TARGET_RED));
        var observations=owner.outline.observations;var old=observations.get(entity.getId());
        if(old==null&&observations.size()==16)observations.remove(observations.keySet().iterator().next());
        observations.put(entity.getId(),new int[]{old==null?1:old[0]+1,result});return result;
    }
    private static int channels(List<Object> values,int start){return VisualRules.rgb((Integer)values.get(start),(Integer)values.get(start+1),(Integer)values.get(start+2));}
    int[] outlineObservation(int entityId){var value=outline.observations.get(entityId);return value==null?new int[]{0,0}:value.clone();}
    int outlineObservations(){return outline.observations.size();}
    private abstract static class Base implements ClientModule {
        final ModuleDefinition definition;
        volatile boolean enabled;
        Base(String id, String name, String description, Category category, Setting<?>... settings) {
            definition = new ModuleDefinition(id,name,description,category,List.of(settings));
        }
        public ModuleDefinition definition() { return definition; }
        public void onEnable(ModuleScope scope) { enabled = true; }
        public void onDisable() { enabled = false; }
    }
    private final class AutoTool extends Base {
        private final Setting<Boolean> restore,creative;
        private final Setting<Double> minimum;
        private final Setting<Integer> mode=Setting.choice("selection-mode","Auswahl-Modell",0,List.of("Nova Legacy","Meteor","LiquidBounce Dynamic","LiquidBounce Static"));
        private final Setting<Integer> slot=Setting.integer("static-slot","Static: Hotbar-Platz1–9",1,1,9);
        private final Setting<Integer> preference=Setting.choice("enchant-preference","Meteor: Verzauberung bevorzugen",1,List.of("Keine","Fortune","Silk Touch"));
        private final Setting<Boolean> enderSilk=Setting.flag("silk-touch-ender-chest","Meteor: Silk Touch für Endertruhe",true),fortune=Setting.flag("fortune-ores-crops","Meteor: Fortune für Erze/Pflanzen",false);
        private final Setting<Boolean> antiBreak=Setting.flag("anti-break","Donor-Modi: Werkzeugbruch verhindern",false),ignoreDurability=Setting.flag("ignore-durability","Dynamic: Resthaltbarkeit ignorieren",false);
        private final Setting<Integer> breakPercent=Setting.integer("anti-break-percent","Anti-Break unter Haltbarkeit %",10,1,100);
        private final Setting<Integer> delay=Setting.integer("switch-delay","Donor-Modi: Wechselverzögerung/Ticks",0,0,100),returnDelay=Setting.integer("switch-back-delay","Donor-Modi: Rückwechsel nach Ruhe/Ticks",20,0,100);
        private final Setting<Integer> itemMode=Setting.choice("item-list-mode","Werkzeug-Liste",0,List.of("Blacklist","Whitelist")),blockMode=Setting.choice("block-list-mode","Block-Liste",0,List.of("Blacklist","Whitelist"));
        private final Setting<String> items=ids("item-list","Werkzeug-IDs (max.24)",""),blocks=ids("block-list","Block-IDs (max.24)","");
        private final Setting<Boolean> silkHandler=Setting.flag("silk-handler","Dynamic: Silk-Touch-Filter",false);
        private final Setting<Integer> silkMode=Setting.choice("silk-list-mode","Silk-Touch-Filter",1,List.of("Blacklist","Whitelist"));
        private final Setting<String> silkBlocks=ids("silk-blocks","Silk-Touch-Block-IDs","minecraft:ender_chest, minecraft:glowstone, minecraft:sea_lantern, minecraft:turtle_egg");
        private final Setting<Boolean> sneak=Setting.flag("require-sneaking","Donor-Modi: nur beim Schleichen",false),combat=Setting.flag("not-during-combat","Donor-Modi: 40 Ticks Kampfpause",false);
        private final Setting<Boolean> considerInventory=Setting.flag("consider-inventory","Dynamic: Werkzeuge aus Hauptinventar",false);
        private final Setting<Integer> startMin=Setting.integer("inventory-start-min-ms","Inventar: Start Minimum/ms",50,0,1000),startMax=Setting.integer("inventory-start-max-ms","Inventar: Start Maximum/ms",100,0,1000);
        private final Setting<Integer> clickMin=Setting.integer("inventory-click-min-ms","Inventar: Klick Minimum/ms",100,0,1000),clickMax=Setting.integer("inventory-click-max-ms","Inventar: Klick Maximum/ms",200,0,1000);
        private final Setting<Boolean> noMove=Setting.flag("inventory-no-movement","Inventar: keine Bewegung",false),noRotate=Setting.flag("inventory-no-rotation","Inventar: keine Drehung",false),notBreaking=Setting.flag("inventory-not-breaking","Inventar: nicht beim Abbau",false);
        private final Setting<Boolean> nearBed=Setting.flag("require-near-bed","Donor-Modi: Bett in Nähe erforderlich",false);
        private final Setting<Double> bedDistance=Setting.decimal("bed-distance","Bett: maximale Augenentfernung",10,3,50);
        private final ToolInventoryController inventoryTools=new ToolInventoryController(mc);
        private final ToolBedTracker nearBeds=new ToolBedTracker();
        private final FeatureRules.ToolLease lease = new FeatureRules.ToolLease();
        private final dev.unknownnova.core.features.combined.ToolTiming timing=new dev.unknownnova.core.features.combined.ToolTiming();
        private LocalPlayer player,combatPlayer;
        private long lastCombat=Long.MIN_VALUE,revision=-1;
        private boolean blocked;
        private Setting<String> ids(String id,String title,String initial){return new Setting<>(id,title,initial,v->{try{return v.equals(dev.unknownnova.core.features.combined.ToolRules.cleanIds(v));}catch(IllegalArgumentException bad){return false;}});}
        AutoTool() { this(Setting.flag("switch-back","Nach Abbau zurückwechseln",true),Setting.decimal("minimum-durability","Legacy: Mindesthaltbarkeit %",10,0,100),Setting.flag("creative","Auch im Kreativmodus",false)); }
        AutoTool(Setting<Boolean> restore, Setting<Double> minimum,Setting<Boolean> creative) {
            super("auto-tool","Auto Tool","Ein Auto-Tool-ID: Legacy, Meteor oder LiquidBounce Dynamic/Static. Hotbar-Auswahl, Verzauberungs-/Listenfilter, verzögerter Rückwechsel und optionaler Abbauschutz. Manuelle Auswahl hat Vorrang; kein stiller Inventartausch.",Category.PLAYER,restore,minimum,creative);this.restore=restore;this.minimum=minimum;this.creative=creative;
        }
        public ModuleDefinition definition(){var base=super.definition();var options=new java.util.ArrayList<Setting<?>>(base.settings());options.addAll(List.of(mode,slot,preference,enderSilk,fortune,antiBreak,ignoreDurability,breakPercent,delay,returnDelay,itemMode,blockMode,items,blocks,silkHandler,silkMode,silkBlocks,sneak,combat,considerInventory,startMin,startMax,clickMin,clickMax,noMove,noRotate,notBreaking,nearBed,bedDistance));return new ModuleDefinition(base.id(),base.title(),base.description(),base.category(),options);}
        public void onTick() {
            blocked=false;inventoryTools.begin();
            if (player != mc.player) { release(false);timing.reset();inventoryTools.reset();nearBeds.reset();player = mc.player; }
            if (player == null || mc.level == null) return;
            long next=0;for(var option:definition().settings())next+=option.revision();
            if(next!=revision){release(false);timing.reset();inventoryTools.reset();nearBeds.reset();revision=next;}
            if(!inventoryTools.observe()){timing.interrupt();release();return;}
            if(mode.value()!=2 || !considerInventory.value())inventoryTools.reset();
            if(!nearBed.value() || mode.value()==0)nearBeds.reset();
            if(player.hurtTime>0){combatPlayer=player;lastCombat=player.tickCount;}
            boolean blockHit=mc.hitResult instanceof BlockHitResult && mc.hitResult.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK;
            boolean safe=!FreecamModule.active() && !AnchorMacroModule.busy() && !TotemSequence.busy() && FeatureRules.toolContext(player.isAlive(),player.isSpectator(),player.isCreative(),creative.value(),mc.gui.screen()!=null,
                mc.isWindowActive(),mc.isPaused(),true,player.isUsingItem(),player.isPassenger(),blockHit);
            if(!safe){timing.interrupt();inventoryTools.reset();nearBeds.reset();release();return;}
            if(!mc.options.keyAttack.isDown()){
                timing.interrupt();lease.maySelect(player.getInventory().getSelectedSlot());
                if(timing.returnReady(player.tickCount,mode.value()==0?0:returnDelay.value()))release();return;
            }
            if(mode.value()!=0 && (sneak.value() && !player.isShiftKeyDown() || combat.value() && combatPlayer==player && player.tickCount-lastCombat<40)){timing.interrupt();release();return;}
            if(mode.value()!=0 && nearBed.value() && !nearBeds.matches(mc,bedDistance.value())){timing.interrupt();release();return;}
            var hit=(BlockHitResult)mc.hitResult;var pos=hit.getBlockPos();
            // hasChunkAt before getBlockState: never request or generate a target chunk.
            if(mc.level.isOutsideBuildHeight(pos) || !mc.level.hasChunkAt(pos)){timing.interrupt();release();return;}
            var state=mc.level.getBlockState(pos);
            if(!FeatureRules.toolTarget(true,state.isAir(),state.getDestroySpeed(mc.level,pos),player.getEyePosition().distanceToSqr(hit.getLocation()),player.blockInteractionRange())){timing.interrupt();release();return;}
            if(mode.value()!=0 && !dev.unknownnova.core.features.combined.ToolRules.allows(blockMode.value(),dev.unknownnova.core.features.combined.ToolRules.member(blocks.value(),net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()))){timing.interrupt();release();return;}
            var inventory = player.getInventory(); int current = inventory.getSelectedSlot();
            blocked=protectedStack(inventory.getItem(current));
            if (!lease.maySelect(current)) {inventoryTools.reset();return;}
            if(!timing.ready(pos.immutable(),player.tickCount,mode.value()==0?0:delay.value()))return;
            int best = current; double bestScore = score(inventory.getItem(current),state);
            if(mode.value()==2 && considerInventory.value()){
                double[] scores=new double[36];for(int i=0;i<36;i++)scores[i]=score(inventory.getItem(i),state);
                int candidate=dev.unknownnova.core.features.combined.ToolInventoryRules.best(scores,current,true);
                if(candidate>=9){inventoryTools.request(candidate);return;}
                if(candidate<0)return;
                best=candidate;inventoryTools.touch();
            }
            else if(mode.value()==3)best=slot.value()-1;
            else for (int i=0;i<9;i++) { double candidate=score(inventory.getItem(i),state); if (candidate>bestScore || mode.value()==2 && candidate>=0 && candidate==bestScore && Math.abs(i-current)<Math.abs(best-current)) { best=i; bestScore=candidate; } }
            if (best!=current) { lease.selected(current,best); inventory.setSelectedSlot(best);inventoryTools.selected(best);toolSwitches++; }
            timing.active(player.tickCount);
            blocked=protectedStack(inventory.getItem(inventory.getSelectedSlot()));
        }
        private boolean protectedStack(net.minecraft.world.item.ItemStack stack){return mode.value()!=0 && dev.unknownnova.core.features.combined.ToolRules.protectedTool(antiBreak.value(),stack.isDamageableItem(),stack.getDamageValue(),stack.getMaxDamage(),breakPercent.value());}
        private int enchant(net.minecraft.world.item.ItemStack stack,net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key){
            for(var entry:stack.getEnchantments().entrySet())if(entry.getKey().is(key))return entry.getIntValue();return 0;
        }
        private double score(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.block.state.BlockState state) {
            if(mode.value()==0)return FeatureRules.toolScore(stack.getDestroySpeed(state),stack.isCorrectToolForDrops(state),state.requiresCorrectToolForDrops(),stack.isDamageableItem(),stack.getDamageValue(),stack.getMaxDamage(),minimum.value());
            if(protectedStack(stack) || !dev.unknownnova.core.features.combined.ToolRules.allows(itemMode.value(),dev.unknownnova.core.features.combined.ToolRules.member(items.value(),net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())))return -1;
            int silk=enchant(stack,net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH),luck=enchant(stack,net.minecraft.world.item.enchantment.Enchantments.FORTUNE),efficiency=enchant(stack,net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY);
            if(mode.value()==2){
                boolean listed=dev.unknownnova.core.features.combined.ToolRules.member(silkBlocks.value(),net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
                if(!dev.unknownnova.core.features.combined.ToolRules.silkAllows(silkHandler.value(),listed,silkMode.value(),silk))return -1;
                return dev.unknownnova.core.features.combined.ToolRules.liquid(stack.getDestroySpeed(state),efficiency,ignoreDurability.value(),stack.isDamageableItem(),stack.getDamageValue(),stack.getMaxDamage());
            }
            if(enderSilk.value() && state.is(net.minecraft.world.level.block.Blocks.ENDER_CHEST) && silk==0 || fortune.value() && fortunable(state) && luck==0)return -1;
            boolean shears=stack.getItem() instanceof net.minecraft.world.item.ShearsItem;
            boolean bamboo=stack.is(net.minecraft.tags.ItemTags.SWORDS) && (state.getBlock() instanceof net.minecraft.world.level.block.BambooStalkBlock || state.getBlock() instanceof net.minecraft.world.level.block.BambooSaplingBlock);
            boolean special=bamboo || shears && (state.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock || state.is(net.minecraft.tags.BlockTags.WOOL));
            boolean tool=special || shears || stack.is(net.minecraft.tags.ItemTags.AXES) || stack.is(net.minecraft.tags.ItemTags.HOES) || stack.is(net.minecraft.tags.ItemTags.PICKAXES) || stack.is(net.minecraft.tags.ItemTags.SHOVELS);
            double result=dev.unknownnova.core.features.combined.ToolRules.meteor(stack.getDestroySpeed(state),tool,stack.isCorrectToolForDrops(state),special,enchant(stack,net.minecraft.world.item.enchantment.Enchantments.UNBREAKING),efficiency,enchant(stack,net.minecraft.world.item.enchantment.Enchantments.MENDING),luck,silk,preference.value());
            if(result>=0 && bamboo){var component=stack.get(net.minecraft.core.component.DataComponents.TOOL);if(component!=null)result+=9000+component.getMiningSpeed(state)*1000;}
            return result;
        }
        // Exact pinned Meteor Xray.ORES membership, with Ancient Debris excluded.
        // Do not depend on removed/renamed ore-family tag constants across targets.
        private static final java.util.Set<net.minecraft.world.level.block.Block> FORTUNE_ORES=java.util.Set.of(net.minecraft.world.level.block.Blocks.COAL_ORE,net.minecraft.world.level.block.Blocks.DEEPSLATE_COAL_ORE,net.minecraft.world.level.block.Blocks.IRON_ORE,net.minecraft.world.level.block.Blocks.DEEPSLATE_IRON_ORE,net.minecraft.world.level.block.Blocks.GOLD_ORE,net.minecraft.world.level.block.Blocks.DEEPSLATE_GOLD_ORE,net.minecraft.world.level.block.Blocks.LAPIS_ORE,net.minecraft.world.level.block.Blocks.DEEPSLATE_LAPIS_ORE,net.minecraft.world.level.block.Blocks.REDSTONE_ORE,net.minecraft.world.level.block.Blocks.DEEPSLATE_REDSTONE_ORE,net.minecraft.world.level.block.Blocks.DIAMOND_ORE,net.minecraft.world.level.block.Blocks.DEEPSLATE_DIAMOND_ORE,net.minecraft.world.level.block.Blocks.EMERALD_ORE,net.minecraft.world.level.block.Blocks.DEEPSLATE_EMERALD_ORE,net.minecraft.world.level.block.Blocks.COPPER_ORE,net.minecraft.world.level.block.Blocks.DEEPSLATE_COPPER_ORE,net.minecraft.world.level.block.Blocks.NETHER_GOLD_ORE,net.minecraft.world.level.block.Blocks.NETHER_QUARTZ_ORE);
        private boolean fortunable(net.minecraft.world.level.block.state.BlockState state){return state.getBlock() instanceof net.minecraft.world.level.block.CropBlock || FORTUNE_ORES.contains(state.getBlock());}
        private void release(){release(true);}
        private void release(boolean gesture) {
            if (player != null && mc.player == player) { var inventory=player.getInventory();int current=inventory.getSelectedSlot(),target=gesture?lease.suspend(current,restore.value(),mc.options.keyAttack.isDown()):lease.release(current,restore.value());if(target!=current){inventory.setSelectedSlot(target);inventoryTools.selected(target);toolRestores++;} }
            else lease.release(0,false);
        }
        public void onDisable() { release(false);timing.reset();inventoryTools.reset();nearBeds.reset();blocked=false;combatPlayer=null;lastCombat=Long.MIN_VALUE;player=null;super.onDisable(); }
    }
    private final class AutoRespawn extends Base {
        private final Setting<Double> delay;
        private final Setting<Boolean> focused,deathWaypoint;
        private final Setting<Boolean> instant=Setting.flag("instant-screen","Meteor: sofort beim Todesschirm (ignoriert Tick-Verzögerung)",false);
        // Vanilla may announce the death screen before the health=0 packet is applied.
        // Retain that authoritative screen signal until a replacement player or a
        // subsequently observed dying->living transition, not a single stale health read.
        private LocalPlayer announcedDeath;
        private boolean sawDying;
        private LocalPlayer capturedPlayer;
        private net.minecraft.client.multiplayer.ClientLevel capturedWorld;
        private dev.unknownnova.core.features.combined.WaypointBook.Draft captured;
        private final FeatureRules.RespawnGate gate = new FeatureRules.RespawnGate();
        AutoRespawn() { this(Setting.decimal("delay-ticks","Verzögerung in Ticks",20,0,200),Setting.flag("only-focused","Nur bei aktivem Spielfenster",true),Setting.flag("death-waypoint","Tod-Wegpunkt vor Auto-Respawn",false)); }
        AutoRespawn(Setting<Double> delay,Setting<Boolean> focused,Setting<Boolean> deathWaypoint) {
            super("auto-respawn","Auto Respawn","Ein lokaler Versuch pro beobachtetem Tod; RAM-Verlauf und optional Tod-Wegpunkt ohne Zielwahl. Kein Hardcore-Respawn oder Servererfolgsversprechen.",Category.PLAYER,delay,focused,deathWaypoint);this.delay=delay;this.focused=focused;this.deathWaypoint=deathWaypoint;
        }
        public ModuleDefinition definition(){var base=super.definition();var settings=new java.util.ArrayList<Setting<?>>(base.settings());settings.add(instant);return new ModuleDefinition(base.id(),base.title(),base.description(),base.category(),settings);}
        public void onTick() {attempt(mc.gui.screen(),instant.value()?0:(int)Math.round(delay.value()),false);}
        private boolean attempt(net.minecraft.client.gui.screens.Screen screen,int ticks,boolean deathSignal) {
            boolean dying=mc.player!=null && mc.player.isDeadOrDying();
            if(deathSignal && mc.player!=null){announcedDeath=mc.player;sawDying=dying;}
            else if(mc.player!=announcedDeath || sawDying && !dying){announcedDeath=null;sawDying=false;}
            if(announcedDeath!=null && dying)sawDying=true;
            boolean dead=dying || mc.player!=null && mc.player==announcedDeath;
            if(!dead){capturedPlayer=null;capturedWorld=null;captured=null;}
            else if(capturedPlayer!=mc.player){
                capturedPlayer=mc.player;capturedWorld=mc.level;captured=null;
                if(mc.level!=null)try{captured=dev.unknownnova.core.features.combined.WaypointBook.observed("Tod",mc.level.dimension().identifier().toString(),mc.player.getX(),mc.player.getY(),mc.player.getZ());}
                catch(IllegalArgumentException unavailable){/* Log unavailable, never invent/clamp a location. */}
            }
            boolean eligible=FeatureRules.respawnContext(mc.player!=null && mc.level!=null,dead,mc.player!=null && mc.player.isSpectator(),
                screen instanceof DeathScreen,mc.level!=null && mc.level.getLevelData().isHardcore(),mc.isWindowActive(),focused.value());
            if(gate.tick(mc.player,screen,dead,eligible,ticks)){
                var navigation=WaypointService.current();
                var point=capturedWorld==mc.level && navigation.ready()?captured:null;
                respawns.record(point,deathWaypoint.value(),navigation.book());
                respawnRequests++;mc.player.respawn();mc.gui.setScreen(null);return true;
            }
            return false;
        }
        public void onDisable() { gate.reset();announcedDeath=null;sawDying=false;capturedPlayer=null;capturedWorld=null;captured=null;super.onDisable(); }
    }
    private static final class Outline extends Base {
        // Positional immutable snapshot follows the definition order below. No render-thread Setting reads.
        private static final int RANGE=0,INVISIBLE=1,PLAYERS=2,MOBS=3,ITEMS=4,TNT=5,FILTER=6,TYPES=7,CRYSTALS=8,PROJECTILES=9,VEHICLES=10,SELF=11,MODE=12,RED=13,GREEN=14,BLUE=15,PRIORITY=16,FRIENDS=17,FRIEND_RED=18,FRIEND_GREEN=19,FRIEND_BLUE=20,INVISIBLE_RED=21,INVISIBLE_GREEN=22,INVISIBLE_BLUE=23,HURT_RED=24,HURT_GREEN=25,HURT_BLUE=26,TARGET=27,TARGET_RED=28,TARGET_GREEN=29,TARGET_BLUE=30;
        private volatile List<Object> published;
        private final java.util.LinkedHashMap<Integer,int[]> observations=new java.util.LinkedHashMap<>();
        Outline(){this(List.of(
            Setting.decimal("range","Reichweite in Blöcken",128,16,256),Setting.flag("invisible","Unsichtbare Entities",false),Setting.flag("players","Spieler",true),Setting.flag("mobs","Mobs (keine Rüstungsständer)",false),Setting.flag("items","Gedroppte Items",false),Setting.flag("primed-tnt","Gezündetes TNT",false),
            Setting.choice("entity-filter","Entity-Auswahl",0,List.of("Bisherige Familien","Exakte Typenliste")),new Setting<String>("entity-list","Exakte Entity-IDs (max24)","",v->v.equals(ToolRules.cleanIds(v))),
            Setting.flag("crystals","Endkristalle",false),Setting.flag("projectiles","Projektile",false),Setting.flag("vehicles","Fahrzeuge (nie eigenes)",false),Setting.flag("include-self","Eigener Körper in dritter Person",false),
            Setting.choice("color-mode","Glow-Farbmodell",0,List.of("Vanilla unverändert","Statisches RGB","Meteor Kategorien","Meteor Health","Meteor Distance","LB Health (ohne Scoreboard)")),
            Setting.integer("red","Statisch / Health-Fallback Rot",255,0,255),Setting.integer("green","Statisch / Health-Fallback Grün",255,0,255),Setting.integer("blue","Statisch / Health-Fallback Blau",255,0,255),
            Setting.choice("color-priority","Farbpriorität",0,List.of("Keine Überschreibung","Meteor Freunde","LB Hurt / Invisible / Friend")),Setting.friendNames("friends","Lokale ESP-Freundesnamen",""),
            Setting.integer("friend-red","Freunde Rot",0,0,255),Setting.integer("friend-green","Freunde Grün",255,0,255),Setting.integer("friend-blue","Freunde Blau",0,0,255),
            Setting.integer("invisible-red","Unsichtbar Rot",255,0,255),Setting.integer("invisible-green","Unsichtbar Grün",165,0,255),Setting.integer("invisible-blue","Unsichtbar Blau",0,0,255),
            Setting.integer("hurt-red","Verletzt Rot",255,0,255),Setting.integer("hurt-green","Verletzt Grün",0,0,255),Setting.integer("hurt-blue","Verletzt Blau",0,0,255),
            Setting.flag("highlight-target","Fadenkreuz-Entity hervorheben",false),Setting.integer("target-red","Fadenkreuz Rot",200,0,255),Setting.integer("target-green","Fadenkreuz Grün",200,0,255),Setting.integer("target-blue","Fadenkreuz Blau",255,0,255)));
        }
        Outline(List<Setting<?>> options){super("player-esp","Entity ESP","Ein Vanilla-Glow-Pfad für empfangene Entities: Typen/Familien, Objekte, dritte Person, Donor-RGB und Farbprioritäten. Keine Boxen/Shader/Tracer oder Serverflags. Exakte Typen ersetzen die Familien; eigenes Fahrzeug und Sicherheitsgrenzen bleiben ausgeschlossen.",Category.VISUAL,options.toArray(Setting<?>[]::new));onTick();}
        public void onEnable(ModuleScope scope){observations.clear();onTick();super.onEnable(scope);}
        public void onTick(){published=definition.settings().stream().map(s->(Object)s.value()).toList();}
        public void onDisable(){super.onDisable();observations.clear();}
    }
}
