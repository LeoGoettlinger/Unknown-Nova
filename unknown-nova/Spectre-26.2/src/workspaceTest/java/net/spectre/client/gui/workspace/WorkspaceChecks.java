package net.spectre.client.gui.workspace;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Executable checks without a Minecraft window, world, server or ImGui native context. */
public final class WorkspaceChecks {
    private static int checks;

    public static void main(String[] args) throws Exception {
        MascotChecks.run();
        search();
        layout();
        state();
        System.out.println("Workspace checks passed: " + checks + " assertions (no game/runtime UI test).");
    }

    private static void search() {
        var air = new ModuleSearch.Document("air-jump", "Air Jump", "Jump in mid-air", "MOVEMENT", "Movement", List.of("Maintain Level", "mode"));
        var afk = new ModuleSearch.Document("anti-afk", "Anti AFK", "Periodically jumps", "MISC", "Misc", List.of("Interval (seconds)"));
        var media = new ModuleSearch.Document("media-hud", "Média HUD", null, "CLIENT", "Unknown Nova", List.of("Lyrics Online"));
        ModuleSearch index = new ModuleSearch(List.of(air, afk, media));
        equal(index.search(null), List.of("air-jump", "anti-afk", "media-hud"), "null query preserves registry order");
        equal(index.search("  "), index.search(""), "blank query includes all");
        equal(index.search("AIRJUMP"), List.of("air-jump"), "compact module name");
        equal(index.search("air_jump"), List.of("air-jump"), "separator normalization");
        equal(index.search("maintain level movement"), List.of("air-jump"), "AND terms across metadata fields");
        equal(index.search("seconds"), List.of("anti-afk"), "setting label");
        equal(index.search("lyrics-online"), List.of("media-hud"), "setting-ID style query");
        equal(index.search("media"), List.of("media-hud"), "accent folding");
        equal(index.search("air lyrics"), List.of(), "all search terms required");
        equal(index.search("synthetic-private-setting-value"), List.of(), "values are not provided to the index");
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            equal(index.search("MAINTAIN"), List.of("air-jump"), "locale-independent case folding");
        } finally { Locale.setDefault(previous); }
        expect(IllegalArgumentException.class, () -> new ModuleSearch(List.of(air, air)), "duplicate search IDs fail early");
        equal(new ModuleSearch(List.of()).search(""), List.of(), "empty registry");
        equal(new ModuleSearch(List.of(air)).search("media"), List.of(), "new registry index has no stale addon");
    }

    private static void layout() {
        check(!WorkspaceLayout.usable(639, 480), "undersized width uses notice");
        check(!WorkspaceLayout.usable(800, 399), "undersized height uses notice");
        check(!WorkspaceLayout.usable(Float.NaN, 480), "invalid viewport rejected");
        expect(IllegalArgumentException.class, () -> WorkspaceLayout.fit(0, 0, 1), "no negative geometry");
        check(WorkspaceLayout.fit(854, 480, 1).compact(), "small window has separate editor page");
        check(!WorkspaceLayout.fit(1920, 1080, 1).compact(), "desktop window has side-by-side editor");
        for (int width = 640; width <= 3840; width += 97) {
            for (int height = 400; height <= 2160; height += 73) {
                for (float scale : new float[]{0.75F, 1, 1.5F, 2, Float.NaN, -1}) {
                    WorkspaceLayout fit = WorkspaceLayout.fit(width, height, scale);
                    check(fit.x() >= 0 && fit.y() >= 0, "frame origin inside viewport");
                    check(fit.x() + fit.width() <= width + .01F && fit.y() + fit.height() <= height + .01F, "frame inside viewport");
                    check(fit.bodyWidth() > 250 && fit.detailsWidth() > 250 && fit.railWidth() > 80, "positive usable pane widths");
                    check(fit.contentHeight() > 192, "positive grid scroll area");
                    check(fit.bodyX() + fit.bodyWidth() <= fit.x() + fit.width(), "library within frame");
                    check(fit.detailsX() + fit.detailsWidth() <= fit.x() + fit.width(), "editor within frame");
                    if (!fit.compact()) check(fit.bodyX() + fit.bodyWidth() < fit.detailsX(), "columns do not overlap");
                }
            }
        }
        equal(WorkspaceLayout.displayed("selected", "other-hover", "previous"), "selected", "hover never replaces pinned editor");
        equal(WorkspaceLayout.displayed(null, "hover", "previous"), "hover", "preview follows hover without selection");
        equal(WorkspaceLayout.displayed(null, null, "previous"), "previous", "preview survives movement into details pane");
        equal(WorkspaceLayout.displayed(null, null, null), null, "empty preview");
    }

    private static void state() throws Exception {
        Path directory = Files.createTempDirectory("nova-workspace-checks-");
        try {
            Path file = directory.resolve("config/unknown-nova/workspace.json");
            var state = new WorkspaceStateStore.State("MODULES", "MOVEMENT", "air-jump", "maintain level", true, true,
                List.of("air-jump", "anti-afk", "air-jump", "missing-addon"));
            var store = new WorkspaceStateStore(file);
            equal(store.load(), WorkspaceStateStore.State.DEFAULT, "fresh state defaults");
            check(!Files.exists(file.getParent()), "loading creates no directories");
            check(store.save(state), "first save");
            check(Files.isRegularFile(file), "preferences written to own file");
            equal(new WorkspaceStateStore(file).load(), state, "round-trip, deduplication and missing-addon IDs");
            check(store.save(state), "unchanged state may be saved again");
            check(!Files.exists(file.resolveSibling("modules.json")), "UI store never creates module configuration");
            String current = Files.readString(file);
            Files.writeString(file, current.replace("\"version\": 1,", "\"version\": 1, \"futureProperty\": {\"retained\": true},"));
            var preserving = new WorkspaceStateStore(file);
            preserving.load();
            check(preserving.save(WorkspaceStateStore.State.DEFAULT), "save supported format with unknown fields");
            check(Files.readString(file).contains("futureProperty"), "unknown metadata retained");
            String[] invalid = {"[]", "null", "{broken", "{\"version\":2}", "{\"version\":\"1\"}", "{\"version\":true}",
                "{\"version\":1,\"enabledOnly\":\"true\"}", "{\"version\":1,\"tab\":\"INVALID\"}",
                "{\"version\":1,\"favorites\":[\"../escape\"]}", "{\"version\":1,\"favorites\":{}}",
                "{\"version\":1,\"category\":\"bad category\"}", "{\"version\":1,\"query\":false}"};
            for (String text : invalid) {
                Files.writeString(file, text);
                var invalidStore = new WorkspaceStateStore(file);
                equal(invalidStore.load(), WorkspaceStateStore.State.DEFAULT, "bad preferences use safe default");
                check(invalidStore.readOnly(), "bad or future state is read-only");
                check(!invalidStore.save(state), "invalid file never overwritten");
                equal(Files.readString(file), text, "original invalid bytes preserved");
            }
            Files.writeString(file, "x".repeat(65537));
            var oversized = new WorkspaceStateStore(file);
            oversized.load();
            check(oversized.readOnly(), "bounded read rejects oversized file");
            Files.write(file, new byte[]{(byte) 0xff, (byte) 0xfe});
            var badEncoding = new WorkspaceStateStore(file);
            badEncoding.load();
            check(badEncoding.readOnly(), "invalid UTF-8 is not silently replaced");
            Files.delete(file);
            var changed = new WorkspaceStateStore(file);
            changed.load();
            Files.writeString(file, "external editor contents");
            check(!changed.save(state), "new file appearing after load is preserved");
            equal(Files.readString(file), "external editor contents", "external edits survive");
            Files.delete(file);
            var afterLoad = new WorkspaceStateStore(file);
            check(afterLoad.save(state), "prepare external edit fixture");
            Files.writeString(file, "external edit after saved state");
            check(!afterLoad.save(WorkspaceStateStore.State.DEFAULT), "existing changed file preserved");
            check(afterLoad.readOnly(), "external change locks current store");
            Files.delete(file);
            Path original = directory.resolve("keep.json");
            Files.writeString(original, "keep");
            Files.createSymbolicLink(file, original);
            var linked = new WorkspaceStateStore(file);
            linked.load();
            check(linked.readOnly() && !linked.save(state), "linked target refused");
            equal(Files.readString(original), "keep", "symlink referent untouched");
            Files.delete(file);
            Files.createDirectory(file);
            var folder = new WorkspaceStateStore(file);
            folder.load();
            check(folder.readOnly() && !folder.save(state), "directory is never replaced by a config file");
            check(Files.isDirectory(file), "directory preserved");
            expect(IllegalArgumentException.class, () -> new WorkspaceStateStore.State("MODULES", null, null, "x".repeat(129), false, false, List.of()), "bounded query");
            expect(IllegalArgumentException.class, () -> new WorkspaceStateStore.State("MODULES", null, "bad/id", "", false, false, List.of()), "bounded ID grammar");
            List<String> tooMany = new ArrayList<>();
            for (int i = 0; i < 513; i++) tooMany.add("module-" + i);
            expect(IllegalArgumentException.class, () -> new WorkspaceStateStore.State("MODULES", null, null, "", false, false, tooMany), "favorite count limit");
            try (var files = Files.list(file.getParent())) {
                check(files.noneMatch(path -> path.getFileName().toString().startsWith(".workspace-")), "no staging files leaked");
            }
        } finally {
            try (var files = Files.walk(directory)) {
                for (Path path : files.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }

    private static void equal(Object actual, Object expected, String message) {
        check(java.util.Objects.equals(actual, expected), message + " (actual=" + actual + ", expected=" + expected + ")");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static void expect(Class<? extends Throwable> type, Throwing work, String message) {
        try { work.run(); } catch (Throwable error) {
            check(type.isInstance(error), message + ": wrong error " + error);
            return;
        }
        throw new AssertionError(message + ": expected exception");
    }

    private interface Throwing { void run() throws Exception; }
}
