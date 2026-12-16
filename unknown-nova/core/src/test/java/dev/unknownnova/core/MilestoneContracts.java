package dev.unknownnova.core;

import dev.unknownnova.core.features.timers.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public final class MilestoneContracts {
    private static int checks;
    private static void check(boolean value){checks++;if(!value)throw new AssertionError("Milestone contract "+checks);}
    private static void rejects(Runnable action){try{action.run();throw new AssertionError("Accepted invalid state");}catch(RuntimeException expected){checks++;}}
    public static void main(String[] args)throws Exception{
        var state=new ProgressMilestones();
        check(state.completed()==0 && state.bases()==0 && state.xPercent()==0 && state.yPercent()==0);
        for(int n=0;n<=3;n++){
            state.setCompleted(n);int count=0;
            for(int i=0;i<3;i++){check(state.completed(i)==(i<n));if(state.completed(i))count++;}
            check(count==n);
        }
        rejects(()->state.setCompleted(-1));rejects(()->state.setCompleted(4));check(state.completed()==3);
        rejects(()->state.completed(-1));rejects(()->state.completed(3));
        for(int n:new int[]{0,1,1234,999999}){state.setBases(n);check(state.bases()==n);}
        rejects(()->state.setBases(-1));rejects(()->state.setBases(1000000));check(state.bases()==999999);
        for(double bad:new double[]{-1,100.01,Double.NaN,Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY}){
            rejects(()->state.setXPercent(bad));rejects(()->state.setYPercent(bad));
        }
        for(int w:new int[]{1,8,215,216,217,224,320,480,960,1920})for(int h:new int[]{1,8,123,124,125,132,240,300,1080})for(int x=0;x<=100;x+=10)for(int y=0;y<=100;y+=10){
            state.setXPercent(x);state.setYPercent(y);var bounds=state.layout(w,h);
            check(bounds.x()>=0 && bounds.y()>=0 && bounds.width()>0 && bounds.height()>0);
            check(bounds.x()+bounds.width()<=w && bounds.y()+bounds.height()<=h);
            check(bounds.equals(state.layout(w,h)));
        }
        rejects(()->state.layout(0,100));rejects(()->state.layout(100,-1));
        state.setXPercent(100);state.setYPercent(100);state.resetPosition();
        check(state.xPercent()==0 && state.yPercent()==0 && state.completed()==3 && state.bases()==999999);
        var now=new AtomicLong();var timers=new CountdownTimers(now::get);var module=new ProgressTimerModule(timers);var registry=new ModuleRegistry();registry.register(module);
        check(module.definition().settings().size()==4 && !module.active());
        module.milestones().setCompleted(2);module.milestones().setBases(7);
        check(!timers.running(0) && timers.durationSeconds(0)==3600);
        registry.enable(ProgressTimerModule.ID);module.start(0);now.addAndGet(1000000000);
        module.milestones().setCompleted(1);module.milestones().setBases(9);module.milestones().setXPercent(50);
        check(timers.running(0) && timers.remainingMillis(0)==3599000);
        registry.disable(ProgressTimerModule.ID);check(!timers.running(0) && module.milestones().completed()==1 && module.milestones().bases()==9);
        registry.enable(ProgressTimerModule.ID);check(!timers.running(0) && module.milestones().completed()==1);registry.close();
        var second=new ProgressTimerModule();check(second.milestones().completed()==0 && second.milestones().bases()==0);
        var failure=new AtomicReference<Throwable>();var worker=new Thread(()->{try{state.setBases(8);}catch(Throwable e){failure.set(e);}});worker.start();worker.join();check(failure.get() instanceof IllegalStateException);check(state.bases()==999999);
        System.out.println("PASS "+checks+" milestone/editor-layout policy assertions; generated viewport combinations, not gameplay scenarios");
    }
}
