package dev.unknownnova.core;

import java.util.ArrayDeque;
import java.util.Objects;

/** LIFO cleanup for subscriptions/resources, including failed or partial enable. */
public final class ModuleScope implements AutoCloseable {
    private final Thread owner = Thread.currentThread();
    private final ArrayDeque<AutoCloseable> resources = new ArrayDeque<>();
    private boolean closed;
    public <T extends AutoCloseable> T own(T resource) {
        check();
        Objects.requireNonNull(resource);
        if (closed) throw new IllegalStateException("Scope already closed");
        if (resources.size() >= 4096) throw new IllegalStateException("Resource limit");
        resources.push(resource);
        return resource;
    }
    private void check() { if (Thread.currentThread() != owner) throw new IllegalStateException("Wrong client thread"); }
    @Override public void close() throws Exception {
        check();
        if (closed) return;
        closed = true;
        Exception failure = null;
        while (!resources.isEmpty()) {
            try { resources.pop().close(); }
            catch (Exception error) { if (failure == null) failure = error; else if (failure != error) failure.addSuppressed(error); }
        }
        if (failure != null) throw failure;
    }
}
