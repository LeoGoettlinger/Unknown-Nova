package net.spectre.client.config;

import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Unknown Nova owns these directories; legacy Spectre data is never modified on startup. */
public final class NovaPaths {
    public static final String MOD_ID = "unknown-nova";

    private NovaPaths() {}

    public static Path config() {
        return FabricLoader.getInstance().getConfigDir().resolve(MOD_ID);
    }

    public static Path schematics() {
        return FabricLoader.getInstance().getGameDir().resolve(MOD_ID).resolve("schematics");
    }
}
