package dev.unknownnova.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** Exact event types; stable dispatch order, removable subscriptions, isolated callback failures. */
public final class EventHub {
    private final Thread owner = Thread.currentThread();
    private final List<Listener<?>> listeners = new ArrayList<>();
    private int depth;
    private void check() { if (Thread.currentThread() != owner) throw new IllegalStateException("Wrong client thread"); }
    public <T> AutoCloseable listen(Class<T> type, Consumer<T> handler) {
        check();
        if (listeners.size() >= 4096) throw new IllegalStateException("Subscription limit");
        var listener = new Listener<>(Objects.requireNonNull(type), Objects.requireNonNull(handler));
        listeners.add(listener);
        return () -> { check(); listener.active = false; listeners.remove(listener); };
    }
    /** Failure types only: do not leak exception messages or arbitrary event data into logs. */
    public List<String> post(Object event) {
        check(); Objects.requireNonNull(event);
        if (depth >= 16) throw new IllegalStateException("Event recursion limit");
        depth++;
        var failures = new ArrayList<String>();
        try {
            for (var listener : List.copyOf(listeners)) {
                if (listener.active && listener.type == event.getClass()) {
                    try { listener.accept(event); }
                    catch (Exception error) { failures.add(error.getClass().getSimpleName()); }
                }
            }
        } finally { depth--; }
        return List.copyOf(failures);
    }
    private static final class Listener<T> {
        final Class<T> type;
        final Consumer<T> handler;
        boolean active = true;
        Listener(Class<T> type, Consumer<T> handler) { this.type = type; this.handler = handler; }
        void accept(Object value) { handler.accept(type.cast(value)); }
    }
}
