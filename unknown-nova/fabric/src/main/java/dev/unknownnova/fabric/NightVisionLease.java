package dev.unknownnova.fabric;

import dev.unknownnova.fabric.mixin.FullbrightEffectAccessor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Client-only potion presentation. Preserve real effects; never remove an unowned server replacement.
 * Meteor/LiquidBounce night-vision behavior with Nova lifecycle ownership instead of unconditional removal.
 */
final class NightVisionLease {
    private LocalPlayer player;
    private MobEffectInstance original,owned;
    private int originalAt,lastAt,lastDuration,lastAmplifier;
    private boolean lastAmbient,lastVisible,lastIcon;
    void tick(LocalPlayer current,int duration){
        if(current!=player){close();player=current;}
        if(player==null)return;
        var effect=player.getEffect(MobEffects.NIGHT_VISION);
        if(owned!=null&&!stillOwned(effect)){original=owned=null;}
        if(effect!=null&&(effect.isInfiniteDuration()||effect.getDuration()>=duration)){remember(effect);return;}
        if(owned==null){original=effect==null?null:new MobEffectInstance(effect);originalAt=player.tickCount;}
        var next=effect==null?new MobEffectInstance(MobEffects.NIGHT_VISION,duration,0):new MobEffectInstance(effect);
        ((FullbrightEffectAccessor)(Object)next).nova$duration(duration);
        player.addEffect(next);owned=player.getEffect(MobEffects.NIGHT_VISION);remember(owned);
    }
    private boolean stillOwned(MobEffectInstance effect){
        if(effect!=owned)return false;
        int expected=lastDuration-Math.max(0,player.tickCount-lastAt);
        return effect!=null&&Math.abs(effect.getDuration()-expected)<=1&&effect.getAmplifier()==lastAmplifier
            &&effect.isAmbient()==lastAmbient&&effect.isVisible()==lastVisible&&effect.showIcon()==lastIcon;
    }
    private void remember(MobEffectInstance effect){if(effect==owned&&effect!=null){lastDuration=effect.getDuration();lastAt=player.tickCount;lastAmplifier=effect.getAmplifier();
        lastAmbient=effect.isAmbient();lastVisible=effect.isVisible();lastIcon=effect.showIcon();}}
    void close(){
        if(player!=null&&owned!=null&&stillOwned(player.getEffect(MobEffects.NIGHT_VISION))){
            player.removeEffect(MobEffects.NIGHT_VISION);
            if(original!=null){
                var restore=new MobEffectInstance(original);
                int remaining=original.isInfiniteDuration()?-1:original.getDuration()-Math.max(0,player.tickCount-originalAt);
                if(remaining==-1&&original.isInfiniteDuration()||remaining>0){((FullbrightEffectAccessor)(Object)restore).nova$duration(remaining);player.addEffect(restore);}
            }
        }
        player=null;original=owned=null;
    }
}
