package net.spectre.client.gui;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.spectre.client.platform.NativeFileDialogs;

/** Same profile-picker interface and remembered folder; native SDL completion replaces TinyFD. */
final class FileDialogs {
    private static volatile boolean open;
    private static volatile Path lastFolder;
    private FileDialogs() {}
    static boolean busy() { return open; }
    static void openProfile(String title, Consumer<Path> picked) { show(false, title, null, picked); }
    static void saveProfile(String title, String name, Consumer<Path> picked) { show(true, title, name, picked); }
    private static void show(boolean save, String title, String name, Consumer<Path> picked) {
        if (open) return;
        open = true;
        Path initial;
        try {
            Path folder = lastFolder;
            if (folder == null || !Files.isDirectory(folder)) folder = defaultFolder();
            initial = name == null ? folder : folder.resolve(name);
        } catch (RuntimeException error) {
            open = false;
            return;
        }
        boolean started = NativeFileDialogs.choose(save, title, initial, "Unknown Nova profile (*.json)", "json", path -> {
            open = false;
            if (path != null) {
                if (path.getParent() != null) lastFolder = path.getParent();
                picked.accept(path);
            }
        });
        if (!started) open = false;
    }
    private static Path defaultFolder() {
        try {
            Path home = Path.of(System.getProperty("user.home", "."));
            Path downloads = home.resolve("Downloads");
            return Files.isDirectory(downloads) ? downloads : home;
        } catch (InvalidPathException error) {
            return Path.of(".").toAbsolutePath();
        }
    }
}
