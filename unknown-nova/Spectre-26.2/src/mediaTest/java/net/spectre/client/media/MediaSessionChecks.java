package net.spectre.client.media;

/** Real gate behavior, without loading Minecraft, MCEF, or any native/network API. */
public final class MediaSessionChecks {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        var gate = new MediaSessionGate();
        check(gate.begin().isEmpty(), "Opening a screen must not start Chromium");
        check(!gate.wasRequested(), "No runtime requested at startup");
        gate.allowOnline();
        long first = gate.begin().orElseThrow();
        check(gate.wasRequested() && gate.opening(), "Explicit navigation starts once");
        check(gate.begin().isEmpty(), "No duplicate initialization while pending");
        gate.stop();
        check(!gate.allowed() && !gate.opening(), "Stop revokes authorization");
        check(!gate.complete(first), "A late callback after Stop is rejected");
        check(gate.begin().isEmpty(), "Reopening after Stop still requires navigation");
        gate.allowOnline();
        long second = gate.begin().orElseThrow();
        check(second != first, "A new request must use a fresh token");
        check(!gate.complete(first), "An old callback cannot consume the new request");
        check(gate.opening(), "New request survives stale callback");
        check(gate.complete(second), "Current callback is accepted");
        check(!gate.complete(second), "Callbacks can complete only once");
        long third = gate.begin().orElseThrow();
        gate.shutdown();
        check(!gate.complete(third), "Shutdown rejects in-flight completion");
        gate.allowOnline();
        check(gate.begin().isEmpty() && !gate.allowed(), "Shutdown is final");
        check(gate.wasRequested(), "Diagnostic history survives shutdown");
        System.out.println("PASS: explicit media authorization and stale callback checks");
    }
}
