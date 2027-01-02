> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Sprint: selected donor union, not all-module completion

Six areas implemented before combined testing under the existing `sprint` ID:

1. Legacy stays default with its original omni/water settings. Explicit Meteor
   Strict/Rage and LiquidBounce Legit/Omni models; no duplicate Sprint module.
2. Rage stationary and Meteor water stop, strict/underwater movement thresholds.
3. LiquidBounce blindness/hunger/collision ignores affect actual start/continue
   decisions, without changing food/effects/collision flags or server entities.
4. Real sneak/item-use stopping switches, plus hard GUI/focus/pause/liveness/
   spectator/passenger/flying/Freecam safety. Manual sprint-key ownership retained.
5. Real Vanilla jump impulse follows Rage/Omni movement, without camera rotation;
   stationary Rage jumps do not acquire an unwanted forward impulse.
6. Local attack KeepSprint suppresses the two actual slowdown writes. Unsprint
   sends ordinary STOP before an actual vanilla attack, and optional START only
   after it returns with fresh eligibility/ownership. A finally wrapper handles
   exceptions, not a delayed attempt or attack-counter substitute.

10 new profile fields,12 native module controls,286 total additive keys,
31 required mixins. Legacy inner Sprint replaced by SprintModule; six net reviewed
support classfiles raise the finite archive cap368→374.54 module IDs/36 HUD cards
remain registration counts, not full-port counts.

## Still missing / deliberate differences

LiquidBounce Omnirotational, RotationManager, rotation-aware Ground/Air StopOn,
ScaffoldSprintControl, Meteor GUIMove and vehicle sprint integrations are absent.
No no-op toggles are exposed. LiquidBounce's separate KeepSprint Motion scaling is
not ported here; implemented attack semantics follow the pinned Meteor policy.

Strict shallow-water/mobility guards are conservative, not the donor's ternary
precedence quirk. Legit uses positive forward input without an external rotation
target; allowing sprint while using never removes Vanilla item slowdown. Focus/
GUI/passenger/flying safety is intentionally stricter than permissive donor modes.
No server-only rotation, spoofed input, hunger refill, effect removal or remote-
server/anti-cheat guarantee. KeepSprint is local-only: server entities delegate.

## Validation

Selected code **`5bfc308`**, [affected run52523741273](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52523741273):
**SUCCESS,8 selected jobs**. Core and standalone distribution were skipped there,
not fresh passes. No production code changed in the subsequent evidence update.

| Target | Default build / archive budget | Runtime world | Native launcher world + separate offline restart |
|---|---|---|---|
|26.2|162499573064 ·373/374 entries|162500094599 ·2,035 assertions|162500094789 · both steps pass|
|26.3|162499573082 ·374/374 entries|162500094538 ·2,035 assertions|162500094618 · both steps pass|

Both runtime jobs also pass140 native settings screens×30 software frames,
including all12 Sprint controls, five no-world model lifecycles and explicit
10-field upgrade. Native runs use the actual default production client plus a
separate disposable test companion, managed Java25, install/update IPC and a
separate network-isolated restart. Hosted Linux/software rendering and synthetic
input do **not** prove physical input, hardware-GPU output, external-server behavior,
Windows/macOS gameplay or a public signed release.

### Retained exact-source checks

- Core at `adf2782`, run52505421141/job162437902096: **6,059,732**
  CombinedContracts and **2,644** ProfileContracts pass. The unchanged core tree is
  `01d7e539534158043e7569703352fb4817da6501`; later skipped core jobs are not passes.
- Local combined boundaries:242 source contracts,62 CI-policy contracts and28
  affected release-boundary tests pass. These are not JVM/gameplay acceptance.
- Standalone distribution boundaries passed in the initial run at `adf2782`
  (jobs162438921998/162438922100), before the sleeping guard/fixture changes;
  this is retained historical evidence, not an exact-final-code distribution run.

### What the executable world fixture proves

Real held movement across the five models; received hunger/blindness without
server food/effect mutation by Sprint; a received server wall and actual oblique
Vanilla movement outside the minor-collision tolerance; water, real sneak/item
use and GUI gates; actual stationary/sideways Vanilla jump with unchanged camera;
actual local knockback slowdown versus KeepSprint's two suppressed writes.

Complete normal manual attacks use a fresh authoritative actor, Vanilla raycast
and Minecraft.startAttack, not just a partial action call. STOP/no-immediate-
restore and combined STOP/START have independent server health/state assertions.
Fixture cleanup preserves profile bytes and returns an authoritative living
player. Test-only teleport fall/velocity normalization and health restoration are
not a production NoFall feature. An existing telemetry exact-health comparison
now records one real END_CLIENT_TICK rather than racing a later network update;
there are no forced registry ticks, fake health-damage events or acknowledgements.

Fixture development exposed removed target APIs and incorrect setup assumptions.
Earlier failing runs are retained in provenance, not silently counted as success.
Exact pinned donor/current-source hashes, job IDs and remaining limits:
`../provenance/sprint-expansion.json`.
