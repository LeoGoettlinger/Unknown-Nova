package net.spectre.client.security;

import com.google.gson.JsonObject;

/** Allowlisted in-memory JSON records; the production adapters encrypt the complete file through ProtectedCredentialFiles. */
public final class CredentialMetadata {
    private CredentialMetadata() {}
    public static JsonObject account(String id, String type, String name, String uuid, String secret) {
        if (!PrivacyPolicy.persistAccount(type, secret)) return null;
        JsonObject value = new JsonObject();
        value.addProperty("id", id); value.addProperty("type", type);
        value.addProperty("name", name); value.addProperty("uuid", uuid);
        if (!"CRACKED".equals(type)) value.addProperty("token", secret);
        return value;
    }
    public static JsonObject proxy(String name, String type, String address, int port, String username,
                                   String password, boolean enabled, int ping) {
        JsonObject value = new JsonObject();
        value.addProperty("name", name == null ? "" : name);
        value.addProperty("type", type); value.addProperty("address", address == null ? "" : address.trim());
        value.addProperty("port", port); value.addProperty("enabled", enabled);
        if (username != null && !username.isEmpty()) value.addProperty("username", username);
        if (password != null && !password.isEmpty()) value.addProperty("password", password);
        if (ping != -2) value.addProperty("ping", ping);
        return value;
    }
}
