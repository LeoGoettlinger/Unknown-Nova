package net.spectre.client.security;

import com.microsoft.credentialstorage.SecretStore;
import com.microsoft.credentialstorage.StorageProvider;
import com.microsoft.credentialstorage.model.StoredCredential;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/** Windows Credential Manager / macOS Keychain / Linux Secret Service. No plaintext or memory-only fallback. */
final class OsCredentialKeys implements ProtectedCredentialFiles.Keys {
    @Override public byte[] load(String alias, boolean create) throws IOException {
        synchronized (OsCredentialKeys.class) {
            try {
                SecretStore<StoredCredential> store = StorageProvider.getCredentialStorage(true, StorageProvider.SecureOption.REQUIRED);
                if (store == null || !store.isSecure()) throw unavailable();
                StoredCredential existing = store.get(alias);
                if (existing != null) return decode(existing);
                if (!create) throw unavailable();
                byte[] generated = new byte[32]; new SecureRandom().nextBytes(generated);
                char[] encoded = Base64.getEncoder().encodeToString(generated).toCharArray();
                StoredCredential credential = new StoredCredential("Unknown Nova", encoded);
                try {
                    if (!store.add(alias, credential)) throw unavailable();
                    StoredCredential roundTrip = store.get(alias);
                    if (roundTrip == null) throw unavailable();
                    byte[] restored = decode(roundTrip);
                    if (!Arrays.equals(generated, restored)) {
                        Arrays.fill(restored, (byte) 0);
                        throw unavailable();
                    }
                    return restored;
                } finally {
                    credential.clear(); Arrays.fill(encoded, '\0'); Arrays.fill(generated, (byte) 0);
                }
            } catch (RuntimeException | LinkageError failure) {
                throw unavailable();
            } catch (Error failure) {
                // The library's macOS adapter wraps IO/interruption in Error, not IOException.
                if (failure instanceof VirtualMachineError || failure instanceof ThreadDeath) throw failure;
                if (failure.getCause() instanceof InterruptedException) Thread.currentThread().interrupt();
                throw unavailable();
            }
        }
    }
    private static byte[] decode(StoredCredential value) throws IOException {
        char[] chars = value.getPassword();
        try {
            byte[] key = Base64.getDecoder().decode(new String(chars));
            if (key.length != 32) { Arrays.fill(key, (byte) 0); throw unavailable(); }
            return key;
        } finally { Arrays.fill(chars, '\0'); value.clear(); }
    }
    private static IOException unavailable() {
        return new IOException("OS credential vault unavailable; unlock the system keychain/Secret Service and restart Nova");
    }
}
