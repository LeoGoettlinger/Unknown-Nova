package net.spectre.client.media;

import java.util.OptionalLong;

/** Explicit per-player consent and generation tokens; no browser/game/network dependencies. */
final class MediaSessionGate {
    private boolean allowed;
    private boolean opening;
    private boolean closed;
    private boolean requested;
    private long generation;

    synchronized void allowOnline() {
        if (!closed) allowed = true;
    }

    synchronized OptionalLong begin() {
        if (!allowed || opening || closed) return OptionalLong.empty();
        opening = true;
        requested = true;
        return OptionalLong.of(++generation);
    }

    synchronized boolean complete(long token) {
        if (closed || !allowed || !opening || token != generation) return false;
        opening = false;
        return true;
    }

    synchronized void stop() {
        allowed = false;
        opening = false;
        generation++;
    }

    synchronized void shutdown() {
        stop();
        closed = true;
    }

    synchronized boolean allowed() { return allowed && !closed; }
    synchronized boolean opening() { return opening; }
    synchronized boolean wasRequested() { return requested; }
}
