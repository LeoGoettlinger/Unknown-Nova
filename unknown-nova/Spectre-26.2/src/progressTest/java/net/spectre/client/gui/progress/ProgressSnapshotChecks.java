package net.spectre.client.gui.progress;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

final class ProgressSnapshotChecks {
    private static final ProgressSnapshotStore.Snapshot STATE = new ProgressSnapshotStore.Snapshot(List.of(
            new ProgressSnapshotStore.Timer(30, 12345), new ProgressSnapshotStore.Timer(40, 0), new ProgressSnapshotStore.Timer(359999, 359999000L)));
    static void run() throws Exception {
        Path root = Files.createTempDirectory("nova-progress-snapshot-checks-");
        try {
            Path file = root.resolve("owned/progress-timers.json");
            var store = new ProgressSnapshotStore(file);
            check(store.load().isEmpty() && !Files.exists(file.getParent()), "load missing does not create directories");
            check(store.save(STATE), "first atomic save");
            check(new ProgressSnapshotStore(file).load().orElseThrow().equals(STATE), "fresh store roundtrip");
            check(store.save(STATE) && store.load().orElseThrow().equals(STATE), "own updates remain readable");
            String valid = Files.readString(file);
            check(!valid.contains("running") && !valid.contains("started"), "no auto-resume or clock origin on disk");
            for (String invalid : new String[]{"broken", "[]", "{\"version\":1,\"timers\":[]}", "{\"version\":1,\"timers\":[{},{},{},{}]}", valid.replace("\"version\": 1", "\"version\": 2"),
                    valid.replace("\"version\": 1", "\"version\": 1, \"future\": 1"),
                    valid.replace("\"version\": 1", "\"version\": 2, \"version\": 1"),
                    valid.replace("\"remainingMillis\": 12345", "\"remainingMillis\": 12345.5"),
                    valid.replace("\"remainingMillis\": 12345", "\"remainingMillis\": \"12345\""),
                    valid.replace("\"remainingMillis\": 12345", "\"remainingMillis\": 30001"),
                    valid.replace("\"remainingMillis\": 12345", "\"remainingMillis\": -1"),
                    valid.replace("\"durationSeconds\": 30", "\"durationSeconds\": 0"),
                    valid.replace("\"durationSeconds\": 30", "\"durationSeconds\": 359999999999999999999999"),
                    valid.replace("\"durationSeconds\": 30", "\"durationSeconds\": 30, \"running\": true"),
                    valid + "{}", "[".repeat(1000) + "]".repeat(1000), "x".repeat(8193)}) {
                Files.writeString(file, invalid);
                var rejected = new ProgressSnapshotStore(file);
                check(rejected.load().isEmpty() && rejected.readOnly() && !rejected.save(STATE), "reject invalid / unsupported without overwrite");
                check(Files.readString(file).equals(invalid), "invalid data preserved byte-for-byte");
            }
            Files.write(file, new byte[]{(byte) 0xff, (byte) 0xfe});
            var badUtf8 = new ProgressSnapshotStore(file);
            check(badUtf8.load().isEmpty() && !badUtf8.save(STATE) && Files.size(file) == 2, "invalid UTF-8 preserved");
            Files.delete(file);
            var changes = new ProgressSnapshotStore(file); changes.load();
            Files.writeString(file, valid);
            check(!changes.save(STATE) && changes.readOnly() && changes.load().isEmpty(), "concurrent creation refuses cached restore/save");
            changes = new ProgressSnapshotStore(file); check(changes.load().isPresent(), "load baseline");
            Files.writeString(file, valid + " ");
            check(changes.load().isEmpty() && !changes.save(STATE) && Files.readString(file).equals(valid + " "), "concurrent edit preserved");
            changes = new ProgressSnapshotStore(file); changes.load(); Files.delete(file);
            check(!changes.save(STATE) && !Files.exists(file), "external deletion not undone");
            Path target = root.resolve("outside.json"); Files.writeString(target, valid);
            Files.createSymbolicLink(file, target);
            var linked = new ProgressSnapshotStore(file);
            check(linked.load().isEmpty() && !linked.save(STATE) && Files.readString(target).equals(valid), "file symlink preserves target");
            Path directoryLink = root.resolve("linked-directory"); Files.createSymbolicLink(directoryLink, file.getParent());
            var linkedParent = new ProgressSnapshotStore(directoryLink.resolve("new.json"));
            check(linkedParent.load().isEmpty() && !linkedParent.save(STATE) && !Files.exists(file.getParent().resolve("new.json")), "ancestor symlink refused");
            var timer = new ProgressCountdown(() -> 0L, 30); timer.start(); timer.restoreRemaining(12345);
            check(timer.remainingMillis() == 12345 && !timer.isRunning(), "restoration always paused");
            try { timer.restoreRemaining(30001); throw new AssertionError("invalid remaining accepted"); } catch (IllegalArgumentException expected) { }
            check(timer.remainingMillis() == 12345, "invalid restore leaves timer untouched");
            try { new ProgressSnapshotStore.Snapshot(List.of()); throw new AssertionError("wrong timer count accepted"); } catch (IllegalArgumentException expected) { }
            try { new ProgressSnapshotStore.Timer(1, -1); throw new AssertionError("negative snapshot accepted"); } catch (IllegalArgumentException expected) { }
        } finally {
            try (var paths = Files.walk(root)) { for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path); }
        }
        System.out.println("PASS: explicit progress snapshot roundtrip, paused restore, schema/bounds/UTF-8/size/link protection and concurrent edits");
    }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
