> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Auto Tool: inventory and near-bed continuation

This follows [the selection batch](AUTO-TOOL-PARITY.md), not a full three-client
parity claim. One canonical Auto Tool ID; Legacy remains default. This batch adds
10 profile fields,32 module controls,276 total additive keys,27 required mixins.
Four reviewed support classfiles increase the finite archive cap364→368.

## Six implemented areas (before combined validation)

1. **Main-inventory candidates.** Dynamic can opt into36 own slots. The same
   enchantment/durability/item/Silk policies apply. Hotbar wins equal scores;
   inventory ties use ascending source order. Static/Meteor/Legacy never borrow.
2. **Fixed swap anchor.** First empty hotbar slot, otherwise selected slot. Real
   vanilla SWAP moves the candidate, preserving count/components and the occupied
   anchor's original. Subsequent candidates use that same hotbar destination.
3. **Guarded first-anchor restoration.** Quiet delay uses observed ticks; reverse
   the first source/anchor swap after inactivity. Chained swaps conserve the item
   multiset and original anchor occupant, NOT every original source position.
   Actual monotonic mining wear is allowed; count/other component changes or a
   replaced original source cancel ownership. No repeated stale restore attempts.
4. **Real inventory constraints.** Source defaults for sampled start50–100ms and
   click100–200ms ranges (each endpoint0–1000); optional NoMovement, NoRotation and
   NotBreaking. Stable request sampling, monotonic elapsed time and per-click
   spacing; repeated mining hooks cannot accelerate time. Inverted ranges fail
   closed. Mandatory cursor/menu/use/focus/liveness/creative safety stays enabled.
5. **Shared last-priority arbitration.** Same guarded vanilla click method and
   one-attempt budget as Totem/Replenish. Tool writes happen after their module
   ticks, never inside initial/continued mining hooks. Replenish yields during an
   anchored tool lease; Totem may preempt it. Manual selection, settings, GUI,
   focus, death/world/disable cancel rather than queue unsafe future writes.
6. **Near-bed gating.** Optional3–50 block eye-to-actual-BedBlock-center distance,
   default10. Loaded-only bounded cube scan, at most1024 positions per observed
   tick, cached bed validated every tick. No chunk requests, global hidden-bed
   inference, layer analysis or source scanner embedded. Search restarts on eye
   block/distance/world changes; pending/absent matches fail closed. Large radii
   may take many ticks or never finish during continuous movement.

## Explicit differences / unfinished integrations

Visible vanilla hotbar selection only; SilentHotbar and Meteor InfinityMiner are
still absent. InventoryConstraints' full scheduler, CloseDelay, MissChance,
SlotMultiplier/travel timing and legacy donor tick-to-ms config conversion are
not migrated and have no no-op controls. Near-bed is a bounded independent
predicate adapter, not the complete layer-aware global BedBlockTracker.

GUI/focus/manual/settings/world/disable cancellation may leave a tool in its
last borrowed slot rather than send an unsafe restoration. No inventory writes
are made after ownership is abandoned. Client-predicted vanilla transactions do
not constitute a separate network acknowledgement protocol. Hosted scenarios do
not certify physical input, GPU pixels, external servers or every source module.

## Validation

**Final fixture commit`0eee203`, [run52410988777](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52410988777):
SUCCESS8/8selected.** Production client unchanged since`0bea724`.

| Affected check | Minecraft26.2 | Minecraft26.3 |
| --- | --- | --- |
| Production archive | PASS367/368entries; job162122855963 | PASS368/368entries; job162122855817 |
| Native controls + disposable world | PASS140screens×30software frames;2005world assertions; job162123243939 | PASS140screens×30software frames;2005world assertions; job162123243990 |
| Native install/world/update | PASS job162123243862 | PASS job162123243925 |
| Network-isolated restart/world | PASS separate step in same native job | PASS separate step in same native job |

Both runtime annotations show `UNKNOWN_NOVA_AUTOTOOL_SCREEN_PASS` with all32
actual controls and strict29-field upgrade, plus final
`UNKNOWN_NOVA_WORLD_SMOKE_PASS:2005 assertions; AutoTool inventory+near-bed fixture completed`.
The dedicated earlier inventory marker is outside retained annotation tails;
fixture completion is explicitly present in the final observed marker. Actual
world checks cover empty/occupied anchors, chained restoration and server item
conservation, real forward-input/NotBreaking suppression, nearby bed creation/
removal, repeated-hook read budget, manual slot/source-edit/GUI cancellation.
These do not make every untested combination a certified scenario.

### Affected core and distribution evidence

All3 affected suites PASS at`0bea724`,
[run52408631151](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52408631151),
job162115043560: **Combined1336371 /Inventory26653 /Profile2585**.
The complete core tree is unchanged through final fixture commit:
`c324090df373071f32c457a40a4640605acd1303`. That overall run failed later world
compilation, not core. Final core was SKIPPED, not a new pass.

Both standalone distribution probes PASS`072f485`,
[run52410438394](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52410438394),
jobs162121547037(26.2)/162121546924(26.3). The overall run failed the old immediate
world assertion. Final standalone distribution was SKIPPED; builder/client
production inputs remain unchanged. Separate final native restart paths did run.

Local checks: **238 source/62 policy PASS**,155 launcher Python tests at the first
combined run; **28 affected release-builder tests PASS** after the authentication
fix. `git diff --check` clean. No local Java/Javac; hosted JVM/game evidence above
is separate from Python integrity tests.

### Failures retained and corrected

- Initial source checks caught a duplicate vanilla click site; refactored into
  the existing single guarded `commitSwap` path, not separate coordinator logic.
- `0bea724` world/launcher companion compilation failed: removed `Blocks.RED_BED`.
  `4e4a2ba` resolves an actual bed from each target's registry instead.
- `4e4a2ba`/`072f485` world assertion read the server immediately after a predicted
  client restoration. `0eee203` waits up to40 observed ticks for the **same exact**
  authoritative source/anchor/item-count condition; original conservation checks
  remain, with slot details on timeout. Both full targets/native restarts pass.
- Native26.3 descriptor preparation at`4e4a2ba` failed GitHub API HTTP403 rate
  limit. `072f485` uses CI's short-lived token only for exact`api.github.com`, as
  an unredirected header. Tests cover no forwarding even to same-host redirects,
  no credentials on other hosts/ports, and unauthenticated behavior without a
  token. No credentials stored in artifacts. Both standalone probes then pass.
  Earlier standalone26.2 preparation also failed without detailed diagnostics;
  a targeted rerun was refused, not presented as a pass.

Exact source hashes, job IDs, historical failures and limits:
`../provenance/auto-tool-inventory-expansion.json`.
