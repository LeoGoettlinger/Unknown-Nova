package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.CombatRules;
import dev.unknownnova.fabric.mixin.CombatKeyAccessor;
import dev.unknownnova.fabric.mixin.CombatInputAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

/** Complete Donut dcbb34b Triggerbot behavior (MIT); provenance/combat-modules.json. */
public final class TriggerbotModule implements ClientModule {
    private static final int MIN_ATTACK_GAP = 2;
    // Smart critical fallback is twelve airborne ticks (CombatRules).
    private static int manualAttackSerial;

    private final ModuleRegistry registry;
    private final java.util.function.BooleanSupplier combatBusy;
    private final AimAssistModule aim;
    private boolean enabled;
    private final Setting<Integer> reaction=Setting.integer("reaction","Reaktions-Ticks",2,0,10),jitter=Setting.integer("jitter","Zufällige Zusatzticks",1,0,4),crits=Setting.choice("crits","Kritische Treffer",1,java.util.List.of("Off","Smart","Only"));
    private final Setting<Boolean> holdAttack=Setting.flag("hold-attack","Angriffstaste muss gehalten werden",false),skipShielding=Setting.flag("skip-shielding","Schildblock vermeiden",true),players=Setting.flag("players","Spieler",true),hostiles=Setting.flag("hostiles","Feindliche Mobs",false),passives=Setting.flag("passives","Passive Mobs",false),invisible=Setting.flag("invisible","Unsichtbare Ziele",false),skipFriends=Setting.flag("skip-friends","Freunde und Team überspringen",true),anyItem=Setting.flag("any-item","Alle Items / leere Hand",false),swords=Setting.flag("swords","Schwerter",true),axes=Setting.flag("axes","Äxte",true),mace=Setting.flag("mace","Streitkolben",true);
    private final Setting<String> friends=Setting.friendNames("friends","Gemeinsame Freunde (Namen)","");
    private final ModuleDefinition definition=new ModuleDefinition("triggerbot","Triggerbot","Donut-Angriff auf das aktuelle Vanilla-Fadenkreuzziel: echte Abklingzeit, Reaktion/Jitter, Smart/Only-Crits, Waffen-/Ziel-/Freundfilter, Schildrichtung und manuelle Eingabepriorität. Kein Reichweiten-/Sichtlinien-Bypass.",Category.COMBAT,java.util.List.of(reaction,jitter,crits,holdAttack,skipShielding,players,hostiles,passives,invisible,skipFriends,anyItem,swords,axes,mace,friends));
    private int attacks;
    int attacks(){return attacks;}
    public boolean isFriend(String name){return CombatRules.isFriend(friends.value(),name);}
    private ClientLevel level;
    private LocalPlayer player;
    private LivingEntity trackedTarget;
    private int seenManualAttack = manualAttackSerial;
    private long tick;
    private long targetReady;
    private long chargeReady = -1;
    private long airborneSince = -1;
    private long lastAttack = -MIN_ATTACK_GAP;

    TriggerbotModule(ModuleRegistry registry,java.util.function.BooleanSupplier combatBusy,AimAssistModule aim){this.registry=registry;this.combatBusy=combatBusy;this.aim=aim;registry.register(this);}
    public ModuleDefinition definition(){return definition;}
    public void onEnable(ModuleScope scope){enabled=true;seenManualAttack=manualAttackSerial;clearTiming();lastAttack=-MIN_ATTACK_GAP;tick=0;scope.own(this::onDisable);}
    public void onDisable(){disconnect();}
    public void onTick(){tick(Minecraft.getInstance(),combatBusy.getAsBoolean());}
    void worldChanged(){if(registry.state("triggerbot")==ModuleRegistry.State.ENABLED)registry.disable("triggerbot");else disconnect();}

    public static void noteManualAttack() {
        manualAttackSerial++;
    }

    public void tick(Minecraft client, boolean combatBusy) {
        boolean manualAttack = seenManualAttack != manualAttackSerial;
        seenManualAttack = manualAttackSerial;
        if (client.player != player || client.level != level) {
            clearTiming();
            player = client.player;
            level = client.level;
            tick = 0;
            lastAttack = -MIN_ATTACK_GAP;
        }
        tick++;
        if (!enabled || combatBusy || !canAct(client, player)) {
            clearTiming();
            return;
        }

        if (player.getAttackStrengthScale(0.5F) < 1.0F) chargeReady = -1;
        else if (chargeReady < 0) chargeReady = tick + jitter();
        if (player.onGround()) airborneSince = -1;
        else if (airborneSince < 0) airborneSince = tick;

        // Use the vanilla crosshair raycast at the current position after entity movement.
        client.hitResult = player.raycastHitResult(1.0F,player);
        client.crosshairPickEntity = client.hitResult instanceof EntityHitResult entityHit ? entityHit.getEntity() : null;
        if (!(client.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)
                || !isTarget(player, target) || !clearLine(player, hit.getLocation())) {
            trackedTarget = null;
            return;
        }
        if (target != trackedTarget) {
            trackedTarget = target;
            targetReady = tick + reaction.value() + jitter();
        }
        if (manualAttack || ((CombatKeyAccessor) client.options.keyAttack).nova$queuedClicks() > 0
                || ((CombatInputAccessor)client).nova$missTime() > 0 || tick < targetReady || chargeReady < 0 || tick < chargeReady
                || tick - lastAttack < MIN_ATTACK_GAP || holdAttack.value() && !client.options.keyAttack.isDown()) return;

        ItemStack held = player.getMainHandItem();
        if (!weaponAllowed(held) || held.has(DataComponents.PIERCING_WEAPON)
                || !held.isItemEnabled(level.enabledFeatures()) || player.cannotAttackWithItem(held, 0)
                || !inReach(player, hit, held) || !critAllows(player, crits.value())) return;
        if (skipShielding.value() && !disablesShield(held) && shieldBlocks(target, player)) return;

        client.gameMode.attack(player, target);attacks++;
        if(target instanceof Player opponent)aim.preferTarget(opponent);
        PlatformCombat.attackSwing(player);
        lastAttack = tick;
        chargeReady = -1;
    }

    public void disconnect() {
        enabled = false;
        player = null;
        level = null;
        clearTiming();
    }

    private void clearTiming() {
        trackedTarget = null;
        chargeReady = airborneSince = -1;
    }

    boolean isTarget(LocalPlayer player, LivingEntity target) {
        if (target == player || target == player.getVehicle() || target instanceof ArmorStand || !target.isAlive()
                || !target.isAttackable() || target.isInvisible() && !invisible.value()) return false;
        if (target instanceof Player other) {
            return players.value() && !other.isCreative() && !other.isSpectator()
                    && (!skipFriends.value() || !player.isAlliedTo(other) && !isFriend(other.getGameProfile().name()));
        }
        return target instanceof Enemy ? hostiles.value() : passives.value();
    }

    boolean weaponAllowed(ItemStack held) {
        return anyItem.value() || swords.value() && held.is(ItemTags.SWORDS)
                || axes.value() && held.is(ItemTags.AXES) || mace.value() && held.is(Items.MACE);
    }

    private static boolean inReach(LocalPlayer player, EntityHitResult hit, ItemStack held) {
        var range = held.get(DataComponents.ATTACK_RANGE);
        return range == null ? player.isWithinEntityInteractionRange(hit.getEntity().getBoundingBox(), 0)
                : range.isInRange(player, hit.getLocation());
    }

    private static boolean clearLine(LocalPlayer player, Vec3 point) {
        var eye = player.getEyePosition();
        var block = player.level().clip(new ClipContext(eye, point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return block.getType() == HitResult.Type.MISS || eye.distanceToSqr(block.getLocation()) >= eye.distanceToSqr(point) - 0.001;
    }

    private boolean critAllows(LocalPlayer player,int mode){
        boolean stance=!player.onGround()&&!player.onClimbable()&&!player.isInWater()&&!player.isMobilityRestricted()&&!player.isPassenger()&&!player.isSprinting();
        return CombatRules.critAllows(mode,stance,player.fallDistance>0,tick,airborneSince);
    }

    private static boolean shieldBlocks(LivingEntity target, LocalPlayer attacker) {
        ItemStack blocking = target.getItemBlockingWith();
        if (blocking == null) return false;
        var shield = blocking.get(DataComponents.BLOCKS_ATTACKS);
        if (shield == null) return false;
        var damage = attacker.level().damageSources().playerAttack(attacker);
        if (shield.bypassedBy().map(types->types.contains(damage.typeHolder())).orElse(false)) return false;
        Vec3 towardAttacker = attacker.position().subtract(target.position()).multiply(1, 0, 1).normalize();
        Vec3 facing = target.calculateViewVector(0, target.getYHeadRot());
        return shield.resolveBlockedDamage(damage, 1, Math.acos(Mth.clamp(towardAttacker.dot(facing), -1.0, 1.0))) > 0;
    }

    private static boolean disablesShield(ItemStack held) {
        var weapon = held.get(DataComponents.WEAPON);
        return weapon != null && weapon.disableBlockingForSeconds() > 0;
    }

    private static boolean canAct(Minecraft client, LocalPlayer player) {
        return player != null && client.level != null && client.gameMode != null && client.gui.screen() == null
                && !client.isPaused() && client.isWindowActive() && client.getCameraEntity() == player
                && player.isAlive() && !player.isSpectator() && !player.isUsingItem() && !player.isHandsBusy()
                && !client.gameMode.isDestroying() && !FreecamModule.active();
    }

    private int jitter() {
        return jitter.value() > 0 ? ThreadLocalRandom.current().nextInt(jitter.value() + 1) : 0;
    }
}
