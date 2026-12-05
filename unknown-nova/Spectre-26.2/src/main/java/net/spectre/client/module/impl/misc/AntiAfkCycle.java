package net.spectre.client.module.impl.misc;

/** Eligible client ticks only; guards reset, not pause, the next action interval. */
final class AntiAfkCycle {
    private int period = 600;
    private int remaining = period;

    void reset(int seconds) {
        period = Math.max(5, Math.min(300, seconds)) * 20;
        remaining = period;
    }

    boolean tick() {
        if (--remaining > 0) return false;
        remaining = period;
        return true;
    }
}
