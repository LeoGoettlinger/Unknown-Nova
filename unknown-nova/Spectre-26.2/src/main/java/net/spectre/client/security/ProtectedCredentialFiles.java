package net.spectre.client.security;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** Standard JCE AES-GCM envelope; the persistent key is supplied by the OS vault, never by a nearby file. */
public final class ProtectedCredentialFiles {
    private static final String FORMAT = "unknownnova-os-vault-aes256gcm-v1";
    private static final int NONCE_BYTES = 12;
    private static final int MAX_PLAINTEXT_BYTES = 700_000;
    private static final SecureRandom RANDOM = new SecureRandom();
    private final Keys keys;

    /** Test implementations use disposable synthetic keys. Production always uses OsCredentialKeys. */
    @FunctionalInterface public interface Keys {
        byte[] load(String alias, boolean create) throws IOException;
    }
    public record Read(String text, boolean protectedAtRest) {
        @Override public String toString() { return "CredentialFile[redacted]"; }
    }
    public ProtectedCredentialFiles(Keys keys) { this.keys = java.util.Objects.requireNonNull(keys); }
    public static ProtectedCredentialFiles system() { return new ProtectedCredentialFiles(new OsCredentialKeys()); }

    public Read read(Path path) throws IOException {
        String text = LocalFiles.read(path);
        try {
            var root = JsonParser.parseString(text).getAsJsonObject();
            if (!root.has("format")) {
                // Legacy plaintext is validated by the caller BEFORE any migration can be saved.
                if (root.has("nonce") || root.has("ciphertext")) throw new IOException("Invalid credential envelope");
                return new Read(text, false);
            }
            if (!FORMAT.equals(root.get("format").getAsString())) throw new IOException("Unsupported credential envelope");
            byte[] nonce = Base64.getDecoder().decode(root.get("nonce").getAsString());
            byte[] ciphertext = Base64.getDecoder().decode(root.get("ciphertext").getAsString());
            if (nonce.length != NONCE_BYTES || ciphertext.length < 16) throw new IOException("Invalid credential envelope");
            byte[] key = keys.load(alias(path), false);
            byte[] plain = null;
            try {
                requireKey(key);
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
                cipher.updateAAD(aad(path));
                plain = cipher.doFinal(ciphertext);
                if (plain.length > MAX_PLAINTEXT_BYTES) throw new IOException("Credential content is too large");
                return new Read(new String(plain, StandardCharsets.UTF_8), true);
            } finally {
                if (key != null) Arrays.fill(key, (byte) 0);
                if (plain != null) Arrays.fill(plain, (byte) 0);
            }
        } catch (GeneralSecurityException | RuntimeException failure) {
            // Never include provider messages, parsed content, passwords or tokens in an exception.
            throw new IOException("Could not unlock credential file; original preserved");
        }
    }

    public void write(Path path, String text) throws IOException {
        byte[] plain = text.getBytes(StandardCharsets.UTF_8);
        byte[] key = null;
        try {
            if (plain.length > MAX_PLAINTEXT_BYTES) throw new IOException("Credential content is too large");
            // A missing/lost vault entry for an existing protected file must NEVER create a replacement key.
            boolean create = true;
            if (Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
                var existing = JsonParser.parseString(LocalFiles.read(path)).getAsJsonObject();
                create = !existing.has("format");
                if (!create) read(path); // Authenticate old contents before replacing them.
            }
            key = keys.load(alias(path), create);
            requireKey(key);
            byte[] nonce = new byte[NONCE_BYTES]; RANDOM.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            cipher.updateAAD(aad(path));
            var root = new JsonObject();
            root.addProperty("format", FORMAT);
            root.addProperty("nonce", Base64.getEncoder().encodeToString(nonce));
            root.addProperty("ciphertext", Base64.getEncoder().encodeToString(cipher.doFinal(plain)));
            LocalFiles.write(path, root.toString());
        } catch (GeneralSecurityException | RuntimeException failure) {
            throw new IOException("Could not protect credential file; previous file preserved");
        } finally {
            Arrays.fill(plain, (byte) 0);
            if (key != null) Arrays.fill(key, (byte) 0);
        }
    }

    private static void requireKey(byte[] key) throws IOException {
        if (key == null || key.length != 32) throw new IOException("OS credential key unavailable; unlock the system vault and restart");
    }
    private static byte[] aad(Path path) { return (FORMAT + ":" + alias(path)).getBytes(StandardCharsets.UTF_8); }
    private static String alias(Path path) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(path.toAbsolutePath().normalize().toString().getBytes(StandardCharsets.UTF_8));
            return "UnknownNova/credentials/v1/" + HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException impossible) { throw new IllegalStateException("SHA-256 provider unavailable"); }
    }
}
