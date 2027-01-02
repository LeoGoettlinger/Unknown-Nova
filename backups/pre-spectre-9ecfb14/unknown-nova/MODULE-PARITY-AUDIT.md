> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Module parity: registration is not a complete three-client port

**No: not every imported module contains every feature from Donut, Meteor and
LiquidBounce, and we do not have universal functional acceptance for them.**

The explicit per-ID inventory is `../provenance/module-parity-audit.json`, covering
all54 registered IDs with no omissions. The legacy `portedModules` metadata field
counts registrations; it is not a count of complete ports.

## Final fog/background continuation — game validation pending

[Six controls](AMBIENCE-FOG.md) under existing time-changer: environmental/render
ranges, sky/cloud ends, final uploaded fog RGBA and independent background RGBA.
All flags false,20new fields/40controls. Local Environment1,435,803/Profile4,972,
276source/28tool checks pass; dual-target game validation pending.
54IDs/36HUD/399additive/40required mixins/cap384. No weather/gameplay/Options writes,
new module/HUD or full donor parity. Prior accepted scopes below are historical.

## Freecam camera/input continuation — selected scope accepted

[Six additions](FREECAM-CONTINUATION.md): retained entry sneak, option-preserving
static movement FOV/bob, applied correction and separate pre-collision requested
XZ exits, shortest-arc camera rotation interpolation and bounded received-world
camera-only pick jump. All six flags false;17controls, seven explicit fields.
01cb5d9/run52832563552 SUCCESS8selected: both native17controls/world2547/2544
and native install/update/isolated restarts passed. Core skipped final; exact
unchanged tree passed6,403,462Combined/4,664Profile at ec481b0/run52831729636.
Distribution skipped final; earlier metadata probes are not final-binary proof.
54IDs/36HUD/379additive/38required mixins/cap381.
No player teleport, camera block interaction, pathfinding/rotation framework or
complete three-client parity. Prior accepted scopes below remain historical.

## Latest Camera Comfort render-effect continuation

[Selected scope/evidence](CAMERA-COMFORT-EFFECTS.md): six independent default-off
nausea HUD+warp, totem-only image, precipitation, blindness fog, darkness fog and
Vanilla distance-fog choices under existing camera-comfort. Original eight
controls/defaults retained;14actual controls,35required mixins, explicit cap378.
4f64e19/run52732490295 SUCCESS8selected: both native control/profile fixtures,
world2533/2530assertions with three real consumed-totem/living pops per target,
and both native install/update/isolated restarts PASS. Core/distribution skipped;
exact unchanged-tree prior passing evidence in provenance/comfort-effects.json.
Not full NoRender: no lightmap/sky/particle/sound/Sodium/Iris integration or
physical-input/GPU/external-server/full-donor acceptance.

## Latest Auto Tool inventory continuation

[Inventory/near-bed scope and evidence](AUTO-TOOL-INVENTORY.md):10 new settings,
32 tool controls;36-slot Dynamic selection, anchored vanilla SWAP with guarded
chained restoration, start/click and action requirements, shared budget and
bounded loaded-only near-bed predicate.0eee203/run52410988777 SUCCESS8selected,
2005world assertions each and both native install/world/update/offline restart.
Three affected core suites PASS0bea724 with identical final core tree; standalone
distribution probes PASS072f485. Final core/distribution skipped, not new passes.
This is still a partial donor adaptation: SilentHotbar, InfinityMiner, remaining
inventory scheduler/close/miss/travel options and full global bed tracker absent.

## Earlier Auto Tool selection expansion

[Auto Tool selected-scope report](AUTO-TOOL-PARITY.md): six implemented behavior
areas,22 settings/19 new profile keys, retained Legacy default and four selection
models. `cd1c506` /[run52392022749](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52392022749)
SUCCESS8selected: both production builds,140native screens/1985world assertions
per target and both native install/world/update/offline-restart paths PASS.
Combined282583 and Profile2535 pass in earlier affected core executions with
unchanged relevant inputs. Final core/distribution skipped, not new passes.
Auto Tool remains in the partial donor-adaptation category: full inventory swaps,
SilentHotbar, near-bed tracking and InfinityMiner integrations remain absent.
All-module and all-three-client completeness remain false.

## Earlier Zoom / Auto Respawn migration batch

Zoom and Auto Respawn have a further substantive implementation batch in
[ZOOM-RESPAWN-PARITY.md](ZOOM-RESPAWN-PARITY.md). The complete pinned declaration
catalogue records429 source entries, not429 completed ports. Earlier validated
results below remain scoped to their exact commits. New codeb81c054 /
[run52381716191](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52381716191)
passes all8 selected jobs: dual builds,140screens/1971world assertions each and
both native install/world/update/offline restart paths. Full Waypoints/NoFov
integrations and remaining source modules are still incomplete.

## Current categories

- **30 original Nova instruments**: useful standalone features, not replacements
  for missing donor modules. Examples: inventory-summary, fishing-hud, effect-timers.
- **17 partial or not fully audited donor adaptations**: sprint, auto-tool,
  auto-respawn, progress-timers, player-esp, hud-privacy, auto-replenish, zoom,
  world-info, sound-detector, time-changer, staff-detector, amethyst-scanner,
  status-hud, tnt-timer, break-progress, camera-comfort.
- **5 previously validated pinned-Donut checklists**: Freecam, Aim Assist, Fly,
  Triggerbot, Anchor Macro. Those specific settings/controller checklists and
  documented integrations were validated; that does not certify all variants from
  Meteor/LiquidBounce, missing builder/aura integrations, or natural external play.
- **2 tested expansions in this batch**: Auto Totem and Fullbright; the selected
  dual-target checks below pass. They are not labelled complete three-client ports.

## Auto Totem expansion

All8 Donut controller settings: mode, hotbar-refill, hotbar-slot1–9,
reaction-delay0–10, swap-delay1–10, close-delay0–10,
switch-back-delay0–10, jitter0–3. The existing conservative3-setting SWAP behavior
is retained as default mode0. Donut Inventory and Hotbar modes are explicit opt-ins.

- Exact five-state IDLE/INVENTORY_SWAP/INVENTORY_CLOSE/HOTBAR_SWAP/HOTBAR_RETURN
  sequence; manual offhand-totem observation arms it. Initial shields are not guessed
  to be consumed totems. Optional reserve refill has its independent donor semantics.
- Reaction/swap/close/return/jitter timing, two inventory SWAPs maximum per pass,
  main-inventory priority, reserve preservation/fallback, displaced-item conservation.
- Actual owned InventoryScreen, carried-cursor/menu/creative checks, user-screen
  retention; close only the module's own screen with an empty cursor.
- Actual Vanilla hotbar select/settle/swap-hands action, latency-derived10–40tick
  confirmation window,4tick retry cooldown, and ownership-checked slot return.
- Focus/pause freezes pending ownership without sending actions. Mode changes,
  Freecam and player/world/death/disable boundaries cancel/clean up; shared one-action-per-tick budget and inventory priority with Replenish,
  AutoTool, Aim Assist, Triggerbot and Anchor Macro.
- Typed bounded native controls, favorites/keybinds through existing shared systems,
  and explicit additive profile upgrade. Unrelated conservative settings remain
  editable but only affect conservative mode. Donor GUI artwork/layout/autosave is
  deliberately replaced with Nova's common settings and explicit persistence.

**Not included:** an exhaustive Meteor/LiquidBounce offhand health/item-selection
policy port, and Donut AutoBuilder busy coordination while AutoBuilder is absent.

## Fullbright expansion

One existing module, not duplicate Gamma/Potion entries. All modes are native
settings: fixed Gamma, Potion420, Luminance, upward-only Gamma Ramp, Night Vision1337.
Existing gamma16 default and1–1000 bound retained. Ramp brightness1–15, independent
block/sky selection and minimum render light0–15 (default8).

- Fixed render gamma and LiquidBounce's upward-only0.1/tick ramp with target clamp;
  never overwrite or save the user's gamma preference.
- Actual local night-vision effects for both420/1337 policies. Ownership cleanup
  preserves an aged existing real effect and its attributes, and must not remove an
  authoritative replacement. This intentionally fixes donor unconditional deletion.
- Required Vanilla render-coordinate and entity-light floor hooks; no fake HUD
  counter, world light storage modification or server lighting change. Rebuild
  geometry on mode/channel/floor changes and disable.
- Mode switches, world/player replacement, disable and close release local effects;
  defaults remain off/unbound. Shared typed settings/profile/reset/browser support.

**Not included:** Meteor's distinct GPU-white lightmap Gamma backend, optional Sodium
lighting adapters, shader/render-mod compatibility acceptance or pixel equivalence.
Fixed Gamma follows the existing Donut-style gamma hook, not a claim that those
backends are identical. Hidden effect-chain timing/interactions with arbitrary third-
party effect writers require broader testing beyond the owned top-level lease.

## Six substantive areas before combined tests

1. Inventory-mode arming, reserve planning, owned GUI and real SWAP sequence.
2. Hotbar-mode swap/confirmation/return/manual-selection lease.
3. Shared action budget, lifecycle/priority and full typed settings/profile upgrade.
4. Fixed/ramped gamma and option-preserving transition lifecycle.
5. Two real local potion modes with authoritative-effect-preserving cleanup.
6. Real Vanilla block/sky/entity luminance hooks and geometry rebuild.

## Executed validation —35b1c1d

[Run52334095490](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52334095490) **SUCCESS, all8 selected jobs**.
Both26.2 and26.3 pass production compilation and strict package verification
(actual357/358 entries, cap358),140 native screens×30 software-rendered frames and
**1954 disposable-world assertions per target**. Both native Linux launcher paths
pass production install/world, explicit fixture update and network-isolated offline
restart/world checks. All11 Totem /5 Fullbright native controls and the explicit
12-key upgrade passed without activation or live snapshot mutation.

The detailed runtime markers for both expanded modules were observed on both targets:
real server inventory SWAP/conservation and cursor/user-screen guards; actual lethal
server damage consuming a totem and normal production-tick refill; hotbar/manual-slot
ownership; both potion durations, aged real-effect restoration and **same-duration,
different-amplifier authoritative replacement retention**; actual required Vanilla
luminance hook execution and exact stored-light/option isolation. Earlier client-
prediction/server assertion timing failure was fixed by waiting for actual server
state, not weakening the expected inventory/conservation values.

Final core and standalone distribution jobs were **skipped**, not fresh passes.
Two affected core suites passed at702e7cb/run52330540871:4510Visual and2349Profile
checks. The entire core subtree remains identical at
`c53bf3fa3b8c344ca872a3373e8897db99179b95`. This is not a new all-ten-suite result.
Local226 source/packaging and27 affected launcher-release checks also pass.

**Separate unresolved test result:** standalone distribution26.2 passed in the first
run, but26.3 failed during preparation before its installer probe. The cause is not
established; targeted rerun was refused. The first run is overall FAILURE, not
retroactively green. Both final native install/world/offline paths passed, but that
does not relabel the failed standalone job. Exact SHAs/job IDs/prior results are in
the JSON audit. Intermediate3647544/run52332521226 also passed all8 selected jobs;
35b1c1d adds the stronger authoritative-replacement case.

This remains hosted synthetic evidence—not physical input, GPU/pixel equivalence,
external-server, arbitrary modpack, or whole-client/all-three-feature acceptance.
