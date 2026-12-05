package net.spectre.client.module.impl.misc;

public final class RespawnCycleChecks {
    public static void run() {
        Object player = new Object(), world = new Object(), screen = new Object();
        RespawnCycle cycle = new RespawnCycle();
        check(cycle.tick(player, world, screen, true, true, 0), "zero delay immediate");
        for (int i = 0; i < 100; i++) check(!cycle.tick(player, world, new Object(), true, true, 0), "one request despite replacement screens");
        check(!cycle.tick(player, world, null, true, false, 0), "screen dismissal does not unlock sent life");
        check(!cycle.tick(player, world, screen, false, true, 0), "healthy fake death screen");
        check(cycle.tick(player, world, screen, true, true, 0), "next death of same revived player");
        for (int delay = 0; delay <= 20; delay++) {
            cycle.reset();
            wait(cycle, player, world, screen, delay, delay);
            check(cycle.tick(player, world, screen, true, true, delay), "request after exact additional delay " + delay);
            check(!cycle.tick(player, world, screen, true, true, delay), "request repeated");
        }
        cycle.reset(); wait(cycle, player, world, screen, 20, 19);
        check(!cycle.tick(player, world, null, true, false, 20), "manual screen dismissal cancels pending");
        wait(cycle, player, world, screen, 20, 20);
        check(cycle.tick(player, world, screen, true, true, 20), "reopened screen starts full wait");
        for (int reason = 0; reason < 6; reason++) {
            cycle.reset(); wait(cycle, player, world, screen, 20, 19);
            Object p = player, w = world, s = screen;
            switch (reason) {
                case 0 -> cycle.tick(player, world, screen, true, false, 20);
                case 1 -> { s = new Object(); }
                case 2 -> { p = new Object(); }
                case 3 -> { w = new Object(); }
                case 4 -> cycle.reset();
                case 5 -> cycle.tick(player, world, screen, false, true, 20);
            }
            wait(cycle, p, w, s, 20, 20);
            check(cycle.tick(p, w, s, true, true, 20), "guard/screen/player/world/disable/revival restarts " + reason);
        }
        cycle.reset(); wait(cycle, player, world, screen, 20, 19);
        wait(cycle, player, world, screen, 10, 10);
        check(cycle.tick(player, world, screen, true, true, 10), "delay edit restarts wait");
        cycle.reset(); check(!cycle.tick(null, world, screen, true, true, 0), "null player");
        check(!cycle.tick(player, null, screen, true, true, 0), "null world");
        check(!cycle.tick(player, world, null, true, true, 0), "null screen");
        check(cycle.tick(player, world, screen, true, true, Integer.MIN_VALUE), "negative delay bounded to zero");
        cycle.reset(); wait(cycle, player, world, screen, Integer.MAX_VALUE, 20);
        check(cycle.tick(player, world, screen, true, true, Integer.MAX_VALUE), "overflow delay bounded to twenty");
        System.out.println("PASS: respawn countdown boundaries, one-shot life ownership and cancellation identities");
    }

    private static void wait(RespawnCycle c, Object p, Object w, Object s, int delay, int ticks) {
        for (int i = 0; i < ticks; i++) check(!c.tick(p, w, s, true, true, delay), "early respawn at " + i + " / " + delay);
    }
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
