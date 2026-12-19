package dev.unknownnova.core.features.timers;

import java.util.Objects;
import java.util.function.LongSupplier;

/** Adapted monotonic countdown behavior from Donut Client contributors (MIT).
 * See LICENSE_donut and provenance/donut-ports.json. No donor ClientConfig/GUI/global state.
 * Three instance-owned clocks; client-thread confined; no disk writes or automatic resume.
 */
public final class CountdownTimers {
    public static final int COUNT = 3, MAX_SECONDS = 359999;
    private long revision;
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
            if (remaining[index] == 0) {running[index] = false; revision++;}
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
    public void tick() { for (int i = 0; i < COUNT; i++) remainingMillis(i); }
    public void pauseAll() { for (int i = 0; i < COUNT; i++) pause(i); }
}
