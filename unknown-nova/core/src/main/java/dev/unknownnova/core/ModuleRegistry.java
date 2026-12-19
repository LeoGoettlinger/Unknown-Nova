package dev.unknownnova.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;

/** Client-thread lifecycle coordinator. Always starts disabled; no silent retries or profile activation. */
public final class ModuleRegistry implements AutoCloseable {
    public enum State { DISABLED, ENABLING, ENABLED, DISABLING, FAULTED }
    public record Failure(String moduleId, String exceptionType) {}
    private static final class Entry {
        final ClientModule module;
        final ModuleDefinition definition;
        State state = State.DISABLED;
        ModuleScope scope;
        Entry(ClientModule module, ModuleDefinition definition) { this.module = module; this.definition = definition; }
    }
    private final Thread owner = Thread.currentThread();
    private final LinkedHashMap<String, Entry> entries = new LinkedHashMap<>();
    private final List<Failure> failures = new ArrayList<>();
    private boolean closed;
    private long revision;
    public long revision(){check();return revision;}
    private int callbackDepth;
    @FunctionalInterface private interface Callback { void run() throws Exception; }
    private void call(Callback callback) throws Exception { callbackDepth++; try { callback.run(); } finally { callbackDepth--; } }
    private void mutation() { check(); if (callbackDepth != 0) throw new IllegalStateException("Reentrant lifecycle mutation"); }
    private void check() { if (Thread.currentThread() != owner) throw new IllegalStateException("Wrong client thread"); }
    public void register(ClientModule module) {
        mutation(); if (closed) throw new IllegalStateException("Registry closed");
        Objects.requireNonNull(module);
        ModuleDefinition definition;
        callbackDepth++;
        try { definition = Objects.requireNonNull(module.definition()); } finally { callbackDepth--; }
        var entry = new Entry(module, definition);
        if (entries.size() >= 1024 || entries.putIfAbsent(entry.definition.id(), entry) != null)
            throw new IllegalArgumentException("Duplicate ID or registry full");
        revision++;
    }
    public List<ModuleDefinition> definitions() { check(); return entries.values().stream().map(e -> e.definition).toList(); }
    private Entry entry(String id) { var result = entries.get(id); if (result == null) throw new IllegalArgumentException("Unknown module"); return result; }
    public State state(String id) { check(); return entry(id).state; }
    public List<Failure> failures() { check(); return List.copyOf(failures); }
    public void enable(String id) {
        mutation(); if (closed) throw new IllegalStateException("Registry closed");
        var entry = entry(id);
        if (entry.state == State.ENABLED) return;
        if (entry.state != State.DISABLED) throw new IllegalStateException("Module must be disabled/reset first");
        revision++; entry.state = State.ENABLING; entry.scope = new ModuleScope();
        try { call(() -> entry.module.onEnable(entry.scope)); entry.state = State.ENABLED; }
        catch (Exception error) { stop(entry, error); }
    }
    public void disable(String id) {
        mutation(); var entry = entry(id);
        if (entry.state == State.DISABLED || entry.state == State.FAULTED) return;
        if (entry.state != State.ENABLED) throw new IllegalStateException("Lifecycle transition in progress");
        stop(entry, null);
    }
    public void resetFault(String id) {
        mutation(); var entry = entry(id);
        if (entry.state != State.FAULTED) throw new IllegalStateException("No fault to reset");
        revision++; entry.state = State.DISABLED;
    }
    private void stop(Entry entry, Exception original) {
        revision++; entry.state = State.DISABLING;
        Exception failure = original;
        try { call(entry.module::onDisable); } catch (Exception error) { if (failure == null) failure = error; }
        try { if (entry.scope != null) call(entry.scope::close); } catch (Exception error) { if (failure == null) failure = error; }
        entry.scope = null;
        entry.state = failure == null ? State.DISABLED : State.FAULTED;
        if (failure != null) {
            if (failures.size() == 128) failures.removeFirst();
            failures.add(new Failure(entry.definition.id(), failure.getClass().getSimpleName()));
        }
    }
    public void tick() {
        mutation(); if (closed) return;
        for (var entry : List.copyOf(entries.values())) if (entry.state == State.ENABLED) {
            try { call(entry.module::onTick); } catch (Exception error) { stop(entry, error); }
        }
    }
    @Override public void close() {
        mutation(); if (closed) return;
        // Mark closed first so shutdown callbacks cannot turn other modules back on.
        closed = true; revision++;
        for (var entry : entries.values().stream().toList().reversed()) if (entry.state == State.ENABLED) stop(entry, null);
    }
}
