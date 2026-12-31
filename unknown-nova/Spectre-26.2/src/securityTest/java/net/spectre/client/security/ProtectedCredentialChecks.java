package net.spectre.client.security;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** Functional storage checks with synthetic data, NOT cryptanalysis or live account/game acceptance. */
public final class ProtectedCredentialChecks {
    private static int checks;
    private static void check(boolean condition) { checks++; if (!condition) throw new AssertionError("Protected storage check " + checks); }
    @FunctionalInterface interface Action { void run() throws Exception; }
    private static void rejects(Action action) throws Exception {
        try { action.run(); } catch (IOException expected) { checks++; return; }
        throw new AssertionError("Expected protected storage failure");
    }
    private static final class MemoryKeys implements ProtectedCredentialFiles.Keys {
        final Map<String,byte[]> values = new HashMap<>();
        boolean unavailable;
        public byte[] load(String alias, boolean create) throws IOException {
            if (unavailable) throw new IOException("Synthetic locked vault");
            if (!values.containsKey(alias) && create) {
                byte[] key = new byte[32]; new SecureRandom().nextBytes(key); values.put(alias,key);
            }
            return values.containsKey(alias) ? values.get(alias).clone() : null;
        }
    }
    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("nova-protected-fixture-").toRealPath();
        try {
            var keys = new MemoryKeys();
            var store = new ProtectedCredentialFiles(keys);
            Path file = directory.resolve("accounts.json");
            String plain = "{\"version\":3,\"accounts\":[{\"token\":\"fixture-only-secret-ä-🔒\"}]}";
            store.write(file,plain);
            check(store.read(file).text().equals(plain));
            check(store.read(file).protectedAtRest());
            check(!store.read(file).toString().contains("fixture-only"));
            String first = LocalFiles.read(file);
            check(!first.contains("fixture-only") && !first.contains("token"));
            check(!first.contains("UnknownNova/credentials"));
            store.write(file,plain);
            String second = LocalFiles.read(file);
            check(!first.equals(second));
            check(new ProtectedCredentialFiles(keys).read(file).text().equals(plain));
            // Locked/missing vault never falls back to plaintext or silently replaces the existing key/file.
            keys.unavailable = true;
            rejects(() -> store.read(file)); rejects(() -> store.write(file, "{}"));
            check(LocalFiles.read(file).equals(second));
            keys.unavailable = false;
            var savedKeys = new HashMap<>(keys.values); keys.values.clear();
            rejects(() -> store.read(file)); rejects(() -> store.write(file, "{}"));
            check(keys.values.isEmpty()); check(LocalFiles.read(file).equals(second));
            keys.values.putAll(savedKeys);
            // Standard authenticated-envelope correctness: accidental corruption or a different file binding fails closed.
            var envelope = JsonParser.parseString(second).getAsJsonObject();
            envelope.addProperty("ciphertext", "AA=="); LocalFiles.write(file,envelope.toString());
            rejects(() -> store.read(file)); rejects(() -> store.write(file,"{}"));
            check(LocalFiles.read(file).equals(envelope.toString()));
            LocalFiles.write(file,second);
            Path copied = directory.resolve("proxies.json"); LocalFiles.write(copied,second);
            rejects(() -> store.read(copied));
            Path legacy = directory.resolve("legacy.json"); LocalFiles.write(legacy,plain);
            check(!store.read(legacy).protectedAtRest());
            store.write(legacy,plain);
            check(store.read(legacy).protectedAtRest());
            check(!LocalFiles.read(legacy).contains("fixture-only"));
            rejects(() -> store.write(file,"x".repeat(LocalFiles.MAX_BYTES)));
            check(LocalFiles.read(file).equals(second));
            Path unavailable = directory.resolve("unavailable.json"); keys.unavailable = true;
            rejects(() -> store.write(unavailable,plain));
            check(!Files.exists(unavailable));
            try (var entries = Files.list(directory)) {
                check(entries.noneMatch(p -> p.toString().endsWith(".tmp")));
            }
            System.out.println("NOVA_PROTECTED_CREDENTIAL_CHECKS=" + checks + " PASS (synthetic JCE/file/vault-contract fixtures)");
            if (args.length == 1 && args[0].equals("--native")) nativeRoundTrip(directory,plain);
        } finally {
            try (var paths = Files.walk(directory)) {
                for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }
    private static void nativeRoundTrip(Path directory, String plain) throws Exception {
        var nativeKeys = new OsCredentialKeys();
        var aliases = new java.util.HashSet<String>();
        var store = new ProtectedCredentialFiles((alias,create) -> {
            aliases.add(alias); return nativeKeys.load(alias,create);
        });
        try {
            Path file = directory.resolve("native-fixture.json");
            store.write(file,plain);
            check(store.read(file).text().equals(plain));
            check(!LocalFiles.read(file).contains("fixture-only"));
            store.write(file,"{\"version\":3,\"accounts\":[]}");
            check(store.read(file).protectedAtRest());
            System.out.println("NOVA_NATIVE_VAULT_CHECKS=3 PASS (disposable native OS vault entries, not account/game acceptance)");
        } finally {
            var vault = com.microsoft.credentialstorage.StorageProvider.getCredentialStorage(true,
                com.microsoft.credentialstorage.StorageProvider.SecureOption.REQUIRED);
            if (vault == null) throw new IOException("Native fixture cleanup vault unavailable");
            for (String alias : aliases) {
                if (vault.get(alias) != null && !vault.delete(alias)) throw new IOException("Native fixture cleanup failed");
            }
        }
    }
}
