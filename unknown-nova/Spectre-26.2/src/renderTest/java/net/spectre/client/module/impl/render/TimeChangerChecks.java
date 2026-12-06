package net.spectre.client.module.impl.render;

public final class TimeChangerChecks {
    public static void main(String[] args) {
        PrecipitationChecks.run();
        FullbrightChecks.run();
        ZoomScrollChecks.run();
        String[] modes = {"Dawn", "Day", "Noon", "Dusk", "Night", "Midnight"};
        long[] expected = {23041, 1000, 6000, 12610, 13000, 18000};
        for (long original : new long[]{Long.MIN_VALUE, -24001, -1, 0, 6000, 9876543210L, Long.MAX_VALUE}) {
            for (long custom : new long[]{-20000, -12345, 0, 20000}) {
                for (int i = 0; i < modes.length; i++) check(TimeChangerPolicy.resolve(modes[i], original, custom) == expected[i], modes[i]);
                check(TimeChangerPolicy.resolve("Custom", original, custom) == custom, "legacy signed custom");
                check(TimeChangerPolicy.resolve("Server", original, custom) == original, "exact live passthrough");
                check(TimeChangerPolicy.resolve(null, original, custom) == original, "null fails closed");
                check(TimeChangerPolicy.resolve("future-mode", original, custom) == original, "unknown fails closed");
            }
        }
        check(TimeChangerPolicy.resolve("Server", 1, 99) == 1 && TimeChangerPolicy.resolve("Server", 2, 99) == 2, "no cached clock");
        System.out.println("PASS: Time Changer fixed presets, legacy signed custom, live passthrough and unknown/extreme inputs (no game)");
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
