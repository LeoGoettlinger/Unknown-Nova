package dev.unknownnova.core;

import java.util.Objects;
import java.util.function.Predicate;

/** Typed, bounded definitions; applying values does not enable a module. Persistence is explicit and does not change activation. */
public final class Setting<T> {
    private final Thread owner = Thread.currentThread();
    private void check() { if (Thread.currentThread() != owner) throw new IllegalStateException("Wrong client thread"); }
    private final String id;
    private final String title;
    private final T initial;
    private final Predicate<T> valid;
    private final java.util.List<String> choices;
    /** Optional bounded human-readable labels; stored value remains a strict integer. */
    public java.util.List<String> choices(){check();return choices;}
    private T value;
    private long revision;
    public long revision(){check();return revision;}

    public Setting(String id, String title, T initial, Predicate<T> valid) {
        this(id,title,initial,valid,java.util.List.of());
    }
    private Setting(String id,String title,T initial,Predicate<T> valid,java.util.List<String> choices){
        this.choices=choices;
        this.id = ModuleDefinition.id(id);
        this.title = ModuleDefinition.text(title, 80);
        this.valid = Objects.requireNonNull(valid);
        this.initial = Objects.requireNonNull(initial);
        set(initial);
    }
    public String id() { return id; }
    public String title() { return title; }
    public T value() { check(); return value; }
    /** Immutable typed built-in value; reading defaults never resets current user settings. */
    public T initialValue() { check(); return initial; }
    public void validate(T candidate) {
        check();
        Objects.requireNonNull(candidate);
        if (!valid.test(candidate)) throw new IllegalArgumentException("Invalid setting: " + id);
    }
    public void set(T candidate) { validate(candidate); if(!Objects.equals(value,candidate))revision++; value = candidate; }
    public void reset() { set(initial); }
    public static Setting<Integer> choice(String id,String title,int initial,java.util.List<String> labels){
        var copy=java.util.List.copyOf(labels);if(copy.size()<2||copy.size()>16||new java.util.HashSet<>(copy).size()!=copy.size())throw new IllegalArgumentException("Choice bounds");
        for(String label:copy)ModuleDefinition.text(label,80);
        return new Setting<Integer>(id,title,initial,v->v>=0&&v<copy.size(),copy);
    }
    /** Canonical case-insensitive shared combat friend names; no arbitrary executable text. */
    public static Setting<String> friendNames(String id,String title,String initial){
        return new Setting<>(id,title,initial,v->v.length()<=640&&v.equals(dev.unknownnova.core.features.combined.CombatRules.cleanFriends(v)));
    }
    public static Setting<Boolean> flag(String id, String title, boolean initial) {
        return new Setting<>(id, title, initial, v -> true);
    }
    public static Setting<Integer> integer(String id, String title, int initial, int min, int max) {
        if (min > max) throw new IllegalArgumentException("Invalid bounds");
        return new Setting<>(id, title, initial, v -> v >= min && v <= max);
    }
    public static Setting<Double> decimal(String id, String title, double initial, double min, double max) {
        if (!Double.isFinite(min) || !Double.isFinite(max) || min > max) throw new IllegalArgumentException("Invalid bounds");
        return new Setting<>(id, title, initial, v -> Double.isFinite(v) && v >= min && v <= max);
    }
}
