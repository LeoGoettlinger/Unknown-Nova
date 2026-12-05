package net.spectre.client.module.impl.movement;

/** Shared by keyboard, mouse and height-hold jumps; no Minecraft dependencies. */
final class AirJumpBudget {
    private boolean available;

    void reset() {
        // Enabling in mid-air is not a new landing.
        available = false;
    }

    void observeGround(boolean onGround) {
        if (onGround) available = true;
    }

    boolean consume(boolean doubleJump) {
        if (doubleJump && !available) return false;
        available = false;
        return true;
    }
}
