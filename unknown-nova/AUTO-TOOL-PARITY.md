# Auto Tool: consolidated donor selection batch

This expands the existing `auto-tool` identity; it does **not** declare every
source module or every AutoTool integration complete. Donut's pinned keybind
module registry has no separate AutoTool. Meteor and LiquidBounce are compared
against their checked-in source, with hashes in `../provenance/auto-tool-expansion.json`.

## Implemented behavior, not settings-only placeholders

Six substantive areas were implemented before combined testing:

1. **Named selection models:** the old Nova base-speed/drop-tier/durability policy
   remains default. Meteor scoring and LiquidBounce Dynamic/Static are explicit
   opt-ins under the same canonical ID. Static slot uses human hotbar1–9.
2. **Enchantment-aware scoring:** Meteor base speed×1000, Unbreaking/Efficiency/
   Mending tie weights, Fortune/Silk/None preference and shears/leaves/wool plus
   sword/bamboo exceptions. LiquidBounce uses efficiency-squared speed addition,
   capped1024, its >2 durability rule/ignore toggle and nearby-slot tie preference.
   As in the donor, Dynamic may prefer speed over correct drop tier; Legacy keeps
   its old correct-drop-tier gate.
3. **Enchantment candidate policies:** Meteor Silk for Ender Chest and Fortune
   ores/crops (not Ancient Debris); LiquidBounce's independent SilkTouchHandler
   with both filter modes and four source-default block IDs. These select tools;
   unavailable required enchantments do not automatically forbid mining. Only
   explicit anti-break below cancels mining.
4. **Lists:** item and block whitelist/blacklist controls using canonical,
   deduplicated namespaced registry IDs. No tags/wildcards/executable strings.
   Lists are bounded24 entries/640 characters. Unknown/mod IDs remain harmless
   nonmatches; syntax validation does not load registries/chunks or resolve IDs
   across servers. Combat friend-name normalization remains separate.
5. **Timing and ownership:** per-block switch delay, quiet return delay, unchanged
   manual-slot priority across held attack/missed targets, revision-aware settings
   cancellation, immediate GUI/focus/world/disable safety cleanup. Repeated input
   and tick hooks in the same tick cannot consume the delay. Idle return delay
   applies while the target context remains safe; losing context restores at once.
6. **Real anti-break pre-action hooks:** damage threshold rejects unsafe candidates
   and cancels both initial and continued vanilla mining if the selected tool is
   still protected. It never forges released keys. Safe alternatives remain
   selectable; manually chosen slots are not overwritten by restoration. Includes
   require-sneaking and a conservative40-observed-tick combat pause after outgoing
   entity attack or received hurt; not a fabricated user combat flag.

19 new profile fields,22 total module settings,266 additive keys overall,
54 modules/36 HUD cards,27 required mixins. Exactly3 new support classes with a
finite archive cap364. Models/filters never perform inventory SWAPs, generate
chunks, issue commands or alter item stacks.

## Still missing / deliberate differences

- LiquidBounce inventory consideration, AnchoredHotbarSwapController and its
  InventoryConstraints have not been migrated. No fake enabled setting is exposed.
- LiquidBounce SilentHotbar server-only selection/restoration is absent; this batch
  uses visible vanilla selection and normal synchronization. Its RequireNearBed/
  BedBlockTracker integration is absent as well.
- Meteor InfinityMiner scheduling/integration is absent.
- Combat pause is the documented local40-tick policy, not the entire donor
  CombatManager framework. Full donor event ordering and settings defaults are
  not claimed: canonical Legacy/restoration defaults remain backward-compatible.
- Donor unbounded list/delay settings are finite here. Static bypasses dynamic
  item/enchantment scoring, as in its donor; shared block filter and explicit
  anti-break still apply. GUI/focus/context loss cancels pending actions rather
  than allowing deferred work against stale targets.
- Historical donor implementation quirks are not imported as bugs: sword/bamboo
  handling is reachable, wool exceptions require shears, and anti-break suppresses
  actual actions rather than changing attack binding state.
- No universal physical-input, hardware GPU, external-server, release or full
  three-client-union certification follows from synthetic hosted tests.

## Validation

Combined source/core/profile/native/dual-target world fixtures are included.
Results will be recorded after hosted execution; pending checks are not passes.
The world fixture uses real server-created enchanted tools and received inventory,
selection/return/filter/delay/context checks, and both actual vanilla mining
entrypoints with independent authoritative block and protected-item assertions.
