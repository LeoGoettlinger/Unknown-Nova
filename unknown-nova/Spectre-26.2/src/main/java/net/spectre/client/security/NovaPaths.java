package net.spectre.client.security;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Writable state is Nova's. Asset/mod IDs remain Spectre's for source compatibility. No auto-import. */
public final class NovaPaths {
    private NovaPaths() {}
    public static Path config() { return resolve(FabricLoader.getInstance().getConfigDir(), "unknown-nova"); }
    public static Path config(String relative) { return resolve(config(), relative); }
    public static Path game(String relative) { return resolve(resolve(FabricLoader.getInstance().getGameDir(), "unknown-nova"), relative); }
    private static Path resolve(Path base, String child) {
        try { return LocalFiles.child(base, child); }
        catch (IOException failure) { throw new UncheckedIOException("Nova configuration path is not safe to use", failure); }
    }
}
