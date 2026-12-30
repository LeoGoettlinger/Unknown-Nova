package net.spectre.client.security;

import com.google.gson.JsonObject;

/** Allowlisted, secret-free on-disk records. Session credentials never enter the serializable object. */
public final class CredentialMetadata {
    private CredentialMetadata() {}
    public static JsonObject account(String id, String type, String name, String uuid, String secret) {
        if (!PrivacyPolicy.persistAccount(type, secret)) return null;
        JsonObject value = new JsonObject();
        value.addProperty("id", id); value.addProperty("type", type);
        value.addProperty("name", name); value.addProperty("uuid", uuid);
        return value;
    }
    public static JsonObject proxy(String name, String type, String address, int port, String username,
                                   String password, boolean enabled, int ping) {
        if (!PrivacyPolicy.persistProxy(username, password)) return null;
        JsonObject value = new JsonObject();
        value.addProperty("name", name == null ? "" : name);
        value.addProperty("type", type); value.addProperty("address", address == null ? "" : address.trim());
        value.addProperty("port", port); value.addProperty("enabled", enabled);
        if (ping != -2) value.addProperty("ping", ping);
        return value;
    }
}
