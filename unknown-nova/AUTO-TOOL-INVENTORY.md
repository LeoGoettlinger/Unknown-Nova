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

Combined local run:238 source contracts,62 CI-selection/workflow contracts,
155 launcher Python contracts PASS; diff check clean. Initial source checks caught
an accidental duplicate vanilla click site: refactored to a single shared guarded
commit method. A token-boundary assertion was corrected by retaining the original
context method order. No Java/Javac exists locally; hosted affected core/profile,
both target builds, native controls, server-backed inventory/bed world fixtures and
both native launcher paths are pending, not passes.

Exact source hashes and subsequent hosted evidence:
`../provenance/auto-tool-inventory-expansion.json`.
