package dev.unknownnova.core;

import dev.unknownnova.core.features.combined.SoundHistory;
import dev.unknownnova.core.features.combined.SoundRoutes;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public final class SoundContracts {
    private static int checks;
    private static void check(boolean value){checks++;if(!value)throw new AssertionError("Sound contract "+checks);}
    private static void rejects(Runnable action){try{action.run();throw new AssertionError("Accepted invalid request");}catch(RuntimeException expected){checks++;}}
    private static void routing()throws Exception{
        var now=new AtomicLong();var routes=new SoundRoutes(now::get);String chest="minecraft:block.chest.open";
        check(routes.rules().isEmpty() && routes.route(chest)==SoundRoutes.Route.BOTH);
        for(String invalid:new String[]{null,"","*","minecraft:*","minecraft:block.*.open","minecraft:Block","minecraft:a\n","a".repeat(161),"a:b**"})rejects(()->routes.add(invalid,SoundRoutes.Route.BOTH,0));
        rejects(()->routes.add(chest,SoundRoutes.Route.HUD,-1));rejects(()->routes.add(chest,SoundRoutes.Route.HUD,30001));
        check(routes.route(null)==SoundRoutes.Route.IGNORE && routes.route("invalid")==SoundRoutes.Route.IGNORE);
        var exact=routes.add(chest,SoundRoutes.Route.HISTORY,1000);var prefix=routes.add("minecraft:block.chest.*",SoundRoutes.Route.HUD,0);
        check(routes.route(chest)==SoundRoutes.Route.HISTORY);check(routes.route(chest)==SoundRoutes.Route.IGNORE);
        check(routes.route("minecraft:block.chest.close")==SoundRoutes.Route.HUD);
        now.addAndGet(999999999);check(routes.route(chest)==SoundRoutes.Route.IGNORE);now.incrementAndGet();check(routes.route(chest)==SoundRoutes.Route.HISTORY);
        now.addAndGet(-500000000);check(routes.route(chest)==SoundRoutes.Route.IGNORE);
        routes.resetCooldowns();check(routes.route(chest)==SoundRoutes.Route.HISTORY);
        var frozen=routes.rules();rejects(()->frozen.clear());rejects(()->routes.add(chest,SoundRoutes.Route.IGNORE,0));
        check(routes.remove(exact.id()) && !routes.remove(exact.id()));check(routes.route(chest)==SoundRoutes.Route.HUD);
        check(frozen.size()==2 && frozen.getFirst().id()==exact.id());routes.clear();
        var ignore=routes.add("minecraft:block.*",SoundRoutes.Route.IGNORE,0);routes.add(chest,SoundRoutes.Route.BOTH,0);
        check(ignore.id()>prefix.id() && routes.route(chest)==SoundRoutes.Route.IGNORE);
        check(routes.route("minecraft:entity.cat.ambient")==SoundRoutes.Route.BOTH);
        routes.clear();for(int i=0;i<16;i++)routes.add("minecraft:event."+i,SoundRoutes.Route.BOTH,0);
        rejects(()->routes.add("minecraft:overflow",SoundRoutes.Route.HUD,0));check(routes.rules().size()==16);
        var wrapNow=new AtomicLong(Long.MAX_VALUE-100000);var wrap=new SoundRoutes(wrapNow::get);wrap.add(chest,SoundRoutes.Route.HUD,1000);
        check(wrap.route(chest)==SoundRoutes.Route.HUD);wrapNow.addAndGet(1000000000);check(wrap.route(chest)==SoundRoutes.Route.HUD);
        check(SoundRoutes.direction(10,0,0).equals("90° links"));check(SoundRoutes.direction(-10,0,0).equals("90° rechts"));
        check(SoundRoutes.direction(10,0,-90).equals("vorne") && SoundRoutes.direction(0,0,90).equals("hier (XZ)"));
        check(SoundRoutes.direction(Double.NaN,0,0).equals("Richtung unbekannt"));
        for(int yaw=-720;yaw<=720;yaw++)check(SoundRoutes.direction(10,0,yaw).equals(SoundRoutes.direction(10,0,yaw+360)));
        var failure=new AtomicReference<Throwable>();var worker=new Thread(()->{try{routes.route(chest);}catch(Throwable error){failure.set(error);}});worker.start();worker.join();check(failure.get() instanceof IllegalStateException);
    }
    public static void main(String[] args)throws Exception{
        routing();
        var now=new AtomicLong();var history=new SoundHistory(now::get);String id="minecraft:block.chest.open";
        for(String invalid:new String[]{null,"","Minecraft:bad","bad\nid","a".repeat(161)})check(!history.add(invalid,0,64,0,8));
        for(double invalid:new double[]{Double.NaN,Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY,30000001})check(!history.add(id,invalid,64,0,8));
        check(!history.add(id,0,4097,0,8));check(history.snapshot(8).isEmpty());
        rejects(()->history.snapshot(0));rejects(()->history.add(id,0,0,0,31));
        for(int x=-16;x<=16;x++)for(int y=-16;y<=16;y++)for(int z=-16;z<=16;z++)for(double range:new double[]{0,.5,1,8,16,128})
            check(SoundHistory.inRange(x,y,z,0,0,0,range)==((double)x*x+(double)y*y+(double)z*z<=range*range));
        for(double range:new double[]{-1,128.1,Double.NaN,Double.POSITIVE_INFINITY})rejects(()->SoundHistory.inRange(0,0,0,0,0,0,range));
        check(!SoundHistory.inRange(0,0,0,Double.NaN,0,0,128));
        check(history.add(id,1.1,64,2.1,8));check(history.add(id,1.9,64,2.9,8));check(history.snapshot(8).size()==1 && history.snapshot(8).getFirst().count()==2);
        now.addAndGet(250000000);history.add(id,1.9,64,2.9,8);check(history.snapshot(8).size()==2);
        var immutable=history.snapshot(8);rejects(()->immutable.clear());
        history.clear();history.add(id,-.1,64,0,8);history.add(id,.1,64,0,8);check(history.snapshot(8).size()==2);
        history.clear();for(int i=0;i<2000;i++)history.add(id,0,64,0,8);check(history.snapshot(8).size()==1 && history.snapshot(8).getFirst().count()==SoundHistory.MAX_COUNT);
        history.clear();for(int i=0;i<100;i++)history.add("minecraft:sound."+i,i,64,0,30);
        var entries=history.snapshot(30);check(entries.size()==32 && entries.getFirst().id().endsWith("99") && entries.getLast().id().endsWith("68"));
        now.addAndGet(999999999);check(history.snapshot(1).size()==32);now.incrementAndGet();check(history.snapshot(1).isEmpty());
        history.add(id,0,64,0,8);now.addAndGet(2000000000);check(history.ageSeconds(history.snapshot(8).getFirst())==2);now.addAndGet(-1000000000);check(history.ageSeconds(history.snapshot(8).getFirst())==2);
        history.clear();check(history.snapshot(8).isEmpty());
        var wrapClock=new AtomicLong(Long.MAX_VALUE-100000);var wrap=new SoundHistory(wrapClock::get);wrap.add(id,0,0,0,1);wrapClock.addAndGet(1000000000);check(wrap.snapshot(1).isEmpty());
        var failure=new AtomicReference<Throwable>();var worker=new Thread(()->{try{history.add(id,0,0,0,8);}catch(Throwable error){failure.set(error);}});worker.start();worker.join();check(failure.get() instanceof IllegalStateException);
        System.out.println("PASS "+checks+" local sound range/history policy assertions; generated combinations, not player/base detection or audio acceptance");
    }
}
