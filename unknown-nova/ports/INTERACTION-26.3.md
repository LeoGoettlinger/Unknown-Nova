# Focused26.3 interaction and packet port

User priority after publishing the new26.2test release: make26.3 work. No additional donor modules or26.4.1 changes in this batch.

The published0.9.2beta is source dc08048/run52980261144 and remains a26.2-only test mod. See [`BETA-0.9.2-MC26.2.md`](../../BETA-0.9.2-MC26.2.md). This development port never edits its production Java/resources or published assets.

## Source changes

- `target_file_replacements` applies **only to26.3 and explicitly named existing source paths**, before ordinary namespace mappings. Missing reviewed callsites/path traversal fail closed. Full source inventory retained; no GUI/module exclusions.26.2 inputs and optional26.4.1 generation stay unchanged.
- Attacks/breaking use held-item **attack animation**, local swing and the new punch packet, mirroring actual vanilla bytecode. Interactions use held-item **interaction animation**, predicted source and no extra punch. Mixed mining/placement paths in Scaffold and Spawner Protect are classified individually, not globally rewritten as attacks.
- Spear piercing passes its animation to the actual game-mode method; this method already performs the swing and STAB route. Remove the old second swing rather than adding duplicate animation/packets.
- Successful item use is now owned by `LocalPlayer.itemUsed`, not the render-only hand renderer. Existing count/infinite-material success guards remain.
- Vehicle movement wraps its unchanged position/angles in `PositionAndRotation`, retains ground state and changes only intended Y coordinates. The packet accessor now targets `movingTo`, preserving yaw/pitch in its default position setter. Runtime accessor application remains unaccepted.
- AntiVanish passive record accessors migrate only in that consumer; observe the new punch type without adding any send route or altering heuristics.
- Candidate26.3 now wires the same baseline synthetic JUnit regression sources and test-only dependencies. They can run only after main compilation succeeds; a failed main build stays a failure, never replaced with stubs.

## Evidence and pending gates

Exact dependency declarations and selected vanilla instruction windows: [`migration/INTERACTION-26.3-API.json`](../../migration/INTERACTION-26.3-API.json), source26bfcc5/run52980454894/job164038171055. That preimplementation full build still fails113errors; API inspection is not compiler/runtime acceptance.

Local74source/provenance/GUI contracts and18CI-policy tests pass. Seven new source tests cover target/file isolation, semantic separation, mixed routes, passive observations, piercing, pose/accessor shape and fail-closed drift/path handling. Generated tree682Java paths; complete baseline plus the existing7declared helpers, zero exclusions. No runtime/network/mixin acceptance from source-string tests.

Fresh full26.2regression and26.3build required. Render/hand-render-state/legacy seed-worldgen and remaining API errors still block support; do not label26.3 compatible until measured. GPU/game, startup/mixins, real accounts/proxies and global release gates remain separate.

## Fresh measured result —056142d

[`INTERACTION-26.3-RESULT.json`](../../migration/INTERACTION-26.3-RESULT.json):26.2run52981218430/job164040756207SUCCESS (full build, Atlas/security/storage,115JUnit/0skipped).26.3run52981218410/job164040581416FAIL**74errors**, down from113(**39fewer**). No ported interaction/vehicle/passive consumer appears in the error inventory; not isolated/mixin/runtime acceptance. Exact declaration and vanilla call windows now confirm LocalPlayer.itemUsed.26.3JUnit cannot execute until remaining main-source errors are fixed.

Next-blocker signature inspection is wired against the actual target classpath: legacy noise/carver/feature classes, render-pass dispatcher/output targets, hand renderer/render state and entity invulnerability API. No source exclusion or guessed global namespace substitution; signatures alone will not count as a successful port.

First remaining-blocker report at47412bf/run52982582153/job164045115340 exceeded its bounded annotation budget, so only the first28000characters were transported; this diagnostic failure is not an API/build pass. Full compilation still executed and still reports74errors. The report now omits private generated helpers and bulk unused Feature constants, while retaining private hand injection targets and Entity invulnerability visibility. Both report parts must complete before using it as complete remaining-blocker evidence.
