> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Triggerbot and Anchor Macro — pinned Donut dcbb34b ports

These are actual gameplay modules, not HUD substitutes. The complete pinned controller
branches, settings and required support hooks are ported into Nova's lifecycle.
Exact source fingerprints and feature inventories: `../provenance/combat-modules.json`.

## Current validation

All six substantive areas were implemented before combined checks: Triggerbot timing
and target rules; critical/shield/item decisions; the full Anchor state machine;
safe-cover geometry and owned view/hotbar restoration; required input/prediction/packet
hooks and inventory/combat coordination; complete settings, named friends and profiles.

Local **221 source/packaging, 27 affected launcher and 59 CI-policy checks pass**.
The final code/fixture revision **`d3aa852`** passed
[run52319411614](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52319411614): **all8 selected jobs**, both26.2 and26.3.

| Executed check | Result |
| --- | --- |
| Production compile + strict JAR inventory | Both targets PASS;349 /350 entries within the350-entry cap |
| Native UI/settings/profile controls | Both PASS;140 screens ×30 software-rendered frames; all combat controls and explicit31-key profile upgrade |
| Disposable integrated singleplayer | Both PASS;1934 assertions per target, including both detailed combat world markers |
| Triggerbot gameplay | Fresh crosshair, reaction/cooldown/hold/Smart/Only gates, actual Vanilla attack and authoritative passive-mob server damage; friend/category/weapon bridge probes |
| Anchor gameplay | Actual server-confirmed placement/charge/detonation, Single/Double/fast refill, inventory conservation, confirmed cover and unguarded Cancel, switch-back and manual-slot cancellation |
| Native Linux launcher | Both PASS: production install/world, explicit fixture update and network-isolated offline restart/world |

Core and standalone distribution jobs were intentionally **skipped** in the final
run, not fresh passes. All ten JVM suites passed at `a286784` / run52315413472;
the core tree `9cc92443fe04aac7240a3c683720b9663b5fe873` is unchanged through
`d3aa852`. Both standalone distribution probes passed at `64b1ea3` /
[run52316929084](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52316929084).
That earlier run was **overall FAILURE**, due to world-fixture compilation. Prior
compile/packaging/fixture failures are retained in provenance, not called green.
The old generic world summary's damage-acceptance disclaimer is not an absence of
all server damage checks: the detailed Triggerbot marker explicitly verifies damage
to a disposable passive mob. No player-combat or external-server acceptance is claimed.

## Triggerbot

All14 reference settings: reaction2(0–10), jitter1(0–4), crits Smart(Off/Smart/Only),
hold-attack false, skip-shielding true, players true, hostiles/passives/invisible
false, skip-friends true, any-item false, swords/axes/mace true.

- Refresh the Vanilla full-tick raycast after entity movement. Only the actual living
  crosshair target is considered; no entity scan, reach or visibility bypass.
- Exclude self, own vehicle, armor stands, dead/nonattackable targets; filter player,
  hostile/passive/invisible classes, creative/spectator players, allies and named friends.
- Full weapon cooldown, independent charge/acquisition jitter, reaction delay and
  minimum two-tick attack gap. Queued manual clicks, actual Vanilla manual attacks and
  miss cooldown have priority. Optional held attack binding.
- Exact critical stance checks and12-airborne-tick Smart fallback. Pierce weapons,
  disabled items and cannot-attack item contexts are vetoed, even with any-item enabled.
- Component/Vanilla reach, collider LOS, directional shield damage/bypass resolution
  and weapon shield-disabling support.
- Vanilla `gameMode.attack` and main-hand swing only. Pause for GUI, focus/pause, item
  use/hands busy, mining, another camera, Freecam or owned combat/inventory work.
- Context timing reset and disconnect/disable cleanup; preferred player targets passed
  to existing Aim Assist.

The donor's shared CrystalAura friend names are implemented here as a canonical
640-character **friends** setting, not omitted because CrystalAura automation is absent.
Names are cleaned/deduplicated case-insensitively like the donor. The validated ASCII
profile representation is `n:Alice.Bob_2` (`n:-` for empty); no arbitrary text, commands,
newlines or donor config are imported. This is one shared-name integration seam for a
future CrystalAura port, not a second friend list. Persistence remains explicit.

## Anchor Macro

All14 reference settings: Single/Double mode, safety slot1(1–9), switch delay1(0–10),
charge/explode/place delays1(1–10), cycle delay2(0–20), double-anchor false, safe-anchor
false, guard slot9(1–9), unguarded Detonate/Cancel(default Detonate), switch-back false,
switch-back delay2(0–10), jitter0(0–3).

- Actual Vanilla Use interception starts one sequence per held press on an existing
  charged/uncharged anchor or valid placement target; requires the proper hotbar materials.
- Full14-state placement, charge, guard, detonation, clear, next-cycle and switch-back
  machine; Single/Double and fast-refill Double Anchor, all delays/jitter retained.
- At most five internal transitions and one actual `useItemOn` per tick. Observe real
  prediction sequences; wait for matching live/reported states and acknowledgements,
  with latency-derived12–40tick deadlines. Safe guards require reported block state.
- Safe cover ranks eight adjacent feet-level candidates with45 body samples and at
  least seven blocked rays; excludes body/anchor sightline intersections. Full support,
  outline face inset, replaceability, world border, collision, reach and entity interception
  checks. Prefer obsidian, then configured full block, then spare glowstone with a
  reserved charge for the next Double cycle. Reject falling/entity/TNT/anchor guards.
- Capture and temporarily own guard rotation, settle one tick, and restore only while
  still within the half-degree lease. Manual look/slot changes must not be overwritten.
- Configured non-glowstone safety slot, then totem/non-glowstone fallback; optional
  delayed switch-back, unguarded Detonate/Cancel and confirmation timeout cleanup.
- Refuse Nether/anchor-working environments and border violations, crouch/offhand
  glowstone, busy hands/use/mining, GUI/pause/focus/camera/Freecam contexts.
- Totem actions retain priority. Replenish/AutoTool yield to an owned macro; inventory
  interruption restores owned view and ends the sequence. Aim Assist/Triggerbot yield
  to the macro. Disabled modules cannot retain a frozen last-use lease.

## Package and persistence

54 registrations, still36 HUD cards.31 new explicit upgrade keys (29 settings plus
2 favorites);222 additive keys total. No module auto-enables or starts bound. Required
accessors: queued clicks, miss cooldown, prediction handler. Required injections:
actual Use/manual attack and applied single/section block updates/acknowledgements.

The strict350-entry cap and all14 required combat classfiles pass on both targets:
actual archives are **349 entries on26.2 /350 on26.3** at `64b1ea3`. This includes
one target-specific Vanilla swing adapter per JAR, no new assets/namespace, and no
phantom enum-switch class requirement.26.3 explicitly separates local attack
animation and the ordinary Vanilla punch notification;26.2 retains its combined swing.

## Limits

AutoBuilder, SpectreBuilder and CrystalAura automation are not present: their specific
busy call sites remain conditional, not fake no-op integrations. Existing Nova inventory,
macro, aim and trigger coordination is implemented. Shared named friends do work without
CrystalAura. No whole-client completeness or server-authority bypass claim.

Safe-cover geometry is a mitigation heuristic, **not a survival guarantee**. Hosted tests
use invulnerable disposable survival fixtures. Written tests include live server damage,
real use/confirmation cycles, Single/Double/fast refill, safe-cover placement/cancel,
manual slot cancellation, full settings/profile controls and disconnect cleanup.
These executed synthetic software fixtures are not
physical-input, pixel/GPU, natural combat, or external-server acceptance.
