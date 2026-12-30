> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Camera Comfort — six selected Meteor NoRender render effects

**Accepted for the six selected render-only features; full donor parity remains incomplete.**

One existing `camera-comfort` identity. Original tilt/bob defaults and the six
previous overlay defaults remain unchanged. All six new choices default false;
module off/unbound. No duplicate module, HUD, renderer or donor event framework.

|New independent feature|Render-only scope|Deliberate limit|
|---|---|---|
|Nausea|Confusion HUD overlay and positive-strength world-camera distortion|Actual Nausea effect, duration, portal contact/travel remain; not gameplay immunity|
|Totem activation image|Only received Totem of Undying activation presentation|Totem consumption, particles/sound, health and effects remain; other activation items delegate|
|Weather precipitation|WeatherRenderState intensity zero and skip ordinary precipitation extraction|Received/server weather, rain/snow gameplay, sounds and particles remain; not WeatherChanger|
|Blindness fog|Reject applicable Blindness fog environment only|Effect, sky-blocking and independent lightmap remain; no gameplay immunity|
|Darkness fog|Reject applicable Darkness fog environment only|Effect, lightmap darkness/pulsation and sky-blocking remain|
|Distance fog|Select Vanilla no-fog buffer instead of enabled fog buffer|No static/debug flag edits, no Sodium/Iris shader integration or loaded-distance extension|

Only own local-player world camera/client thread, including third-person body
camera, is eligible. Detached Freecam and other camera entities delegate. False
original conditions stay false. No saved options, player effects/flags, health,
weather, inventory or packets are written by the production implementation.
Camera Comfort's existing first-person overlay restrictions remain independent.

Six tick/enable-published flags form one integer mask; disable resets immediately.
Diagnostics are bounded scalar arrays/counters only, with separate Nausea HUD and
positive-warp observations. No retained effects/entities/frames or entity scan.

**54 IDs /36 HUD cards /372 additive keys /14 native controls.** Three additional
renderer classes (`ComfortWeatherMixin`, `ComfortEffectFogMixin`, `ComfortFogMixin`)
cover distinct renderer targets; existing GameRenderer/Hud mixins gain nausea hooks, plus one mandatory
activation adapter targets26.2 GameRenderer or26.3 LocalPlayer. Required mixin
count31→35 and explicit archive cap374→378.
Four additional classfiles per target, not five: two activation source variants
produce one class. Exact required-class inventory and boundary fixtures updated, not an unbounded
budget waiver. No donor renderer, new namespace/assets or embedded framework.
Strict profiles still reject missing fields; explicit upgrade alone adds six
built-in false defaults. Prior keys remain protected by their existing policy.

## Validation scope and accepted evidence

All six built before combined testing. Pure tests exhaust64 masks/6effects/
32 context-original combinations and invalid selectors. Profiles cover all63
missing-field subsets, strict refusal, explicit false defaults, malformed types,
round trips and original tilt/bob protection. Native fixture toggles/restores all14
actual controls at320x240, reviews six-key upgrade, checks all six selected in a
no-world context and preserves exact profile.

World helper requires ordinary renderer observations, not successful direct
bridge calls or forced module ticks. Authoritative Nausea plus temporary fixture-
only screen-effect scale0/1 proves overlay and positive warp independently;
three real server-confirmed lethal totem pops prove default/selected/reversal;
received rain and separate Blindness/Darkness effects prove ordinary applicability
filtering; normal Vanilla fog-buffer reads prove distance-fog selection/reversal
and immediate disabled delegation. Underlying effects, authoritative weather and
successful totem survival remain. Inventory action budget/slot/cursor, clipboard,
saved options and exact owned-profile restoration checked. Fixture restores aged
original effects without resurrecting expired finite effects as infinite and
restores original weather condition (not its exact natural future schedule).

### Combined affected validation

Accepted fixture commit `4f64e19a0c46688c20dce5435a770956540701d7`,
[run52732490295](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52732490295)
**SUCCESS: eight selected jobs**. Production unchanged since target correction
`a449f68`; intervening failures and fixture corrections retained in provenance.

- Local266 Python source contracts and `git diff --check` PASS; no local Java.
- Both production builds PASS:26.2 has377/378 entries,26.3 has378/378.
- Both actual native14-control320x240/profile-upgrade/no-world fixtures PASS;
  transitive140screens x30frames included.
- Integrated worlds PASS **2533/2530 assertions**, with both new screen/world
  markers: separate ordinary nausea HUD and positive-warp callbacks; three real
  server-confirmed consumed-totem/living pops each; received rain/effects and
  independent fog selection/reversal/disable. Solid-ground arena/body/flight
  setup and restoration are fixture-only, not production gameplay edits.
- Both native DEBUG launcher install/production-client world, explicit descriptor
  fixture update and separate isolated updated-descriptor world restart steps
  PASS (job step API; full launcher log download returned EOF).
- Core and standalone distribution were **skipped**, not fresh successes.
  Exact unchanged core tree `b6f119fc` passed View310120/Profile4611 in
  `52727561586@174513c`, job163188778974; unchanged production core/main/target
  adapters/NOTICE passed distribution jobs163194151211/163194151255 in
  `52728943913@a449f68`. Those earlier whole runs failed; only the named passing
  jobs are reused. Unrelated JVM suites were not rerun.

Controlled integrated singleplayer,
software extraction, explicit server arrangements, not physical input/GPU pixels,
natural remote gameplay, Sodium/Iris, external server, signed-release or all-platform
proof. Full NoRender/full donor/all-module migration remains incomplete. Pinned
sources, current implementation hashes and exact later evidence:
`provenance/comfort-effects.json`.
