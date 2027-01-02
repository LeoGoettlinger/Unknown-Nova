package net.spectre.client.module.impl.render;

/** Client-only display identity; never changes synchronized clock ticks or rate. */
public interface DisplayedClock {
    void nova$markOverworldDisplay();
}
