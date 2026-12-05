# Explicit local Progress HUD timer snapshots

Status: [CI 47571864244 passed](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47571864244), exact code `58bec076a4160527b7af224ccbcffc9093346000`. All four jobs successful: 80 Python checks, Java 25 build including file/clock/layout checks and packaging, network-isolated development and unchanged production-JAR scenarios. Java/game execution was in CI, not local. This extends the earlier runtime-only timer adaptation, not the full Donut persistence/editor implementation.

## Use and semantics

Right Shift → Donut → Progress HUD:

- **Save timer snapshot (local)** captures each timer's configured duration and currently remaining milliseconds to `config/unknown-nova/progress-timers.json`. Saving does not pause running timers. This is a serial capture of three independent clocks, not a single shared nanosecond timestamp.
- **Restore timer snapshot (paused)** validates the complete snapshot before changing anything, restores the three durations and remaining values and leaves **all timers paused**. It does not enable the module, start a timer or replace position/counter settings. Use each timer's Start action to resume deliberately.
- Both actions are available while the module is disabled. Starting a timer is still permitted only when enabled in a local player/world context.
- No automatic file creation/load/save on module construction, enabling/disabling, shutdown, profile load, or application startup. Durations/counters/placement still follow ordinary module configuration persistence; the snapshot is independent. A snapshot deliberately restored after selecting another profile replaces that profile's three durations in memory (and ordinary module autosave may subsequently persist those duration settings).
- After application restart timers initially have their full configured duration and remain paused, until you explicitly Restore. The saved remaining values do not decrease while Minecraft is closed. Expired snapshots restore as zero; a later explicit Start retains the existing restart-from-full behavior.
- Local client-chat feedback reports success, absence or refusal. No outgoing chat/command/packet, new service, scheduler or automatic retry. Existing actions/default IDs remain; two new ActionSettings only.

## File and preservation boundaries

Version 1 JSON contains exactly `version` and three `timers`, each with integer `durationSeconds` (1..359999) and `remainingMillis` (0..duration×1000). It contains **no running flag, monotonic clock origin, player/world/server identity or account data**.

The store uses bounded UTF-8 input (8 KiB), bounded nesting/array length, duplicate-key rejection, exact schema/integer checks and immutable validated records. Unsupported versions/fields, invalid data or symlink paths are refused, with the existing file preserved. Unknown fields are not silently dropped by a later save: the store becomes read-only for the session. Review/back up the file and restart before trying again. No Donut/legacy configuration importer is added.

Before Restore and before/after staging Save, the original bytes are compared with the file. Detected external edits/creation/deletion or an unverifiable baseline block restoration/overwrite for this store instance. A small private staging file in the same directory is replaced atomically; unsupported atomic moves fail rather than falling back to a non-atomic overwrite. Only this call's staging file is removed in cleanup.

These checks **are not an adversarial-filesystem lock or power-loss durability guarantee**. Do not edit or replace paths while the client is using the file. There remains a race between final comparison and atomic rename, no directory fsync is performed, and Java's symlink detection is not a complete Windows junction/reparse-point defense. Linux behavior is the tested scope; all platform/security acceptance remains open. Failed disk writes do not pause, reset or reload live timers.

## Evidence design and limits

`ProgressSnapshotChecks` (under `progressChecks`) uses disposable temporary directories: atomic roundtrip/fresh-store reconstruction; missing-file no-write behavior; exact paused model restoration; schema/version/type/bounds/duplicate/nesting/size/UTF-8 rejection; symlink file/ancestor protection; external creation/edit/deletion preservation; invalid restore leaves timer unchanged. The helpers need Gson and JDK file APIs but do not initialize Minecraft or ImGui.

The external game driver adds explicit Save/Restore action checks to the existing mandatory Progress HUD phase: disk capture of a running timer without pausing it; Restore into a fresh **unregistered** module instance with no autoload/enable/start; exact remaining and duration restoration on the registered module; external edit followed by refused cached Restore and refused Save while keeping timer/file content unchanged. This is same-process reconstruction, **not an OS-process/game restart test**. The fresh instance is not added to any registry.

Both network-isolated development and unchanged production-JAR jobs still require `progress-hud-game-pass.txt` after the expanded phase. The deliberate disposable snapshot may remain in the test instance; real user data is never involved. Pure test entrypoints remain excluded from the production package.

Open: actual multi-process/application restart and profile-switch integration, user mouse/keyboard interaction, all disk-full/permission/atomic-move failures, Windows/macOS filesystems and durability/security audit. Automatic snapshot saving/loading is deliberately not implemented. This is explicit timer checkpointing, not complete Donut config migration or automatic remaining-time persistence.
