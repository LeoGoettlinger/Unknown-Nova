> **Published26.2 testing beta:** [download, verification and known limits](BETA-26.2.md). Mod only; no stable/launcher/newer-target acceptance. Earlier no-release statements below are revision-scoped or refer to the full migration.

> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

# Unknown Nova beta release guide — 0.2.0-beta.1

**Published unsigned beta.** All three public prereleases were verified after
[successful release CI](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52803497820).
Verified release source: `a8e2e30a3300fbe493f9bfacdf60959e1a0e920b`. Subsequent documentation
commits do not change those immutable release bytes. Historical
`0.1.0-preview.1` binaries are not the current client.

## Verified publication and downloads

- [Client — Minecraft 26.2](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/client-v0.2.0-beta.1.mc26.2)
- [Client — Minecraft 26.3](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/client-v0.2.0-beta.1.mc26.3)
- [Launcher — Windows/Linux x86_64 and macOS Intel/ARM64](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/launcher-v0.2.0-beta.1)

The two client releases each contain15 assets; the launcher release contains14,
including five production installers, ARM64 verification, corresponding source,
notices and checksums. CI verified every uploaded asset's exact size/digest before
promotion; all three public tags resolve directly to the source commit above.
These are prereleases, not a stable-release or complete-module-parity certificate.
Release-embedded documentation is the immutable preparation snapshot from that
source commit; this repository guide records the subsequent publication result.

This file is the current release/navigation authority. Other Markdown documents
retain their original implementation evidence, dates, failed attempts and limits;
older “current” headings describe those recorded revisions, not today's release.
Pinned third-party `upstream/` Markdown is reference material and is not rewritten.

## Development after this published beta

The working branch removes the launcher's former read-only Inject/process-scan
workspace and its backend IPC/classifier. This is an unreleased follow-up, not a
change to the immutable beta downloads linked above. Normal client installation,
regular launch/stop and local/Microsoft profiles remain available.

## What is included

- Independent Fabric client: **54 canonical module IDs, 36 HUD cards, 372 additive
  profile keys**, 35 required mixins and an explicit maximum of 378 JAR entries.
  Registrations are **not** completed donor ports. All-module/three-donor parity
  remains incomplete; see [the module audit](unknown-nova/MODULE-PARITY-AUDIT.md).
- Exactly **Minecraft 26.2** with Fabric Loader **0.19.3** and Fabric API
  **0.155.2+26.2**, or **Minecraft 26.3** with Loader **0.20.1** and API
  **0.169.0+26.3**. Both require **Java 25**. Do not mix the two target JARs.
- Current selected Camera Comfort work: original eight controls preserved plus
  six independent default-off nausea, totem image, precipitation, blindness fog,
  darkness fog and Vanilla distance-fog controls. Gameplay/effects/weather/totem
  consumption remain unchanged. [Scope/evidence](unknown-nova/CAMERA-COMFORT-EFFECTS.md).
- Native **unsigned** launcher production packages for Linux x86_64 (`.deb`,
  `.AppImage`), Windows x86_64 (NSIS) and macOS ARM64/Intel (`.dmg`), **only if all
  four package jobs and both acceptance workflows pass**. No debug/test launcher
  is published. The production ARM64 macOS package is explicitly cross-built on
  Intel macOS using `--target aarch64-apple-darwin` when ARM runner capacity is
  unavailable. CI checks a thin ARM64 Mach-O executable and mounts the staged DMG
  read-only to require the exact same executable inside, publishing
  `ARM64-VERIFICATION.json`. The complete separate native macOS acceptance suite
  runs on Intel macOS15; this release does not claim fresh native ARM64 execution;
  cross-building is not a physical Apple Silicon production-package test.
  The compile-time preview channel opts into beta client catalogs;
  the normal stable channel remains unchanged and rejects prereleases.

## CI release procedure

1. Change `beta-release.json` to a new `x.y.z-beta.N` version; synchronize Cargo,
   Tauri, npm and lockfile versions. The client Gradle build and JAR verifier read
   that same config. The production frontend uses `npm ci` and package-lock.json;
   the unused Flatpak/Bun Yarn compatibility export may be platform-regenerated
   and is restored exactly from HEAD after build. Changes to any other tracked
   file (including actual npm/Cargo locks or source) fail staging.
   Never reuse or overwrite an existing release or tag.
2. Update the changelog and this guide, review first-party Markdown, run the bug
   checks in [the review record](BETA-REVIEW.md), and commit/push to the working
   branch. Do not create a release from a dirty checkout.
3. Dispatch `.github/workflows/preview-release.yml` on that branch. `publish=false`
   runs the complete pipeline but only uploads staged CI artifacts. An explicit
   `publish=true` authorizes public beta publication after the same gates.
   Alternatively, explicitly commit a new `.github/beta-release-request.json`
   request on `arena/3456389a-unknown-nova`: exact schema1, current beta version,
   that branch, `publish: true` and a new32-hex `request_id`. Only changes to that
   file on that branch start the push-based beta workflow; routine code/docs
   pushes do not. Preflight and publication both verify that explicit request.
   The same full acceptance/production packaging/remote draft checks still apply.
   This uses normal repository push automation, not a dispatch-token override.
4. Full client acceptance covers the source/JAR boundaries, JVM contracts, both
   native screen/world paths, distribution installer probes and both actual
   Linux launcher→world/update/isolated restart paths. Full launcher acceptance
   covers the existing three-OS native/UI/installer suite. Production installer
   packaging waits for that native suite to finish, avoiding three simultaneous
   Mac jobs exhausting hosted slots. Fresh release checks
   are deliberate: ordinary development pushes still use affected-path selection.
5. The pipeline assembles the exact production JARs from its own accepted client
   jobs, checks their embedded beta versions and targets, pins schema-2 manifests
   and Java metadata, and includes corresponding complete Git-tracked source,
   notices, installation instructions, build reports and SHA-256 sums.
6. Publication creates **three drafts** and compares every GitHub asset digest
   and size with the verified local bytes before publishing any of them. Tags:
   `client-v0.2.0-beta.1.mc26.2`, `client-v0.2.0-beta.1.mc26.3` and
   `launcher-v0.2.0-beta.1`. All are prereleases, never GitHub's stable “latest”.
   Stable `client-release.yml` and `launcher-release.yml` remain fail-closed.

Failed gates stop publication. Upload/verification failures leave private drafts
for inspection and never clobber old releases. GitHub does not provide an atomic
three-release transaction: a later publication API failure can leave only part
of the already-verified set public. Inspect the run and releases before retrying;
existing drafts/tags intentionally block an automatic retry. Do not delete or
rewrite a published beta to make a failed run appear successful.

## Installation

**Back up worlds/configs/profiles first. Use a new disposable instance for beta
testing.** Do not replace an existing live instance or point both targets at the
same game directory. Old exact profile layouts may require the reviewed explicit
upgrade; there is no silent load/activation or blanket config/save migration.

### Standalone Fabric client

1. Choose the release ending in your exact `.mc26.2` or `.mc26.3` target. Confirm
   GitHub marks it **Pre-release** and its source commit/CI run are recorded.
2. Download `unknown-nova.jar`, `fabric-api.jar` and `SHA256SUMS.txt` from that same
   release. Compare both file hashes against the list (`sha256sum` on Linux,
   `shasum -a 256` on macOS, `Get-FileHash -Algorithm SHA256` in PowerShell).
3. Install the exact Minecraft/Fabric Loader versions above with Java 25. Put
   only those two JARs in that instance's `mods` directory. Do not install both
   targets or the source JAR/tarball as a mod. Minecraft assets/binaries are not
   redistributed here; obtain Minecraft through its normal licensed channels.
4. Launch, open Nova with the rebindable **minus (`-`) key**, search for a module,
   inspect its settings and explicitly enable it. Some documented original
   settings have defaults, but modules are not silently enabled by profile import.

### Beta launcher

Use only the package for your OS/architecture from the current launcher beta.
Verify its hash first. Windows SmartScreen and macOS Gatekeeper may warn because
these builds are unsigned/unnotarized; do not disable system security globally.
If your platform policy disallows unsigned software, use a trusted local build
or wait for signed packages. No certificate or signing approval is claimed.

The launcher defaults to target 26.2. Start it with `--minecraft-target=26.3` for
the isolated 26.3 workspace; target-specific data/accounts are not silently copied.
26.3 additional modpacks/modifications remain blocked. The **preview** channel
label in the beta launcher is intentional: it denotes explicit prerelease access,
not the old preview's schema-1 client. The current installer requires schema 2.
A Minecraft Java entitlement is required for authenticated play. Local offline
profiles are unauthenticated and do not grant access to authenticated servers.
An offline start requires previously installed and verified game files/Java.

## Known limits and reporting bugs

- No complete Donut/Meteor/LiquidBounce merge or universal module acceptance.
- No physical keyboard/mouse, hardware GPU/pixel, real Microsoft-account lifecycle
  or external-server acceptance implied by hosted software-rendered tests.
- macOS/Windows installer builds do not establish actual Minecraft/world support
  on every GPU; hosted macOS game rendering has historical unresolved failures.
- Unsigned and unnotarized; no independent manifest signature or launcher
  self-update feed. Checksums detect changed bytes but are not publisher signing.
- No Sodium/Iris fog, lightmap/sky/particle/sound parity for Camera Comfort.
- [Remaining owner/platform checks](launcher/ACCEPTANCE.md) are still open. Beta
  authorization is not a declaration that stable-release gates have passed.

Report the exact beta tag, commit, Minecraft target, Java/OS/architecture, enabled
modules/settings, minimal reproduction and redacted logs. Never include tokens,
passwords, private signing keys, account identifiers or private world coordinates.
