package dev.unknownnova.core.features.combined;

import java.util.Locale;

/** Pure display-only policies; no positions, options, light or world clocks are written. */
public final class ViewRules {
    private ViewRules() {}
    public static float zoom(float vanilla, boolean active, double factor) {
        if (!active) return vanilla;
        if (!Double.isFinite(factor) || factor < 1 || factor > 16) throw new IllegalArgumentException("Zoom factor");
        if (!Float.isFinite(vanilla) || vanilla <= 0) return vanilla;
        return Math.min(vanilla, Math.max(1f, (float)(vanilla / factor)));
    }
    public static String position(double x, double y, double z) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) return "XYZ nicht verfügbar";
        // Floor, not truncation: -0.5 is block -1, including linked-dimension coordinates.
        return String.format(Locale.ROOT,"XYZ %.0f / %.0f / %.0f",Math.floor(x),Math.floor(y),Math.floor(z));
    }
    public static String linkedPosition(double x, double z, boolean nether) {
        double scale = nether ? 8 : 1d/8;
        if (!Double.isFinite(x * scale) || !Double.isFinite(z * scale)) return "Umrechnung nicht verfügbar";
        return String.format(Locale.ROOT,"%s XZ %.0f / %.0f",nether?"Overworld":"Nether",Math.floor(x*scale),Math.floor(z*scale));
    }
    public static String light(int block, int sky) {
        if (block < 0 || block > 15 || sky < 0 || sky > 15) throw new IllegalArgumentException("Light range");
        return "Licht · Block " + block + " / Himmel " + sky;
    }
}
