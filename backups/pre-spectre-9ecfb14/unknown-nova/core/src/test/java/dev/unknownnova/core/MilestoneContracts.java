package dev.unknownnova.core;

import dev.unknownnova.core.features.timers.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public final class MilestoneContracts {
    private static int checks;
    private static void check(boolean value){checks++;if(!value)throw new AssertionError("Milestone contract "+checks);}
    private static void rejects(Runnable action){try{action.run();throw new AssertionError("Accepted invalid state");}catch(RuntimeException expected){checks++;}}
    private static void dragContracts()throws Exception{
        var progress=new ProgressMilestones();var drag=new ProgressMilestones.Drag(progress);
        check(!drag.active() && !drag.move(480,300,0,0) && !drag.finish(480,300,0,0));
        progress.setCompleted(2);progress.setBases(17);progress.setXPercent(37.7);progress.setYPercent(62.3);
        var initial=progress.layout(480,300);
        check(!drag.begin(480,300,initial.x()-1,initial.y()));
        check(!drag.begin(480,300,initial.x()+initial.width(),initial.y()));
        check(!drag.begin(480,300,initial.x(),initial.y()+initial.height()));
        check(drag.begin(480,300,initial.x()+7.25,initial.y()+9.5));
        check(!drag.begin(480,300,initial.x()+12,initial.y()+12));
        check(drag.finish(480,300,initial.x()+7.25,initial.y()+9.5));
        check(progress.xPercent()==37.7 && progress.yPercent()==62.3); // click/release is not a position edit
        check(drag.begin(480,300,initial.x()+7.25,initial.y()+9.5));
        check(drag.move(480,300,initial.x()+7.25+31,initial.y()+9.5));
        check(drag.layout(480,300).x()==initial.x()+31 && progress.xPercent()==37.7 && progress.yPercent()==62.3); // stationary axis never drifts
        drag.cancel();check(!drag.active() && progress.xPercent()==37.7 && progress.yPercent()==62.3);
        check(drag.begin(480,300,initial.x()+7.25,initial.y()+9.5));
        check(drag.move(480,300,-100000,-100000));check(drag.layout(480,300).x()==4 && drag.layout(480,300).y()==4 && progress.xPercent()==37.7 && progress.yPercent()==62.3);
        check(drag.finish(480,300,100000,100000));check(progress.xPercent()==100 && progress.yPercent()==100);
        drag.cancel();check(progress.xPercent()==100 && progress.yPercent()==100); // release commits
        var last=progress.layout(480,300);check(drag.begin(480,300,last.x(),last.y()));
        drag.move(480,300,0,0);check(!drag.move(640,360,200,200));
        check(!drag.active() && progress.xPercent()==100 && progress.yPercent()==100); // resize rolls back unfinished movement
        for(double invalid:new double[]{Double.NaN,Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY}){
            rejects(()->progress.positionAt(480,300,invalid,0));rejects(()->progress.positionAt(480,300,0,invalid));
            rejects(()->drag.begin(480,300,invalid,0));
        }
        check(progress.xPercent()==100 && progress.yPercent()==100);
        rejects(()->progress.positionAt(0,300,0,0));
        for(int w:new int[]{1,8,216,217,224,320,480,1920,Integer.MAX_VALUE})for(int h:new int[]{1,124,125,132,240,1080,Integer.MAX_VALUE}){
            progress.setXPercent(37.7);progress.setYPercent(62.3);var bounds=progress.layout(w,h);
            double px=bounds.x()+bounds.width()/2d,py=bounds.y()+bounds.height()/2d;
            check(drag.begin(w,h,px,py));
            check(drag.finish(w,h,Double.MAX_VALUE,Double.MAX_VALUE));
            var max=progress.layout(w,h);check(max.x()>=0 && max.y()>=0 && (long)max.x()+max.width()<=w && (long)max.y()+max.height()<=h);
            if(w-bounds.width()-2*Math.min(ProgressMilestones.MARGIN,(w-bounds.width())/2)==0)check(progress.xPercent()==37.7);else check(progress.xPercent()==100);
            if(h-bounds.height()-2*Math.min(ProgressMilestones.MARGIN,(h-bounds.height())/2)==0)check(progress.yPercent()==62.3);else check(progress.yPercent()==100);
        }
        progress.setXPercent(37.7);progress.setYPercent(62.3);var owned=progress.layout(480,300);
        check(drag.begin(480,300,owned.x()+5,owned.y()+5));check(drag.move(480,300,40,40));
        progress.setXPercent(80);progress.setYPercent(20);drag.cancel();check(progress.xPercent()==80 && progress.yPercent()==20); // no stale rollback over external edit
        owned=progress.layout(480,300);check(drag.begin(480,300,owned.x()+5,owned.y()+5));check(drag.move(480,300,40,40));
        progress.setXPercent(60);check(!drag.finish(480,300,20,20));check(progress.xPercent()==60 && progress.yPercent()==20 && !drag.active());
        check(progress.completed()==2 && progress.bases()==17);
        var snapshot=progress.layout(480,300);var failed=new AtomicReference<Throwable>();
        var worker=new Thread(()->{try{drag.begin(480,300,snapshot.x(),snapshot.y());}catch(Throwable error){failed.set(error);}});worker.start();worker.join();
        check(failed.get() instanceof IllegalStateException && !drag.active());
        var timers=new CountdownTimers();var module=new ProgressTimerModule(timers);var model=module.milestones();var gesture=new ProgressMilestones.Drag(model);
        check(gesture.begin(480,300,5,5));gesture.finish(480,300,300,200);
        check(!module.active() && !timers.running(0) && timers.durationSeconds(0)==3600 && module.definition().settings().size()==7);
    }
    private static void snapAndNudgeContracts(){
        var state=new ProgressMilestones();state.setCompleted(2);state.setBases(19);
        state.setXPercent(37.7);state.setYPercent(62.3);var initial=state.layout(480,300);
        state.nudge(480,300,1,0);check(state.layout(480,300).x()==initial.x()+1 && state.yPercent()==62.3);
        state.nudge(480,300,-1,0);check(state.layout(480,300).x()==initial.x());
        state.nudge(480,300,0,10);check(state.layout(480,300).y()==initial.y()+10);
        state.setXPercent(0);state.setYPercent(100);state.nudge(480,300,-10,10);check(state.xPercent()==0 && state.yPercent()==100);
        rejects(()->state.nudge(480,300,11,0));rejects(()->state.nudge(480,300,0,-11));
        state.positionAt(480,300,4+5.9,88+5.9,true);check(state.xPercent()==0 && state.yPercent()==50);
        state.positionAt(480,300,4+6.1,88+6.1,true);check(state.xPercent()>0 && state.yPercent()>50); // outside magnetic band
        state.setXPercent(49.99);state.setYPercent(49.99);state.positionAt(480,300,132,88,true);
        check(state.xPercent()==50 && state.yPercent()==50); // exact normalized center, even if rounded pixels already match
        state.positionAt(480,300,260-5,172-5,true);check(state.xPercent()==100 && state.yPercent()==100);
        state.positionAt(480,300,4+3,4+3,false);check(state.xPercent()>0 && state.yPercent()>0); // no implicit snapping
        state.positionAt(244,160,9,4,true);check(state.xPercent()==0); // two equally close anchors: lower wins
        for(double bad:new double[]{Double.NaN,Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY})rejects(()->state.positionAt(480,300,bad,4,true));
        var drag=new ProgressMilestones.Drag(state);state.setXPercent(1);state.setYPercent(1);var near=state.layout(480,300);
        check(drag.begin(480,300,near.x()+8,near.y()+8));check(drag.finish(480,300,near.x()+8,near.y()+8,true));
        check(state.xPercent()==1 && state.yPercent()==1); // Shift-click is NOT a drag
        check(drag.begin(480,300,near.x()+8,near.y()+8));check(drag.finish(480,300,132+8+2,88+8+2,true));
        check(state.xPercent()==50 && state.yPercent()==50);
        var center=state.layout(480,300);check(drag.begin(480,300,center.x()+8,center.y()+8));
        drag.move(480,300,4+8+2,4+8+2,true);check(drag.layout(480,300).x()==4 && drag.layout(480,300).y()==4 && state.xPercent()==50 && state.yPercent()==50);drag.cancel();
        check(state.xPercent()==50 && state.yPercent()==50); // snapping shares gesture rollback
        for(int w:new int[]{1,216,217,218,219,224,225,480,Integer.MAX_VALUE})for(int h:new int[]{1,124,125,132,240,Integer.MAX_VALUE}){
            state.setXPercent(37.7);state.setYPercent(62.3);var bounds=state.layout(w,h);
            int mx=Math.min(4,(w-bounds.width())/2),my=Math.min(4,(h-bounds.height())/2);
            int tx=w-bounds.width()-2*mx,ty=h-bounds.height()-2*my;
            state.positionAt(w,h,mx+tx/2d,my+ty/2d,true);
            check(state.xPercent()==(tx==0?37.7:50) && state.yPercent()==(ty==0?62.3:50));
            state.nudge(w,h,10,10);var nudged=state.layout(w,h);
            check(nudged.x()>=0 && nudged.y()>=0 && (long)nudged.x()+nudged.width()<=w && (long)nudged.y()+nudged.height()<=h);
        }
        check(state.completed()==2 && state.bases()==19 && state.settings().size()==7);
    }
    private static void appearanceContracts(){
        var defaults=ProgressStyle.defaults();
        check(defaults.width()==216 && defaults.height()==124 && defaults.scale()==1f);
        check(defaults.background()==0xf21f162b && defaults.stageColor()==0xffb694ec && defaults.barColor()==0xffe879b9);
        for(int n:new int[]{Integer.MIN_VALUE,49,201,Integer.MAX_VALUE})rejects(()->new ProgressStyle.Style(n,0,100));
        for(int n:new int[]{-1,3,Integer.MAX_VALUE})rejects(()->new ProgressStyle.Style(100,n,100));
        for(int n:new int[]{-1,101,Integer.MAX_VALUE})rejects(()->new ProgressStyle.Style(100,0,n));
        var state=new ProgressMilestones();state.setCompleted(2);state.setBases(71);state.setXPercent(37.7);state.setYPercent(62.3);
        var drag=new ProgressMilestones.Drag(state);
        for(int scale=50;scale<=200;scale++){
            state.setScalePercent(scale);
            for(int palette=0;palette<3;palette++)for(int opacity=0;opacity<=100;opacity++){
                var style=new ProgressStyle.Style(scale,palette,opacity);
                check(style.width()==(int)Math.ceil(216*scale/100d) && style.height()==(int)Math.ceil(124*scale/100d));
                check((style.background()>>>24)==(242*opacity+50)/100 && (style.background()&0xffffff)==0x1f162b);
                check(style.stageColor()==new ProgressStyle.Style(100,palette,100).stageColor() && style.barColor()==new ProgressStyle.Style(100,palette,100).barColor());
                check((style.stageColor()>>>24)==255 && (style.barColor()>>>24)==255);
            }
            for(int w:new int[]{1,108,215,216,320,480,1920,Integer.MAX_VALUE})for(int h:new int[]{1,62,123,124,240,300,1080,Integer.MAX_VALUE}){
                var bounds=state.layout(w,h);check(bounds.equals(drag.layout(w,h)));
                check(bounds.width()==Math.min(w,state.appearance().width()) && bounds.height()==Math.min(h,state.appearance().height()));
                check(bounds.x()>=0 && bounds.y()>=0 && (long)bounds.x()+bounds.width()<=w && (long)bounds.y()+bounds.height()<=h);
                check(drag.begin(w,h,bounds.x(),bounds.y()));check(drag.finish(w,h,bounds.x(),bounds.y()));
                check(state.xPercent()==37.7 && state.yPercent()==62.3); // scaled click-only is exact, including clipped viewports
            }
        }
        for(int scale:new int[]{50,100,200}){
            state.setScalePercent(scale);var b=state.layout(960,540);
            check(!drag.begin(960,540,b.x()+b.width(),b.y()));check(!drag.begin(960,540,b.x(),b.y()+b.height()));
            check(drag.begin(960,540,b.x()+5,b.y()+5));check(drag.move(960,540,500,300));
            state.setScalePercent(scale==200?50:200);state.setScalePercent(scale); // scale ABA invalidates deferred geometry
            check(!drag.finish(960,540,600,400) && !drag.active());
            check(state.xPercent()==37.7 && state.yPercent()==62.3 && drag.layout(960,540).equals(state.layout(960,540)));
            check(drag.begin(960,540,b.x()+5,b.y()+5));state.setPalette((state.appearance().palette()+1)%3);state.setOpacityPercent(0);
            check(drag.finish(960,540,b.x()+5,b.y()+5)); // paint-only edits do not invalidate geometry
        }
        rejects(()->state.setScalePercent(49));rejects(()->state.setPalette(3));rejects(()->state.setOpacityPercent(101));
        check(state.completed()==2 && state.bases()==71 && state.settings().size()==7);
        var now=new AtomicLong();var clocks=new CountdownTimers(now::get);var module=new ProgressTimerModule(clocks);var registry=new ModuleRegistry();registry.register(module);
        registry.enable(ProgressTimerModule.ID);module.start(0);now.addAndGet(1_000_000_000L);long remaining=clocks.remainingMillis(0);
        module.milestones().setScalePercent(50);module.milestones().setPalette(2);module.milestones().setOpacityPercent(0);
        check(module.active() && clocks.running(0) && clocks.remainingMillis(0)==remaining && clocks.durationSeconds(0)==3600);
        registry.close();
    }
    public static void main(String[] args)throws Exception{
        dragContracts();snapAndNudgeContracts();appearanceContracts();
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
        check(module.definition().settings().size()==7 && !module.active());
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
