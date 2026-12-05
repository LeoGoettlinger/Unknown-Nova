/* Adapted from Donut Client ProgressTimers. Copyright (c) 2026 Donut Client contributors.
 * MIT licensed; see LICENSE_donut in the distributed resources. */
package net.spectre.client.gui.progress;

import java.util.Locale;
import java.util.Objects;
import java.util.function.LongSupplier;

/** One monotonic, explicitly started countdown. No thread, scheduler or persistence. */
public final class ProgressCountdown {
    private final LongSupplier clock;
    private int seconds;
    private long remaining, started, atStart;
    private boolean running;

    public ProgressCountdown(LongSupplier clock, int seconds) {
        this.clock = Objects.requireNonNull(clock);
        setDuration(seconds);
    }

    public void setDuration(int value) { seconds = Math.max(1, Math.min(359999, value)); reset(); }
    /** Restored snapshots are always paused; invalid input leaves this timer untouched. */
    public void restoreRemaining(long value) {
        if (value < 0 || value > seconds * 1000L) throw new IllegalArgumentException("Invalid remaining time");
        remaining = value; running = false;
    }
    public void reset() { running = false; remaining = seconds * 1000L; }
    public void start() {
        remainingMillis();
        if (running) return;
        if (remaining == 0) reset();
        atStart = remaining; started = clock.getAsLong(); running = true;
    }
    public void pause() { remainingMillis(); running = false; }
    public long remainingMillis() {
        if (running) {
            // Subtraction tolerates nanoTime wrap for normal (<292 year) intervals.
            long elapsed = Math.max(0L, clock.getAsLong() - started) / 1_000_000L;
            remaining = Math.min(remaining, Math.max(0L, atStart - elapsed));
            if (remaining == 0) running = false;
        }
        return remaining;
    }
    public boolean isRunning() { remainingMillis(); return running; }
    public float fraction() { return remainingMillis() / (seconds * 1000.0F); }
    public String formattedTime() {
        long total = (remainingMillis() + 999) / 1000;
        return String.format(Locale.ROOT, "%02d:%02d:%02d", total / 3600, total / 60 % 60, total % 60);
    }
}
