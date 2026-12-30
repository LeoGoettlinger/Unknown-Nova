package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.FeatureRules;
import dev.unknownnova.core.features.combined.SprintRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import java.util.List;

/** One existing Sprint ID, Legacy default; real movement/jump/attack hooks.
 * No server rotation manager, packet suppression or fabricated input bindings. */
public final class SprintModule implements ClientModule {
    private static SprintModule instance;
    private final Minecraft mc=Minecraft.getInstance();
    private final Setting<Boolean> omni=Setting.flag("omnidirectional","Legacy: seitwärts/rückwärts sprinten",false),avoidWater=Setting.flag("avoid-water","Legacy: nicht im Wasser",true);
    private final Setting<Integer> model=Setting.choice("sprint-model","Sprint-Modell",0,List.of("Nova Legacy","Meteor Strict","Meteor Rage","LiquidBounce Legit","LiquidBounce Omni"));
    private final Setting<Boolean> stationary=Setting.flag("stationary","Rage: im Stand sprinten",false),waterStop=Setting.flag("donor-water-stop","Meteor: im Wasser stoppen",true);
    private final Setting<Boolean> ignoreBlind=Setting.flag("ignore-blindness","LiquidBounce: Blindheit ignorieren",false),ignoreHunger=Setting.flag("ignore-hunger","LiquidBounce: Hunger ignorieren",false),ignoreCollision=Setting.flag("ignore-collision","LiquidBounce: Kollision ignorieren",false);
    private final Setting<Boolean> stopSneak=Setting.flag("stop-sneaking","LiquidBounce: bei Schleichen stoppen",true),stopUsing=Setting.flag("stop-using-item","LiquidBounce: bei Itemnutzung stoppen",true);
    private final Setting<Boolean> keep=Setting.flag("keep-sprint","Donor-Modi: Angriff behält Sprint/Impuls",false),unsprint=Setting.flag("unsprint-on-hit","Donor-Modi: vor Angriff entsprinten",false);
    private final ModuleDefinition definition=new ModuleDefinition("sprint","Sprint","Legacy, Meteor Strict/Rage, LiquidBounce Legit/Omni; echte Bewegungs-/Sprung-/Angriffshooks. Kein Server-Bypass oder stilles Drehen.",Category.MOVEMENT,List.of(omni,avoidWater,model,stationary,waterStop,ignoreBlind,ignoreHunger,ignoreCollision,stopSneak,stopUsing,keep,unsprint));
    private boolean enabled,owned;
    private LocalPlayer player;
    private int startHooks,stopHooks,jumpHooks,keptWrites,attackStops,attackStarts;
    public ModuleDefinition definition(){return definition;}
    SprintModule(){instance=this;}
    public void onEnable(ModuleScope scope){enabled=true;player=mc.player;}
    private boolean context(){return enabled && player!=null && player==mc.player && mc.level!=null && mc.gameMode!=null && !FreecamModule.active() && !player.isPassenger() && player.isAlive() && !player.isSleeping() && !player.isSpectator() && !player.isFallFlying() && !player.getAbilities().flying && mc.gui.screen()==null && mc.isWindowActive() && !mc.isPaused();}
    private boolean desired(){
        if(!context())return false;
        if(model.value()==0)return FeatureRules.sprint(player.zza,player.xxa,omni.value(),player.isInWater(),avoidWater.value(),player.horizontalCollision,player.isCrouching(),player.isUsingItem(),player.isPassenger(),player.getFoodData().getFoodLevel(),player.getAbilities().instabuild);
        var state=new SprintRules.State(player.zza,player.xxa,player.isInWater(),player.isUnderWater(),player.isInShallowWater(),player.isMobilityRestricted(),player.hasEffect(MobEffects.BLINDNESS),player.getFoodData().getFoodLevel(),player.getAbilities().instabuild,player.horizontalCollision,player.minorHorizontalCollision,player.isShiftKeyDown(),player.isUsingItem());
        return SprintRules.desired(model.value(),state,stationary.value(),waterStop.value(),ignoreBlind.value(),ignoreHunger.value(),ignoreCollision.value(),stopSneak.value(),stopUsing.value());
    }
    public void onTick(){
        if(player!=mc.player){release();player=mc.player;}
        if(desired()){if(!player.isSprinting())owned=true;player.setSprinting(true);}else release();
    }
    private void release(){if(owned&&player!=null&&player==mc.player&&!mc.options.keySprint.isDown())player.setSprinting(false);owned=false;}
    public void onDisable(){release();enabled=false;player=null;}
    private static SprintModule donor(){var s=instance;return s!=null&&s.enabled&&s.model.value()!=0&&s.player!=null&&s.player==s.mc.player&&s.mc.level!=null?s:null;}
    /** Null delegates completely to Vanilla, including no-world and disabled states. */
    public static Boolean canStart(LocalPlayer target){var s=donor();if(s==null||target!=s.mc.player)return null;s.startHooks++;return s.desired();}
    public static Boolean shouldStop(LocalPlayer target){var s=donor();if(s==null||target!=s.mc.player)return null;s.stopHooks++;return !s.desired();}
    public static void movementTail(LocalPlayer target){var s=donor();if(s!=null&&target==s.mc.player)s.onTick();}
    public static float jumpYaw(LivingEntity entity,float original){
        var s=donor();if(s==null||entity!=s.mc.player||!s.context()||!SprintRules.directionalJump(s.model.value()))return original;
        s.jumpHooks++;return SprintRules.jumpYaw(original,s.player.zza,s.player.xxa);
    }
    public static boolean jumpSprint(LivingEntity entity,boolean original){
        var s=donor();if(s==null||entity!=s.mc.player||!s.context()||!SprintRules.directionalJump(s.model.value()))return original;
        return original&&SprintRules.moving(s.player.zza,s.player.xxa);
    }
    /** Only skip local attack slowdown writes; server entities always delegate. */
    public static boolean keepAttack(Player target){
        var s=donor();boolean keep=s!=null&&target==s.mc.player&&s.keep.value()&&target.isSprinting()&&s.desired();
        if(keep)s.keptWrites++;return keep;
    }
    public static boolean beforeAttack(Player attacker){
        var s=donor();if(s==null||attacker!=s.mc.player||!s.unsprint.value()||!s.desired()||!attacker.isSprinting()||s.mc.getConnection()==null)return false;
        s.mc.getConnection().send(new ServerboundPlayerCommandPacket(attacker,ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));attacker.setSprinting(false);s.attackStops++;return true;
    }
    public static void afterAttack(Player attacker,boolean stopped){
        var s=donor();if(!stopped||s==null||attacker!=s.mc.player||!s.keep.value()||!s.desired()||attacker.isSprinting()||s.mc.getConnection()==null)return;
        attacker.setSprinting(true);s.owned=true;s.mc.getConnection().send(new ServerboundPlayerCommandPacket(attacker,ServerboundPlayerCommandPacket.Action.START_SPRINTING));s.attackStarts++;
    }
    int startHooks(){return startHooks;}int stopHooks(){return stopHooks;}int jumpHooks(){return jumpHooks;}int keptWrites(){return keptWrites;}int attackStops(){return attackStops;}int attackStarts(){return attackStarts;}
}
