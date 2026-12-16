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
    public static void main(String[] args) throws Exception {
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
