package dev.unknownnova.core;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/** Metadata only. Never index setting values, user profiles, world data or credentials. */
public final class ModuleSearch {
    private ModuleSearch() {}
    private static String normalized(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFKD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replace("ß", "ss");
    }
    public static List<ModuleDefinition> find(List<ModuleDefinition> source, String query, Category category) {
        if (query == null || query.length() > 128 || query.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Invalid search query");
        var terms = normalized(query).strip().split("\\s+");
        return source.stream().filter(d -> category == null || d.category() == category).filter(d -> {
            var text = new StringBuilder(d.id()).append(' ').append(d.title()).append(' ').append(d.description()).append(' ').append(d.category());
            for (var setting : d.settings()) text.append(' ').append(setting.id()).append(' ').append(setting.title());
            String haystack = normalized(text.toString());
            for (var term : terms) if (!haystack.contains(term)) return false;
            return true;
        }).toList();
    }
}
