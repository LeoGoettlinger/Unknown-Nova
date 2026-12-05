package net.spectre.client.gui.progress;

import java.util.concurrent.atomic.AtomicLong;

public final class ProgressChecks {
    public static void main(String[] args) throws Exception {
        ProgressSnapshotChecks.run();
        ProgressDragChecks.run();
        AtomicLong now = new AtomicLong();
        var a = new ProgressCountdown(now::get, 10);
        var b = new ProgressCountdown(now::get, 2);
        check(!a.isRunning() && a.remainingMillis() == 10000, "no auto-start");
        a.start(); now.set(1_000_000_000L); a.start();
        check(a.remainingMillis() == 9000, "start idempotent");
        b.start(); now.set(1_500_000_000L);
        check(a.remainingMillis() == 8500 && b.remainingMillis() == 1500, "independent clocks");
        check(b.formattedTime().equals("00:00:02"), "fractional second rounds up");
        a.pause(); now.set(9_000_000_000L);
        check(a.remainingMillis() == 8500 && !a.isRunning(), "pause captures without hidden catch-up");
        check(b.remainingMillis() == 0 && !b.isRunning(), "expiry clamps and stops");
        b.start(); check(b.remainingMillis() == 2000 && b.isRunning(), "explicit start restarts expired timer");
        a.start(); now.set(9_000_999_999L); check(a.remainingMillis() == 8500, "sub-millisecond precision");
        now.set(9_001_000_000L); check(a.remainingMillis() == 8499, "millisecond boundary");
        now.set(8_000_000_000L); check(a.remainingMillis() == 8499, "backward fake clock never adds time");
        a.reset(); check(!a.isRunning() && a.remainingMillis() == 10000, "reset pauses and restores duration");
        a.start(); a.setDuration(3); check(!a.isRunning() && a.remainingMillis() == 3000, "duration edit resets only this timer");
        a.setDuration(Integer.MIN_VALUE); check(a.remainingMillis() == 1000, "minimum clamped");
        a.setDuration(Integer.MAX_VALUE); check(a.remainingMillis() == 359999000L && a.formattedTime().equals("99:59:59"), "maximum without overflow");
        a.setDuration(1); now.set(Long.MAX_VALUE - 500_000_000L); a.start();
        now.addAndGet(999_000_000L); check(a.remainingMillis() == 1 && a.isRunning(), "nanoTime wrap");
        now.addAndGet(1_000_000L); check(a.remainingMillis() == 0 && a.formattedTime().equals("00:00:00") && a.fraction() == 0, "exact expiry");
        for (float width : new float[]{0, 1, 24, 320, 1920, Float.NaN, Float.POSITIVE_INFINITY}) {
            for (float height : new float[]{0, 1, 80, 1080, Float.NaN}) {
                for (float scale : new float[]{.5F, 1, 2, -1, Float.NaN}) {
                    for (float position : new float[]{-1, 0, .5F, 1, 2, Float.NaN}) {
                        var layout = ProgressHudLayout.fit(width, height, scale, position, position);
                        float w = Float.isFinite(width) ? Math.max(0, width) : 0;
                        float h = Float.isFinite(height) ? Math.max(0, height) : 0;
                        check(Float.isFinite(layout.scale()) && layout.scale() >= 0, "finite layout");
                        check(layout.x() >= -.001 && layout.y() >= -.001 && layout.x() + layout.width() <= w + .001 && layout.y() + layout.height() <= h + .001, "bounds fit viewport");
                    }
                }
            }
        }
        System.out.println("PASS: progress timers monotonic clock/pause/resume/reset/expiry/formatting and normalized viewport bounds");
    }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
