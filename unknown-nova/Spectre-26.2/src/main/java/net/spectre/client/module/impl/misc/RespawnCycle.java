package net.spectre.client.module.impl.misc;

/** Identity-scoped death countdown; no scheduled task survives a screen or life change. */
final class RespawnCycle {
    private Object player, world, screen;
    private int delay = -1, remaining;
    private boolean sent;

    void reset() {
        player = null; world = null; sent = false; clearPending();
    }

    boolean tick(Object currentPlayer, Object currentWorld, Object deathScreen, boolean dead, boolean eligible, int ticks) {
        if (player != currentPlayer || world != currentWorld) {
            reset(); player = currentPlayer; world = currentWorld;
        }
        if (player == null || world == null || !dead) {
            sent = false; clearPending(); return false;
        }
        if (sent) return false;
        if (!eligible || deathScreen == null) { clearPending(); return false; }
        int bounded = Math.max(0, Math.min(20, ticks));
        if (screen != deathScreen || delay != bounded) {
            screen = deathScreen; delay = bounded; remaining = bounded;
        }
        if (remaining > 0) { remaining--; return false; }
        sent = true;
        return true;
    }

    private void clearPending() { screen = null; delay = -1; remaining = 0; }
}
