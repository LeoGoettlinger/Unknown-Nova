package dev.unknownnova.core;

/** Implementations run on the owning client thread. They are trusted code, not sandboxed. */
public interface ClientModule {
    ModuleDefinition definition();
    default void onEnable(ModuleScope scope) throws Exception {}
    default void onTick() throws Exception {}
    default void onDisable() throws Exception {}
}
