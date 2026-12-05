/* Donut-inspired normalized HUD positioning. Copyright (c) 2026 Donut Client contributors.
 * Adaptation: MIT; see LICENSE_donut. */
package net.spectre.client.gui.progress;

public final class ProgressHudLayout {
    private ProgressHudLayout() { }
    public record Bounds(float x, float y, float width, float height, float scale) { }

    public static Bounds fit(float width, float height, float scale, float x, float y) {
        width = Float.isFinite(width) ? Math.max(0, width) : 0;
        height = Float.isFinite(height) ? Math.max(0, height) : 0;
        scale = Float.isFinite(scale) ? Math.max(.5F, Math.min(2, scale)) : 1;
        scale = Math.min(scale, Math.min(width / 342, height / 122));
        float w = 342 * scale, h = 122 * scale;
        return new Bounds((width - w) * normalized(x, .5F), (height - h) * normalized(y, .12F), w, h, scale);
    }
    private static float normalized(float value, float fallback) { return Float.isFinite(value) ? Math.max(0, Math.min(1, value)) : fallback; }
}
