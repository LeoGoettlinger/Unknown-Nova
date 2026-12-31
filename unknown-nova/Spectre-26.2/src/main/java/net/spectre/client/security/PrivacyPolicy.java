package net.spectre.client.security;

/** Persistent local configuration, matching donor convenience. It is sensitive data, not encryption. */
public final class PrivacyPolicy {
    private PrivacyPolicy() {}
    public static final String ACCOUNT_NOTICE = "Accounts are saved locally (unencrypted). Keep config private.";
    public static final String PROXY_NOTICE = "Proxies are saved locally (unencrypted). Keep config private.";
    public static boolean persistAccount(String type, String secret) {
        return "CRACKED".equals(type) ? secret == null || secret.isEmpty()
            : ("SESSION".equals(type) || "MICROSOFT".equals(type)) && secret != null && !secret.isEmpty();
    }
    public static boolean persistProxy(String username, String password) { return true; }
    // Opening Media Player / installing a Fabric addon is the normal user action; no extra JVM opt-in.
    public static boolean allowAddons() { return !Boolean.getBoolean("unknownnova.disableAddons"); }
    public static boolean allowBrowser() { return !Boolean.getBoolean("unknownnova.disableBrowser"); }
}
