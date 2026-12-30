# Nova security changes on the actual Spectre foundation

This document describes active source changes, not a malware-free certification or release authorization. The uploaded `SECURITY-REPORT.md` remains an unchanged historical upstream review of a different release artifact.

## Credential storage — deliberately session-only online identities

- Online Microsoft/session accounts remain usable in memory during the process, but their access/refresh tokens are **never serialized** by the Nova account-list codec. Restart requires signing in again. Offline names can be persisted.
- Authenticated proxies (any username or password) remain usable in memory but the entire authenticated proxy entry is excluded from disk. Proxies without credentials may be persisted. Re-enter/import authenticated proxies each session.
- Existing account/proxy panels show these limits using their original status surfaces. No replacement GUI.
- No custom encryption, key beside the file, plaintext fallback or claim of a persistent ingame OS vault. The launcher's existing OS-keyring service is separate.
- Account/proxy metadata format2 accepts only secret-free records. Unknown/old formats and malformed metadata are preserved read-only, not renamed to a public backup or silently migrated. Nova never imports Spectre account/proxy files automatically.

## Writable state and local IO

Nova state uses `config/unknown-nova`, schematics use `unknown-nova/schematics` under the game directory. Original Spectre asset/mod/addon IDs remain intact for compatibility; they are not writable-state locations. No existing Spectre files are read, erased or moved by migration.

Credential-list IO is bounded to1MiB, rejects symlink paths/non-files and traversal, uses unpredictable same-directory temporary files and atomic replacement, and creates owner-only POSIX files/directories where supported. Unsupported atomic writes fail without a non-atomic fallback. On Windows, new files inherit the user's directory ACL; cross-user ACL acceptance has not been tested. These checks are **not a sandbox against another mod or process running as the same user** and do not claim to eliminate all filesystem race conditions.

Previously saved plaintext secrets in an old Spectre directory are not magically removed or revoked. Handle them privately and revoke exposed credentials through the account/proxy provider. Do not upload old config folders/logs. No real user credential files were inspected during development.

## Network/native/addon defaults

- Lyrics Online defaults off in both the module setting and underlying service, so track/artist data is not sent automatically. Explicitly enabling it contacts the existing lyrics service.
- Spectre addon entrypoints default off. A trusted-user opt-in `-Dunknownnova.allowAddons=true` enables them. Other installed Fabric mods can still execute their own entrypoints: this is not a mod sandbox or addon safety certificate.
- Embedded browser/native runtime initialization defaults off. `-Dunknownnova.allowBrowser=true` explicitly opts in to browser-native downloads and third-party media sites. This flag is not browser/runtime validation.
- MCEF is now compiled from pinned, licensed upstream source for each exact Minecraft target, rather than mixing foreign-target binary JARs. The source adaptation removes upstream disabled-web-security/autoplay/DRM switches, gates its own API/prelaunch on browser opt-in, and isolates its data root under Nova. Native runtime authenticity, executable loading and browser navigation/cookie behavior still need independent acceptance; browser stays off by default.
- Authentication requests use an exact HTTPS host/path allowlist, no redirects, a bounded HTTP body subscriber and request timeouts. Verification-page URLs/user codes/timing bounds are validated before opening the browser. Free-form server error text and credential-record `toString()` output are not exposed as credentials in status/logging.

## Version boundary

Startup checks the actual loaded Minecraft and Fabric API metadata against the built-for target. An API JAR for26.4/26.4.1 is not accepted for26.3 simply because its numeric API version is higher. This guard does not make an unported Minecraft version supported.

## Tests and remaining acceptance

Pure JDK CPU regressions cover policy decisions, synthetic private file IO, symlink/traversal/oversize rejection, HTTP body bounding, authentication destinations/device parameters and target mismatch rejection. A separate production-codec/Gson test verifies that synthetic account/proxy secrets cannot reach serializable records or the real metadata writer. No real login, credentials, network endpoints, browser or worlds are used by these tests.

Fresh hosted validation on0b68f87/run52863270897 passed the full26.2 build,53 JVM security cases,10 production-codec/serialization checks and Atlas CPU tests.17 source/provenance/wiring tests passed. The real26.3/26.4.1 source compile attempts in52863270738 failed and remain unaccepted. Real account/session/proxy interaction, native browser integrity, mixin/game/GUI behavior and Windows file ACL acceptance remain separate. No release or signing authorization.
