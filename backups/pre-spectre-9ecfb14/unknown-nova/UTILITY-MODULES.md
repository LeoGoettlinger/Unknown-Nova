> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Six new utility modules

**Latest layout workflow:** searchable direct selection, selected-only sample view,
X/Y editing shortcuts, separately reviewed percentage copy/position-only defaults,
and revision-aware undo/redo now live under **HUD Layout → Werkzeuge**. These
supersede the earlier value-only undo limitation described in the historical
integration section below. No module/profile schema change.
[Workflow usage, boundaries and current proof](HUD-WORKFLOW.md).

These are **six separately registered, independently toggleable modules**, not
history-screen tools. All start **disabled**, with **unbound** toggle hotkeys.
Use `-` → UTILITY → module → Einstellungen. Each has editable bounded HUD X/Y
percentages in the existing settings editor. Existing hotkey conflict checks,
favorites, defaults review and explicit profiles apply. No new mixin/dependency.

| Module | ID | Behavior and limits |
| --- | --- | --- |
| Inventory Summary | `inventory-summary` | Counts occupied/free slots and total items across exactly the own36 main/hotbar slots per tick. No armor/offhand/container/nested shulker reads, item moves or clicks. |
| Keystrokes | `keystrokes` | Current Vanilla W/A/S/D/jump/sneak/sprint mapping states. Includes automated holds; not physical keyboard events. GUI, focus loss or pause shows no active gameplay keys. No mouse/text logging, replay, or input synthesis. |
| Session Timer | `session-timer` | Monotonic elapsed time for this enable period while a world/player exists and the client is not paused. Only intervals whose sampled endpoints are eligible count; transitions can omit one tick. Unpaused menus count. Disable/world change resets; no persisted history/account/server tracking. |
| World Clock | `world-clock` | Received default-world clock mapped to Minecraft HH:MM (tick0=06:00). Not the camera-only Time Changer override or real civil time; fixed-time dimensions explicitly labeled, no sunlight/sleep/server prediction. |
| FPS HUD | `fps-hud` | Current Vanilla-reported client FPS.0 is a value; a negative/unavailable report stays unavailable. No frame-time histogram, GPU benchmark, server TPS or performance guarantee. |
| Connection HUD | `connection-hud` | Received latency from the own PlayerInfo record. Missing/negative is unknown,0 is valid. No probes/packets/IPs/server lists, TPS inference or other players' telemetry. |

## Shared layout editor (previous six-card integration batch)

Use `-` → **HUD Layout** or the existing `nova hud` command. **Anzeige:** cycles
through **12 cards**: the previous six plus Inventory Summary, Keystrokes, Session
Timer, World Clock, FPS HUD and Connection HUD. Each added card supports existing
pending drag/release, pixel arrow nudge (Shift10px), center, grid/card snapping,
viewport clipping and local bounded undo, using the **same** saved numeric X/Y
settings. No new module/profile keys: still25 modules and59 allowlisted additive
fields. Opening/editing does not enable anything, save a profile or read telemetry.

All preview headings say **MUSTER**. Samples are deterministic, immutable and
option-aware: inventory split, local movement state, menu/focus labels, nominal
cycle, FPS statistics and threshold-based sample latency. The connection sample
is explicitly150ms, **not your received ping**. Live card widths vary with actual
values; sample snapping is not collision avoidance or an exact live-size promise.
F1/privacy continue to apply to live HUD cards, not to this explicit settings
screen. All12 samples are drawn through the shared clipped renderer; the older
Progress/Sound special rendering and scale controls remain unchanged.

Unfinished drags are discarded on Back/removal/resize/focus loss/selection/mode
changes. Selected presentation changes (including change-and-restore/ABA) cancel
pending placement. Existing X/Y changes now reject ABA in the shared placement
transaction as well. Card snapping freezes **all12** position/presentation
revisions and refuses changed-and-restored targets. Undo retains its existing
value-conflict guard; this batch does **not** claim revision-bound undo or physical
focus/input proof. Completed edits remain session settings until explicitly saved
through existing profiles. No automatic layout redistribution or new scale knobs.

All six card integrations are implemented before combined testing. Core tests
cover every64 presentation-flag combination and sample latency boundary, immutable
rows and deferred-placement X/Y ABA. Native fixtures extend the existing gesture
loop to all12 cards and exercise option/position/anchor revisions plus bounded
geometry at320/640/960. World fixtures drag each new card through the actual
selector, confirm deferred profile writes, live percentage consumption with live
content size, exact undo and preserved module states/clipboard/request counts.
Exact execution evidence follows; it is not inferred from source guards.

### Recorded layout evidence

Implementation `c324640ed9bef4e6c05454da74f2fa93ec19da92`, fixture-only confirmation
`9a61dbad91475bcfa3fbd3e6b17fcf78d8e4ecab`:
[run51594187753](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51594187753)
**SUCCESS, all8 selected jobs**. Both26.2/26.3 builds, each**57 native screen cases
×30 software frames /1251 world assertions**, both native Linux launcher
production-world and offline restart-world paths passed. Full new layout
native/world markers and overall totals read from both runtime check annotations.
No full-log/screenshot pixel review is implied. The existing57 screen cases now
exercise12 cards, not63 separate screens.320/640/960 checks are geometry checks,
not additional30-frame viewport approvals.

Core job159462429405 in first run51592821392 passed **60553 ViewContracts /
274248 MilestoneContracts /1555 ProfileContracts**. The complete core subtree is
identical at the final fixture commit; these were not rerun/count duplicated.
Other7 suites and separate distribution probes are not new passes. The first
run as a whole **failed** a26.3 inventory assertion that compared current received
slots to a preceding tick HUD sample. The fixture now waits for given stone/stick
stacks and an exactly matching36-slot observation and asserts in that same
callback, retaining36-read cap and unchanged module runtime. Both targets then
pass the full world fixture. Local**161 source /48 CI-policy /6 launcher
release-source** checks pass. [Structured provenance](../provenance/utility-layout.json).

No collision/physical-focus/input/pixel/GPU/cross-OS/account/signing/release or
full-project acceptance claimed.

## Previous six behavioral enhancements

These improve the same six modules: the registry remains **25**, not31. Use each
module's existing **Einstellungen**; **Werte finden** or paging exposes later rows
on small screens. All seven added settings are optional and preserve old defaults.

| Module | Setting / built-in default | Enhancement |
| --- | --- | --- |
| Inventory Summary | `slot-breakdown=false` | Two extra rows: slots0–8 hotbar and9–35 main section, each occupied/capacity and item total. Reuses the same36 observations; no extra game-slot reads. |
| Keystrokes | `movement-state=false` | Separate actual local-player sprint/crouch/on-ground booleans, not an interpretation of key holds. Player state may remain true while a menu suppresses mapping indicators; no other-player sampling. |
| Session Timer | `count-menus=true`, `only-focused=false` | Optionally exclude unpaused menus and/or require window focus. Paused clients never count. Both sampled endpoints must be eligible; it does not retroactively count a blocked interval or infer keyboard activity. |
| World Clock | `cycle-details=false` | Optional **zero-based** nominal cycle number, received tick0–23999, and nominal phase: day0–11999, dusk12000–12999, night13000–22999, dawn23000–23999. Negative cycles use floor division. Fixed-time dimensions refuse a phase. These are not sunlight/weather/sleep predictions. |
| FPS HUD | `statistics=false` | Min/arithmetic mean/max of valid FPS reports within the last **60 client ticks** (up to60 observations), with valid/observed counts. Repeated Vanilla reports count again; negative reports age previous samples out but are excluded from statistics; zero remains valid. This is not a60-frame/seconds window or1% low/frametime benchmark. No valid reports gives an explicit unavailable row. Turning the option off or changing its revision, including off/on ABA, clears the ring; disable/world exit also clears it. |
| Connection HUD | `warning-ms=0` (bounded0–5000) |0 disables the warning. Otherwise, received own latency **≥ threshold** adds a visible `!` prefix and warning row. Missing/negative remains unknown, zero valid/nonwarning; no active ping, notification automation, or added packets. |

Profile schema adds **seven explicitly allowlisted settings**, bringing the
historical additive set **52→59**. An earlier25-module profile requires the same
explicit **Nova ergänzen** → review → new-copy workflow for these seven built-in
values; an old19-module profile needs25 fields (historical18 + these7). Strict
load/import is unchanged. Current values never replace built-in upgrade defaults;
preview does not mutate files/settings or activate modules. The52/18-field counts
below describe the original six-module implementation, not this enhancement batch.

All six enhancements were implemented before combined testing. New core fixtures
cover all32 menu/focus/pause policies, every nominal tick/phase, extreme signed
clocks, long split totals, latency boundaries and bounded/unknown/thread-owned FPS
statistics. Profile fixtures exercise all127 nonempty subsets of seven omissions,
nonmutating previews with nondefault live values and invalid threshold rejection.
Native controls exercise all six boolean options and bounded numeric edits via the
actual existing settings screen at320×240. World fixtures sample actual player
state, existing36 slots, the60-report ring/revision reset, actual nonpausing menu
exclusion, current window-focus policy, received clock/latency and option cleanup.
Disconnect assertions now run after the actual world closes (an older assertion
was misplaced in an earlier waypoint check), with populated split/FPS caches.
No physical-focus/input, manufactured-latency, pixel-review or fixed-dimension
phase execution claim follows from those fixtures. Exact enhancement CI evidence
is recorded below; the original module run is historical.

## Lifecycle, display and profiles

- All use the existing clipped Nova card renderer, Vanilla F1 visibility and
  Nova HUD privacy gate. Disabled/no-world data is empty; actual world/connection
  transitions disable the modules and clear snapshots/session time.
- Positions are edited in the existing numeric settings editor. These six cards
  are **now included** in the shared12-card drag-layout editor (see current batch).
  If several chosen cards overlap on a small viewport, adjust their positions or
  enable fewer cards. Clipping is not a claim of pixel/layout approval.
- Inventory is read-only; the key display never sets/releases a mapping. No
  respawn request, gameplay options edit, command, automatic file/clipboard IO,
  entity/world scan or network request is introduced.
- Canonical inventory grows **19→25 modules**. Profile compatibility grows
  **34→52 explicitly allowlisted additive fields**:12 HUD-position settings and6
  favorites. This is not52 new settings; historical34 settings remain unchanged.
- Old19-module profiles remain strict-load/import incompatible until the existing
  **explicit Nova ergänzen** review creates a new upgraded copy. The18 additions
  use built-in positions and favorite=false, never current values/favorites.
  No auto-load/migration/activation or source overwrite. Unknown missing fields
  and missing favorites of older modules remain rejected.
- Existing metadata key `portedModules` now records25 canonical registered
  module subsets. The six new modules are **original Nova implementations**,
  not six new donor-source ports or a claim of whole-client parity.

## Combined validation scope

All six were completed before combined checks. Pure core contracts cover all128
key masks, inventory counts/long totals, negative/large world-clock values,
unknown vs0 telemetry, duration boundaries and elapsed pause/reset/backward/wrap/
thread behavior. Profile contracts cover18-field explicit upgrade, all individual
new-key omissions, built-in defaults/false favorites, strict import rejection,
no activation and continued rejection of unknown/older missing favorites.

Native fixtures cover all25 canonical searches/default-off/unbound states,
no-world suppression, six actual existing settings screens and nonmutating
18-field upgrade preview. World fixtures use actual own inventory and server-given
stacks, synthetic held Vanilla key mapping, live session time, real clock versus
visual override, actual Vanilla FPS/own received latency, HUD extraction/bounds,
F1/privacy, disable and actual PLAY-disconnect cleanup. Screenshots are captured
by the fixture, not assumed visually inspected. Exact CI evidence follows in
structured provenance; source tests alone are not execution evidence.

## Recorded enhancement evidence

Exact implementation `e729e47b4777bbe145d38530a600d175064be4de`,
[run51583535652](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51583535652):
**SUCCESS, all9 selected jobs**. **56908 CombinedContracts /1555 ProfileContracts**
checks; other8 core suites not rerun. Both26.2/26.3 builds and each**57 native
screens ×30 software frames /1195 world assertions** passed. Both native Linux
launcher production-world and offline restart-world named steps passed. The
separate distribution probe was skipped by impact selection, not a new pass.
Both enhancement native/world marker lines and overall counts read fully from
both runtime check annotations; no full-log/pixel screenshot inspection claimed.
Local**157 source /47 CI-policy /6 launcher release-source** checks passed.
[Structured enhancement provenance](../provenance/utility-extensions.json).
Physical focus transitions/high-ping simulation/fixed-dimension optional phase
execution/cross-OS/GPU/release acceptance are **not** claimed. Pure rules cover
all32 eligibility combinations, threshold boundaries and signed nominal clocks.

## Historical original-module evidence

Exact implementation `c136bd19f87e41636f53d70f06dbb75f9b88d5dd`,
[run51579173677](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51579173677):
**SUCCESS**, all11 selected jobs. **7338 CombinedContracts /840 ProfileContracts**
generated checks (other8 suites not rerun), both26.2/26.3 builds, each**57 native
screens ×30 software frames /1182 world assertions**, both native launcher
production-world and isolated offline restart-world paths, both real distribution
installer/offline probe steps successful. Distribution probe is not a game launch.
New-module/overall native/world markers and totals read from both runtime
annotations;26.3 new world-marker line is truncated after “normalized clipped”.
No full-log/screenshot visual/physical/GPU or cross-OS acceptance claimed.
Local**154 source /47 CI-policy /6 launcher release-source** checks passed.
[Structured provenance](../provenance/utility-modules.json).
