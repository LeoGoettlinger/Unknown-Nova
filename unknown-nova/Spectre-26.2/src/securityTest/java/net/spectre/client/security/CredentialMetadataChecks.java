package net.spectre.client.security;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;

/** Exercise the production credential serializer and atomic writer with SYNTHETIC secrets only. */
public final class CredentialMetadataChecks {
    private static int checks;
    private static void check(boolean result) { checks++; if (!result) throw new AssertionError("Credential check " + checks); }
    public static void main(String[] args) throws Exception {
        String secret = "fixture-only-not-a-real-token-ä-\"-\\";
        String password = "fixture-only-password-🔒-\n";
        JsonArray accounts = new JsonArray();
        var offline = CredentialMetadata.account("offline-id", "CRACKED", "LocalFixture", "fixture-uuid", "");
        check(offline != null && !offline.has("token"));
        accounts.add(offline);
        for (String type : new String[]{"SESSION", "MICROSOFT"}) {
            var account = CredentialMetadata.account(type + "-id", type, "Fixture", "fixture-uuid", secret);
            check(account != null && account.get("token").getAsString().equals(secret));
            accounts.add(account);
            check(CredentialMetadata.account("id", type, "Fixture", "uuid", "") == null);
        }
        check(CredentialMetadata.account("id", "CRACKED", "Fixture", "uuid", secret) == null);
        check(CredentialMetadata.account("id", "UNKNOWN", "Fixture", "uuid", secret) == null);
        JsonArray proxies = new JsonArray();
        for (String[] auth : new String[][]{{"fixture-user",password},{"",password},{"fixture-user",""},{"",""}}) {
            var proxy = CredentialMetadata.proxy("Fixture", "SOCKS5", " 127.0.0.1 ", 1080, auth[0], auth[1], true, 42);
            check(proxy != null && proxy.get("address").getAsString().equals("127.0.0.1"));
            check(auth[0].isEmpty() ? !proxy.has("username") : proxy.get("username").getAsString().equals(auth[0]));
            check(auth[1].isEmpty() ? !proxy.has("password") : proxy.get("password").getAsString().equals(auth[1]));
            proxies.add(proxy);
        }
        var directory = Files.createTempDirectory("nova-persistence-fixture-").toRealPath();
        var path = directory.resolve("credentials.json");
        try {
            var root = new JsonObject();
            root.addProperty("version", 3);
            root.add("accounts", accounts); root.add("proxies", proxies);
            LocalFiles.write(path, root.toString());
            var restored = JsonParser.parseString(LocalFiles.read(path)).getAsJsonObject();
            check(restored.get("version").getAsInt() == 3);
            check(restored.getAsJsonArray("accounts").size() == 3);
            for (int i = 1; i < 3; i++) {
                var account = restored.getAsJsonArray("accounts").get(i).getAsJsonObject();
                check(account.get("token").getAsString().equals(secret));
                check(account.get("id").getAsString().equals((i == 1 ? "SESSION" : "MICROSOFT") + "-id"));
            }
            var proxy = restored.getAsJsonArray("proxies").get(0).getAsJsonObject();
            check(proxy.get("username").getAsString().equals("fixture-user"));
            check(proxy.get("password").getAsString().equals(password));
            check(proxy.get("enabled").getAsBoolean() && proxy.get("ping").getAsInt() == 42);
            check(proxy.get("type").getAsString().equals("SOCKS5") && proxy.get("port").getAsInt() == 1080);
            // Removal writes the new complete list; it must not resurrect secrets from prior file contents.
            root.add("accounts", new JsonArray()); root.add("proxies", new JsonArray());
            LocalFiles.write(path, root.toString());
            check(!LocalFiles.read(path).contains("fixture-only"));
            try (var files = Files.list(directory)) { check(files.noneMatch(p -> p.toString().endsWith(".tmp"))); }
        } finally { Files.deleteIfExists(path); Files.deleteIfExists(directory); }
        System.out.println("NOVA_CREDENTIAL_METADATA_CHECKS=" + checks + " PASS (synthetic persistent round-trip, not live login)");
    }
}
