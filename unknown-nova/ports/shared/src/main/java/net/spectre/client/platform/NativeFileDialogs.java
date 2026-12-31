package net.spectre.client.platform;

import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.nio.file.Files;
import java.io.File;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import static org.lwjgl.sdl.SDLDialog.*;
import static org.lwjgl.sdl.SDLProperties.*;

/** SDL native dialogs are launched on the main thread, never in a TinyFD worker.
 * SDL may invoke completion on any thread. Copy the borrowed UTF-8 result there;
 * invoke UI consumers on Minecraft's thread. Filters stay allocated until completion.
 */
public final class NativeFileDialogs {
    private static final Logger LOGGER = LoggerFactory.getLogger("Unknown Nova");
    private static final AtomicLong NEXT = new AtomicLong();
    private static final AtomicReference<Request> ACTIVE = new AtomicReference<>();
    // One process-lifetime trampoline, not one leaked closure per dialog. It must not be
    // freed from its own native callback, or while an asynchronous OS dialog can call it.
    private static final SDL_DialogFileCallback CALLBACK = SDL_DialogFileCallback.create((id, files, filter) -> {
        Request request = ACTIVE.get();
        if (request == null || request.id != id) return;
        Path chosen = null;
        boolean failed = files == 0;
        try {
            if (files != 0) {
                long first = MemoryUtil.memGetAddress(files);
                if (first != 0) chosen = Path.of(MemoryUtil.memUTF8(first)).toAbsolutePath().normalize();
            }
        } catch (RuntimeException error) {
            failed = true;
        } finally {
            finish(request, chosen, failed);
        }
        // SDL owns files and its strings. Never free them; they expire on callback return.
    });

    private NativeFileDialogs() {}
    /** false means another dialog is already open; the caller must clear its local busy flag. */
    public static boolean choose(boolean save, String title, Path initial, String description,
                                 String extensions, Consumer<Path> completed) {
        Request request = new Request(NEXT.incrementAndGet(), completed);
        if (!ACTIVE.compareAndSet(null, request)) return false;
        try {
            Minecraft.getInstance().execute(() -> launch(request, save, title, initial, description, extensions));
        } catch (RuntimeException | LinkageError error) {
            finish(request, null, true);
        }
        return true;
    }
    private static void launch(Request request, boolean save, String title, Path initial,
                               String description, String extensions) {
        try {
            request.properties = SDL_CreateProperties();
            if (request.properties == 0) throw new IllegalStateException("SDL properties unavailable");
            require(SDL_SetPointerProperty(request.properties, SDL_PROP_FILE_DIALOG_WINDOW_POINTER,
                Minecraft.getInstance().getWindow().handle()));
            require(SDL_SetStringProperty(request.properties, SDL_PROP_FILE_DIALOG_TITLE_STRING, title));
            if (initial != null) require(SDL_SetStringProperty(request.properties, SDL_PROP_FILE_DIALOG_LOCATION_STRING,
                initial.toAbsolutePath() + (Files.isDirectory(initial) ? File.separator : "")));
            if (extensions != null) {
                if (!extensions.matches("[A-Za-z0-9._-]+(?:;[A-Za-z0-9._-]+)*|\\*"))
                    throw new IllegalArgumentException("Invalid SDL file-extension filter");
                request.name = MemoryUtil.memUTF8(description);
                request.pattern = MemoryUtil.memUTF8(extensions);
                request.filters = SDL_DialogFileFilter.calloc(1);
                request.filters.name(request.name).pattern(request.pattern);
                require(SDL_SetPointerProperty(request.properties, SDL_PROP_FILE_DIALOG_FILTERS_POINTER, request.filters.address()));
                require(SDL_SetNumberProperty(request.properties, SDL_PROP_FILE_DIALOG_NFILTERS_NUMBER, 1));
            }
            SDL_ShowFileDialogWithProperties(save ? SDL_FILEDIALOG_SAVEFILE : SDL_FILEDIALOG_OPENFILE,
                CALLBACK, request.id, request.properties);
        } catch (RuntimeException | LinkageError error) {
            finish(request, null, true);
        }
    }
    private static void require(boolean success) {
        if (!success) throw new IllegalStateException("SDL file dialog property rejected");
    }
    private static void finish(Request request, Path chosen, boolean failed) {
        if (!ACTIVE.compareAndSet(request, null)) return;
        request.close();
        if (failed) LOGGER.warn("[Nova] Native file dialog failed; no file was selected");
        // Both cancellation and native failure complete the caller so it can clear its busy state.
        try {
            Minecraft.getInstance().execute(() -> {
                try { request.completed.accept(chosen); }
                catch (RuntimeException error) { LOGGER.warn("[Nova] File dialog result could not be applied"); }
            });
        } catch (RuntimeException error) {
            LOGGER.warn("[Nova] File dialog completed after the client stopped accepting work");
        }
    }
    private static final class Request {
        final long id;
        final Consumer<Path> completed;
        int properties;
        SDL_DialogFileFilter.Buffer filters;
        ByteBuffer name, pattern;
        Request(long id, Consumer<Path> completed) { this.id = id; this.completed = completed; }
        void close() {
            if (properties != 0) SDL_DestroyProperties(properties);
            if (filters != null) filters.free();
            MemoryUtil.memFree(name);
            MemoryUtil.memFree(pattern);
        }
    }
}
