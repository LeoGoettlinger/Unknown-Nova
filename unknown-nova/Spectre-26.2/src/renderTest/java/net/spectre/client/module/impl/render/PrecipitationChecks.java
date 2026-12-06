package net.spectre.client.module.impl.render;

final class PrecipitationChecks {
    static void run() {
        for (float original : new float[]{0, .25F, 1, -1, Float.NaN, Float.POSITIVE_INFINITY}) {
            for (String mode : new String[]{null, "Server", "unknown", "Clear", "Rain", "Snow"}) {
                for (float strength : new float[]{-1, 0, .7F, 1, 2, Float.NaN, Float.NEGATIVE_INFINITY}) {
                    float value = PrecipitationPolicy.intensity(mode, original, strength, false);
                    if (PrecipitationPolicy.forced(mode)) {
                        check(Float.isFinite(value) && value >= 0 && value <= 1, "bounded forced intensity");
                        near(value, Float.isFinite(strength) ? Math.clamp(strength, 0, 1) : .7F);
                    } else if ("Clear".equals(mode)) near(value, 0);
                    else check(Float.floatToIntBits(value) == Float.floatToIntBits(original), "exact server/unknown passthrough");
                    near(PrecipitationPolicy.intensity(mode, original, strength, true), 0);
                }
            }
        }
        Object original = new Object(), rain = new Object(), snow = new Object();
        check(PrecipitationPolicy.type("Rain", original, rain, snow) == rain, "forced rain, including dry biome");
        check(PrecipitationPolicy.type("Snow", original, rain, snow) == snow, "forced snow, including warm biome");
        for (String mode : new String[]{null, "Server", "Clear", "unknown"}) {
            check(PrecipitationPolicy.type(mode, original, rain, snow) == original, "unchanged original type");
        }
        check(PrecipitationPolicy.type("Server", null, rain, snow) == null, "preserve null original");
        System.out.println("PASS: visual precipitation mode/intensity/type selection, finite strength clamping and No Render priority (no game)");
    }
    private static void near(float actual, float expected) { check(Math.abs(actual - expected) < .00001F, actual + " != " + expected); }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
