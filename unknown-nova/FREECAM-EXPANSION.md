# Freecam — selected six-area donor continuation

**Implemented; combined hosted JVM/native/world validation pending.**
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

## Validation (pending acceptance)

Combined source/JVM/native/world fixtures cover all models and axes, diagonal and
vertical distances, nonfinite/bounded wheel math, strict eight-field upgrade and
invalid imports, all ten actual controls at320x240, no-world rejection, actual
MouseHandler callback/session/ABA/no-hotbar behavior, normal-render hand/terrain
callbacks, paired loaded-mesh rebuild, server-established received health,
X/Z versus Y-only movement, water and lava, exact input handoff, local/server
inventory and saved-option isolation, full profile cleanup. Existing Donut
Freecam/action ownership/death/disconnect fixtures remain in the same world suite.

Local254 source checks and diffcheck PASS. Pending hosted fixtures are not
acceptance evidence. Local source checks are not a Java
build or game result. These tests are synthetic callbacks/software rendering and
controlled integrated singleplayer, not physical mouse, GPU pixels, external
server, natural damage/flight or release acceptance.

## Still missing

Meteor retained sneak, rotate-to-target, static-view FOV/bob handling, Baritone
click/double-click pathing, GUIMove integration and full occlusion-event backend;
LiquidBounce camera interactions, look-at/RotationManager, navigation,
middle-click camera relocation and precise teleport/requested-motion triggers;
Donut AutoBuilder integration depends on an absent module. No whole-client or
all-three-donor completeness claim. Exact sources/hashes and jobs are recorded in
`provenance/freecam-expansion.json`; prior Donut evidence remains historical in
`FREECAM-PARITY.md` and `provenance/freecam.json`.
