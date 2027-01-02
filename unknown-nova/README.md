> **Published26.2 testing beta:** [download, verification and known limits](../BETA-26.2.md). Mod only; no stable/launcher/newer-target acceptance. Earlier no-release statements below are revision-scoped or refer to the full migration.

> **Latest request:** [OS-backed encrypted persistence and release gates](../migration/PROTECTED-STORAGE.md). The previous plaintext design is superseded. Release is requested, but unfinished target/runtime gates still block publication.

> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](../migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

# Unknown Nova — Spectre foundation

Nova uses the complete uploaded Spectre 0.9.1 implementation, preserving its **GUI structure and existing modules**. Visible branding, window/mod icons, the shared logo and default purple accent identify Nova; compatibility class/mod IDs remain `spectre`/`net.spectre` where required. This is an unaccepted migration build, **not a new release**.

Original Spectre was created by **Cody / cody-raves**. GPL-3.0-only and inherited third-party notices remain. The untouched original README is available in the recorded `Spectre-main.zip`; old Nova is preserved in `../backups/pre-spectre-9ecfb14/`.

## Current behavior and limits

- Existing Spectre ClickGUI, menus, HUD editing, profiles, building/world tools and media features remain the foundation. Imported modules are not counted as newly integrated donor features.
- Account tokens and authenticated proxies are **saved persistently** in `config/unknown-nova/{accounts,proxies}.json`. The complete sensitive records are now **encrypted with OS-vault-backed keys**, not saved as plaintext. Do not share config/vault data. Microsoft refresh-token handling is retained; pasted session access tokens can expire.
- Unsupported/corrupt credential files are preserved read-only, not silently emptied. Save failures appear in the original status surfaces. No automatic import from old Spectre directories.
- Browser/addons need no extra opt-in JVM flags; explicit disable switches remain. Lyrics Online defaults off. See [current storage/security boundaries](NOVA-SECURITY.md).
- The launcher uses the uploaded LiquidLauncher 0.8 UI with Nova integration; it is not the former custom Nova shell.

## Minecraft targets

| Target | Fabric API / Loader | Status |
|---|---|---|
| 26.2 | 0.155.2+26.2 / 0.19.3 | Current protected-storage implementation compiles (59b54a1/run52887943363). Game/GUI acceptance pending. |
| 26.3 | 0.170.0+26.3 / 0.20.1 | SDL platform type-check passes; full build fails151 errors (59b54a1/run52887943300). Not supported. |
| 26.4.1 | 0.170.1+26.4.1 / 0.20.1 | SDL platform type-check passes; full build fails321 errors (59b54a1/run52887943300). Not supported. |

Java 25 is required. No foreign-target Fabric API or browser binary substitution. Details: [ports](ports/README.md), [validation](../migration/VALIDATION.md), [migration plan](NOVA-MIGRATION.md).

## Build and synthetic checks

From the repository root, with Java 25 JDK, Gradle 9.5.1 and access to the required Maven/Fabric/Mojang repositories:

```sh
python3 -m unittest discover -s migration/tests -v
python3 unknown-nova/tools/build-target.py --target 26.2
cd unknown-nova
gradle :Spectre-26.2:securityChecks :Spectre-26.2:credentialMetadataChecks :Spectre-26.2:credentialPersistenceChecks :Spectre-26.2:atlasChecks
```

Newer candidates require Gradle 9.9.0 / Loom 1.20.2 and explicit `--experimental`; they do not fall back to 26.2 or authorize distribution. The normal target selector rejects them.

The inherited opt-in smoke tests launch disposable creative worlds and are not part of the installable mod. Uploaded `validation/` records and `SECURITY-REPORT.md` describe upstream evidence, not fresh Nova game/native/account acceptance. No newly combined six-feature batch or new signed/public release is claimed.
