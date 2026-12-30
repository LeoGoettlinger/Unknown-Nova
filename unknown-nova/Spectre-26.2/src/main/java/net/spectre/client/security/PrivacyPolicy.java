package net.spectre.client.security;

/** No home-grown encryption or plaintext secret fallback. Secure persistent vault integration is separate work. */
public final class PrivacyPolicy {
    private PrivacyPolicy() {}
    public static final String ACCOUNT_NOTICE = "Online accounts are session-only; sign in again after restart.";
    public static final String PROXY_NOTICE = "Authenticated proxies are session-only.";
    public static boolean persistAccount(String type, String secret) {
        return "CRACKED".equals(type) && (secret == null || secret.isEmpty());
    }
    public static boolean persistProxy(String username, String password) {
        return (username == null || username.isEmpty()) && (password == null || password.isEmpty());
    }
    public static boolean allowAddons() { return Boolean.getBoolean("unknownnova.allowAddons"); }
    public static boolean allowBrowser() { return Boolean.getBoolean("unknownnova.allowBrowser"); }
}
