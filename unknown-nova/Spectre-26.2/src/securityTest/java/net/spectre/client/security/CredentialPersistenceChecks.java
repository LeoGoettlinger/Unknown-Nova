package net.spectre.client.security;

import com.google.gson.JsonParser;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import net.spectre.client.account.Accounts;
import net.spectre.client.proxy.Proxies;

/** Real account/proxy load/save adapters; temporary paths, no game/provider login or real user data. */
public final class CredentialPersistenceChecks {
    private static int checks;
    private static final java.util.Map<String,byte[]> KEYS = new java.util.HashMap<>();
    private static final ProtectedCredentialFiles FILES = new ProtectedCredentialFiles((alias,create) -> {
        if (create && !KEYS.containsKey(alias)) { byte[] key = new byte[32]; new java.security.SecureRandom().nextBytes(key); KEYS.put(alias,key); }
        return KEYS.containsKey(alias) ? KEYS.get(alias).clone() : null;
    });
    private static void check(boolean condition) { checks++; if (!condition) throw new AssertionError("Persistence check " + checks); }
    private static <T> T open(Class<T> type, Path path) throws Exception {
        Constructor<T> constructor = type.getDeclaredConstructor(Path.class, ProtectedCredentialFiles.class);
        constructor.setAccessible(true);
        return constructor.newInstance(path, FILES);
    }
    private static void save(Object store) throws Exception {
        Method method = store.getClass().getDeclaredMethod("save"); method.setAccessible(true); method.invoke(store);
    }
    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("nova-store-fixture-").toRealPath();
        Path accountFile = directory.resolve("accounts.json"), proxyFile = directory.resolve("proxies.json");
        try {
            // v1/v2 are the known original/current formats, not arbitrary foreign-client imports.
            for (int version : new int[]{1,2,3}) {
                String accounts = "{\"version\":" + version + ",\"accounts\":["
                    + "{\"id\":\"session-id\",\"type\":\"SESSION\",\"name\":\"Fixture\",\"uuid\":\"fixture-id\",\"token\":\"fixture-only-session\"},"
                    + "{\"id\":\"microsoft-id\",\"type\":\"MICROSOFT\",\"name\":\"Fixture\",\"uuid\":\"fixture-id\",\"token\":\"fixture-only-refresh\"}]}";
                LocalFiles.write(accountFile, accounts);
                Accounts loaded = open(Accounts.class, accountFile);
                check(loaded.list().size() == 2);
                check(!LocalFiles.read(accountFile).contains("fixture-only"));
                save(loaded);
                var stored = JsonParser.parseString(FILES.read(accountFile).text()).getAsJsonObject();
                check(stored.get("version").getAsInt() == 3);
                var entries = stored.getAsJsonArray("accounts");
                check(entries.get(0).getAsJsonObject().get("token").getAsString().equals("fixture-only-session"));
                check(entries.get(1).getAsJsonObject().get("token").getAsString().equals("fixture-only-refresh"));
                check(open(Accounts.class, accountFile).list().size() == 2);
            }
            Proxies proxies = open(Proxies.class, proxyFile);
            check(proxies.importText("127.0.0.1:1080:fixture-user:fixture-only-password") == 1);
            var reloaded = open(Proxies.class, proxyFile);
            check(reloaded.list().size() == 1);
            var restored = reloaded.list().get(0);
            check(restored.username.equals("fixture-user") && restored.password.equals("fixture-only-password"));
            reloaded.setEnabled(restored, true);
            check(open(Proxies.class, proxyFile).enabled() != null);
            reloaded.remove(restored);
            check(open(Proxies.class, proxyFile).list().isEmpty());
            for (String unsupported : new String[]{"{\"version\":999,\"accounts\":[],\"proxies\":[]}", "{broken", "{\"version\":3}"}) {
                LocalFiles.write(accountFile, unsupported); LocalFiles.write(proxyFile, unsupported);
                Accounts accounts = open(Accounts.class, accountFile); accounts.list(); save(accounts);
                Proxies proxy = open(Proxies.class, proxyFile); proxy.list(); save(proxy);
                check(LocalFiles.read(accountFile).equals(unsupported));
                check(LocalFiles.read(proxyFile).equals(unsupported));
                check(accounts.status().contains("saving blocked"));
                check(proxy.storageStatus().contains("saving blocked"));
            }
            Files.delete(accountFile); Files.createDirectory(accountFile);
            Accounts cannotWrite = open(Accounts.class, accountFile);
            // Bypass load intentionally to exercise write failure, including preserving the non-file.
            save(cannotWrite);
            check(cannotWrite.status().contains("NOT SAVED"));
            check(Files.isDirectory(accountFile));
            System.out.println("NOVA_CREDENTIAL_PERSISTENCE_CHECKS=" + checks + " PASS (synthetic adapters, not live account/game acceptance)");
        } finally {
            try (var paths = Files.walk(directory)) {
                for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }
}
