package net.spectre.client.module.impl.movement;

/** One timer owner, never a product. Pure so boundary/priority rules are testable. */
final class MovementTimerPolicy {
    private MovementTimerPolicy() { }

    static float resolve(boolean eligible, float speed, boolean climbOwnsTimer, float climb) {
        if (!eligible) return 1.0F;
        return valid(climbOwnsTimer ? climb : speed);
    }

    private static float valid(float multiplier) {
        return Float.isFinite(multiplier) && multiplier >= 0.01F && multiplier <= 10.0F ? multiplier : 1.0F;
    }
}
