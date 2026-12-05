package net.spectre.client.gui.workspace;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Metadata-only index. Never pass setting values, serialized configs or account data. */
public final class ModuleSearch {
    public record Document(String id, String name, String description, String categoryId,
                           String categoryName, List<String> settingLabels) {
        public Document {
            Objects.requireNonNull(id);
            Objects.requireNonNull(name);
            Objects.requireNonNull(categoryId);
            Objects.requireNonNull(categoryName);
            settingLabels = List.copyOf(settingLabels);
        }
    }

    private record Indexed(String id, String words, String compact) {}
    private final List<Indexed> entries;

    public ModuleSearch(List<Document> documents) {
        entries = documents.stream().map(document -> {
            String words = normalize(document.id() + " " + document.name() + " "
                + Objects.toString(document.description(), "") + " " + document.categoryId() + " "
                + document.categoryName() + " " + String.join(" ", document.settingLabels()));
            return new Indexed(document.id(), words, words.replace(" ", ""));
        }).toList();
        if (entries.stream().map(Indexed::id).distinct().count() != entries.size()) {
            throw new IllegalArgumentException("Duplicate module search ID");
        }
    }

    public List<String> search(String query) {
        String normalized = normalize(query);
        List<String> terms = normalized.isEmpty() ? List.of() : List.of(normalized.split(" +"));
        return entries.stream().filter(entry -> terms.stream().allMatch(term ->
            entry.words().contains(term) || entry.compact().contains(term)))
            .map(Indexed::id).toList();
    }

    public static String normalize(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value, Normalizer.Form.NFKD)
            .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT)
            .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }
}
