package dev.unknownnova.core;

import dev.unknownnova.core.features.combined.FeatureRules;

/** Rules are deterministic; this is NOT evidence of in-world movement/rendering or packets. */
public final class CombinedContracts {
    private static int checks;
    private static void check(boolean v){checks++;if(!v)throw new AssertionError("Combined contract "+checks);}
    public static void main(String[] args) {
        for(int mask=0;mask<16;mask++)for(var kind:FeatureRules.EntityKind.values())for(boolean empty:new boolean[]{false,true}){
            boolean players=(mask&1)!=0,mobs=(mask&2)!=0,items=(mask&4)!=0,tnt=(mask&8)!=0;
            boolean expected=switch(kind){case PLAYER->players;case MOB->mobs;case ITEM->items && !empty;case TNT->tnt;default->false;};
            check(FeatureRules.entityTarget(kind,players,mobs,items,tnt,empty)==expected);
        }
        check(FeatureRules.sprint(1,0,false,false,true,false,false,false,false,20,false));
        check(!FeatureRules.sprint(0,1,false,false,true,false,false,false,false,20,false));
        check(FeatureRules.sprint(0,1,true,false,true,false,false,false,false,20,false));
        check(!FeatureRules.sprint(1,0,false,true,true,false,false,false,false,20,false));
        check(!FeatureRules.sprint(1,0,false,false,true,true,false,false,false,20,false));
        check(!FeatureRules.sprint(1,0,false,false,true,false,true,false,false,20,false));
        check(!FeatureRules.sprint(1,0,false,false,true,false,false,true,false,20,false));
        check(!FeatureRules.sprint(1,0,false,false,true,false,false,false,true,20,false));
        check(!FeatureRules.sprint(1,0,false,false,true,false,false,false,false,6,false));
        check(FeatureRules.sprint(1,0,false,false,true,false,false,false,false,0,true));
        check(!FeatureRules.sprint(Float.NaN,0,true,false,true,false,false,false,false,20,false));
        check(FeatureRules.outline(256,16,false,true,false,false,false));
        check(!FeatureRules.outline(257,16,false,true,false,false,false));
        check(!FeatureRules.outline(1,16,true,true,false,false,false));
        check(!FeatureRules.outline(1,16,false,false,false,false,false));
        check(!FeatureRules.outline(1,16,false,true,true,false,false));
        check(!FeatureRules.outline(1,16,false,true,false,true,false));
        check(FeatureRules.outline(1,16,false,true,false,true,true));
        check(!FeatureRules.outline(Double.NaN,16,false,true,false,false,false));
        check(!FeatureRules.outline(-1,16,false,true,false,false,false));
        check(FeatureRules.toolScore(8,true,true,true,90,100,10)==8);
        check(FeatureRules.toolScore(8,true,true,true,91,100,10)<0);
        check(FeatureRules.toolScore(8,false,true,false,0,0,10)<0);
        check(FeatureRules.toolScore(Float.NaN,true,false,false,0,0,0)<0);
        var gate=new FeatureRules.RespawnGate();var death=new Object();
        check(!gate.tick(death,true,2));check(!gate.tick(death,true,2));check(gate.tick(death,true,2));
        for(int i=0;i<20;i++)check(!gate.tick(death,true,2));
        check(!gate.tick(null,false,2));check(gate.tick(new Object(),true,0));
        gate.reset();check(!gate.tick(death,false,0));
        var lease=new FeatureRules.ToolLease();check(lease.maySelect(0));lease.selected(0,3);check(lease.maySelect(3));check(lease.release(3,true)==0);
        lease.selected(2,4);check(!lease.maySelect(7));check(lease.release(7,true)==7);check(lease.maySelect(7));
        lease.selected(7,2);check(lease.release(2,false)==2);
        System.out.println("PASS "+checks+" combined feature rule checks; no in-world acceptance");
    }
}
