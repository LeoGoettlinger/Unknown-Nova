> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Entity ESP — selected six-area donor continuation

**Selected six-area continuation validated; not full donor parity.**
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

## Exact affected validation

All six areas implemented before combined testing. Completed fixtures cover pure color and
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

### Accepted evidence

- Local **257 source contracts PASS**, diffcheck PASS; local Java unavailable.
- Runtime fixture commit `e19c298c6bd06e411eac567f133a16fdf3b08309`:
  [run52599696920](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52599696920)
  **SUCCESS, eight selected jobs**. Core/distribution correctly skipped, not fresh PASS.
- Impact162762080995/source162762171143 PASS. Builds26.2/job162762274505
  **373/374** entries;26.3/job162762274544 **374/374**.
- Runtime26.2/job162762918515 **2,372** total fixture assertions;
  26.3/job162762918525 **2,373**. Both emit
  `UNKNOWN_NOVA_ENTITY_ESP_WORLD_PASS` and `UNKNOWN_NOVA_ENTITY_ESP_SCREEN_PASS`.
  All31 actual native controls320x240/25-field explicit upgrade;140 native screens
  each30 software-extracted frames. Totals include transitive fixtures; unrelated
  systems are not claimed as new feature work or independently refreshed suites.
- Native DEBUG launcher26.2/job162762918423,26.3/job162762918450:
  install/production-client world, explicit descriptor fixture update and actual
  isolated updated-descriptor world restart steps all PASS. Linux/software only.
- Three affected JVM suites passed in implementation
  [run52596597193](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52596597193)
  @`fbab9908eba4c6f5aa7ba647c71dd450dcd70ceb`, job162751679891:
  **Combined6,369,821 /Visual65,421 /Profile3,268**.
  Core tree `b0c50303ff71b147d9b6249de765a1dd8760d065` is unchanged in final run.
- Distribution26.2/job162752805318,26.3/job162752805350 PASS in that initial run;
  final production main tree `0e61157d8c54a1fb0b2a9db83925372a0da2337f`,
  core and NOTICE unchanged. Initial run as a whole **failed** world fixture
  compilation, not a whole-run success. No unrelated JVM suites rerun as evidence.
- Initial fixture used unavailable Entity.getTags; exact fixture type/position
  matching fixed companion compilation. Run52597935347 reached all six selection/
  rendering areas but timed out receiving vehicle mount: `/ride @a` required a
  single-target selector. Corrected to `@a[limit=1]`. Production unchanged and
  existing assertions retained. Neither failed run is accepted full-world proof.

Tests are controlled integrated singleplayer/software extraction, not physical
mouse, GPU pixel/colorimetry, natural remote combat, external-server, signed
release or all-platform proof.

## Still missing

Donor boxes/wireframe/2D/custom shaders/glow styles/width, tracers, true-sight
backend, line/fill alpha and close fade, target hitbox, editable per-category
palettes, LB HSB distance curves/rainbow, shared friend/team-tag/color framework,
scoreboard-health inference and render-list integrations. All-module/full donor
parity remain false. Pinned sources, current hashes and later exact jobs:
`provenance/entity-esp-expansion.json`.
