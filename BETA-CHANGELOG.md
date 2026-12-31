> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

# Unknown Nova 0.2.0-beta.1

**Unsigned beta; incomplete migration; not a stable-release certification.**
Published as three public prereleases by [verified CI](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52803497820),
from source `a8e2e30a3300fbe493f9bfacdf60959e1a0e920b`. Download links and
installation limits are in [the current beta guide](BETA-RELEASE.md).
The release-embedded copy of these notes remains the original preparation snapshot.

## Unreleased launcher follow-up (not in the beta assets above)

- Removed the Inject navigation/page, process cards, selection state and scanner
  action rather than hiding or renaming them.
- Removed the backend scanner command/core classifier and unused direct launcher
  dependency; retained Minecraft memory/architecture support.
- Replaced scanner-success smoke assertions with unknown-command rejection and
  added navigation/normal-launch regressions. No new release is requested here.

## Client

- Independent Nova client for exact Minecraft 26.2 and 26.3 targets, Java 25.
- 54 canonical module identities and 36 HUD cards; no duplicate module/renderer
  added for overlapping donor features. 372 additive profile settings/keys.
- Expanded existing Auto Tool, Sprint, Replenish, Totem, Zoom, Respawn, Time
  Changer, Freecam, Entity ESP, HUD Privacy and Camera Comfort implementations.
  Each remains bounded by its individual provenance/feature-parity report.
- Latest Camera Comfort expansion adds six independent default-off render-only
  switches: nausea HUD/positive camera warp, totem activation image,
  precipitation, blindness fog, darkness fog and Vanilla distance fog. Existing
  controls/defaults remain. No gameplay effects/weather/consumption edits.
- Exact required target-specific totem presentation hook: GameRenderer on 26.2,
  LocalPlayer on 26.3. Required hooks are not weakened to optional injections.

## Release and documentation fixes

- CI-only, explicitly authorized beta publication by dispatch or version-bound
  release-request commit on the fixed branch; stable channels stay blocked.
- Synchronized client/launcher/UI beta versions and version-aware JAR lookup;
  removed the obsolete hard-coded `0.2.0-port.9` artifact filename.
- Separate target release manifests prevent 26.2/26.3 asset-name collisions.
- Accepted production JARs are reused, never smoke/test companion JARs.
- Explicit Intel-macOS→ARM64 production cross-build with thin Mach-O validation,
  read-only inspection of the actual staged DMG and source/DMG-bound architecture
  evidence. Separate native macOS acceptance remains required.
- Explicit GPL license acceptance when mounting the ARM64 DMG, matching the
  existing installer smoke test; bounded mount/unmount timeouts prevent a hang.
- Bounded bundle-only retry for macOS temporary DMG eject-busy errors. Cleanup
  targets only the current Tauri build directory’s private temporary image;
  compilation, unrelated errors and final packaging failures still fail CI.
- All-platform production installer build gate, complete corresponding source,
  notices, checksums and exact remote asset size/digest verification before
  draft promotion. No overwrite/reuse of historical releases or tags.
- Restored only the unused platform-regenerated Yarn compatibility export after
  npm builds; actual npm/Cargo locks and source remain guarded against mutation.
- First-party Markdown navigation distinguishes current beta guidance from
  historical evidence and previously stale “current” headings. Donor references
  and historical failed/skipped runs remain preserved.

## Important known limitations

Full module migration and full three-client parity are **not complete**. The
launcher is unsigned/unnotarized and automatic self-updates remain unavailable.
Physical input, hardware GPU/pixels, real account lifecycle, remote multiplayer,
Sodium/Iris integrations and universal Windows/macOS Minecraft compatibility are
not certified. Hosted native/debug integration is not physical release acceptance.
Use backed-up disposable instances; do not silently migrate old profiles/saves.

See `INSTALLATION.md` in release assets or [the current beta guide](BETA-RELEASE.md)
for exact requirements, installation, pipeline behavior and reporting bugs.
