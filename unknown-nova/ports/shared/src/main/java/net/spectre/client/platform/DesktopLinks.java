package net.spectre.client.platform;

import java.net.URI;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLMisc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Replaces removed Util.OS launch methods with SDL's real platform opener, never a shell command. */
public final class DesktopLinks {
    private static final Logger LOGGER = LoggerFactory.getLogger("Unknown Nova");
    private DesktopLinks() {}
    public static void openPath(Path path) { open(path.toAbsolutePath().normalize().toUri()); }
    public static void openUri(String uri) {
        URI parsed = URI.create(uri);
        // Current URI caller is the already-validated Microsoft device-code URL.
        if (!"https".equalsIgnoreCase(parsed.getScheme()) || parsed.getHost() == null || parsed.getUserInfo() != null)
            throw new IllegalArgumentException("External authentication link must be HTTPS");
        open(parsed);
    }
    private static void open(URI uri) {
        String encoded = uri.toASCIIString();
        Minecraft.getInstance().execute(() -> {
            if (!SDLMisc.SDL_OpenURL(encoded))
                LOGGER.warn("[Nova] Could not open the system browser/file manager; use the displayed location or sign-in code");
        });
    }
}
