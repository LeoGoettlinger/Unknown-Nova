package dev.unknownnova.core;

import dev.unknownnova.core.features.combined.FeatureRules;

/** Rules are deterministic; this is NOT evidence of in-world movement/rendering or packets. */
public final class CombinedContracts {
    private static int checks;
    private static void check(boolean v){checks++;if(!v)throw new AssertionError("Combined contract "+checks);}
    private static void respawnHistory()throws Exception{
        var history=new dev.unknownnova.core.features.combined.RespawnHistory();var book=new dev.unknownnova.core.features.combined.WaypointBook();
        var home=book.add("Home","minecraft:overworld",0,64,0);book.select(home.id());
        var point=dev.unknownnova.core.features.combined.WaypointBook.observed("ignored","minecraft:overworld",-.1,65.9,2.1);
        var first=history.record(point,false,book);check(first.point().x()==-1 && first.point().y()==65 && first.waypoint()==dev.unknownnova.core.features.combined.RespawnHistory.Waypoint.OFF && book.points().size()==1);
        book.add("tOD 2","minecraft:overworld",9,9,9);
        var added=history.record(point,true,book);check(added.waypoint()==dev.unknownnova.core.features.combined.RespawnHistory.Waypoint.CREATED && added.point().name().equals("Tod 2_2"));
        check(book.selected().orElseThrow().equals(home) && book.points().getLast().x()==-1);
        var missing=history.record(null,true,book);check(missing.point()==null && missing.waypoint()==dev.unknownnova.core.features.combined.RespawnHistory.Waypoint.UNAVAILABLE && book.points().size()==3);
        check(history.contains(first) && !history.contains(new dev.unknownnova.core.features.combined.RespawnHistory.Attempt(first.id(),first.point(),first.waypoint())));
        var snapshot=history.entries();try{snapshot.clear();throw new AssertionError("Mutable history");}catch(UnsupportedOperationException expected){checks++;}
        for(int i=book.points().size();i<64;i++)book.add("Filler "+i,"minecraft:overworld",i,64,i);
        var old=book.points();long revision=book.revision();var full=history.record(point,true,book);
        check(full.waypoint()==dev.unknownnova.core.features.combined.RespawnHistory.Waypoint.UNAVAILABLE && book.points().equals(old) && book.revision()==revision && book.selected().orElseThrow().equals(home));
        for(int i=0;i<40;i++)history.record(point,false,book);
        check(history.entries().size()==16 && !history.contains(first) && snapshot.size()==3);
        long last=history.entries().getFirst().id();history.clear();check(history.entries().isEmpty() && !history.contains(full));
        check(history.record(point,false,book).id()>last);
        var failure=new java.util.concurrent.atomic.AtomicReference<Throwable>();var worker=new Thread(()->{try{history.clear();}catch(Throwable e){failure.set(e);}});worker.start();worker.join();check(failure.get() instanceof IllegalStateException);
    }
    public static void main(String[] args)throws Exception {
        respawnHistory();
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
        for(int mask=0;mask<2048;mask++){
            boolean[] b=new boolean[11];for(int i=0;i<11;i++)b[i]=(mask&(1<<i))!=0;
            check(FeatureRules.toolContext(b[0],b[1],b[2],b[3],b[4],b[5],b[6],b[7],b[8],b[9],b[10])==(b[0] && !b[1] && (!b[2] || b[3]) && !b[4] && b[5] && !b[6] && b[7] && !b[8] && !b[9] && b[10]));
        }
        check(FeatureRules.toolTarget(true,false,1,20.25,4.5));check(!FeatureRules.toolTarget(true,false,1,20.26,4.5));
        for(float hardness:new float[]{-1,0,Float.NaN,Float.POSITIVE_INFINITY})check(!FeatureRules.toolTarget(true,false,hardness,1,4.5));
        check(!FeatureRules.toolTarget(false,false,1,1,4.5) && !FeatureRules.toolTarget(true,true,1,1,4.5));
        check(!FeatureRules.toolTarget(true,false,1,-1,4.5) && !FeatureRules.toolTarget(true,false,1,Double.NaN,4.5));
        for(int damage:new int[]{-1,100,101,Integer.MAX_VALUE})check(FeatureRules.toolScore(8,true,false,true,damage,100,0)<0);
        for(double invalid:new double[]{-1,101,Double.NaN,Double.POSITIVE_INFINITY})try{FeatureRules.toolScore(8,true,false,false,0,0,invalid);throw new AssertionError("Invalid threshold");}catch(IllegalArgumentException expected){checks++;}
        for(int mask=0;mask<128;mask++){
            boolean[] b=new boolean[7];for(int i=0;i<7;i++)b[i]=(mask&(1<<i))!=0;
            check(FeatureRules.respawnContext(b[0],b[1],b[2],b[3],b[4],b[5],b[6])==(b[0] && b[1] && !b[2] && b[3] && !b[4] && (!b[6] || b[5])));
        }
        var gate=new FeatureRules.RespawnGate();var death=new Object();var player=new Object();
        check(!gate.tick(player,death,true,true,2));check(!gate.tick(player,death,true,true,2));check(gate.tick(player,death,true,true,2));
        for(int i=0;i<20;i++){check(!gate.tick(player,new Object(),true,true,0));check(!gate.tick(player,null,true,false,0));}
        check(!gate.tick(player,death,false,false,2));check(gate.tick(player,new Object(),true,true,0));
        check(gate.tick(new Object(),death,true,true,0));gate.reset();
        check(!gate.tick(player,death,true,true,2));check(!gate.tick(player,death,true,false,2));
        check(!gate.tick(player,death,true,true,2));check(!gate.tick(player,death,true,true,2));check(gate.tick(player,death,true,true,2));
        for(int delay:new int[]{0,1,20,200}){
            gate.reset();for(int i=0;i<delay;i++)check(!gate.tick(player,death,true,true,delay));check(gate.tick(player,death,true,true,delay));
        }
        var lease=new FeatureRules.ToolLease();check(lease.maySelect(0));lease.selected(0,3);check(lease.maySelect(3));check(lease.release(3,true)==0);
        lease.selected(2,4);check(!lease.maySelect(7));check(lease.release(7,true)==7);check(lease.maySelect(7));
        lease.selected(7,2);check(lease.release(2,false)==2);
        lease.selected(1,3);check(!lease.maySelect(7));check(lease.suspend(7,true,true)==7);check(!lease.maySelect(7));
        check(lease.suspend(7,true,false)==7 && lease.maySelect(7));
        lease.selected(1,3);check(lease.suspend(3,true,true)==1 && lease.maySelect(1));
        for(int original=0;original<9;original++)for(int chosen=0;chosen<9;chosen++)for(int current=0;current<9;current++){
            var candidate=new FeatureRules.ToolLease();candidate.selected(original,chosen);candidate.maySelect(current);
            check(candidate.release(current,true)==(current==chosen?original:current));
        }
        try{lease.release(9,true);throw new AssertionError("Invalid release slot");}catch(IllegalArgumentException expected){checks++;}
        System.out.println("PASS "+checks+" combined feature rule checks; no in-world acceptance");
    }
}
