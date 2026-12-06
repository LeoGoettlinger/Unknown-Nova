# Time Changer: LiquidBounce daylight presets in the existing clock projection

Status: [CI 47641743884 passed](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47641743884), exact code `3087df50c25a0736969750c7efe5944ef20681d8`. All four jobs successful: 89 Python tests, Java 25 build/policy/helper/packaging checks, network-isolated development and unchanged production-JAR game scenarios. Java/game execution was in CI, not local. This is a bounded CustomAmbience time-preset adaptation, not the full ambience module or Donut's camera-only environment sampler.

## Use

Right Shift → Render → **Time Changer**. No new module or default keybind. Existing enable persistence applies. The existing `time` setting remains **0 by default, -20000..20000**, integer steps; `Custom` is the new mode's default, preserving the previous fixed signed-clock behavior.

- **Custom**: existing signed Time slider, visible only in this mode. Switching modes does not overwrite it.
- **Server**: passthrough of the live synchronized client clock, even while the module is enabled.
- **Dawn** 23041, **Day** 1000, **Noon** 6000, **Dusk** 12610, **Night** 13000, **Midnight** 18000. Values follow LiquidBounce CustomAmbience.
- Changing mode/custom value invalidates the current level's environment tick cache immediately; the existing POST invalidation remains while enabled. Disable invalidates and stops projection; it does not restore an old cached time.

The existing `ClientClockManager.getTotalTicks` return injection projects **only the current client level's Overworld clock**. It does not write synchronized clock state, suppress/alter time packets, change server time/game tick rate or use a companion backend/server mod. Vanilla integrated singleplayer is sufficient. Missing level, disabled module and other clock keys/managers pass through. Unknown policy mode values fail closed to the original time; ordinary ModeSetting deserialization retains its existing validation/default semantics.

## Scope and compatibility

This hook affects consumers of that client clock, not exclusively camera visuals: sky/moon/day-dependent local rendering and other client clock consumers can see the fixed value. Absolute presets do not preserve the server day number. No full moon-phase/calendar or cross-module/dimension guarantee. The legacy `forcedDayTime()` custom accessor remains for addons; mode resolution is through `displayTime(original)`.

No new mixin, registry, settings file, scheduler or network endpoint. Weather, precipitation, fog, particles, sky/lightmap customization and Donut's separate camera environment have **not** been ported. The setting does not grant server daylight, change spawning/sleeping/farming rules or prove multiplayer acceptance.

## Verification and limits

- Pure Java `renderPolicyChecks`: all six constants, legacy signed custom values, exact live passthrough across long extremes, null/unknown modes and no cached time.
- Python checks cover wiring/registration/conditional visibility, existing mixin scope, absence of packet/clock writes, mandatory Java task/packaging and game markers. They do not compile Java or prove runtime behavior.
- External `TimeChangerGameChecks`: actual registered client clock getter, defaults, all modes, mode/custom edits and retained custom values; at least two naturally incoming vanilla time packets with strictly advancing gameTime while fixed to Night (including bundled packets); the unprojected client clock must advance by exactly the same delta as client gameTime; Server/disable release without old-clock restoration and natural advancement; read-only integrated-server game/day clock samples. No server command or clock write in this fixture. Settings and packet observer are restored/removed. Both development and unchanged production-JAR jobs require `time-changer-game-pass.txt` before the general pass marker.

The initial three runs built successfully but failed their game jobs; the readable production annotations showed timeouts waiting for two matching **full Overworld clock-state entries**. One observed ten actual time packets without such a matching entry. Matching by stable clock key instead of Holder identity and unpacking bundles is retained for robustness, but neither makes every time packet contain a full state. The corrected fixture requires two distinct, increasing packet gameTimes and waits for vanilla application; it additionally requires exact client-clock/gameTime and server-clock/gameTime deltas. It does not inject or alter packets, clocks or server commands to force a result. Optional full clock states are observed by key, not required to be resent periodically. All mode/custom/disable assertions remain. [Exact failed runs and corrected evidence](VALIDATION.md).

A passed clock projection scenario is not screenshot/readability/sky/lightmap/environment-cache visual certification, a real disconnect/world-switch/dimension matrix, every custom server clock, physical UI interaction, Windows/macOS or a full CustomAmbience port. [Exact results/history](VALIDATION.md).

Adapted preset values from LiquidBounce `ModuleCustomAmbience.kt`; Copyright (c) 2015 - 2026 CCBlueX, GPL-3.0-or-later. Notice retained in source and the packaged `LICENSE_liquidbounce`. No upstream module/event/config system is loaded in parallel.
