package net.spectre.client.security;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.concurrent.Flow;

/** CPU/JDK tests with disposable synthetic files only; no login, game, browser or real user state. */
public final class SecurityChecks {
    private static int checks;
    private static void check(boolean result) { checks++; if (!result) throw new AssertionError("Check " + checks); }
    @FunctionalInterface interface Action { void run() throws Exception; }
    private static void rejects(Action action) throws Exception {
        try { action.run(); } catch (IOException | IllegalArgumentException expected) { checks++; return; }
        throw new AssertionError("Unsafe input was accepted");
    }
    public static void main(String[] args) throws Exception {
        check(PrivacyPolicy.persistAccount("CRACKED", ""));
        check(PrivacyPolicy.persistAccount("SESSION", "fixture-token-not-a-real-credential"));
        check(!PrivacyPolicy.persistAccount("MICROSOFT", ""));
        check(!PrivacyPolicy.persistAccount("CRACKED", "fixture-secret"));
        check(!PrivacyPolicy.persistAccount("UNKNOWN", ""));
        check(PrivacyPolicy.persistProxy(null, ""));
        check(PrivacyPolicy.persistProxy("fixture-user", ""));
        check(PrivacyPolicy.persistProxy("", "fixture-password"));
        check(PrivacyPolicy.allowAddons()); check(PrivacyPolicy.allowBrowser());
        System.setProperty("unknownnova.disableAddons", "true");
        System.setProperty("unknownnova.disableBrowser", "true");
        check(!PrivacyPolicy.allowAddons()); check(!PrivacyPolicy.allowBrowser());
        System.clearProperty("unknownnova.disableAddons"); System.clearProperty("unknownnova.disableBrowser");
        for (String bad : List.of("http://login.live.com/oauth20_token.srf", "https://login.live.com.evil.invalid/oauth20_token.srf",
            "https://user@login.live.com/oauth20_token.srf", "https://login.live.com:443/oauth20_token.srf",
            "https://login.live.com/oauth20_token.srf?fixture", "https://api.minecraftservices.com/not-a-login", "file:///fixture"))
            rejects(() -> AuthEndpoints.request(bad));
        check(AuthEndpoints.request("https://api.minecraftservices.com/minecraft/profile").getScheme().equals("https"));
        check(AuthEndpoints.devicePage("https://www.microsoft.com/link").endsWith("/link"));
        rejects(() -> AuthEndpoints.devicePage("https://www.microsoft.com/link?redirect=https://evil.invalid"));
        rejects(() -> AuthEndpoints.devicePage("https://evil.invalid/link"));
        check(AuthEndpoints.userCode("ABCD-EFGH").equals("ABCD-EFGH"));
        rejects(() -> AuthEndpoints.userCode("ABCD&fixture=1"));
        check(AuthEndpoints.boundedSeconds("5", 1, 60) == 5);
        rejects(() -> AuthEndpoints.boundedSeconds("0", 1, 60));
        rejects(() -> AuthEndpoints.boundedSeconds("9999999999999999999", 1, 60));
        GameTargetPolicy.requireMatching("26.2", "26.2", "0.155.2+26.2"); checks++;
        GameTargetPolicy.requireMatching("26.3", "26.3", "0.170.0+26.3"); checks++;
        GameTargetPolicy.requireMatching("26.4.1", "26.4.1", "0.170.1+26.4.1"); checks++;
        rejects(() -> GameTargetPolicy.requireMatching("26.3", "26.3", "0.170.0+26.4.1"));
        rejects(() -> GameTargetPolicy.requireMatching("26.4.1", "26.4.1", "0.169.4+26.4"));
        rejects(() -> GameTargetPolicy.requireMatching("26.3", "26.4.1", "0.170.0+26.3"));
        rejects(() -> GameTargetPolicy.requireMatching("26.2", "26.2", null));
        rejects(() -> GameTargetPolicy.requireMatching("26.4", "26.4", "0.170.0+26.4"));
        Path root = Files.createTempDirectory("nova-security-fixture-").toRealPath();
        try {
            Path base = LocalFiles.directory(root.resolve("unknown-nova"));
            Path file = LocalFiles.child(base, "accounts.json");
            LocalFiles.write(file, "{\"version\":2,\"accounts\":[]}");
            check(LocalFiles.read(file).contains("\"version\":2"));
            rejects(() -> LocalFiles.child(base, "../spectre/accounts.json"));
            rejects(() -> LocalFiles.child(base, root.toString()));
            rejects(() -> LocalFiles.write(file, "x".repeat(LocalFiles.MAX_BYTES + 1)));
            check(LocalFiles.read(file).contains("accounts")); // oversized writes preserve prior state
            Path large = base.resolve("large.json"); Files.writeString(large, "x".repeat(LocalFiles.MAX_BYTES + 1));
            rejects(() -> LocalFiles.read(large));
            if (Files.getFileStore(base).supportsFileAttributeView("posix")) {
                check(Files.getPosixFilePermissions(file).equals(PosixFilePermissions.fromString("rw-------")));
                check(Files.getPosixFilePermissions(base).equals(PosixFilePermissions.fromString("rwx------")));
            }
            Path outside = root.resolve("outside"); Files.createDirectory(outside);
            Files.writeString(outside.resolve("sentinel"), "unchanged");
            try {
                Path link = base.resolve("link"); Files.createSymbolicLink(link, outside);
                rejects(() -> LocalFiles.child(base, "link/sentinel"));
                rejects(() -> LocalFiles.directory(link));
                rejects(() -> LocalFiles.write(link.resolve("sentinel"), "must-not-write"));
                Path fileLink = base.resolve("file-link"); Files.createSymbolicLink(fileLink, outside.resolve("sentinel"));
                rejects(() -> LocalFiles.read(fileLink));
                rejects(() -> LocalFiles.write(fileLink, "must-not-write"));
                check(Files.readString(outside.resolve("sentinel")).equals("unchanged"));
            } catch (UnsupportedOperationException | java.nio.file.FileSystemException unavailable) {
                // Linux CI must support symlinks; do not silently skip the acceptance cases there.
                if (!System.getProperty("os.name").startsWith("Windows")) throw unavailable;
                System.out.println("Symlink fixture unavailable on this Windows account; Linux CI remains required.");
            }
            try (var entries = Files.list(base)) { check(entries.noneMatch(p -> p.getFileName().toString().endsWith(".tmp"))); }
        } finally {
            try (var paths = Files.walk(root)) {
                for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
        class Subscription implements Flow.Subscription {
            boolean cancelled; int requests;
            public void request(long amount) { requests++; }
            public void cancel() { cancelled = true; }
        }
        var good = new LimitedBody(4); var sub = new Subscription(); good.onSubscribe(sub);
        good.onNext(List.of(ByteBuffer.wrap(new byte[]{1,2}), ByteBuffer.wrap(new byte[]{3,4}))); good.onComplete();
        check(good.getBody().toCompletableFuture().join().length == 4 && !sub.cancelled && sub.requests == 2);
        var tooLarge = new LimitedBody(3); var limit = new Subscription(); tooLarge.onSubscribe(limit);
        tooLarge.onNext(List.of(ByteBuffer.wrap(new byte[]{1,2,3,4})));
        check(limit.cancelled && tooLarge.getBody().toCompletableFuture().isCompletedExceptionally());
        tooLarge.onComplete(); check(tooLarge.getBody().toCompletableFuture().isCompletedExceptionally());
        var split = new LimitedBody(3); var splitSub = new Subscription(); split.onSubscribe(splitSub);
        split.onNext(List.of(ByteBuffer.wrap(new byte[]{1,2}))); split.onNext(List.of(ByteBuffer.wrap(new byte[]{3,4})));
        check(splitSub.cancelled && split.getBody().toCompletableFuture().isCompletedExceptionally());
        System.out.println("NOVA_SECURITY_CPU_CHECKS=" + checks + " PASS (not account/game acceptance)");
    }
}
