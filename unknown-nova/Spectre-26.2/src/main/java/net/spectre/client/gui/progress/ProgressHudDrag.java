/* Drag/keyboard positioning adapted from Donut ProgressBarEditorScreen.
 * Copyright (c) 2026 Donut Client contributors. MIT; see LICENSE_donut. */
package net.spectre.client.gui.progress;

import java.util.Optional;

/** Input-independent drag state in ImGui display pixels, never Minecraft GUI units. */
public final class ProgressHudDrag {
    public record Position(float x, float y) { }
    private boolean dragging;
    private float grabX, grabY, width, height, panelWidth, panelHeight;

    public boolean begin(ProgressHudLayout.Bounds bounds, float mouseX, float mouseY, float width, float height) {
        cancel();
        if (!valid(width, height) || !Float.isFinite(mouseX) || !Float.isFinite(mouseY)
                || bounds.width() <= 0 || bounds.height() <= 0 || mouseX < bounds.x() || mouseY < bounds.y()
                || mouseX >= bounds.x() + bounds.width() || mouseY >= bounds.y() + bounds.height()) return false;
        dragging = true; grabX = mouseX - bounds.x(); grabY = mouseY - bounds.y();
        this.width = width; this.height = height; panelWidth = bounds.width(); panelHeight = bounds.height();
        return true;
    }
    public Optional<Position> move(ProgressHudLayout.Bounds bounds, float mouseX, float mouseY,
                                   float width, float height, float currentX, float currentY) {
        if (!dragging) return Optional.empty();
        if (!valid(width, height) || width != this.width || height != this.height
                || panelWidth != bounds.width() || panelHeight != bounds.height()
                || !Float.isFinite(mouseX) || !Float.isFinite(mouseY)) { cancel(); return Optional.empty(); }
        return Optional.of(at(bounds, mouseX - grabX, mouseY - grabY, width, height, currentX, currentY));
    }
    public void cancel() { dragging = false; }
    public boolean dragging() { return dragging; }
    public static Position at(ProgressHudLayout.Bounds bounds, float left, float top, float width, float height, float currentX, float currentY) {
        return new Position(axis(left, width - bounds.width(), currentX), axis(top, height - bounds.height(), currentY));
    }
    public static float toPixels(double guiCoordinate, float guiExtent, float pixelExtent) {
        if (!Double.isFinite(guiCoordinate) || !valid(guiExtent, pixelExtent)) return Float.NaN;
        double value = guiCoordinate / guiExtent * pixelExtent;
        return value <= -Float.MAX_VALUE || value >= Float.MAX_VALUE ? Float.NaN : (float) value;
    }
    private static float axis(float value, float travel, float fallback) {
        fallback = Float.isFinite(fallback) ? Math.clamp(fallback, 0, 1) : .5F;
        return !Float.isFinite(value) || !Float.isFinite(travel) || travel <= 0 ? fallback : Math.clamp(value / travel, 0, 1);
    }
    private static boolean valid(float a, float b) { return Float.isFinite(a) && Float.isFinite(b) && a > 0 && b > 0; }
}
