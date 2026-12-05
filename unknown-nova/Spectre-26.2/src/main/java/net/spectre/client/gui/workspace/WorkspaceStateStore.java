package net.spectre.client.gui.workspace;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Local presentation state only. Does not read/write module configs or enable modules. */
public final class WorkspaceStateStore {
    private static final int MAX_BYTES = 64 * 1024;
    private static final Set<String> TABS = Set.of("MODULES", "HUD", "FRIENDS", "THEME", "CONFIG");

    public record State(String tab, String category, String selected, String query,
                        boolean enabledOnly, boolean favoritesOnly, List<String> favorites) {
        public static final State DEFAULT = new State("MODULES", null, null, "", false, false, List.of());

        public State {
            if (!TABS.contains(tab)) throw new IllegalArgumentException("Unknown workspace tab");
            if (category != null && !category.matches("[A-Z][A-Z0-9_]{0,63}")) throw new IllegalArgumentException("Invalid category ID");
            if (selected != null) validateId(selected);
            if (query == null || query.codePointCount(0, query.length()) > 128) throw new IllegalArgumentException("Search text too long");
            if (favorites.size() > 512) throw new IllegalArgumentException("Too many favorites");
            favorites.forEach(WorkspaceStateStore::validateId);
            favorites = List.copyOf(new LinkedHashSet<>(favorites));
        }
    }

    private final Path file;
    private boolean loaded;
    private boolean readOnly;
    private byte[] original;
    private State current = State.DEFAULT;
    private JsonObject retained = new JsonObject();
    private String warning;

    public WorkspaceStateStore(Path file) { this.file = file.toAbsolutePath().normalize(); }

    public String warning() { return warning; }
    public boolean readOnly() { return readOnly; }

    public State load() {
        if (loaded) return current;
        loaded = true;
        try {
            rejectLinks();
            if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) return current;
            original = readBounded();
            String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(original)).toString();
            JsonObject root = JsonParser.parseString(text).getAsJsonObject();
            if (!root.has("version") || !root.get("version").isJsonPrimitive()
                || !root.get("version").getAsJsonPrimitive().isNumber() || !root.get("version").getAsString().equals("1")) {
                throw new IllegalArgumentException("Unsupported workspace version");
            }
            List<String> favorites = new ArrayList<>();
            if (root.has("favorites")) {
                for (JsonElement entry : root.getAsJsonArray("favorites")) favorites.add(string(entry));
            }
            current = new State(text(root, "tab", "MODULES"), text(root, "category", null),
                text(root, "selected", null), text(root, "query", ""), flag(root, "enabledOnly"),
                flag(root, "favoritesOnly"), favorites);
            retained = root.deepCopy();
        } catch (IOException | RuntimeException error) {
            readOnly = true;
            warning = "Workspace preferences could not be loaded; the existing file will not be overwritten.";
        }
        return current;
    }

    public boolean save(State state) {
        load();
        if (readOnly) return false;
        Path temporary = null;
        try {
            rejectLinks();
            if (!unchanged()) {
                readOnly = true;
                warning = "Workspace preferences changed externally; the file was preserved.";
                return false;
            }
            if (state.equals(current) && original != null) return true;
            JsonObject root = retained.deepCopy();
            root.addProperty("version", 1);
            root.addProperty("tab", state.tab());
            root.addProperty("category", state.category());
            root.addProperty("selected", state.selected());
            root.addProperty("query", state.query());
            root.addProperty("enabledOnly", state.enabledOnly());
            root.addProperty("favoritesOnly", state.favoritesOnly());
            JsonArray favorites = new JsonArray();
            state.favorites().forEach(favorites::add);
            root.add("favorites", favorites);
            byte[] output = (new GsonBuilder().setPrettyPrinting().create().toJson(root) + "\n").getBytes(StandardCharsets.UTF_8);
            if (output.length > MAX_BYTES) throw new IOException("Workspace state too large");
            Files.createDirectories(file.getParent());
            rejectLinks();
            temporary = Files.createTempFile(file.getParent(), ".workspace-", ".tmp");
            Files.write(temporary, output);
            if (!unchanged()) throw new IOException("Workspace state changed while saving");
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException error) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
            original = output;
            retained = root;
            current = state;
            warning = null;
            return true;
        } catch (IOException | RuntimeException error) {
            warning = "Workspace preferences could not be saved; check the instance log and directory permissions.";
            return false;
        } finally {
            if (temporary != null) {
                try { Files.deleteIfExists(temporary); } catch (IOException ignored) { /* own staging file only */ }
            }
        }
    }

    private boolean unchanged() throws IOException {
        rejectLinks();
        return original == null ? !Files.exists(file, LinkOption.NOFOLLOW_LINKS)
            : Files.exists(file, LinkOption.NOFOLLOW_LINKS) && Arrays.equals(original, readBounded());
    }

    private byte[] readBounded() throws IOException {
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Not a regular preferences file");
        try (var input = Files.newInputStream(file)) {
            byte[] bytes = input.readNBytes(MAX_BYTES + 1);
            if (bytes.length > MAX_BYTES) throw new IOException("Preferences size limit exceeded");
            return bytes;
        }
    }

    private void rejectLinks() throws IOException {
        for (Path path = file; path != null; path = path.getParent()) {
            if (Files.isSymbolicLink(path)) throw new IOException("Linked workspace preference paths are not supported");
        }
    }

    private static void validateId(String id) {
        if (id == null || id.length() > 128 || !id.matches("[a-z0-9]+(?:[._-][a-z0-9]+)*")) throw new IllegalArgumentException("Invalid module ID");
    }

    private static String string(JsonElement value) {
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) throw new IllegalArgumentException("Expected string");
        return value.getAsString();
    }

    private static String text(JsonObject root, String key, String fallback) {
        return !root.has(key) || root.get(key).isJsonNull() ? fallback : string(root.get(key));
    }

    private static boolean flag(JsonObject root, String key) {
        if (!root.has(key)) return false;
        JsonElement value = root.get(key);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) throw new IllegalArgumentException("Expected boolean");
        return value.getAsBoolean();
    }
}
