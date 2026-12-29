# Entity ESP — selected six-area donor continuation

**Implemented; combined hosted JVM/native/world validation pending.**
One existing `player-esp` identity and Vanilla glow pipeline. No new production
classfile, HUD, renderer or mixin. Existing required entity extractor additionally
changes only transient `EntityRenderState.outlineColor`; it never changes Entity
team/color/glow flags. Vanilla server Glowing and unrelated mods are not removed.

|Area|Selected behavior|Deliberate limit|
|---|---|---|
|Exact entity types|Families remain default; optional exact namespaced type whitelist replaces family selection|24 IDs/640 characters, canonical resource profile encoding; empty list selects nothing; unknown IDs never match; no tags/wildcards/blacklist|
|Object families|Independent EndCrystal, projectile and vehicle switches, default off|Own ridden vehicle is always excluded, even in exact-type mode; not a scan or remote-entity discovery|
|Self / perspective|Optional local body in third person|Default still excludes self; current first-person camera always excluded, including Freecam's first-person option|
|Color models|Exact Vanilla default; Static RGB; Meteor default entity categories, two-segment health and camera-to-entity-eye distance/60; separate LB linear health|RGB only; original alpha retained. LB health uses received health, not scoreboard inference. Nonliving/invalid-health uses shared static fallback. No editable category palettes, HSB curve/rainbow or donor alpha controls|
|Color priorities|Optional Meteor friend override or LB living-entity Hurt > Invisible > Friend; independent RGB per override|Explicit bounded local ESP friend names, not a donor/global friend service. Invisible entities still need the existing include-invisible selection|
|Crosshair highlight|Actual Vanilla EntityHitResult identity drives highest-priority configurable RGB|Only already-eligible entities with an existing Vanilla outline; does not bypass range/types/invisibility/self/dead/spectator/removed/same-world guards or add hitbox geometry|

Legacy defaults remain: players on, other original families off, invisible off,
body-distance range128 within16–256, module default-off/unbound. All new object,
self and target flags off; colors default Vanilla and no priority. Category mode
uses Meteor's default category palette. Shared static/fallback RGB defaults white
(LB-style object default); set25/25/25 for Meteor's nonliving-health default.

**54 IDs /36 HUD cards /354 additive keys /31 required mixins /archive cap374.**
31 native controls;25 new explicit-only profile keys. Published immutable setting
snapshots avoid render-path Setting access or partial per-field publication. At
most16 integer entity-ID color diagnostics, no retained Entity references; disable
and world replacement clear them. No entity list scan, synchronization, packets,
body transforms, inventory, saved options, friend lookup service or exports.

## Validation (pending acceptance)

All six areas implemented before combined testing. Fixtures cover pure color and
selection truth tables, distinct health formulas/finite fallbacks, RGB and alpha
bounds, target/priority ordering, strict25-field upgrade, canonical resources and
friend encodings, all31 actual controls at320x240 and no-world exact delegation.

The world helper uses five server-established received entities (cow, armor stand,
arrow, boat, EndCrystal), actual team blue/half-health and ridden-vehicle state,
normal renderer extraction counters/colors, actual third-person local-body and
Vanilla crosshair callbacks. Friend/hurt/invisibility cases use an explicitly
synthetic RemotePlayer. It also checks excluded server Glowing, reversible type/
object/self choices, no synchronized team/glow writes, original alpha, bounded
cache/disable, inventory/clipboard isolation and exact owned-settings cleanup.
No manual successful color bridge invocation substitutes for ordinary callbacks.

Local257 source tests and diffcheck PASS; local Java unavailable. Pending hosted
fixtures are not acceptance evidence. Tests are controlled integrated
singleplayer/software extraction, not physical mouse, GPU pixel/colorimetry,
natural remote combat, external-server, signed release or all-platform proof.

## Still missing

Donor boxes/wireframe/2D/custom shaders/glow styles/width, tracers, true-sight
backend, line/fill alpha and close fade, target hitbox, editable per-category
palettes, LB HSB distance curves/rainbow, shared friend/team-tag/color framework,
scoreboard-health inference and render-list integrations. All-module/full donor
parity remain false. Pinned sources, current hashes and later exact jobs:
`provenance/entity-esp-expansion.json`.
