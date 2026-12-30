package net.spectre.client.security;

import java.util.Set;

/** A matching-looking filename is not sufficient: inspect actual loaded mod metadata. */
public final class GameTargetPolicy {
    private GameTargetPolicy() {}
    public static void requireMatching(String builtFor, String minecraft, String fabricApi) {
        if (!Set.of("26.2", "26.3", "26.4.1").contains(builtFor) || !builtFor.equals(minecraft)
            || fabricApi == null || !fabricApi.matches("[0-9]+\\.[0-9]+\\.[0-9]+\\+" + java.util.regex.Pattern.quote(builtFor)))
            throw new IllegalArgumentException("Nova requires the exact built-for Minecraft and matching-target Fabric API; no cross-target JAR fallback");
    }
}
