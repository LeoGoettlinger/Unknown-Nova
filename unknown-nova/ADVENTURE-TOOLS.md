> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Six practical adventure tools

Six features deepen the existing adventure modules; **37 canonical modules and24 HUD cards** remain. Seven explicit additive profile keys bring the allowlist to127. Old displays keep their defaults; strict loading stays strict and older profiles require the existing reviewed create-only upgrade.

| Tool | Controls / bounds | Meaning and limits |
| --- | --- | --- |
| Six-type reserves | Item Counter: `all-items=false`, `reserve-minimum=0` (off),0..4096. | One own36-slot scan, optional one offhand read, aggregates all six already-supported registry item types. Components/container contents ignored as before. Threshold inclusive: count equal to minimum is sufficient. No extra inventory scans or replenishing. Selected-item breakdown remains available. |
| XP planner | XP HUD: `goal-levels=0` (off),0..100. | Nominal Vanilla level-curve points to current level plus chosen additional levels. Received float progress rounded, explicitly approximate; no lifetime XP or server queries. Rejects unavailable/nonfinite/out-of-range observations and targets beyond level10000. Custom XP systems may differ. |
| Weather signal journal | Weather HUD: `signal-history=false`. | Last8 observed clear/rain/thunder-signal state entries, with observed-tick count, transition and gap totals. Fraction changes within a signal class are not transitions. Reacquisition after a GUI/focus/pause gap establishes a new baseline, not an invented transition. No local precipitation claim or forecast; zero versus positive client signal only. |
| Mount trip meter | Mount HUD: `trip-meter=false`. | Contiguous own vehicle positions accumulate horizontal/up/down distance;8-block interval cap and1billion-block totals reuse the odometer bounds. Different vehicle/dismount/GUI/focus/pause resets continuity, not retained totals. No names/IDs or ride-control calls; small position corrections can count. Only a local observation meter, not authoritative travel. |
| Bow draw guide | Bow Charge: `draw-guide=false`, `guide-percent=100` (1..100). | First integer tick meeting the selected nominal Vanilla draw-curve percentage and local ticks remaining. Visible only during the existing guarded manual bow use. No release, aiming, ammo, projectile velocity, damage or server-readiness promise. Existing warning remains independent. |
| Manual travel checkpoints | Odometer settings → Abenteuerwerkzeuge. No profile option/data persistence. | Explicit captured review records one of at most8 numeric checkpoints: cumulative totals and differences since the previous checkpoint. First segment is since activation/last history clear. Confirm is one-shot; stale meter/reset/setting/lifecycle/world/focus/resize/removal invalidates. Separately reviewed history-only clear does not reset the odometer or modify independent waypoints. No automatic lap detection, coordinates, timestamps, export or files. |

## UI and lifecycle

`-` → an adventure module's settings → **Abenteuerwerkzeuge** → **Erfasste Details** opens a frozen wrapped/paginated read-only numeric view. Details have no export/clipboard/action control and do not enable anything. Checkpoint recording requires the odometer already explicitly enabled and a valid living focused player/session. Returning from a review requires preparing a new action; removed/resized widget callbacks cannot reuse the old confirmation.

All runtime data stays in bounded RAM. Disable, absent/dead/spectator player, player replacement and world/disconnect cleanup clear the applicable state and live references. Weather/mount option revision clears that tool's session. Ordinary GUI/focus gaps only break continuity; histories/aggregates remain. Odometer step-limit changes rebase as before; checkpoint review captures that setting revision. F1/Nova privacy gate drawing, not collection. Editor content is fabricated MUSTER data and includes the new options in the existing geometry/ABA cancellation rules.

## Verification status

All six features were implemented before the combined test pass. Added arithmetic/edge/ownership/gap/eviction/staleness/snapshot contracts, seven-key built-in-default upgrade fixtures, twelve real hub/detail screens, and live-world assertions through the actual inventory/XP/weather/mount/bow/manual-checkpoint paths, plus actual disconnect cleanup.

**Combined validation passed** on exact **d6587319853ced420692ac973147536637e6b627**, [run51818017131](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51818017131): **all11 selected jobs succeeded, no skips**.

- **186 client-source /155 launcher-source /53 CI-policy Python checks PASS** locally.
- **CombinedContracts190495 /ProfileContracts2249 PASS** through the two affected Gradle tasks in CI; not a claim that all ten suites ran.
- **Both26.2/26.3 default builds and JAR verifiers PASS**, keeping37 modules/24cards and the320-entry archive cap.
- **Both targets:90 native screens ×30 actual extracted software frames and1422 disposable singleplayer assertions PASS.** The ADVENTURE_TOOLS_SCREEN_PASS and ADVENTURE_TOOLS_WORLD_PASS markers were read for each target; the six new tools executed in their received-state paths.
- **Both standalone distribution installer paths PASS**, plus both native default-client production-world, explicit companion fixture update and network-isolated offline restart steps PASS. Native proof is successful actual jobs/steps, not inferred from standalone logs.
- Launcher workflow51818017098 was impact-only with its other jobs intentionally skipped; it does not prove the full platform matrix. The actual native world proof above belongs to the foundation workflow.

Exact job IDs, observed markers and limitations are in [`provenance/adventure-tools.json`](../provenance/adventure-tools.json). Historical field-session results retain their original scope and are not used as evidence for this batch. No physical input/hardware GPU/external server/account/signing/publication/full-project acceptance is claimed.
