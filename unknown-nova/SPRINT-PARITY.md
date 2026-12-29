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

Core/profile/native controls and actual disposable-world fixtures are included.
Combined local and hosted affected-path checks are pending, not passes. Tests
include real held input, received food/blindness, collision/water/sneak/use/GUI,
actual Vanilla jump/knockback entrypoints and actual attacks with independent
server health/state checks. These are not physical input or GPU-pixel approval.

Exact pinned donor hashes and subsequent evidence:
`../provenance/sprint-expansion.json`.
