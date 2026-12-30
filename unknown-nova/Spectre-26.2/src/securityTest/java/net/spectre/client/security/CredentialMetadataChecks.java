package net.spectre.client.security;

import com.google.gson.JsonArray;
import java.nio.file.Files;

/** Exercise the production serialization allowlist and real bounded writer, not a simulated vault. */
public final class CredentialMetadataChecks {
    public static void main(String[] args) throws Exception {
        String secret = "fixture-only-DO-NOT-PERSIST";
        JsonArray accounts = new JsonArray();
        var offline = CredentialMetadata.account("fixture-id", "CRACKED", "LocalFixture", "fixture-uuid", "");
        if (offline == null || offline.has("token")) throw new AssertionError("Offline record rejected or contains token");
        accounts.add(offline);
        for (String type : new String[]{"SESSION", "MICROSOFT", "CRACKED", "UNKNOWN"})
            if (CredentialMetadata.account("fixture-id", type, "Fixture", "fixture-uuid", secret) != null)
                throw new AssertionError("Credential-bearing account is serializable");
        for (String[] auth : new String[][]{{"user",secret},{"",secret},{"user",""}})
            if (CredentialMetadata.proxy("Fixture", "SOCKS5", "127.0.0.1", 1080, auth[0], auth[1], true, -2) != null)
                throw new AssertionError("Authenticated proxy is serializable");
        var proxy = CredentialMetadata.proxy("Fixture", "SOCKS5", " 127.0.0.1 ", 1080, "", "", false, -2);
        if (proxy == null || proxy.has("username") || proxy.has("password")) throw new AssertionError("Proxy metadata fields");
        var directory = Files.createTempDirectory("nova-metadata-fixture-").toRealPath();
        var path = directory.resolve("metadata.json");
        try {
            LocalFiles.write(path, accounts.toString() + "\n" + proxy);
            String stored = LocalFiles.read(path);
            if (stored.contains(secret) || stored.contains("token") || stored.contains("password") || stored.contains("username"))
                throw new AssertionError("Secret field persisted");
        } finally { Files.deleteIfExists(path); Files.deleteIfExists(directory); }
        System.out.println("NOVA_CREDENTIAL_METADATA_CHECKS=10 PASS (synthetic fixture only)");
    }
}
