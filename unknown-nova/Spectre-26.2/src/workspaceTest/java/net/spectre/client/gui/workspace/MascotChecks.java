package net.spectre.client.gui.workspace;

import net.spectre.client.gui.GhostRig;
import net.spectre.client.gui.ModuleMascotArt;
import net.spectre.client.gui.ModuleMascotCatalog;

/** Execute every exact-module prop, not just the catalog lookup. No Minecraft/ImGui initialization. */
final class MascotChecks {
    static void run() {
        int entries = 0, custom = 0;
        var canvas = new Probe();
        for (var entry : ModuleMascotCatalog.all()) {
            entries++;
            if (ModuleMascotCatalog.custom(entry.id())) {
                custom++;
                for (boolean still : new boolean[]{false, true}) {
                    for (float amount : new float[]{.1F, .5F, 1}) {
                        for (float time : new float[]{0, .7F, 3.2F}) {
                            int before = canvas.primitives;
                            ModuleMascotArt.draw(canvas, entry.id(), time, amount, still);
                            check(canvas.primitives > before, "prop emitted no geometry: " + entry.id());
                        }
                    }
                }
            }
            // Also traverse the actual rig's core/custom dispatch after its transition settles.
            for (boolean still : new boolean[]{false, true}) {
                var rig = new GhostRig();
                rig.draw(canvas, entry.id(), 1000L, still);
                int before = canvas.primitives;
                rig.draw(canvas, entry.id(), 3000L, still);
                check(canvas.primitives > before, "rig emitted no geometry: " + entry.id());
            }
        }
        check(entries > 0 && custom > 0 && ModuleMascotCatalog.custom("progress-hud"), "catalog / progress fixture missing");
        boolean refused = false;
        try { ModuleMascotArt.draw(canvas, "unknown-test-id", 0, 1, true); }
        catch (IllegalArgumentException expected) { refused = true; }
        check(refused, "unknown exact-module artwork must not silently fall back");
        System.out.println("PASS: mascot geometry for " + entries + " catalog entries / " + custom + " exact custom props; finite Canvas commands, sampled animation/reduced-motion states and settled rig dispatch (not visual certification)");
    }
    private static final class Probe implements GhostRig.Canvas {
        int primitives;
        @Override public void polygon(float[] xy, int color) { coordinates(xy, 6); primitives++; }
        @Override public void line(float[] xy, int color, float width) {
            coordinates(xy, 4); check(Float.isFinite(width) && width > 0, "invalid line width"); primitives++;
        }
        private static void coordinates(float[] xy, int minimum) {
            check(xy.length >= minimum && xy.length % 2 == 0, "invalid coordinate pairs");
            for (float value : xy) check(Float.isFinite(value), "nonfinite mascot coordinate");
        }
    }
    private static void check(boolean value, String label) { if (!value) throw new AssertionError(label); }
}
