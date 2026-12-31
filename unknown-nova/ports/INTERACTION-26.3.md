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

## Next hand/render-state batch — fresh build pending

Complete bounded declaration transport now succeeded at54e43d7/run52983276111/job164047418674 (43287characters, both steps success); full compile remains FAIL74. [API evidence](../../migration/HAND-STATE-26.3-API.json). Five narrowly scoped adaptations are prepared: GL DSA class/field-owner together, two-state first-person Hands callback with snapshot main arm, unchanged swing descriptor/fallback on the new owner, optional character swing description with main/off-hand-to-arm mapping, and public invulnerability-time getter retaining the ten-tick comparison. No blanket namespaces or deleted modules. Seven additional source-only contracts pass; local total82source/20CI-policy checks. Full exact-target compilation and mixin/game application are pending, not accepted.

Skin-hand rendering now owns substantially different state/hand submission; it is deliberately not renamed blindly. Ghost/Atlas shading, explicit render-pass/offscreen output handling and the structurally changed worldgen pipeline remain substantive blockers. Existing held-item source substitution is preserved but its actual render-state privacy behavior is not accepted by these source tests.

### Measured next-batch result

[13ab11f/run52984185662/job164050475760](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52984185662): full26.3main compile **FAIL62errors**,12fewer than74. Both declaration parts and SDL/media/postfx source checks pass; JUnit still blocked. [Canonical result](../../migration/HAND-STATE-26.3-RESULT.json). Only bounded error excerpts/count were retrievable; full log download returned EOF and compact-detail annotations were unavailable, so complete absence of reviewed files from the error inventory is not asserted. The new PlayerRenderState declaration confirms `public AvatarRenderState avatarRenderState`. Same-source26.2baseline run52984185637 was superseded/cancelled by the launcher-diagnostic push, not accepted as a fresh success; prior54e43d7/run52983276040 full26.2run passed.

## Explicit render-pass batch (fresh full build pending)

Four path-scoped26.3adapters now use explicit passes/attachments: RenderBridge, icon capture, ShaderOverlay and ShaderEspPass. [API/limitations](../../migration/EXPLICIT-RENDER-26.3-API.json). Prepared frames remain alive through encoder submission; pass/frame resources close under exceptions, icon/outline queues remain isolated and reset in finally. Icon cell RenderArea keeps flipped Y and cell bounds; no full-atlas clear workaround. ShaderOverlay submits its depth clear before the on-top pass. Offscreen outlines no longer mutate nonexistent global output targets. Remaining icon-clear overload, hand aura, skin-hand, shading and worldgen are not hidden or disabled. Six source-only contracts added (88total),20CI-policy/5candidate-check tests pass locally. Fresh actual-classpath main compilation and26.2regression required. Blocker scan also includes CommandEncoder/RenderArea declarations and omits unused private static constants to stay bounded.

### Fresh explicit-pass result —5012d95

[Canonical result](../../migration/EXPLICIT-RENDER-26.3-RESULT.json):26.2run52989480315/job164068409688SUCCESS,115JUnit/0skipped plus actual full build/Atlas/security/storage.26.3run52989480519/job164068175219FAIL**46compiler errors**,16fewer than62. RenderBridge, ShaderOverlay and ShaderEspPass are absent from the compiler file inventory, not isolated/GPU/mixin acceptance. ItemIcons retains its unresolved subregion-clear error. Actual CommandEncoder and RenderArea declarations now confirm the explicit attachment/area overload used. The repeated-source summary has doubled per-file counts; use only the explicit46error notice for totals.

Next read-only diagnostic captures only selected hand submission, vanilla icon-slot rendering and backend clear instruction windows. This avoids guessing the new clear integer's order/meaning or replacing bounded cell clearing with a destructive full-atlas clear. Two bounded parts, no game execution. This diagnostic addition is not another completed port; local total89source contracts after its single source-contract test.

## Verified render-semantics follow-up (fresh compile pending)

Selected instruction windows at6d8a094/run52990869104/job164072872313 transported24799characters successfully; main compilation still failed. [Evidence](../../migration/RENDER-SEMANTICS-26.3-API.json). The icon-clear extra int is **last**, used as framebuffer mip level; preserve cell rectangle and use mip0, unlike the destructive whole-texture overload which disables scissor/loops mip levels. Skin rendering now wraps the shared `renderPlayerHand` path (map hands delegate to it), uses render-state skin/id and public model renderer lookup, and restores temporary snapshot mutation in finally. No removed dispatcher shadow or duplicate map hook. Minimized privacy cleanup uses actual Window.isIconified; seed RandomState creation reorders only its same lookup/seed/settings arguments.

Seven more source-only contracts added:96source/20policy/5candidate checks pass locally;682Java/zero exclusions. This is not a fresh full compile, skin/mixin/GPU/window test or working worldgen. Full26.2/26.3checks must run on the new implementation before any support claim.

### Semantic follow-up result —97f039d

[Canonical observation](../../migration/RENDER-SEMANTICS-26.3-RESULT.json):26.2run52992285099/job164077794545SUCCESS115JUnit/0skipped/full build/Atlas/security/storage.26.3run52992285128/job164077623911stillFAIL; check-run reports exactly50annotations and the returned set lacks the authoritative error-count/inventory. Do not infer41or any reduction from callsite changes. Last authoritative total remains46at5012d95.

To reserve default annotation budget for actual compiler results, historical gameplay/prediction bulk probes are now workflow-dispatch diagnostics; the current blocker API/selected renderer code probes and mandatory full compile stay active. No modules/tests are skipped to make the build green; omitted diagnostic refreshes are not newly accepted API evidence. Local97source/21policy/5candidate/5production-wrapper tests plus89actualUItests/build/audit0pass.

### Recovered authoritative count —dc9f7a6

26.3run52993566796/job164081955981FAIL**41errors** (5fewer than46); compact4878character error inventory transported completely. The semantic icon/skin/window/RandomState callsites no longer appear in the inventory, not runtime acceptance. Same-source26.2run52993566841/job164082266871SUCCESS115JUnit/0skipped/full build/Atlas/security/storage. Canonical follow-up recorded in RENDER-SEMANTICS-26.3-RESULT.json.

Next read-only renderer phase inspects actual GameRenderer hand-pass boundaries, material/baker shading, explicit render-type factories and heightmap/state solidity predicates. Actual baker namespace discovered from compileClasspath, not guessed. Legacy hand/icon bytecode remains selectable with novaRenderBlockerPhase=legacy-hands; mandatory main compile retained. No additional implementation/support claim from this diagnostic change.

### Explicit ghost-model pass

7e863e8 geometry report succeeded; full26.3still41errors,26.2run52995066737SUCCESS. GhostBlocks now prepares frame before pass, binds defaults, renders all existing custom/chest submissions into the main color+depth without clear, closes pass and submits before disposing frame. Existing finally restores render state. Source-only contracts100PASS; fresh compile/GPU pending.

Do not replace emissive(false) with new single-argument factory: bytecode supplies true. Do not assume isSolid equals blocksMotion: actual method returns legacySolid. MaterialInfo shadeDirectionOverride caller semantics still unresolved. Evidence/provenance: migration/GHOST-PASS-26.3-API.json.

### Hand capture ownership and npm-ci lock writer

26.3HandAura now wraps actual vanilla CommandEncoder.createRenderPass attachment selection and whole renderItemInHand completion. Vanilla still owns/prepares/draws/closes the frame once; composition waits for pass/frame closure and encoder submission. Original-body shader therefore replaces rather than duplicates the hand. Removed global output overrides; exceptions reset capture without composition; inactive/invalid-shader early fallback preserved. Target/path-scoped,26.2unchanged;104source contracts/682Java/zero exclusions; full compile/mixin/GPU pending. HAND-CAPTURE-26.3-API.json records exact bytecode provenance and limits.

Launcher attempt4Windows+macOS both rejected yarn mutation; local npm10.9.9ci alone reproduced platform-native export rewrites with win32/x64 and darwin/arm64 overrides on Linux, scripts disabled. npm11.21.3also reproduces. Root cause in Arborist hidden-lock save also writes previously loaded Yarn export. Exact Yarn export/Bun export config archived outside active npm project; Bun/Nix lock retained, no reset/bypass. Three isolated post-archive npm10.9.9installs (Linux/Windows/macOS overrides) exit0 and preserve all fixture inputs, no root Yarn file generated; not native OS acceptance. Phase checkpoint diagnostics and attempt5fresh packages requested. See LAUNCHER-NPM-CI-LOCK-WRITER.json.

Follow-up e933e37:26.3run52998472723/job164098404685FAIL**34errors** (40→34); HandAura no longer in compiler inventory, not mixin/GPU acceptance. Same-source26.2run52998472883/job164098617792SUCCESS115JUnit/0skipped. Refined capture submission: wrap vanilla RenderPass.close to submit **after pass close but before PreparedFrame disposal**; only compose after whole hand method succeeds/restores matrices, final cleanup resets capture on exceptions.

ShownChunk now uses actual26.3BLOCKS_MOTION_IN_HEIGHTMAP tag for its two former blocksMotion callsites, intentionally current target terrain classification, not guessed legacySolid equivalence. Excludes the vanilla fluid-OR to retain snapshot fluid filtering; packing/limits/terrain whitelist/ice sentinel unchanged. SNAPSHOT-MOTION-26.3-API.json records semantic decision/runtime limits.108source contracts pass; fresh compilation pending. Next read-only materials phase discovers actual FaceBakery/shadeDirectionOverride consumers from class symbols and inspects relevant methods/render-type lambdas, retaining legacy phases selectable and mandatory full compile.

Material-consumer report b6199ae/run52999155702/job164100697875 succeeded and full compileFAIL**32errors** (34→32); HandAura/ShownChunk absent from inventory;26.2run52999155736SUCCESS. Actual BlockModelLighter resolves nonnull shadeDirectionOverride then actual direction if null. Both GhostBlocks and AtlasModels now follow that resolution while preserving existing brightness weights. RenderTypes.breezeEyes demonstrably invokes **same emissive BiFunction with false**, unlike default true; use that alias for both ghost block/chest draws to preserve no-outline behavior. Current entityTranslucentCull factory retains entity_translucent_cull_item_target label and current OIT/lightmap/overlay/sorting setup; WornCharacter ghost layer ported, solid/decal untouched. MATERIAL-CONSUMERS-26.3-API.json records exact evidence/hash/limits.112source contracts,682Java/zero exclusions; fresh full compile and actual GPU/resource-pack/OIT acceptance pending.

48de6f4follow-up:26.3run53000312961/job164104572181FAIL**28errors** (32→28); AtlasModels/WornCharacter absent, latent GhostBlocks chest submitModel trailing-null signature error now exposed. Remove only obsolete final crumbling argument; retain UV sprite/outline/tint/light/pose, exact-target declarations requested alongside next terrain APIs.26.2run53000312982/job164104798030SUCCESS.114source/22CI-policy tests,682Java/zero excluded; new full compile pending. Next read-only terrain phase discovers actual OreFeature/WorldCarver/registry/context declarations and buildTerrain async pipeline rather than removing old noise/surface/carving steps without proof.

Launcher attempt5sourcee933e37/run52998472847: UI164098405138/Linux164098608340/**Windows164098608400SUCCESS**. Windows checkout/npm-ci/frontend/native/production phase annotations all tracked_inputs_clean=true; final PE x86_64 and strict input gatePASS. This is fresh hosted confirmation of npm/Yarn archival fix, NOT installer/account/game/restart/signature/SmartAppControl acceptance. macOS164098608296now in_progress frontend/native regressions. No new public release.

Next continuation ed60f05/run53000891356/job164106512155FAIL**27errors** (28→27), now **only SeedWorldgen and OreSpec**, chest signature absent. Full terrain bytecode confirms async buildTerrain includes fill→surface→carvers and NoiseChunk ownership; parent ore records/material bootstrap/region nullability need deeper inspection before replacing old manual stages. TERRAIN-PIPELINE-26.3-API.json records exact declarations/bytecode hashes. Expanded bounded read-only terrain inspection accordingly; no generation phases disabled.

Launcher attempt5run52998472847now **overallSUCCESS**: UI164098405138/Linux164098608340/Windows164098608400/macOS164098608296allSUCCESS. macOS phase annotations confirm clean checkout/npm-ci/frontend/native/production plus Mach-O arm64 final architecture/strict-input checksPASS. Still unsigned internal candidates, no install/game/restart/signature/SmartAppControl/public-release acceptance. Separate migration52998472881failed because macOS164098619751cancelled; not relabelled as successful. Candidate macOS independently ran workspace regressions and packaging.

### Whole terrain pipeline and typed ore port

5f2d798/run53004998212/job164120345465retains27errors but complete ownership declarations46848chars/bytecode48808chars prove vanilla region-null path still resolves all neighboring carver biomes, runs all carvers and applies mask before NoiseChunk close. Now26.3uses direct FEATURE/CARVER registries plus vanilla MATERIAL_CONDITION/MATERIAL_RULE bootstraps; whole buildTerrain after createBiomes replaces old manual noise/surface/carver staging and old cache/context. TERRAIN status only after future join, failures propagate; no stages omitted/repeated. OreSpec now selects typed OreFeature and public inherited accessors/BlockReplacement records, preserving all strict placement/biome/tag/unknown-format checks.122source/22policy contracts pass;682Java/zero modules or GUI excluded; actual generation and fresh full compile pending. Full hashes/rationale/limits in TERRAIN-PIPELINE-26.3-API.json.

Launcher attempt5three-OS unsigned candidate artifact IDs/sizes/GitHub envelope digests recorded in LAUNCHER-PACKAGE-ATTEMPT5-RESULT.json. Metadata only, not locally downloaded/rehash/installer execution/signature acceptance; no release published.

Full-source follow-up: f661eff/run53005938572/job164123521512SUCCESS, including115synthetic integration tests/zero skipped. Exact-target source-built browser and all682Java/no exclusions compile. `migration/SOURCE-PORT-26.3-COMPILE-RESULT.json` records the completed steps. Registry bootstrap, actual generation/ore/biome/tag parity, mixin injection and native GUI/GPU/input are still unaccepted. The launcher distribution verifier now targets Spectre and will inspect the actual built26.3JAR in the next CI; this does not authorize publication.
