package dev.unknownnova.core;

import dev.unknownnova.core.features.combined.*;
import java.util.HashSet;
import java.util.concurrent.atomic.AtomicBoolean;

public final class EnvironmentContracts {
    private static int checks;
    private static void check(boolean value){checks++;if(!value)throw new AssertionError("Environment contract "+checks);}
    private static void invalid(Runnable task){try{task.run();throw new AssertionError("Accepted invalid bounds");}catch(IllegalArgumentException expected){checks++;}}
    public static void main(String[] args)throws Exception{
        var survey=new LightSurvey();check(survey.result()==null && !survey.collecting());check(survey.step((x,y,z)->{throw new AssertionError("Unexpected read");})==0);
        for(int r=1;r<=4;r++)for(int encoded=0;encoded<256;encoded++){
            final int radius=r,value=encoded;var positions=new HashSet<String>();
            survey.begin(-12,63,-31,r);
            check(survey.centeredAt(-12,63,-31,r) && !survey.centeredAt(-11,63,-31,r));
            int reads=0;
            while(survey.collecting()){
                check(survey.result()==null);
                int step=survey.step((x,y,z)->{
                    if(x < -12-radius || x > -12+radius || z < -31-radius || z > -31+radius || y<62 || y>64 || !positions.add(x+","+y+","+z))throw new AssertionError("Duplicate/outside sample");
                    return value;
                });check(step>0 && step<=27);reads+=step;
            }
            int total=(2*r+1)*(2*r+1)*3;var result=survey.result();
            check(reads==total && positions.size()==total);check(result.available()==total && result.unavailable()==0);
            check(result.block().get(value/16)==total && result.sky().get(value%16)==total);
            check(result.block().stream().mapToInt(Integer::intValue).sum()==total && result.sky().stream().mapToInt(Integer::intValue).sum()==total);
            for(int threshold=0;threshold<16;threshold++)check(result.lowBlock(threshold)==(value/16<=threshold?total:0));
            check(survey.step((x,y,z)->{throw new AssertionError("Completed survey read");})==0);
        }
        survey.begin(0,0,0,1);survey.step((x,y,z)->x==0?-1:255);var old=survey.result();check(old.unavailable()==9 && old.available()==18);
        try{old.block().set(15,0);throw new AssertionError("Mutable snapshot");}catch(UnsupportedOperationException expected){checks++;}
        survey.begin(8,9,10,4);check(survey.result()==null);survey.step((x,y,z)->0);survey.clear();check(!survey.collecting() && survey.result()==null);check(old.available()==18);
        for(int r:new int[]{-1,0,5,Integer.MAX_VALUE})invalid(()->survey.begin(0,0,0,r));
        invalid(()->survey.begin(Integer.MAX_VALUE,0,0,1));invalid(()->survey.begin(0,Integer.MIN_VALUE,0,1));invalid(()->old.lowBlock(-1));invalid(()->old.lowBlock(16));
        survey.begin(0,0,0,1);invalid(()->survey.step((x,y,z)->256));survey.clear();
        var rejected=new AtomicBoolean();var thread=new Thread(()->{try{survey.begin(0,0,0,1);}catch(IllegalStateException expected){rejected.set(true);}});thread.start();thread.join();check(rejected.get());
        for(long day:new long[]{-48001,-24000,-1,0,1,23999,24000,90000,Long.MAX_VALUE,Long.MIN_VALUE})for(int phase:new int[]{0,6000,12000,18000,23999}){
            long visual=VisualClock.at(day,phase);check(Math.floorMod(visual,24000)==phase);
            if(day>-100000 && day<100000)check(Math.floorDiv(visual,24000)==Math.floorDiv(day,24000));
        }
        invalid(()->VisualClock.at(0,-1));invalid(()->VisualClock.at(0,24000));
        System.out.println("PASS "+checks+" environment clock/bounded light-grid assertions; generated synthetic samples, not rendered sky/spawn/source detection acceptance");
    }
}
