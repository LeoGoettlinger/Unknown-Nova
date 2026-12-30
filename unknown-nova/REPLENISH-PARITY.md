> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Auto Replenish — selected six-area expansion

**Status: selected six-area scope implemented and validated on both targets.**
One existing `auto-replenish` ID, default-off. No new HUD, mixin or packet path.
Pinned Meteor AutoReplenish/LiquidBounce ModuleReplenish sources and exact hashes
are recorded in `provenance/replenish-expansion.json`.

## Implemented batch

| Area | Actual behavior | Deliberate limit |
|---|---|---|
| Empty offhand | Opt-in tenth count1 component template; refill only after observing a nonempty stack | Enabled Auto Totem owns an empty offhand, including its warm-up; never infer from reserves |
| Unstackable replacement | Opt-in tools/items, wear ignored; optional enchant equivalence | All other components exact, including names/custom data; no inventory durability editing |
| Hotbar reserves | Opt-in fallback after main inventory, selected/target excluded | Empty targets only; relinquish moved source template to prevent ping-pong |
| Exclusions | Up to24 canonical namespaced item IDs, native edit/strict profile encoding | No tags/wildcards/commands; revisions invalidate templates and pending delay, including ABA |
| Reserve policy | Largest or smallest sufficient, stable ascending ties; threshold0 empty-only | SWAP, not merging: reserves for nonempty stacks must exceed threshold/current |
| Stable timing | Existing ticks or monotonic0–1000ms; zero tick wait is first eligible tick | Exact source/target count/component changes restart delay; one shared attempted click/tick |

Eight new explicit-only profile fields: `empty-offhand`, `unstackable`,
`same-enchantments`, `search-hotbar`, `excluded-items`, `reserve-order`,
`timing-mode`, `delay-millis`. Existing defaults retained. New opt-ins default off,
matching defaults true, order largest, timing ticks, milliseconds40. Threshold and
tick delay now accept zero. Profiles contain settings only, never templates.

The existing coordinator revalidates both player/menu views immediately before
vanilla `ContainerInput.SWAP`. Totem keeps priority; Anchor/Totem/Tool leases,
manual inventory keys, GUI/cursor/focus/pause, dead/spectator/world lifecycle and
held-use/attack guards remain in force. No forced selection, cursor repair,
server-state fabrication, retries outside the normal tick, or background clicks.

## Validation and limits

All six areas were implemented before combined tests. Local245 Python source
contracts pass. Local Java is unavailable; hosted JVM tests at implementation
`7b3a080`, run52533514410/job162532952470 passed6,059,732 Combined,
112,680 Inventory and2,706 Profile checks. That initial run's worlds failed at an
ABA fixture that lacked a client receipt barrier; those failures are retained in
provenance, not counted as acceptance. Production code did not need changing.

Fixture correction **814ced4**, [run52535125674](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52535125674),
**SUCCESS, eight affected jobs**:

| Target | Build | Runtime | Native launcher |
|---|---|---|---|
|26.2|373/374 archive entries|2,074 world assertions;140screens×30softwareframes|Install/update world + separate network-isolated restart world PASS|
|26.3|374/374 archive entries|2,074 world assertions;140screens×30softwareframes|Install/update world + separate network-isolated restart world PASS|

Both runtimes exercised all13 native settings at320x240 and an explicit8-field
profile upgrade. The39 added world assertions cover the selected batch and exact
profile/lifecycle cleanup. Core was correctly skipped in this fixture-only run:
its exact unchanged tree is validated by the initial implementation run above.
Distribution was skipped, **not fresh distribution/release acceptance**. Job IDs
and exact hashes are recorded in provenance. No full-suite rerun claimed.

Server-side fixture inventory edits establish initial/empty/worn stacks. Actual
actions must come from ordinary client ticks and server-accepted vanilla input;
fixtures check cursor, conservation, selected-source protection, custom components,
Totem ownership, ABA invalidation and exact profile restoration. Controlled emptying
is not natural item consumption/break proof, external-server proof or physical input.

Not full donor parity: no cursor-based combining/PICKUP/PICKUP_ALL, donor inventory
scheduler/cleanup integration, container/chest support or arbitrary hotbar shuffling.
The LB smallest-reserve ordering is adapted to conservative SWAP-only behavior, not
claimed equivalent to its merge planner. All-module migration remains incomplete.
