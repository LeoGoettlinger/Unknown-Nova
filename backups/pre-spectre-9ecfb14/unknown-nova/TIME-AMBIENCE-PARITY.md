> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

> Development follow-up: [six final fog/background controls](AMBIENCE-FOG.md).
> New game validation pending; counts/evidence below are historical.

# Time Changer — selected six-area camera ambience expansion

**Status: selected six-area scope accepted at `77a03d2`; full donor parity incomplete.**
One existing `time-changer` ID; no extra HUD or parallel donor renderer. The
original camera probe/independent timeline adapter remains the only entry point.

|Area|Implemented behavior|Deliberate limit|
|---|---|---|
|LiquidBounce presets|Exact Dawn23041, Day1000, Noon6000, Dusk12610, Night13000, Midnight18000; NoChange delegates|Raw donor ticks/day index, not an artificial offset|
|Meteor absolute clock|Signed absolute visual ticks, including negative day indices|Finite reviewed bounds±2,000,000,000 instead of unbounded donor double|
|Sky RGB|Optional camera environment sky color|Dynamic Overworld sky only|
|Cloud RGB|Optional camera environment cloud color|Vanilla alpha retained; no precipitation/cloud geometry editing|
|Base fog RGB|Optional camera environment fog color|Not final fluid/status fog or fog distances/background clear color|
|Skylight RGB|Optional camera environment skylight tint|Not GPU lightmap/ambient/block-light/night-vision editing|

Legacy remains default: phase6000 preserving the received world's day index.
Four clock choices: Legacy phase, pinned presets, signed absolute, Server unchanged.
All color flags default false. RGB channels are independent bounded0–255 integers;
no new string/color parser or profile encoding.19 new explicit-only profile fields,
20 actual native controls,321 total additive keys.54 IDs/36HUD/31required mixins,
archive cap374 retained; no new production classfiles.

NoChange/Server skip the replacement timeline unless an individual color is
selected; unrelated attributes delegate exactly. Revisions, including ABA, discard
the independent cached environment. Disable/world replacement/disconnect drop its
world reference. Recoloring makes fresh vectors or packed RGB preserving Vanilla
alpha, never mutating shared world/biome/timeline values. Main-camera identity and
client-thread guards plus existing fixed/Nether/End delegation remain in force.

The adaptation deliberately does **not** copy donor synchronized clock mutations
or packet cancellation. No server/level clocks, weather, options, gameplay lighting,
inventory or network state are changed by production code.

## Validation

All six areas implemented before combined testing. Local251 source tests PASS;
local Java unavailable. Combined affected CI [52571091589](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52571091589)
**SUCCESS: nine affected jobs** on implementation77a03d2, without a fixture retry.

|Evidence|Result|
|---|---|
|Affected JVM suites|Environment1,433,021 / Profile2,930 PASS|
|26.2 /26.3 builds|373/374 and374/374 archive entries PASS|
|Actual native settings|All20 controls at320x240, signed bounds, reversible clock/preset/RGB controls, explicit19-field upgrade PASS on both targets|
|Runtime integrated worlds|2,199 assertions on26.2 /2,196 on26.3 PASS|
|Native launcher, both targets|Install/update world plus separate network-isolated restart world PASS|
|Distribution|Skipped; not fresh distribution/release proof|

Both runtimes also completed140 native screens x30softwareframes. Exhaustive
selected-clock/RGB rules and mandatory camera-probe/normal-render world fixtures
passed; only the two affected JVM suites ran, not all core suites.
The world tests require each color's ordinary render callback before sampling it,
verify actual preset camera sun, signed cached times, ABA cache rebuild, toggle-off
Vanilla/alpha/world-value isolation, client/server time/weather and inventory
isolation, disable and exact profile cleanup. Existing real Nether/return/disconnect
fixtures continue to cover unsupported-dimension delegation and lifecycle.
These are not physical-input, GPU pixel/colorimetry, external-server or release tests.

## Still missing

Weather/precipitation/particles, per-dimension sky palettes, End sky replacement,
lightning, grass/foliage/water/block tint, full fog distance/status/fluid/background
controls, and GPU lightmap editor. All-module and full donor completeness remain
false. Donor/current source hashes and exact accepted jobs:
`provenance/time-ambience-expansion.json`.
