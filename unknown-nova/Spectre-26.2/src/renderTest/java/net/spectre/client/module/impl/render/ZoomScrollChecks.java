package net.spectre.client.module.impl.render;

public final class ZoomScrollChecks {
    public static void run() {
        for (float target : new float[]{1.1F, 4, 19.5F, 50}) {
            for (double amount : new double[]{-100, -1, -.125, .125, 1, 100}) {
                float old = Math.max(1.1F, Math.min(50, target * (amount > 0 ? 1.2F : .8333333F)));
                var legacy = ZoomScrollPolicy.apply(target, amount, "Legacy", Float.NaN);
                check(legacy.consumed() && Float.floatToIntBits(old) == Float.floatToIntBits(legacy.target()), "exact legacy step");
            }
        }
        near(ZoomScrollPolicy.apply(4, 1, "Scaled", 1).target(), 4.8F, "whole step");
        float half = ZoomScrollPolicy.apply(4, .5, "Scaled", 1).target();
        check(half > 4 && half < 4.8F, "fractional input");
        near(ZoomScrollPolicy.apply(half, .5, "Scaled", 1).target(), 4.8F, "split delta equivalence");
        near(ZoomScrollPolicy.apply(4, 1, "Scaled", 2).target(), 5.76F, "sensitivity exponent");
        near(ZoomScrollPolicy.apply(half, -.5, "Scaled", 1).target(), 4, "reverse");
        for (double amount : new double[]{-Double.MAX_VALUE, -1, -.01, .01, 1, Double.MAX_VALUE}) {
            var step = ZoomScrollPolicy.apply(4, amount, "Scaled", 3);
            check(step.consumed() && Float.isFinite(step.target()) && step.target() >= 1.1F && step.target() <= 50, "finite bounded result");
        }
        check(ZoomScrollPolicy.apply(50, 1, "Scaled", 1).consumed(), "boundary wheel stays owned");
        check(ZoomScrollPolicy.apply(1.1F, -1, "Scaled", 1).consumed(), "lower boundary stays owned");
        for (String response : new String[]{"Legacy", "Scaled", null, "unknown"}) {
            for (double invalid : new double[]{0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
                unchanged(ZoomScrollPolicy.apply(4, invalid, response, 1));
        }
        for (float invalid : new float[]{0, -1, Float.NaN, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY})
            unchanged(ZoomScrollPolicy.apply(4, 1, "Scaled", invalid));
        unchanged(ZoomScrollPolicy.apply(4, 1, null, 1));
        unchanged(ZoomScrollPolicy.apply(4, 1, "unknown", 1));
        for (float invalid : new float[]{0, -1, Float.NaN, Float.POSITIVE_INFINITY})
            check(!ZoomScrollPolicy.apply(invalid, 1, "Scaled", 1).consumed(), "invalid target rejected");
        System.out.println("PASS: Zoom scroll exact legacy, fractional/sensitivity scaling, finite bounds and unconsumed invalid/disabled input (no game)");
    }
    private static void unchanged(ZoomScrollPolicy.Step step) { check(!step.consumed() && step.target() == 4, "unchanged/unconsumed"); }
    private static void near(float a, float b, String label) { check(Math.abs(a - b) < .00001F, label); }
    private static void check(boolean value, String label) { if (!value) throw new AssertionError(label); }
}
