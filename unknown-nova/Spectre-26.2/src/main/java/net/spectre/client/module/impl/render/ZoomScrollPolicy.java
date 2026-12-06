/* Configurable scroll sensitivity adapted from Meteor Client Zoom.
 * Copyright Meteor Development. GPL-3.0; see LICENSE_meteor. */
package net.spectre.client.module.impl.render;

/** Wheel selection only: no input dispatch, camera, saved options or world state. */
public final class ZoomScrollPolicy {
    public record Step(float target, boolean consumed) { }
    private ZoomScrollPolicy() { }
    public static Step apply(float target, double amount, String response, float sensitivity) {
        if (!Float.isFinite(target) || target <= 0 || !Double.isFinite(amount) || amount == 0)
            return new Step(target, false);
        double factor;
        if ("Legacy".equals(response)) {
            // Preserve the old one-step-per-event constants, even for fractional wheel input.
            factor = amount > 0 ? 1.2F : .8333333F;
        } else if ("Scaled".equals(response) && Float.isFinite(sensitivity) && sensitivity > 0) {
            double exponent = Math.clamp(amount * Math.min(sensitivity, 3), -64, 64);
            factor = Math.pow(1.2, exponent);
        } else {
            return new Step(target, false);
        }
        return new Step((float) Math.clamp(target * factor, 1.1, 50), true);
    }
}
