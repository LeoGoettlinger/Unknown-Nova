package net.spectre.client.gui;

import java.io.IOException;
import java.nio.ByteBuffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.lwjgl.sdl.SDL_Surface;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import static org.lwjgl.sdl.SDLPixels.SDL_PIXELFORMAT_RGBA32;
import static org.lwjgl.sdl.SDLSurface.SDL_CreateSurfaceFrom;
import static org.lwjgl.sdl.SDLSurface.SDL_DestroySurface;
import static org.lwjgl.sdl.SDLVideo.SDL_SetWindowIcon;

/** SDL-window implementation for 26.3/26.4.1. Never pass an SDL handle to GLFW. */
@Environment(EnvType.CLIENT)
public final class WindowIcon {
    private static final Logger LOGGER = LoggerFactory.getLogger("Unknown Nova");
    private WindowIcon() {}

    public static void apply(long window) {
        if (window == 0) return;
        try (var stream = WindowIcon.class.getResourceAsStream("/assets/unknownnova/icons/icon_128.png")) {
            if (stream == null) return;
            byte[] bytes = stream.readAllBytes();
            ByteBuffer encoded = MemoryUtil.memAlloc(bytes.length);
            try (MemoryStack stack = MemoryStack.stackPush()) {
                encoded.put(bytes).flip();
                var width = stack.mallocInt(1);
                var height = stack.mallocInt(1);
                var channels = stack.mallocInt(1);
                ByteBuffer pixels = STBImage.stbi_load_from_memory(encoded, width, height, channels, 4);
                if (pixels == null) {
                    LOGGER.warn("[Nova] Could not decode window icon");
                    return;
                }
                try {
                    SDL_Surface surface = SDL_CreateSurfaceFrom(width.get(0), height.get(0), SDL_PIXELFORMAT_RGBA32,
                        pixels, Math.multiplyExact(width.get(0), 4));
                    if (surface == null) {
                        LOGGER.warn("[Nova] Could not create SDL icon surface");
                        return;
                    }
                    try {
                        if (!SDL_SetWindowIcon(window, surface)) LOGGER.debug("[Nova] Window system did not accept icon");
                    } finally { SDL_DestroySurface(surface); }
                } finally { STBImage.stbi_image_free(pixels); }
            } finally { MemoryUtil.memFree(encoded); }
        } catch (IOException | RuntimeException failure) {
            LOGGER.warn("[Nova] Could not set SDL window icon", failure);
        }
    }
}
