package net.spectre.client.security;

/** Persistent local configuration with OS-vault-backed encrypted credential files. */
public final class PrivacyPolicy {
    private PrivacyPolicy() {}
    public static final String ACCOUNT_NOTICE = "Persistent accounts use OS-vault-backed encrypted storage.";
    public static final String PROXY_NOTICE = "Persistent proxies use OS-vault-backed encrypted storage.";
    public static boolean persistAccount(String type, String secret) {
        return "CRACKED".equals(type) ? secret == null || secret.isEmpty()
            : ("SESSION".equals(type) || "MICROSOFT".equals(type)) && secret != null && !secret.isEmpty();
    }
    public static boolean persistProxy(String username, String password) { return true; }
    // Opening Media Player / installing a Fabric addon is the normal user action; no extra JVM opt-in.
    public static boolean allowAddons() { return !Boolean.getBoolean("unknownnova.disableAddons"); }
    public static boolean allowBrowser() { return !Boolean.getBoolean("unknownnova.disableBrowser"); }
}
