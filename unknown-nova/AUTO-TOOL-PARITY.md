> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Auto Tool: consolidated donor selection batch

Historical selected scope below. The subsequent implemented/tested inventory and
near-bed continuation is recorded in [AUTO-TOOL-INVENTORY.md](AUTO-TOOL-INVENTORY.md);
its current totals are32 settings/276 additive keys/cap368. Earlier missing-scope
statements below describe this selection batch, not the later continuation.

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

**Final fixture commit `cd1c506`, [run52392022749](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52392022749):
SUCCESS, all8 selected jobs.** No production source changed after `c0cf8e7`.

| Selected check | Minecraft26.2 | Minecraft26.3 |
| --- | --- | --- |
| Production build/archive | PASS363/364entries; job162058880710 | PASS364/364entries; job162058880706 |
| Native controls + disposable world | PASS140screens×30software frames;1985world assertions; job162059543922 | PASS140screens×30software frames;1985world assertions; job162059543907 |
| Native launcher install/world/update | PASS job162059543898 | PASS job162059544025 |
| Network-isolated native restart/world | PASS same launcher job, separate step | PASS same launcher job, separate step |

Both runtime annotations contain `UNKNOWN_NOVA_AUTOTOOL_SCREEN_PASS`: all22
actual native controls, canonical ID lists, strict19-field upgrade and four
no-world model lifecycles. The world fixture uses real server-created enchanted
tools and received inventory; it exercises preferences, selection/return/filter/
delay/context checks, both actual vanilla mining entrypoints and independent
authoritative block/protected-item assertions. Final additions exercise item
blacklist, block whitelist allow/deny and Ancient Debris Fortune exclusion.
`testAutoToolUnion()` is unconditionally invoked in the successful world body;
both final `UNKNOWN_NOVA_WORLD_SMOKE_PASS:1985` markers were observed. Its dedicated
union marker falls outside retained24KB annotation tails and was not separately
retrieved; a missing log excerpt is not presented as observed evidence.

### Affected core evidence, not skipped-job credit

- CombinedContracts **282583 PASS**, `b31c1f8`,
  [run52389801250](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52389801250),
  core job162051365429. That job/run failed later ProfileContracts; the Combined
  result alone is passing. ToolRules blob `ef591a73b53db4d29e829b4839e392877cd19e7d`
  and ToolTiming blob `106d1820b2a1c421d0b9b950ecc4ce4ba69bb546` are unchanged.
- ProfileContracts **2535 PASS**, `33717fd`,
  [run52390116735](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52390116735),
  job162052416252. The complete core tree remains
  `675014c5761e57547ed40dfb9ff6301de6e3ec09` through the final fixture commit.
- Final core and standalone distribution jobs were **SKIPPED**, not fresh passes.
  Native launcher paths above were selected and passed; they do not turn the
  separate skipped distribution probe into evidence.
- Local combined checks: **234 source,61 CI-policy,27 affected launcher-release
  tests PASS**; `git diff --check` clean. These are not Java/game substitutes.

### Failures retained and fixed

1. Initial `b31c1f8` rejected namespaced resource-ID strings through the old
   friend-name codec. `33717fd` adds strict canonical `r:` lists **only** for the
   exact three AutoTool resource-list keys; `n:` friend semantics stay unchanged.
2. Both Fabric targets at `33717fd` lacked five ore BlockTags constants.
   `c0cf8e7` uses the explicit18 pinned Meteor ore blocks, excluding Ancient Debris.
   Both builds then passed. Its
   [run52390598133](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52390598133)
   also passed both runtime/world paths with1984 assertions each, but skipped
   native launcher jobs. The final expanded fixture run above supplies that
   previously missing native evidence.

Machine-readable job IDs, source SHA-256 fingerprints, donor hashes and exact
remaining limits are in `../provenance/auto-tool-expansion.json`. Scope remains
hosted synthetic input/software rendering and disposable integrated singleplayer,
not physical input, hardware GPU, external-server or all-module certification.
