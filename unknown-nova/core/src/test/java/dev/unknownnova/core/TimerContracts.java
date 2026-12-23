package dev.unknownnova.core;

import dev.unknownnova.core.features.timers.CountdownDuration;
import dev.unknownnova.core.features.timers.CountdownTimers;
import dev.unknownnova.core.features.timers.ProgressTimerModule;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/** Fake-clock boundary and lifecycle tests; no game, real waits or file writes. */
public final class TimerContracts {
    private static int checks;
    private static void check(boolean yes) { checks++; if (!yes) throw new AssertionError("Timer contract " + checks); }
    private static void rejects(Runnable task) { boolean rejected = false; try { task.run(); } catch (RuntimeException e) { rejected = true; } check(rejected); }
    private static void remainingCorrections(){
        for(int duration:new int[]{1,59,60,61,3600,CountdownTimers.MAX_SECONDS})for(int delta:new int[]{-CountdownTimers.MAX_SECONDS,-60,-1,0,1,60,CountdownTimers.MAX_SECONDS})for(boolean active:new boolean[]{false,true}){
            var clock=new AtomicLong();var timers=new CountdownTimers(clock::get);timers.setDurationSeconds(0,duration);
            if(active){timers.start(0);clock.set(123_000_000L);}
            long before=timers.remainingMillis(0),revision=timers.revision();long expected=Math.max(0,Math.min(duration*1000L,before+delta*1000L));
            check(timers.adjustRemainingSeconds(0,delta)==(before!=expected));check(timers.remainingMillis(0)==expected && timers.durationSeconds(0)==duration);
            check(timers.running(0)==(active && expected>0));check(timers.revision()==revision+(before==expected?0:1));
            check(timers.completions().isEmpty() && timers.remainingMillis(1)==3600000 && timers.remainingMillis(2)==3600000);
            if(active && expected>0){clock.addAndGet(1_000_000);check(timers.remainingMillis(0)==expected-1);clock.addAndGet(-1_000_000);check(timers.remainingMillis(0)==expected-1);}
        }
        var timers=new CountdownTimers();long before=timers.remainingMillis(0);rejects(()->timers.adjustRemainingSeconds(0,Integer.MAX_VALUE));rejects(()->timers.adjustRemainingSeconds(0,Integer.MIN_VALUE));rejects(()->timers.adjustRemainingSeconds(-1,1));check(timers.remainingMillis(0)==before);
        timers.adjustRemainingSeconds(0,-CountdownTimers.MAX_SECONDS);check(timers.remainingMillis(0)==0 && !timers.running(0));timers.adjustRemainingSeconds(0,60);check(timers.remainingMillis(0)==60000 && !timers.running(0));
    }
    private static void durationCopies()throws Exception{
        for(int source=0;source<3;source++)for(boolean running:new boolean[]{false,true}){
            var clock=new AtomicLong();var timers=new CountdownTimers(clock::get);for(int i=0;i<3;i++){timers.setDurationSeconds(i,(i+1)*70);timers.adjustRemainingSeconds(i,-10);}
            if(running)timers.start(source);clock.set(123_000_000);long remaining=timers.remainingMillis(source),revision=timers.revision();
            var plan=timers.prepareDurationCopy(source);check(plan.current() && plan.source()==source && plan.seconds()==(source+1)*70 && plan.targets().size()==2 && timers.revision()==revision);
            for(var target:plan.targets())check(target.timer()!=source && target.configuredSeconds()==(target.timer()+1)*70 && target.remainingMillis()==target.configuredSeconds()*1000L-10000);
            rejects(()->plan.targets().clear());check(timers.apply(plan) && !plan.current() && !timers.apply(plan));
            check(timers.remainingMillis(source)==remaining && timers.running(source)==running);
            for(int i=0;i<3;i++)if(i!=source)check(timers.durationSeconds(i)==plan.seconds() && timers.remainingMillis(i)==plan.seconds()*1000L && !timers.running(i));
            check(timers.completions().isEmpty());var identical=timers.prepareDurationCopy(source);check(timers.apply(identical) && !timers.apply(identical));
        }
        var clock=new AtomicLong();var timers=new CountdownTimers(clock::get);var stale=timers.prepareDurationCopy(0);timers.start(1);rejects(()->timers.prepareDurationCopy(0));check(!timers.apply(stale) && timers.running(1));timers.pauseAll();
        stale=timers.prepareDurationCopy(0);timers.adjustRemainingSeconds(2,-60);timers.adjustRemainingSeconds(2,60);check(!stale.current() && !timers.apply(stale));
        var foreign=new CountdownTimers();rejects(()->foreign.apply(timers.prepareDurationCopy(0)));rejects(()->timers.apply(null));rejects(()->timers.prepareDurationCopy(3));
        timers.setDurationSeconds(0,1);timers.start(0);var expiring=timers.prepareDurationCopy(0);clock.addAndGet(1_000_000_000);check(!timers.apply(expiring) && timers.durationSeconds(1)==3600 && timers.completions().size()==1);
        var failure=new AtomicReference<Throwable>();var worker=new Thread(()->{try{expiring.current();}catch(Throwable error){failure.set(error);}});worker.start();worker.join();check(failure.get() instanceof IllegalStateException);
    }
    private static void completionHistory()throws Exception{
        var clock=new AtomicLong();var timers=new CountdownTimers(clock::get);check(timers.completions().isEmpty());long previous=0;
        for(int round=0;round<40;round++){
            int index=round%3;timers.setDurationSeconds(index,1);timers.start(index);clock.addAndGet(999_000_000);timers.tick();check(timers.remainingMillis(index)==1);
            int size=timers.completions().size();clock.addAndGet(1_000_000);timers.tick();var entries=timers.completions();var event=entries.getLast();
            check(entries.size()==Math.min(16,round+1) && event.id()>previous && event.timer()==index && event.configuredSeconds()==1);previous=event.id();long revision=timers.completionRevision();
            for(int i=0;i<10;i++){timers.tick();timers.formatted(index);}check(timers.completions().equals(entries) && timers.completionRevision()==revision && !timers.running(index));
            if(size==16)check(entries.getFirst().id()==event.id()-15);rejects(()->entries.clear());
        }
        var old=timers.completions();long timerRevision=timers.revision();timers.clearCompletions();check(timers.completions().isEmpty() && timers.revision()==timerRevision && old.size()==16);
        timers.setDurationSeconds(0,1);timers.start(0);timers.pause(0);clock.addAndGet(5_000_000_000L);timers.tick();check(timers.completions().isEmpty());
        timers.reset(0);timers.start(0);timers.adjustRemainingSeconds(0,-60);timers.tick();check(timers.completions().isEmpty() && !timers.running(0));
        timers.start(0);clock.addAndGet(1_000_000_000);timers.tick();check(timers.completions().getFirst().id()>previous);timers.clearCompletions();
        timers.start(0);timers.reset(0);clock.addAndGet(5_000_000_000L);timers.tick();check(timers.completions().isEmpty());
        var failure=new AtomicReference<Throwable>();var worker=new Thread(()->{try{timers.clearCompletions();}catch(Throwable error){failure.set(error);}});worker.start();worker.join();check(failure.get() instanceof IllegalStateException);
    }
    public static void main(String[] args) throws Exception {
        remainingCorrections();durationCopies();completionHistory();
        for (int seconds : new int[]{1,59,60,3599,3600,86399,359999}) check(CountdownDuration.parse(CountdownDuration.format(seconds)).orElseThrow() == seconds);
        for (String invalid : new String[]{"", "00:00:00", "01:60:00", "01:00:60", "100:00:00", "-1:00:00", "3600", "1:0:0", "00:01", "one hour", "99:99:99", "x".repeat(10000)}) check(CountdownDuration.parse(invalid).isEmpty());
        check(CountdownDuration.parse(null).isEmpty()); check(CountdownDuration.parse(" 1:00:00 ").orElseThrow() == 3600);
        AtomicLong now = new AtomicLong(); var timers = new CountdownTimers(now::get);
        check(timers.remainingMillis(0) == 3600000 && !timers.running(0));
        timers.start(0); now.addAndGet(3599999L * 1000000); check(timers.remainingMillis(0) == 1 && timers.formatted(0).equals("00:00:01"));
        now.addAndGet(1000000); check(!timers.running(0) && timers.remainingMillis(0) == 0);
        timers.start(0); check(timers.remainingMillis(0) == 3600000);
        timers.setDurationSeconds(0,60); check(!timers.running(0)); timers.start(0);
        now.addAndGet(12345L * 1000000); timers.pause(0); check(timers.remainingMillis(0) == 47655);
        now.addAndGet(3600000L * 1000000); check(timers.remainingMillis(0) == 47655);
        timers.start(0); now.addAndGet(1234L * 1000000); check(timers.remainingMillis(0) == 46421);
        timers.start(1); timers.start(0); now.addAndGet(1000L * 1000000); check(timers.remainingMillis(0) == 45421 && timers.remainingMillis(1) == 3599000 && timers.remainingMillis(2) == 3600000);
        now.addAndGet(-1000L * 1000000); check(timers.remainingMillis(0) == 45421);
        timers.reset(0); check(!timers.running(0) && timers.running(1) && timers.remainingMillis(0) == 60000);
        rejects(() -> timers.setDurationSeconds(0,0)); rejects(() -> timers.setDurationSeconds(0,360000)); check(timers.durationSeconds(0) == 60);
        rejects(() -> timers.start(3)); rejects(() -> timers.remainingMillis(-1));
        timers.pauseAll(); check(!timers.running(1));
        var module = new ProgressTimerModule(timers); var registry = new ModuleRegistry(); registry.register(module);
        rejects(() -> module.start(0)); registry.enable(ProgressTimerModule.ID); check(module.active() && !timers.running(0));
        module.start(0); now.addAndGet(1000L * 1000000); registry.tick(); registry.disable(ProgressTimerModule.ID);
        long paused = timers.remainingMillis(0); now.addAndGet(1000000L * 1000000); check(!module.active() && !timers.running(0) && timers.remainingMillis(0) == paused);
        registry.enable(ProgressTimerModule.ID); check(!timers.running(0)); module.start(0); registry.close(); check(!module.active() && !timers.running(0));
        AtomicReference<Throwable> failure = new AtomicReference<>(); var thread = new Thread(() -> { try { timers.start(0); } catch (Throwable e) { failure.set(e); } }); thread.start(); thread.join(); check(failure.get() instanceof IllegalStateException);
        var overflowClock = new AtomicLong(Long.MAX_VALUE - 500000); var overflow = new CountdownTimers(overflowClock::get); overflow.start(0); overflowClock.addAndGet(1000000); check(overflow.remainingMillis(0) == 3599999);
        System.out.println("PASS " + checks + " Donut timer adaptation contracts; no game/world test");
    }
}
