# Requested Unknown Nova 1.0 release

**Target: 1 January 2027, 00:00:00 Munich (Europe/Berlin/CET), equivalent to 31 December 2026, 23:00:00 UTC.** The user explicitly confirmed this timestamp. Version requested: **1.0.0** for the current26.2/26.3mod and Nova launcher scope;26.4.1remains deferred.

**Not published, not scheduled, not technically accepted.** Exact-second publication cannot be guaranteed by GitHub Actions runner/cron/API/network timing. No early/late publication or weakened acceptance is authorized by the machine request (`migration/RELEASE-1.0-REQUEST.json`). Do not call a request or queued workflow an actual release.

## Order of work

1. Finish the current launcher/runtime path, not the discarded independent client.
2. Establish actual current-client launch/restart and native GUI/mixin/generation evidence, real persistent account/proxy/vault behavior, complete package/source/integrity checks and trusted Windows signing/Smart App Control without bypasses.
3. Prepare synchronized1.0versions/fresh release candidates and publish only with accepted gates and honest timing.
4. Resume substantive missing Donut modules after the launcher is finished; enhance equivalents rather than inflate module counts. Spectre GUI/layout and actual LiquidLauncher frontend remain retained.

## Current work

Fresh26.2and26.3managed bundle/core installation checks already pass (`migration/MANAGED-DISTRIBUTION-CANDIDATE-RESULT.json`). This is not Minecraft or native launcher-to-game execution. A separate current-Spectre companion now replaces the stale old-client companion. It checks loaded JAR identity/hash, actual managed runtime, multiple rendered ImGui frames, a disposable survival world and actual terrain bootstrap/determinism with vanilla tags already loaded. The donor frontend probe now waits for real donor login/main components instead of nonexistent retired ready/busy datasets. Both companions compiled successfully in the first native attempt (run53010114699), but real native startup failed on both targets. The26.3failure identified an invalid default method in an accessor interface; a pure-accessor/callsite correction is pushed as9389ef6. The second run53011428996also failed; improved crash capture established26.2SoundControls mixed-case setting IDs as the fatal entrypoint cause, and26.3exposed stale swing-duration/GPU-surface Mixin targets after passing accessor preparation. Exact corrections and binding regressions are prepared for another fresh attempt. Failed startup is not GUI/world acceptance.

The next workflow runs two real native launcher processes and managed games per target, including offline restart; reports and package boundaries reject companion code in production. Software-rendered CI remains distinct from physical GPU/input, full vanilla prediction parity, real Microsoft/proxy/browser traffic, trusted signatures and Smart App Control. All historical releases and the verified old-client backup remain intact.

Mandatory transactional launcher Microsoft-account persistence and fail-closed refresh now pass locked native workspace tests on Linux, macOS and Windows (run53011429040/source9389ef6). Synthetic vault tests are not real-provider/OS-keyring or token-size acceptance. See `migration/LAUNCHER-PERSISTENCE-REGRESSION-RESULT.json`. No new release or schedule is created by these results.

Latest completed runtime evidence remains failed (`migration/CURRENT-SPECTRE-NATIVE-ATTEMPT4.json`). Successful exact-target inspection confirms26.3moved all three input-packet reads to `sendChanges()`; strict Sneak hook retargeting and test-only disconnect-reason capture are prepared for a fresh run. The uncurated launcher tools suite also reports five failures and one error in historical workflow/version/fork contracts, separately from passing focused current suites. No release/schedule is created.
