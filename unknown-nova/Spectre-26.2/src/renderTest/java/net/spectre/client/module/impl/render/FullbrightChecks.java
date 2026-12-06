package net.spectre.client.module.impl.render;

public final class FullbrightChecks {
    public static void run() {
        for (String mode : new String[]{"Custom", null, "unknown"}) {
            for (float value : new float[]{1, 1.5F, 8, 16}) check(FullbrightPolicy.gamma(mode, value) == value, "legacy gamma retained");
            check(FullbrightPolicy.gamma(mode, -1) == 1, "lower bound");
            check(FullbrightPolicy.gamma(mode, 1000) == 16, "upper bound");
            for (float invalid : new float[]{Float.NaN, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY})
                check(FullbrightPolicy.gamma(mode, invalid) == 8, "finite fallback");
        }
        for (float value : new float[]{-1, 0, 8, 16, Float.NaN, Float.POSITIVE_INFINITY})
            check(FullbrightPolicy.gamma("Donut", value) == 1000, "exact Donut preset independent of hidden custom");
        for (boolean current : new boolean[]{false, true}) for (boolean previous : new boolean[]{false, true})
            check(FullbrightPolicy.needsUpdate(current, previous) == (current || previous), "active/release upload matrix");
        System.out.println("PASS: Fullbright legacy custom, Donut preset, invalid inputs and release upload policy (no game)");
    }
    private static void check(boolean value, String label) { if (!value) throw new AssertionError(label); }
}
