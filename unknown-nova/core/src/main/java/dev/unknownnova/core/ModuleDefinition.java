package dev.unknownnova.core;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/** One canonical identity per combined feature. Names do not prove functional equivalence. */
public record ModuleDefinition(String id, String title, String description, Category category,
                               List<Setting<?>> settings) {
    public ModuleDefinition {
        id = id(id);
        title = text(title, 80);
        description = text(description, 512);
        Objects.requireNonNull(category);
        settings = List.copyOf(settings);
        if (settings.size() > 64) throw new IllegalArgumentException("Too many settings");
        var names = new HashSet<String>();
        for (var setting : settings) if (!names.add(setting.id())) throw new IllegalArgumentException("Duplicate setting");
    }
    public static String id(String value) {
        if (value == null || !value.matches("[a-z][a-z0-9]*(?:-[a-z0-9]+)*") || value.length() > 64)
            throw new IllegalArgumentException("Invalid stable ID");
        return value;
    }
    public static String text(String value, int max) {
        if (value == null || value.isBlank() || value.length() > max || value.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Invalid metadata text");
        return value;
    }
}
