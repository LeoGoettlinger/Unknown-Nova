package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.ToolInventoryRules;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BedBlock;

/** Opt-in loaded-world near-bed search. No chunk requests, block entity snapshots,
 * hidden bed inference or donor global scanner. At most1024 positions + one cached
 * validation per observed tick; absence stays false while a bounded scan completes. */
final class ToolBedTracker {
    private BlockPos origin,bed;
    private Object world;
    private double range;
    private int cursor,lastTick=Integer.MIN_VALUE,reads,lastWork;
    int reads(){return reads;}
    boolean matches(Minecraft mc,double distance){
        if(mc.player==null||mc.level==null){reset();return false;}
        var eye=mc.player.getEyePosition();var center=BlockPos.containing(eye);
        if(world!=mc.level){reset();world=mc.level;}
        if(!center.equals(origin)||range!=distance){origin=center;range=distance;cursor=0;bed=null;}
        if(lastTick!=mc.player.tickCount){lastTick=mc.player.tickCount;lastWork=0;}
        if(bed!=null){
            if(lastWork==0){lastWork++;reads++;if(!valid(mc,bed))bed=null;}
            if(bed!=null && ToolInventoryRules.near(eye.x,eye.y,eye.z,bed.getX(),bed.getY(),bed.getZ(),distance))return true;
            bed=null;
        }
        int radius=(int)Math.ceil(distance),volume=ToolInventoryRules.volume(radius);
        while(lastWork<1024){
            var pos=origin.offset(ToolInventoryRules.offset(cursor,radius,0),ToolInventoryRules.offset(cursor,radius,1),ToolInventoryRules.offset(cursor,radius,2));cursor=(cursor+1)%volume;lastWork++;
            if(!ToolInventoryRules.near(eye.x,eye.y,eye.z,pos.getX(),pos.getY(),pos.getZ(),distance))continue;
            reads++;
            if(valid(mc,pos)){bed=pos;return true;}
        }
        return false;
    }
    private boolean valid(Minecraft mc,BlockPos pos){return !mc.level.isOutsideBuildHeight(pos) && mc.level.hasChunkAt(pos) && mc.level.getBlockState(pos).getBlock() instanceof BedBlock;}
    void reset(){origin=null;bed=null;world=null;cursor=0;range=0;lastTick=Integer.MIN_VALUE;lastWork=0;reads=0;}
}
