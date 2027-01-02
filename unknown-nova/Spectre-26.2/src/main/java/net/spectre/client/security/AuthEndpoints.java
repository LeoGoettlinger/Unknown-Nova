package net.spectre.client.security;

import java.net.URI;
import java.util.Set;

/** Exact first-party authentication destinations; redirects and arbitrary bearer-token targets are forbidden. */
public final class AuthEndpoints {
    private AuthEndpoints() {}
    private static final Set<String> REQUESTS = Set.of(
        "https://login.live.com/oauth20_connect.srf", "https://login.live.com/oauth20_token.srf",
        "https://device.auth.xboxlive.com/device/authenticate", "https://sisu.xboxlive.com/authorize",
        "https://api.minecraftservices.com/launcher/login", "https://api.minecraftservices.com/minecraft/profile");
    public static URI request(String url) {
        if (!REQUESTS.contains(url)) throw new IllegalArgumentException("Authentication destination is not allowed");
        return URI.create(url);
    }
    public static String devicePage(String url) {
        if (!Set.of("https://www.microsoft.com/link", "https://microsoft.com/link", "https://microsoft.com/devicelogin",
                    "https://www.microsoft.com/devicelogin").contains(url))
            throw new IllegalArgumentException("Microsoft verification page is not allowed");
        return url;
    }
    public static String userCode(String value) {
        if (value == null || !value.matches("[A-Z0-9-]{4,32}"))
            throw new IllegalArgumentException("Invalid Microsoft user code");
        return value;
    }
    public static long boundedSeconds(String value, long minimum, long maximum) {
        long parsed = Long.parseLong(value);
        if (parsed < minimum || parsed > maximum) throw new IllegalArgumentException("Invalid authentication timeout");
        return parsed;
    }
}
