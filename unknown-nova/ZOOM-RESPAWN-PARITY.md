> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Zoom / Auto Respawn migration batch

This is another implementation batch toward the requested full union. **It is
not completion of every module, or certification of all-three-client parity.**

## Consolidated implementations

One `zoom` identity now contains three explicitly named models:

1. **Nova Legacy**, unchanged default factor4, held C, optional 0–1000ms entry,
   immediate key-release/disable. Existing profiles keep their behavior.
2. **Meteor factor**, default6, multiplicative wheel factor, scroll sensitivity
   (0 disables), 200ms cubic entry/exit and smooth toggle. Factor and wheel changes
   are transient for the current activation; stored settings are not overwritten.
   The smooth tail survives disable until finished; context loss hard-resets it.
3. **LiquidBounce absolute angle**, default30 degrees; optional wheel with speed2
   (0.5–8), ties-to-even rounded additive target changes clamped1–179, duration2ms per changed
   degree (0–10) and all seven pinned easing choices. The source's nonstandard
   QuadInOut polynomial is preserved exactly. Scroll/release/re-press re-anchor
   the displayed continuous FOV rather than an old endpoint. Vanilla camera
   effects compose with the absolute user-FOV target. LiquidBounce consumes
   vanilla's accumulated integer hotbar-wheel event (including its discrete/
   sensitivity conversion), while Meteor consumes the raw fractional wheel.

Donor modes share HUD and hand switches (HUD hiding wins). Vanilla HUD/debug and
Nova in-world HUD are gated without changing F1 or saved options. The existing
Freecam hand and scroll adapters are composed, not duplicated. Freecam owns input
first. Meteor mouse behavior uses vanilla cinematic smoothing or the source
sensitivity transfer, without storing/restoring over a user's sensitivity edit.
LiquidBounce's scoped slowdown is selected through vanilla first-person/scoping
conditions, including third-person. These hooks do not turn third-person off.

All donor input gates require the current world/player, active window, no screen,
no pause, and the hold binding when configured. A screen/focus/world boundary
hard-resets FOV and immediately yields input. Legacy ignores all donor-only fields.
Cinematic and sensitivity are read-local overrides; no Options value is written.

`auto-respawn` retains its existing delayed mode (0–200 ticks), focus gate,
per-death attempt gate and optional captured-position waypoint. A new explicit
**instant-screen** flag adds Meteor's `Gui.setScreen` interception: it overrides
configured delay, records the attempt/optional waypoint, requests respawn, and
cancels that death screen. The tick fallback and screen-open path share the same
sent gate. Hardcore/spectator/world/focus guards remain enforced. Delayed mode
continues to cancel its unsent countdown on screen/manual-respawn interruption.

There are 13 new explicitly upgradeable profile fields (12 Zoom, 1 Respawn),
247 additive keys overall, 54 registered IDs and 26 required mixins. The archive
allowlist adds exactly three support classes with a finite entry cap361.

## Explicit limits, not erased by tests

- Meteor's theoretically unbounded factor/sensitivity are bounded in Nova at
  1,000,000 and100 respectively to preserve finite camera/math/UI behavior.
- LiquidBounce's `ModuleNoFov` default-FOV integration is not migrated; Nova
  uses the current vanilla user FOV as its absolute-angle baseline.
- No donor event bus, mode framework or shared settings framework is imported.
  This is a current-version adapter, not a binary drop-in of either donor.
- The whole Meteor Waypoints module is **not** migrated by this batch. Its chat
  death-coordinate announcement, skull icon, y+2 positioning, maximum death-point
  retention and delete-near-player policy are not supplied by Nova's existing
  default-off append-only death-waypoint option. No waypoint parity claim.
- Hardcore respawn is intentionally not attempted. A local attempt log is not
  evidence of a server accepting a respawn.
- Synthetic hooks/controls and software-rendered integrated worlds do not certify
  physical wheel/key behavior, cinematic motion quality, GPU pixels or external
  servers. No all-three-client completeness status is set to true.

## Source catalogue and overlap worklist

`../provenance/source-module-catalogue.json` is generated deterministically by
`tools/catalogue-source-modules.py` from the pinned trees/archive. It records429
concrete source entries: Donut20, Meteor170, LiquidBounce239, each with path/hash.
It excludes nested modes/settings, HUD elements and infrastructure, rather than
miscounting every Kotlin file as a module. It is a declaration catalogue, not a
runtime registration or full feature catalogue.

38 entries have candidate existing Nova IDs (exact normalized names or explicit
alias proposals);391 remain unported or unmapped. Candidate aliases require a
semantic mode/setting audit before consolidation, not automatic equivalence.
Every row explicitly says `all_features_migrated: false`. Completing existing
partial adapters remains first priority, followed by remaining donor modules.

## Validation

**Validated code `b81c054`, [run52381716191](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52381716191): SUCCESS, all8 selected jobs PASS.**

| Affected check | Exact evidence |
| --- | --- |
| Source contracts |230 PASS; local CI-policy60 and affected launcher-release27 also PASS |
| Production builds |26.2 job162023922979 /26.3 job162023923008 PASS;360/361 and361/361 archive entries |
| Native settings/startup + world |26.2 job162024654546 /26.3 job162024654513 PASS;140 screens×30 software frames and1971 world assertions each |
| Native launcher integration |26.2 job162024654696 /26.3 job162024654632 PASS; both install IPC/production-client/world/update and network-isolated restart/world steps successful |
| Core View |285525 assertions PASS at9df7099/run52381302186 job162022530465; whole core tree identical at final code: `cf8a043d3e9a090d38c0ff97f329ae0f2ab0152d` |
| Core Profile |2423 assertions PASS at7d7289a/run52379878750 job162017580945; profile implementation/contracts unchanged since then |
| Standalone distribution |Both probes PASS at7d7289a/run52379878750 jobs162018631435/162018631500; final job SKIPPED, not a fresh pass |

Final core and distribution jobs were skipped by affected-path selection. Only
View/Profile were the affected core suites in this batch, not all10 suites.
The final world tests assert both source modes, transient scroll targets,
cinematic/sensitivity selection, hands/HUD precedence, smooth disable tails,
screen hard-reset, exact disabled delegation and saved-option isolation. All
required mixins load on both targets. The actual screen-open respawn hook is
independently counted; a tick fallback does not satisfy its assertion.

Initial code7d7289a/run52379878750 failed all four world paths: the death screen
announcement could precede the observed zero-health state, so the screen hook
rejected it and only the tick fallback sent a request. The test correctly rejected
that as immediate-hook parity.9df7099 retains the authoritative screen-announced
death until player replacement or observed dying-to-living confirmation and shares
the sent gate; run52381302186 then passed all9 selected jobs. The final code also
preserves the separate raw/accumulated wheel event paths. Prior failures remain
recorded in `../provenance/zoom-respawn-expansion.json`; none is relabelled a pass.

This does not certify the unported Waypoints/NoFov integrations, unbounded Meteor
values, remaining source modules or physical/external-server behavior.
