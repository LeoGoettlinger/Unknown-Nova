> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

> Development follow-up: [six camera/input additions](FREECAM-CONTINUATION.md)
> retain this baseline; selected scope accepted at01cb5d9. Counts below are historical.

# Freecam — selected six-area donor continuation

**Selected six-area scope accepted at `603c11a`; full donor parity incomplete.**
The existing `freecam` ID remains default-off/unbound. Donut is still the default
movement model, with unchanged speed1/boost3 and mandatory action/input isolation.
No new module, HUD card, production classfile or mixin is introduced.

|Area|Selected implementation|Deliberate difference / boundary|
|---|---|---|
|Movement models|Donut pitch-following 3D-normalized; Meteor horizontal half speed, sprint full speed; LiquidBounce horizontal full speed, independent vertical axis|Shared Nova speed0.1–5; boost affects Donut only. Donor horizontal diagonals normalize X/Z separately, not full XYZ|
|Wheel speed|Meteor proportional raw-wheel law; session-only, sensitivity0–2, default0; speed revision/ABA and reactivation reset it|Finite0.1–5 speed cap, not unbounded donor speed. GUI wheel delegates; paused/unfocused wheel cannot change speed. Hotbar wheel remains blocked while detached|
|Health-loss exit|Default-off exit on a decrease in observed local health, including while a non-pausing GUI is open|Ordinary client-tick observation, not every packet/event; no absorption/prediction; loss+heal entirely between ticks may not be seen|
|Body/liquid guards|Independent default-off exit on observed X/Z body displacement or body in water/lava; Y-only movement ignored|Actual consecutive positions, not donor requested-motion events. No teleport-packet classifier. Automatic handoff drains held camera movement and restores only the owned input lease|
|Hands|Optional delegate to Vanilla hand renderer; default hidden as before|Never unblocks use/attack/pick, body overlays or hotbar. Other modules such as Zoom can still hide hands|
|Terrain policy|Existing camera-only cave-culling override now optional, default on; optional Meteor-style loaded-mesh rebuild on entry and paired exit|Rebuild defaults off; the entry lease guarantees one paired invalidation even if the flag changes. Never requests remote chunks or changes spectator/gamemode/noPhysics. Not a port of Meteor's global occlusion event bus|

Ten native controls, eight new explicitly reviewed profile fields; **54 IDs,
36 HUD cards,329 additive keys,31 required mixins, archive cap374**. All six areas
implemented before combined testing. Session speed, health/body observations,
input leases, counters and virtual positions are never profile data or exports.

Terrain invalidation is only for the current loaded level. A replaced/disconnected
world is not rebuilt through a stale lease. Death, world/camera/input replacement
and disconnect retain unconditional cleanup, regardless of donor optional toggles.
No saved Options, body transform/velocity, abilities, packets, inventory or world
blocks are written by the production module. The body remains vulnerable.

## Validation

Combined source/JVM/native/world fixtures cover all models and axes, diagonal and
vertical distances, nonfinite/bounded wheel math, strict eight-field upgrade and
invalid imports, all ten actual controls at320x240, no-world rejection, actual
MouseHandler callback/session/ABA/no-hotbar behavior, normal-render hand/terrain
callbacks, paired loaded-mesh rebuild, server-established received health,
X/Z versus Y-only movement, water and lava, exact input handoff, local/server
inventory and saved-option isolation, full profile cleanup. Existing Donut
Freecam/action ownership/death/disconnect fixtures remain in the same world suite.

Local254 source checks and diffcheck PASS; local Java unavailable. Hosted
[52583007631](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52583007631)
on accepted fixture603c11a: **SUCCESS, eight affected jobs**.

|Evidence|Result|
|---|---|
|26.2 /26.3 build budgets|373/374 and374/374 entries PASS|
|Both native settings suites|All10 controls at320x240; explicit8-field upgrade plus original3-key upgrade PASS|
|Both runtime screen suites|140 screens x30softwareframes PASS|
|Runtime integrated worlds|2,313 assertions on26.2 /2,310 on26.3, including114 new Freecam assertions on each target PASS|
|Both native launchers|Install/update world and separate network-isolated restart world PASS|
|Affected JVM suites|Final fixture-only run skipped; exact unchanged core tree3055aa95 passed6,369,749Combined and3,070Profile checks atf0d4ca3/run52577043376/job162684062460|
|Distribution|Final run skipped; unchanged production/core/NOTICE passed both distribution jobs162685316048/162685316086 atf0d4ca3/run52577043376|

Only the two affected JVM suites ran; skips are not fresh success evidence.
Production is unchanged sincef0d4ca3. Three retained fixture failures corrected
an invalid global-profile cleanup attempt and final received creative/airborne
state ordering before two-sided zero-momentum/captured position baselines.
Body-isolation tolerance was tightened, not waived. Actual ordinary hand/terrain
render callbacks, wheel callback and received safety exits all passed.

These tests use synthetic callbacks/software rendering and controlled integrated
singleplayer, not physical mouse, GPU pixels, external server, natural damage/flight,
signed release or general native-platform acceptance.

## Still missing

Meteor retained sneak, rotate-to-target, static-view FOV/bob handling, Baritone
click/double-click pathing, GUIMove integration and full occlusion-event backend;
LiquidBounce camera interactions, look-at/RotationManager, navigation,
middle-click camera relocation and precise teleport/requested-motion triggers;
Donut AutoBuilder integration depends on an absent module. No whole-client or
all-three-donor completeness claim. Exact sources/hashes and jobs are recorded in
`provenance/freecam-expansion.json`; prior Donut evidence remains historical in
`FREECAM-PARITY.md` and `provenance/freecam.json`.
