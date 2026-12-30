package dev.unknownnova.core.features.timers;

import java.util.Objects;
import java.util.function.LongSupplier;

/** Adapted monotonic countdown behavior from Donut Client contributors (MIT).
 * See LICENSE_donut and provenance/donut-ports.json. No donor ClientConfig/GUI/global state.
 * Three instance-owned clocks; client-thread confined; no disk writes or automatic resume.
 */
public final class CountdownTimers {
    public static final int COUNT = 3, MAX_SECONDS = 359999;
    private long revision,completionRevision,nextCompletion=1;
    public static final int COMPLETION_LIMIT=16;
    public record Completion(long id,int timer,int configuredSeconds){}
    private final java.util.List<Completion> completions=new java.util.ArrayList<>();
    public java.util.List<Completion> completions(){check(0);return java.util.List.copyOf(completions);}
    public long completionRevision(){check(0);return completionRevision;}
    public void clearCompletions(){check(0);completions.clear();completionRevision++;}
    private void completed(int index){
        if(nextCompletion==Long.MAX_VALUE)return;
        completions.add(new Completion(nextCompletion++,index,durations[index]));
        if(completions.size()>COMPLETION_LIMIT)completions.removeFirst();completionRevision++;
    }
    public long revision(){check(0);return revision;}
    private final Thread owner = Thread.currentThread();
    private final LongSupplier nanos;
    private final int[] durations = {3600, 3600, 3600};
    private final long[] remaining = {3600000, 3600000, 3600000};
    private final long[] started = new long[COUNT], atStart = new long[COUNT];
    private final boolean[] running = new boolean[COUNT];
    public CountdownTimers() { this(System::nanoTime); }
    public CountdownTimers(LongSupplier nanos) { this.nanos = Objects.requireNonNull(nanos); }
    private void check(int index) {
        if (Thread.currentThread() != owner) throw new IllegalStateException("Wrong client thread");
        Objects.checkIndex(index, COUNT);
    }
    public int durationSeconds(int index) { check(index); return durations[index]; }
    public long remainingMillis(int index) {
        check(index);
        if (running[index]) {
            long elapsed = Math.max(0, (nanos.getAsLong() - started[index]) / 1_000_000L);
            // An injected backwards clock must never increase a running countdown.
            remaining[index] = Math.min(remaining[index], Math.max(0, atStart[index] - elapsed));
            if (remaining[index] == 0) {running[index] = false; revision++;completed(index);}
        }
        return remaining[index];
    }
    public String formatted(int index) { return CountdownDuration.format((int)((remainingMillis(index) + 999) / 1000)); }
    public boolean running(int index) { remainingMillis(index); return running[index]; }
    public double fraction(int index) { return remainingMillis(index) / (durations[index] * 1000.0); }
    public void start(int index) {
        remainingMillis(index);
        if (running[index]) return;
        if (remaining[index] == 0) remaining[index] = durations[index] * 1000L;
        revision++; atStart[index] = remaining[index]; started[index] = nanos.getAsLong(); running[index] = true;
    }
    public void pause(int index) { remainingMillis(index); if(running[index])revision++; running[index] = false; }
    public void reset(int index) { check(index); revision++; running[index] = false; remaining[index] = durations[index] * 1000L; }
    public void setDurationSeconds(int index, int seconds) {
        check(index);
        if (seconds < 1 || seconds > MAX_SECONDS) throw new IllegalArgumentException("Duration outside 1..99:59:59");
        durations[index] = seconds; reset(index);
    }
    /** Explicit bounded correction; duration unchanged, never auto-starts or resumes.
     * Reaching zero by manual subtraction is not a clock-observed completion.
     */
    public boolean adjustRemainingSeconds(int index,int delta){
        check(index);if(delta < -MAX_SECONDS || delta > MAX_SECONDS)throw new IllegalArgumentException("Restzeitkorrektur außerhalb Bereich");
        long before=remainingMillis(index),after=Math.max(0,Math.min(durations[index]*1000L,before+delta*1000L));
        if(after==before)return false;
        remaining[index]=after;revision++;
        if(after==0)running[index]=false;
        else if(running[index]){atStart[index]=after;started[index]=nanos.getAsLong();}
        return true;
    }
    public record CopyTarget(int timer,int configuredSeconds,long remainingMillis){}
    public static final class DurationCopy {
        private final CountdownTimers owner;private final long revision;private final int source,seconds;private final java.util.List<CopyTarget> targets;
        private DurationCopy(CountdownTimers owner,int source,java.util.List<CopyTarget> targets){this.owner=owner;revision=owner.revision;this.source=source;seconds=owner.durations[source];this.targets=java.util.List.copyOf(targets);}
        public int source(){return source;}public int seconds(){return seconds;}public java.util.List<CopyTarget> targets(){return targets;}
        public boolean current(){owner.check(0);return owner.revision==revision;}
    }
    /** Captured owner/revision-bound duration copy. No running target is interrupted.
     * Confirmation resets only the two paused targets; source progress stays untouched.
     */
    public DurationCopy prepareDurationCopy(int source){
        check(source);tick();var targets=new java.util.ArrayList<CopyTarget>();
        for(int i=0;i<COUNT;i++)if(i!=source){if(running[i])throw new IllegalStateException("Ziel-Timer zuerst pausieren");targets.add(new CopyTarget(i,durations[i],remaining[i]));}
        return new DurationCopy(this,source,targets);
    }
    public boolean apply(DurationCopy plan){
        check(0);if(plan==null || plan.owner!=this)throw new IllegalArgumentException("Fremde/fehlende Timerkopie");
        tick();if(!plan.current())return false;
        for(var target:plan.targets){durations[target.timer()]=plan.seconds;remaining[target.timer()]=plan.seconds*1000L;}
        revision++;return true; // consumes even an identical copy; IDs/clock/history/source unchanged
    }
    public void tick() { for (int i = 0; i < COUNT; i++) remainingMillis(i); }
    public void pauseAll() { for (int i = 0; i < COUNT; i++) pause(i); }
}
