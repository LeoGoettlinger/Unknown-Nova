package dev.unknownnova.core;

import dev.unknownnova.core.features.combined.SoundHistory;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public final class SoundContracts {
    private static int checks;
    private static void check(boolean value){checks++;if(!value)throw new AssertionError("Sound contract "+checks);}
    private static void rejects(Runnable action){try{action.run();throw new AssertionError("Accepted invalid request");}catch(RuntimeException expected){checks++;}}
    public static void main(String[] args)throws Exception{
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
