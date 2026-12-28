package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.FeatureRules;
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
    private final AutoRespawn respawn=new AutoRespawn();
    private final dev.unknownnova.core.features.combined.RespawnHistory respawns=new dev.unknownnova.core.features.combined.RespawnHistory();
    dev.unknownnova.core.features.combined.RespawnHistory respawns(){return respawns;}
    static dev.unknownnova.core.features.combined.RespawnHistory currentRespawns(){return java.util.Objects.requireNonNull(renderOwner,"Nova utilities not initialized").respawns;}
    private int toolSwitches,toolRestores,respawnRequests,screenRespawnRequests;
    int screenRespawnRequests(){return screenRespawnRequests;}
    int toolSwitches(){return toolSwitches;}int toolRestores(){return toolRestores;}int respawnRequests(){return respawnRequests;}
    private static volatile UtilityModules renderOwner;
    UtilityModules(ModuleRegistry registry) {
        this.registry = registry;
        registry.register(new Sprint()); registry.register(new AutoTool()); registry.register(respawn);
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
    static boolean shouldOutline(Entity entity) {
        UtilityModules owner = renderOwner;
        if (owner == null || !owner.outline.enabled || owner.mc.player == null || entity==null || entity.level() != owner.mc.level) return false;
        var kind=entity instanceof Player?FeatureRules.EntityKind.PLAYER:entity instanceof net.minecraft.world.entity.Mob?FeatureRules.EntityKind.MOB:
            entity instanceof net.minecraft.world.entity.item.ItemEntity?FeatureRules.EntityKind.ITEM:entity instanceof net.minecraft.world.entity.item.PrimedTnt?FeatureRules.EntityKind.TNT:FeatureRules.EntityKind.OTHER;
        boolean selected=FeatureRules.entityTarget(kind,owner.outline.publishedPlayers,owner.outline.publishedMobs,owner.outline.publishedItems,owner.outline.publishedTnt,
            entity instanceof net.minecraft.world.entity.item.ItemEntity item && item.getItem().isEmpty());
        if(!selected)return false;
        return FeatureRules.outline(owner.mc.player.distanceToSqr(entity), owner.outline.publishedRange,
            entity == owner.mc.player, entity.isAlive(), entity.isSpectator(), entity.isInvisible(), owner.outline.publishedInvisible);
    }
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
    private final class Sprint extends Base {
        private final Setting<Boolean> omni, avoidWater;
        private LocalPlayer player;
        private boolean owned;
        Sprint() { this(Setting.flag("omnidirectional","Seitwärts/rückwärts sprinten",false),Setting.flag("avoid-water","Nicht im Wasser",true)); }
        Sprint(Setting<Boolean> omni, Setting<Boolean> water) {
            super("sprint","Sprint","Meteor + LiquidBounce: gemeinsame Sprintsteuerung, keine KeepSprint-/Paketmodi.",Category.MOVEMENT,omni,water); this.omni = omni; avoidWater = water;
        }
        public void onTick() {
            if (mc.player != player) { release(); player = mc.player; }
            if (player == null) return;
            boolean can = !FreecamModule.active() && mc.gui.screen() == null && player.isAlive() && FeatureRules.sprint(player.zza,player.xxa,omni.value(),player.isInWater(),avoidWater.value(),player.horizontalCollision,player.isCrouching(),player.isUsingItem(),player.isPassenger(),player.getFoodData().getFoodLevel(),player.getAbilities().instabuild);
            if (can) { if (!player.isSprinting()) owned = true; player.setSprinting(true); } else release();
        }
        private void release() {
            if (owned && player != null && mc.player == player && !mc.options.keySprint.isDown()) player.setSprinting(false);
            owned = false;
        }
        public void onDisable() { release(); player = null; super.onDisable(); }
    }
    private final class AutoTool extends Base {
        private final Setting<Boolean> restore,creative;
        private final Setting<Double> minimum;
        private final FeatureRules.ToolLease lease = new FeatureRules.ToolLease();
        private LocalPlayer player;
        AutoTool() { this(Setting.flag("switch-back","Nach Abbau zurückwechseln",true),Setting.decimal("minimum-durability","Mindesthaltbarkeit %",10,0,100),Setting.flag("creative","Auch im Kreativmodus",false)); }
        AutoTool(Setting<Boolean> restore, Setting<Double> minimum,Setting<Boolean> creative) {
            super("auto-tool","Auto Tool","Geeignete Hotbar nach Basis-Abbautempo; manuelle Auswahl hat Vorrang. Nur geladene erreichbare Abbaublöcke; keine Effizienz-/Verzauberungsprognose.",Category.PLAYER,restore,minimum,creative);this.restore=restore;this.minimum=minimum;this.creative=creative;
        }
        public void onTick() {
            if (player != mc.player) { release(false); player = mc.player; }
            if (player == null || mc.level == null) return;
            boolean blockHit=mc.hitResult instanceof BlockHitResult && mc.hitResult.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK;
            if(FreecamModule.active() || AnchorMacroModule.busy() || TotemSequence.busy() || !FeatureRules.toolContext(player.isAlive(),player.isSpectator(),player.isCreative(),creative.value(),mc.gui.screen()!=null,
                mc.isWindowActive(),mc.isPaused(),mc.options.keyAttack.isDown(),player.isUsingItem(),player.isPassenger(),blockHit)){release();return;}
            var hit=(BlockHitResult)mc.hitResult;var pos=hit.getBlockPos();
            // hasChunkAt before getBlockState: never request or generate a target chunk.
            if(mc.level.isOutsideBuildHeight(pos) || !mc.level.hasChunkAt(pos)){release();return;}
            var state=mc.level.getBlockState(pos);
            if(!FeatureRules.toolTarget(true,state.isAir(),state.getDestroySpeed(mc.level,pos),player.getEyePosition().distanceToSqr(hit.getLocation()),player.blockInteractionRange())){release();return;}
            var inventory = player.getInventory(); int current = inventory.getSelectedSlot();
            if (!lease.maySelect(current)) return;
            int best = current; double score = score(inventory.getItem(current),state);
            for (int i=0;i<9;i++) { double candidate=score(inventory.getItem(i),state); if (candidate>score) { best=i; score=candidate; } }
            if (best!=current) { lease.selected(current,best); inventory.setSelectedSlot(best);toolSwitches++; }
        }
        private double score(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.block.state.BlockState state) {
            return FeatureRules.toolScore(stack.getDestroySpeed(state),stack.isCorrectToolForDrops(state),state.requiresCorrectToolForDrops(),stack.isDamageableItem(),stack.getDamageValue(),stack.getMaxDamage(),minimum.value());
        }
        private void release(){release(true);}
        private void release(boolean gesture) {
            if (player != null && mc.player == player) { var inventory=player.getInventory();int current=inventory.getSelectedSlot(),target=gesture?lease.suspend(current,restore.value(),mc.options.keyAttack.isDown()):lease.release(current,restore.value());if(target!=current){inventory.setSelectedSlot(target);toolRestores++;} }
            else lease.release(0,false);
        }
        public void onDisable() { release(false); player=null; super.onDisable(); }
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
        private final Setting<Double> range;
        private final Setting<Boolean> invisible,players,mobs,items,tnt;
        volatile double publishedRange=128;
        volatile boolean publishedInvisible,publishedMobs,publishedItems,publishedTnt,publishedPlayers=true;
        Outline() { this(Setting.decimal("range","Reichweite in Blöcken",128,16,256),Setting.flag("invisible","Unsichtbare Entities",false),Setting.flag("players","Spieler",true),Setting.flag("mobs","Mobs (keine Rüstungsständer)",false),Setting.flag("items","Gedroppte Items",false),Setting.flag("primed-tnt","Gezündetes TNT",false)); }
        Outline(Setting<Double> range,Setting<Boolean> invisible,Setting<Boolean> players,Setting<Boolean> mobs,Setting<Boolean> items,Setting<Boolean> tnt) {
            super("player-esp","Entity ESP","Player ESP erweitert: ein Vanilla-Glow-Hook für Spieler, optional Mobs, Drops und TNT. Raven-Verhaltensvergleich; kein Raven-Code, keine Boxen/Shader/Serverflags.",Category.VISUAL,range,invisible,players,mobs,items,tnt);this.range=range;this.invisible=invisible;this.players=players;this.mobs=mobs;this.items=items;this.tnt=tnt;
        }
        public void onEnable(ModuleScope scope){onTick();super.onEnable(scope);}
        public void onTick() { publishedRange=range.value(); publishedInvisible=invisible.value();publishedPlayers=players.value();publishedMobs=mobs.value();publishedItems=items.value();publishedTnt=tnt.value(); }
    }
}
