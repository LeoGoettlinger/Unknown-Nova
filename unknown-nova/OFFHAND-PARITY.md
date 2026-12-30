> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Auto Totem — selected offhand-policy expansion

**Status: selected six-area scope implemented and validated on both targets.**
The existing `auto-totem` ID gains six behavior areas. Defaults remain Legacy,
conservative guarded SWAP, no occupied-offhand replacement, with existing Donut
inventory/hotbar sequences unchanged. Donut sequence mode takes precedence over
these optional policies; no duplicate donor event bus/module/packet path is added.

| Area | Implemented behavior | Boundary |
|---|---|---|
| Strict / Smart | Strict wants a Totem; Smart uses own received health + absorption <=0–36 threshold | Default Legacy preserved; no damage prediction |
| Elytra override | Opt-in Smart override when actually fall-flying with Elytra equipped | Equipment alone is not flight |
| Missing armor | Opt-in Smart override if any own head/chest/legs/feet slot is empty | No other-player scan |
| Safe preference | Keep, golden apple, enchanted golden apple, crystal or shield; danger wins | Existing main-first, selected-source-protected vanilla SWAP only |
| Weapon apple | Sword/axe prefers enchanted apple, regular apple fallback, ahead of safe preference | No held-use bypass, KillAura dependency or potion automation |
| Original return | Optional exact original offhand, original source slot and held Totem lease; consecutive safe return delay0–100 ticks | Only when safe choice is Keep; manual/source/target/GUI/settings-ABA changes abandon return |

Eight new explicit profile fields: `offhand-policy`, `smart-health`, `smart-elytra`,
`missing-armor`, `preferred-item`, `sword-gapple`, `restore-offhand`, `restore-delay`.
Defaults: Legacy,10 health including absorption, false overrides, Keep, false weapon
apple, false return,10 return ticks. Zero return wait means first eligible tick.
The single existing ID now has19 settings; total302 explicit additive profile keys.
No new production classfiles, required mixins, HUD cards or namespace expansion.

Every click still uses the shared one-attempt/tick budget, exact count/component
revalidation in player and menu views, real vanilla SWAP and normal module ticks.
The extended policy also yields to Anchor/Totem/Tool ownership and rejects creative,
dead/spectator, cursor/menu/focus/pause/manual-input contexts. Held attack/use still
blocks actions. Return ownership may survive transient held input, but never GUI,
manual selection, source/target mismatch, lifecycle replacement or settings revision
changes. Rejected/stale leases are discarded, never repaired by inventory writes.
Original empty offhand is supported; no inventory item data is serialized to profiles.

## Validation

All six areas were implemented before combined testing. Local248 Python source
contracts PASS; local Java is unavailable. Implementation75a15ac,
run52561377106/job162629467421 passed the three affected JVM suites:
6,059,732 Combined /743,807 Inventory /2,783 Profile checks (not all10 suites).

Accepted fixture **310e07c**, [run52565082486](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52565082486):
**SUCCESS, eight affected jobs**.

|Target|Build|Runtime|Native launcher|
|---|---|---|---|
|26.2|373/374 archive entries|2,137 world assertions;140screens×30softwareframes|Install/update world + separate network-isolated restart world PASS|
|26.3|374/374 archive entries|2,137 world assertions;140screens×30softwareframes|Install/update world + separate network-isolated restart world PASS|

Both runtimes exercised all19 actual Totem settings at320x240 and an explicit
8-field profile upgrade. The63 added world assertions cover the selected policies,
exact named/worn/empty original return, delay interruption, source/target/manual/
GUI/settings-ABA invalidation and exact profile/living-player cleanup.

Initial world runs are retained as failures: bare absorption setup lacked Vanilla
capacity, then one apple fallback assertion checked server state immediately after
client prediction. The accepted fixture uses a real Absorption effect and the same
server-settle barrier as other successful swaps, with stronger exact server checks.
**Production/core code stayed unchanged from75a15ac.** Core correctly skipped the
final fixture-only run; its exact unchanged tree has the JVM evidence above.
Distribution skipped too, not fresh distribution or signed-release proof. Exact
job IDs and source/core/production tree hashes are recorded in provenance.

The world fixture sets controlled server health/absorption/inventory/armor and starts
server flight; it then waits for actual client receipt and ordinary callbacks.
It checks server SWAPs, displaced items/cursor, policy precedence, source protection,
return delay interruption and stale/manual/GUI/settings ABA invalidation. This is not
real combat damage/explosion/fall prediction, natural Totem-pop acceptance, physical
Elytra launch, external-server compatibility or physical-input/GPU proof.

## Remaining donor gaps

No explosion/fall/mace prediction, hole/burrow safety, urgency/range scans, donor
inventory scheduler/constraints, direct-send bypass, silent hotbar, potion/block
scheduler or absent combat/builder/Scaffold integrations. Preferred/weapon items
supersede original-return ownership. Full three-client and all-module completeness
remain false. Replenish retains its conservative enabled-Totem empty-offhand lock,
including when Smart is safe. Exact donor/implementation fingerprints: `provenance/offhand-policy-expansion.json`.
