package net.spectre.client.security;

import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.Channels;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/** Bounded, no-link credential-list IO. Not protection from malicious code in this JVM/user account. */
public final class LocalFiles {
    private LocalFiles() {}
    public static final int MAX_BYTES = 1_048_576;

    public static Path directory(Path requested) throws IOException {
        Path path = requested.toAbsolutePath().normalize();
        Path current = path.getRoot();
        for (Path part : path) {
            current = current.resolve(part);
            if (!Files.exists(current, LinkOption.NOFOLLOW_LINKS)) {
                try {
                    if (Files.getFileStore(current.getParent()).supportsFileAttributeView("posix"))
                        Files.createDirectory(current, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
                    else Files.createDirectory(current);
                } catch (FileAlreadyExistsException ignored) { /* validate below, including a raced link */ }
            }
            if (!Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(current))
                throw new IOException("Configuration path contains a link or non-directory");
        }
        return path;
    }

    public static Path child(Path base, String relative) throws IOException {
        Path root = directory(base);
        Path name = Path.of(relative);
        Path result = root.resolve(name).normalize();
        if (name.isAbsolute() || !result.startsWith(root) || result.equals(root))
            throw new IOException("Path escapes configuration root");
        // Inspect existing components without creating the leaf or traversing links.
        Path current = root;
        for (Path part : root.relativize(result)) {
            current = current.resolve(part);
            if (Files.isSymbolicLink(current)) throw new IOException("Configuration links are not supported");
        }
        return result;
    }

    public static String read(Path path) throws IOException {
        directory(path.toAbsolutePath().getParent());
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Expected a regular configuration file");
        try (var channel = Files.newByteChannel(path, Set.of(StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS));
             InputStream input = Channels.newInputStream(channel)) {
            byte[] data = input.readNBytes(MAX_BYTES + 1);
            if (data.length > MAX_BYTES) throw new IOException("Configuration file is too large");
            return new String(data, StandardCharsets.UTF_8);
        }
    }

    public static void write(Path path, String text) throws IOException {
        byte[] data = text.getBytes(StandardCharsets.UTF_8);
        if (data.length > MAX_BYTES) throw new IOException("Configuration file is too large");
        Path parent = directory(path.toAbsolutePath().getParent());
        if (Files.exists(path, LinkOption.NOFOLLOW_LINKS) && !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Refusing to replace a configuration link or non-file");
        Path temp = Files.getFileStore(parent).supportsFileAttributeView("posix")
            ? Files.createTempFile(parent, ".nova-", ".tmp", PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
            : Files.createTempFile(parent, ".nova-", ".tmp");
        try {
            Files.write(temp, data, StandardOpenOption.TRUNCATE_EXISTING);
            // No fixed-name .tmp and no non-atomic fallback for credential-list metadata.
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally { Files.deleteIfExists(temp); }
    }
}
