package net.spectre.client.gui.progress;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.StringReader;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Explicit local snapshots only; never stores a clock origin, running flag or world/account data. */
public final class ProgressSnapshotStore {
    private static final int MAX_BYTES = 8192;
    public record Timer(int durationSeconds, long remainingMillis) {
        public Timer {
            if (durationSeconds < 1 || durationSeconds > 359999 || remainingMillis < 0 || remainingMillis > durationSeconds * 1000L)
                throw new IllegalArgumentException("Invalid timer snapshot bounds");
        }
    }
    public record Snapshot(List<Timer> timers) {
        public Snapshot {
            timers = List.copyOf(timers);
            if (timers.size() != 3) throw new IllegalArgumentException("Exactly three timers required");
        }
    }

    private final Path file;
    private boolean initialized, readOnly;
    private byte[] original;
    private Snapshot current;
    private String warning;

    public ProgressSnapshotStore(Path file) { this.file = file.toAbsolutePath().normalize(); }
    public String warning() { return warning; }
    public boolean readOnly() { return readOnly; }

    public Optional<Snapshot> load() {
        initialize();
        if (readOnly) return Optional.empty();
        try {
            requireUnchanged();
            return Optional.ofNullable(current);
        } catch (IOException | RuntimeException error) {
            refuse("Timer snapshot changed or could not be read; nothing was restored or overwritten.");
            return Optional.empty();
        }
    }

    public boolean save(Snapshot state) {
        initialize();
        if (readOnly) return false;
        Path temporary = null;
        try {
            requireUnchanged();
            JsonObject root = new JsonObject(); root.addProperty("version", 1);
            JsonArray entries = new JsonArray();
            for (Timer timer : state.timers()) {
                JsonObject entry = new JsonObject();
                entry.addProperty("durationSeconds", timer.durationSeconds());
                entry.addProperty("remainingMillis", timer.remainingMillis());
                entries.add(entry);
            }
            root.add("timers", entries);
            byte[] output = (new GsonBuilder().setPrettyPrinting().create().toJson(root) + "\n").getBytes(StandardCharsets.UTF_8);
            if (output.length > MAX_BYTES) throw new IOException("Snapshot too large");
            Files.createDirectories(file.getParent()); rejectLinks();
            temporary = Files.createTempFile(file.getParent(), ".progress-timers-", ".tmp");
            Files.write(temporary, output);
            requireUnchanged();
            // No non-atomic fallback: unsupported filesystems keep the previous snapshot intact.
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            original = output; current = state; warning = null;
            return true;
        } catch (IOException | RuntimeException error) {
            if (!readOnly) warning = "Timer snapshot could not be saved; check local permissions and atomic-move support.";
            return false;
        } finally {
            if (temporary != null) try { Files.deleteIfExists(temporary); } catch (IOException ignored) { /* own staging file only */ }
        }
    }

    private void initialize() {
        if (initialized) return;
        initialized = true;
        try {
            rejectLinks();
            if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) return;
            original = readBounded();
            JsonObject root;
            try (var reader = new JsonReader(new StringReader(StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(original)).toString()))) {
                root = readValue(reader, 0).getAsJsonObject();
                if (reader.peek() != JsonToken.END_DOCUMENT) throw new IllegalArgumentException("Trailing snapshot data");
            }
            if (!root.keySet().equals(Set.of("version", "timers")) || integer(root, "version") != 1)
                throw new IllegalArgumentException("Unsupported snapshot schema");
            var entries = root.getAsJsonArray("timers");
            List<Timer> timers = new ArrayList<>();
            if (entries.size() != 3) throw new IllegalArgumentException("Exactly three entries required");
            for (var value : entries) {
                var entry = value.getAsJsonObject();
                if (!entry.keySet().equals(Set.of("durationSeconds", "remainingMillis"))) throw new IllegalArgumentException("Unknown timer fields");
                timers.add(new Timer(Math.toIntExact(integer(entry, "durationSeconds")), integer(entry, "remainingMillis")));
            }
            current = new Snapshot(timers);
        } catch (IOException | RuntimeException error) {
            refuse("Timer snapshot is invalid, unsupported or linked; the existing file will not be overwritten.");
        }
    }
    private static long integer(JsonObject object, String key) {
        var value = object.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()
                || !value.getAsString().matches("0|[1-9][0-9]*")) throw new IllegalArgumentException("Expected nonnegative integer");
        return Long.parseLong(value.getAsString());
    }
    private static JsonElement readValue(JsonReader reader, int depth) throws IOException {
        if (depth > 4) throw new IllegalArgumentException("Snapshot nesting limit");
        return switch (reader.peek()) {
            case BEGIN_OBJECT -> {
                JsonObject object = new JsonObject(); reader.beginObject();
                while (reader.hasNext()) {
                    String key = reader.nextName();
                    if (object.has(key)) throw new IllegalArgumentException("Duplicate snapshot key");
                    object.add(key, readValue(reader, depth + 1));
                }
                reader.endObject(); yield object;
            }
            case BEGIN_ARRAY -> {
                JsonArray array = new JsonArray(); reader.beginArray();
                while (reader.hasNext()) {
                    if (array.size() >= 3) throw new IllegalArgumentException("Too many timers");
                    array.add(readValue(reader, depth + 1));
                }
                reader.endArray(); yield array;
            }
            case NUMBER -> {
                String number = reader.nextString();
                if (!number.matches("0|[1-9][0-9]*")) throw new IllegalArgumentException("Expected nonnegative integer");
                yield new JsonPrimitive(Long.parseLong(number));
            }
            default -> throw new IllegalArgumentException("Unexpected snapshot value");
        };
    }
    private void requireUnchanged() throws IOException {
        try {
            rejectLinks();
            boolean unchanged = original == null ? !Files.exists(file, LinkOption.NOFOLLOW_LINKS)
                    : Files.exists(file, LinkOption.NOFOLLOW_LINKS) && Arrays.equals(original, readBounded());
            if (!unchanged) throw new IOException("Concurrent snapshot edit");
        } catch (IOException error) {
            refuse("Timer snapshot changed externally or cannot be checked; the file was preserved. Restart after reviewing it.");
            throw error;
        }
    }
    private byte[] readBounded() throws IOException {
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Not a regular snapshot file");
        try (var input = Files.newInputStream(file)) {
            byte[] bytes = input.readNBytes(MAX_BYTES + 1);
            if (bytes.length > MAX_BYTES) throw new IOException("Snapshot exceeds size limit");
            return bytes;
        }
    }
    private void rejectLinks() throws IOException {
        for (Path path = file; path != null; path = path.getParent())
            if (Files.isSymbolicLink(path)) throw new IOException("Linked snapshot path");
    }
    private void refuse(String message) { readOnly = true; warning = message; }
}
