package net.spectre.client.module.impl.misc;

public final class AntiAfkCycleChecks {
    public static void run() {
        var timer = new AntiAfkCycle();
        timer.reset(5);
        for (int cycle = 0; cycle < 4; cycle++) {
            quiet(timer, 99);
            check(timer.tick(), "exactly 100 eligible ticks per five-second cycle");
        }
        quiet(timer, 99);
        timer.reset(5);
        quiet(timer, 99);
        check(timer.tick(), "a guard/reenable resets the entire interval");
        timer.reset(300);
        quiet(timer, 5999);
        check(timer.tick(), "maximum interval boundary");
        timer.reset(30);
        quiet(timer, 20);
        timer.reset(5);
        quiet(timer, 99);
        check(timer.tick(), "an interval edit restarts counting");
        timer.reset(Integer.MIN_VALUE);
        quiet(timer, 99);
        check(timer.tick(), "invalid negative duration clamps safely");
        timer.reset(Integer.MAX_VALUE);
        quiet(timer, 5999);
        check(timer.tick(), "large duration cannot overflow tick counter");
        System.out.println("PASS: Anti AFK eligible-tick interval and reset boundaries");
    }
    private static void quiet(AntiAfkCycle timer, int count) {
        for (int i = 0; i < count; i++) check(!timer.tick(), "action too early at tick " + (i + 1));
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
