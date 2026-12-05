package net.spectre.client.module.impl.movement;

public final class MovementTimerPolicyChecks {
    public static void run() {
        same(1, MovementTimerPolicy.resolve(false, 2, true, 1.436F), "all requests blocked");
        same(2, MovementTimerPolicy.resolve(true, 2, false, 1.436F), "Speed alone");
        same(.5F, MovementTimerPolicy.resolve(true, .5F, false, 5), "Speed slow timer retained");
        same(1.436F, MovementTimerPolicy.resolve(true, 2, true, 1.436F), "climb priority, not product");
        same(1, MovementTimerPolicy.resolve(true, 2, true, 1), "neutral climb request still owns timer");
        same(2, MovementTimerPolicy.resolve(true, 2, false, 1), "fallback after climb releases");
        for (float invalid : new float[]{Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, 0, -1, .009F, 10.001F}) {
            same(1, MovementTimerPolicy.resolve(true, invalid, false, 2), "bad Speed request neutral");
            same(1, MovementTimerPolicy.resolve(true, 2, true, invalid), "bad winning climb request neutral");
        }
        same(.01F, MovementTimerPolicy.resolve(true, .01F, false, 0), "lower supported boundary");
        same(10, MovementTimerPolicy.resolve(true, 10, false, 0), "upper supported boundary");
        System.out.println("PASS: deterministic movement-timer priority / fallback / bounds");
    }
    private static void same(float expected, float actual, String message) {
        if (!Float.isFinite(actual) || Math.abs(expected - actual) > .00001F) throw new AssertionError(message + ": " + actual);
    }
}
