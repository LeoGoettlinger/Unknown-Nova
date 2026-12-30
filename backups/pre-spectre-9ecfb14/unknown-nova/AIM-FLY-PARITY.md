> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Aim Assist and Fly — Donut dcbb34b behavior ports

## Scope and current evidence

These are actual gameplay modules, **not HUD substitutes**. Reference: checked-in
`donut-client-main.zip`, commit dcbb34b, MIT. Exact file hashes, feature inventories
and limitations: `../provenance/aim-fly.json`.

**Validated code:** `3ae5e98ea16fb3c2a82c4c2ad8edce5739cdbe78`.
[Run52305306384](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52305306384):
**SUCCESS, all8 selected jobs PASS**. Both26.2/26.3 production builds and package
verification,138 settings screens ×30frames and1893 hosted-world assertions per
target, and both native launcher install/world plus update/offline-restart paths
PASS. Both runtimes explicitly emitted AIM_FLY_SCREEN, AIM_WORLD and FLY_WORLD PASS.

Core and the separate distribution-smoke job were skipped in this final run;
they are not new passes. All10 JVM suites passed at07b8cde/run52303152810, whose
core tree `e02dd58996b88214fa1161e22efa1375f2a3ec02` is identical at the final
code SHA. That earlier run failed overall on a subsequently corrected26.3 GLFW
import. Local216 source/packaging,59 CI-policy and27 affected launcher-release
checks pass. Other partial modules and whole reference-client parity remain open.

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
All nine are required by the verifier; 337 is rejected. Both target builds passed this required-file/cap boundary. The separate
distribution-smoke CI job was not selected and is not claimed as a new pass.

## Fixture coverage and limits

Executable contracts cover aim math, smoothing time slicing, settings bounds,
choice immutability and strict profile roundtrips/upgrades. Disposable screen
fixtures exercise all eleven real controls. Hosted-world fixtures exercise actual
frame-hook turning with synthetic RemotePlayers, both target modes, range retention,
visibility, weapon tags, aim heights and input/GUI/Freecam guards; Fly fixtures
exercise real vanilla ascend/descend, server/client restores, mode changes, rapid
toggles, save baseline projection and an actual vanilla save-hook invocation.
Disconnect fixtures include both new modules.

These fixtures pass on both targets at the exact SHA above. Synthetic
input/software extraction is not physical-mouse, pixel/GPU, natural multiplayer
combat, remote permission-update or external-server acceptance. Direct serialized
ability projection and hook invocation are not a persisted-world reload acceptance
claim.

## Iterations retained in provenance

-0787557/run52302913135: client source tests passed; stale launcher mock still
 claimed50modules, so Java/game jobs never ran. Fixed the mock to52.
-07b8cde/run52303152810: all10 JVM suites and26.2 build passed;26.3 rejected
 a shared GLFW import. Physical-right polling now uses existing per-target
 GLFW/SDL adapters; no added dependency or missing guard.
-19113c5/run52303698087: both builds and138screen runtimes passed; world fixture
 compilation caught unavailable `nextLocalEntityId` and protected player save.
 Tests now use collision-checked negative IDs, explicit disposable chunk loading
 and public Vanilla `saveAll`; production guards and strict hook requirements kept.
-3ae5e98/run52305306384: final dual-target game/native results above. No physical,
 external-server, signing, publication or whole-client completion claim.
