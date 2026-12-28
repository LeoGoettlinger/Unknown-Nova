# Aim Assist and Fly — Donut dcbb34b behavior ports

## Scope and current evidence

These are actual gameplay modules, **not HUD substitutes**. Reference: checked-in
`donut-client-main.zip`, commit dcbb34b, MIT. Exact file hashes, feature inventories
and limitations: `../provenance/aim-fly.json`.

Implementation and the combined deterministic, settings-screen and hosted-world
fixtures are written. **Compilation and game execution are pending.** The 215
Python source/packaging tests pass locally; they are not runtime evidence.
Earlier Freecam results do not validate these additions. Other partial modules
and full reference-client parity remain unfinished.

Six substantive implementation areas were completed before combined checking:
1. Player acquisition, both selection modes, preferred/retained target and range margin.
2. Three aim heights, wrapped geometry, dead zone and frame-independent smoothing.
3. Weapon filters, visibility and manual-use/camera/GUI/focus/freecam/automation guards.
4. Client/hosted-server flight sessions, captured permissions and mode-aware restoration.
5. Required abilities/save hooks, server-thread ownership, disconnect and shutdown cleanup.
6. All reference settings, named choice UI, default-off/unbound registration and explicit profiles.

## Aim Assist

- FOV (default) / closest selection; eligible alive players in the same received world.
- Head .83 / **torso .56 (default)** / legs .22 of target height.
- Range 3.2 (0–10), FOV 90 (0–360), speed .18 (.01–1).
- Through-walls off by default; collider raycast ignores fluids.
- Swords, axes, mace, spears and tridents on; everything/empty hand off.
- Revalidate retained target at range+1; preferred-target and combat-busy seams.
- Wrapped yaw/vector pitch; .45-degree dead zone; near-angle exponent 2.2;
  exponential 60-FPS-equivalent smoothing with .05s maximum frame delta.
- Runs before camera extraction in the current renderer, not at a fixed tick.
- No automatic attacks. Pause for another camera, GUI, pause, lost focus,
  Freecam, combat-busy or an owned inventory action. Clear target on active item
  use, use-key/physical right-button hold, disallowed weapon or zero range.
- Disable/clear on session/identity loss; spectator tracking is cleared.

The donor AutoBuilder, SpectreBuilder and Triggerbot do not exist in Nova yet.
Their specific call sites are therefore **conditional/unexercised**, not claimed
as working integrations. `preferTarget`/`setCombatBusy` are retained for those ports.

## Fly

No donor speed/boost settings exist; flight uses vanilla controls and speed.
A remote connection receives only local ability changes and normal vanilla ability
packets. **It cannot grant permissions on a remote server**; server rules and
corrections remain authoritative.

For the hosted own player, capture the server baseline before applying client
flight. Resolve only that UUID, maintain server-thread-only state, and publish
readiness/closure through the volatile session. Apply mayfly/flying, restore
client/server flags on disable, mode/player/world changes, disconnect and stopping.
Remember remote permissions packets (matching handler only) for restoration.

The required player-save redirect clones packed abilities and substitutes the
mode-aware baseline. It must not mutate live flight or other ability fields.
Netty disconnect callbacks close only their captured session and schedule cleanup
on the correct owner thread. Rapid toggles restore superseded sessions.

## Persistence and package boundary

52 canonical modules, still 36 HUD cards. Eleven Aim Assist settings plus two
favorites add **13 explicit upgrade keys** (191 additive keys total). Existing
profiles are not silently migrated. Choices use strict bounded integers and named
cycling controls; profiles never store enabled state or temporary flight abilities.

The package budget is 336 entries: previous built 327 + nine reviewed classfiles
(two aim rules, one aim module, three flight/session/flags, three required hooks).
All nine are required by the verifier; 337 is rejected. This is a reviewed
expected build shape, not proof of successful compilation.

## Fixture coverage and limits

Executable contracts cover aim math, smoothing time slicing, settings bounds,
choice immutability and strict profile roundtrips/upgrades. Disposable screen
fixtures exercise all eleven real controls. Hosted-world fixtures exercise actual
frame-hook turning with synthetic RemotePlayers, both target modes, range retention,
visibility, weapon tags, aim heights and input/GUI/Freecam guards; Fly fixtures
exercise real vanilla ascend/descend, server/client restores, mode changes, rapid
toggles, save baseline projection and an actual vanilla save-hook invocation.
Disconnect fixtures include both new modules.

These fixtures are written, not yet runtime-validated. Even when passing, synthetic
input/software extraction is not physical-mouse, pixel/GPU, natural multiplayer
combat, remote permission-update or external-server acceptance. Direct serialized
ability projection and hook invocation are not a persisted-world reload acceptance
claim.
