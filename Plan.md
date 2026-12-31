> **Staff/Freecam/Chunk follow-up · 2026-12-05:** Existing Staff List now has a private per-server Observed roster mode with received-UUID binding, donor evidence engine and default-off correlated completion checks; legacy Donut-list source retained. Existing Freecam gains sprint boost, diagonal normalization, optional pitch movement, menu/pause guard and bounded finite camera coordinates. Typed chunk/light accessors adapt 38 existing callsites in nine consumers for confirmed26.3 record APIs. Local source/provenance tests60PASS and CI-policy17PASS. Fresh26.2 run52958825066 at ef3a04f passes full build and89donor/integrationJava tests/0skipped (36new).26.3 run52958824940 fails113 (down from151); new staff/freecam/chunk-boundary files are absent from compiler-error file inventory, not isolated/runtime success. [Recorded evidence](migration/DONUT-STAFF-FREECAM-RESULT.json). Runtime acceptance remains false. No duplicate modules, no six-feature acceptance or release claimed.

> **Sound follow-up · 2026-12-05:** Advanced donor capture/rules/zones/UUID trust/server profiles/cards/audio/markers/redacted exports are now wired into the existing Sound Detector and Spectre settings/alert bridge. Exact 26.3 API evidence confirms the target-only wax constant rename. Fresh 26.2 run52955971014 at6343323 passes the full build and all 53 donor CPU tests (0 skipped); local migration contracts 54 pass and CI-policy 17 pass. No runtime acceptance. After confirmed wax/chunk-accessor adaptations, 26.3 run52955970984 still fails151; no new sound files in its compiler-error file inventory. [Recorded evidence](migration/DONUT-SOUND-FOLLOWUP-RESULT.json). See [details](migration/DONUT-INTEGRATION.md#advanced-sound-follow-up-2026-12-05). Seed-prediction Block ESP is not equivalent to the existing loaded-block scanner and remains missing. No new release or six-feature acceptance claimed.

> **Latest scope · 2026-12-05:** Donut integrations first, enhancing existing equivalents. Focus **26.2 and 26.3**; **26.4.1 is deferred**, not a current release prerequisite. Selected redesigned logo is now connected to menu/splash/HUD/workspace rendering and app icons. See [current batch and remaining gaps](migration/DONUT-INTEGRATION.md). Earlier three-target requirements/evidence below are historical. Launcher release requested; current package/signature/game gates remain unaccepted.

> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

# Unknown Nova — current migration plan

## User-approved foundation and UI decisions

1. Keep a verified complete copy of the pre-Spectre mod, then replace the original mod directory with the uploaded Spectre source.
2. Keep **Spectre's ingame GUI/UI**. The previous request to design another Nova ClickGUI is superseded.
3. Rebuild launcher from uploaded **LiquidLauncher0.8.0**. Keep donor layout/components; adapt branding and Nova client services only. No bespoke Nova home/sidebar/news cards.
4. Current required versions: **26.2, 26.3**; **26.4.1 deferred**. Port code only where actual integration/version differences require it.
5. Use updated LiquidBounce, Meteor and Donut archives from main944f00f. Combine meaningful existing behavior/settings on Spectre, not three independent duplicate registries.
6. Prefer a batch of six substantive combined features before joint tests. First establish a fresh foundation baseline; an imported module count is not six newly combined features.
7. Test affected and transitive paths. Old/skipped tests are not current acceptance. The user now requests a release after security and version-support completion; technical gates still block publication.

8. Preserve convenience: persist accounts/tokens and authenticated proxies after inspecting donor implementations. Rebrand the mod without replacing its GUI; improve exact-target ports and keep active Markdown current.

9. New correction: make persistence safer without removing convenience, finish all three exact-target ports, then release. Authorization is recorded separately from technical acceptance in `migration/RELEASE-GATES.json`.

## Completed source changes in this phase

- Verified full old mod backup: `backups/pre-spectre-9ecfb14/unknown-nova/`.
- Actual Spectre source installed at `unknown-nova/`; GUI/imgui layout preserved; only documented writable-path/status references, brand string literals, resources and default accent are adapted.
- New LiquidLauncher0.8 UI restored, including donor CSS/layout. Closed Nova service adapter, original components, no older embedded shell.
- Updated native upstream code imported/merged while retaining Nova integrity, keyring, offline and instance boundaries. Native compilation/workspace tests passed on Windows/macOS/Linux (a210bc5/run52857869659); account/game/package acceptance remains pending.
- Source/backup/style provenance checks, real client-compiled new-App test and new bridge regressions added. Prior old-UI safety tests preserved in the backup, not claimed against the new UI.
- OS-vault-backed AES-GCM persistence now supersedes plaintext format-3 storage; full 26.2 and real Windows/macOS/Linux vault fixtures passed. Nova mod branding and SDL-native window/icon/owner-handle and authlib service ports implemented; see `migration/PERSISTENCE-REBRAND.md`.
- Release requested; publication remains blocked until the actual new implementation and all requested targets pass their technical gates. No stale beta reuse.

## Next acceptance gates (not completed)

- Spectre26.2 build and Atlas CPU baseline passed (99577ee/run52854397368); actual game/GUI validation remains pending. Unchanged upstream validation files are historical evidence only.
- Complete experimental Spectre source/render/SDL/mixin ports and runtime tests for26.3 and26.4.1. Exact-target compile projects and pinned source-built browser dependencies are now present; no version-string-only fallback.
- Finish secure mod-management and remaining supported launcher settings in original donor surfaces; current unsupported bridge actions fail explicitly.
- Real-account/OS-keyring/native-window/game/package acceptance. Native three-OS compilation/unit checks are passed, not a substitute for those runtime checks.
- Verify persistent ingame accounts/tokens/authenticated proxies through real restart/refresh/connection flows. OS-vault-backed encrypted persistent files replace the sensitive plaintext design; no session-only fallback or extra browser/addon opt-in JVM requirement. Lyrics remains off. Complete browser/native/Windows ACL review.
- Compare overlapping Spectre/donor behavior, implement the first coherent six-feature merge batch, then its focused tests.

See `unknown-nova/NOVA-MIGRATION.md`, `migration/SOURCE-IMPORT.json` and `launcher/LIQUIDLAUNCHER-FORK.md`. The previous plan is retained at `migration/history/Plan.md`.

Scoped current evidence: [`migration/VALIDATION.md`](migration/VALIDATION.md). The first substantive six-feature donor integration is still outstanding, not silently counted from imported source.

Current security batch: [`unknown-nova/NOVA-SECURITY.md`](unknown-nova/NOVA-SECURITY.md). Experimental version-build boundaries: [`unknown-nova/ports/README.md`](unknown-nova/ports/README.md). No new six-feature donor merge is claimed by this security/version batch.

SDL continuation: [input/platform implementation and acceptance limits](unknown-nova/ports/INPUT-PORT.md). All636 inherited production sources remain, plus seven declared helpers. Current253 input/ownership assertions,35 migration/source checks and15 CI-policy checks pass.59b54a1/run52887943363 baseline passes; full newer builds52887943300 still fail151 /321 although the actual-classpath SDL platform check passes on both. Native/renderer/mixin/runtime acceptance is still required. This port batch is not counted as the outstanding six-feature donor gameplay merge.

Media/dialog continuation: [native integrations and exact acceptance limits](unknown-nova/ports/MEDIA-INTEGRATION.md). Profile/image/proxy selection, desktop links, public media texture upload, quaternion rotations and options-menu construction are ported together.2074 CPU pixel checks pass; actual-classpath media/dialog type-check passes on both targets. Remaining renderer/pipeline/worldgen/API work blocks the full builds and release.

Renderer continuation: [pipeline/encoder integration and measured limits](unknown-nova/ports/PIPELINE-PORT.md).Six existing render paths retain their settings/GUI while receiving version-specific compiled-pipeline lookups, uniforms, attachment layouts/formats and encoder ownership. Three complete post-effect paths now type-check on both exact targets; full builds remain151 /321 failures. This is not six accepted donor gameplay features or GPU/game acceptance.

## Later explicit request:26.2 mod-only testing beta

Published [0.9.1-nova-beta.1+mc26.2](BETA-26.2.md), source2ff2345. Fresh source/build/package and three actual native vault jobs passed in52943826532; the final draft-lookup step failed and left a private draft. Separate52944410174 passed byte-for-byte remote checks before/after publishing that same prerelease. Full migration, stable, launcher and newer-target gates remain false. No regression-free/native-game acceptance claimed. Follow-up45 migration/source and17 CI-policy tests pass locally.

Additional transitive launcher check found a high-severity `ws` dependency advisory (not a change to26.2 production Java). Narrow8.23.4 lockfile update: local npm audit0 findings,89 UI tests pass, UI build passes. Hosted follow-up required; no launcher release. Continue remaining151 /321 newer-target API errors, without folding those overlays into26.2.


## Current Donut/branding batch (latest, overrides old pending-batch notes)

See [inventory, concrete changes and remaining gaps](migration/DONUT-INTEGRATION.md) and [machine-readable fresh evidence](migration/DONUT-BATCH-RESULT.json). All 20 Donut module fields are mapped; new Sound Detector and Progress Bar integrated, held-item privacy enhances existing No Inv Leak. Complete donor setting parity/six accepted features are not claimed. Selected logo is actually wired to menu/splash/HUD/workspace; palette and all app icons updated without replacing donor layouts.

780ced3/run52948566379: full26.2 foundation SUCCESS; 38 donor CPU tests PASS,0 skipped. ca3c06f/run52947693046: actual launcher UI/nativeLinux/Windows/macOS SUCCESS, with new artwork. Source50/CI17/UI89 tests pass locally. 26.3 remains failing (780ced3/run52948566503:152 compiler errors); 26.4.1 deferred. No new launcher or mod release from this batch; package/signature/game/account gates remain unaccepted.

## Current Block ESP enhancement

The existing scanner now has an opt-in explicit-seed original ore source, not a replacement or duplicate module. See [implementation and unaccepted runtime gates](migration/ORE-PREDICTION.md) and [exact-target API evidence](migration/ORE-PREDICTION-API.json).26new Java cases and5source contracts added; fresh integrated full builds pending. Prior89JUnit/26.2success and26.3failure113 remain scoped historical evidence, not acceptance of this change. No launcher/beta changes or publication.

Block ESP fresh result: **c2435e4**,26.2run52978253601/job164030953748SUCCESS,**115JUnit/0skipped** (26new).26.3run52978253589/job164030907179FAIL**113errors**; new prediction files absent from error inventory, not isolated/runtime acceptance. Local65source/17policyPASS. [Canonical evidence](migration/ORE-PREDICTION-RESULT.json). Generation accuracy/tag isolation/lifecycle and GUI runtime remain unaccepted; no launcher/beta change or release.

## Latest user request: release now, then focus26.3

Prepare a new0.9.2-nova-beta.1+mc26.2 mod-only testing prerelease from the reviewed current production tree; fresh build/JUnit, three-OS vault, packaging/source and remote hash gates mandatory. Original0.9.1beta untouched; no stable/launcher/26.3 acceptance inferred. Request migration/BETA-26.2-0.9.2.json; new isolated publication workflow. After publication prioritize actual26.3compiler/API blockers, not more donor modules or26.4.1.

Published current26.2testing prerelease: dc08048/run52980261144SUCCESS, release505450605,115JUnit/0skipped plus fresh3OSnative vault/package/remote hashes. [Download/evidence](BETA-0.9.2-MC26.2.md). Original7asset metadata digests remain unchanged.26.3priority now: per-file/per-target attack-vs-interaction/piercing/pose-record/passivepacket ports, same115JUnit regressions wired after full compile; fresh26.3build pending.74source/18policy local tests pass; no main26.2source edits.

## Continuation:26.3 result and explicit launcher request

056142d: fresh26.2run52981218430SUCCESS/115JUnit0skipped; full26.3run52981218410FAIL**74errors**,39fewer than113. [Canonical result](migration/INTERACTION-26.3-RESULT.json). Next26.3blockers: legacy worldgen, render passes/offscreen targets and hand-render-state/mixins.

Launcher requested again explicitly. New0.3.0-beta.1candidate metadata, read-only actual production installer CI and binary-format/version checks prepared; no public release yet. [Concrete distribution/signature/runtime blockers](launcher/CURRENT-RELEASE.md). Current26.2mod beta505450605 remains published and unchanged; historical launcher beta not reused. Keep26.3priority; no optional26.4.1expansion.

Latest26.3API follow-up:54e43d7/run52983276111/job164047418674 transported both bounded declaration parts successfully; full build stillFAIL74. Five scoped hand/state/GL/invulnerability adapters and7source-only contracts now prepared ([evidence](migration/HAND-STATE-26.3-API.json));82source/20policyPASS,682Java/zero exclusions. Fresh remote compilation required; no mixin/runtime acceptance. Launcher candidate52982276952:UI success, native regression steps passed on Linux/Windows and both actual production installer steps still running; macOSqueued. No release or package-success claim.

Measured follow-up:13ab11f/run52984185662/job164050475760 full26.3FAIL**62errors**,12fewer than74; JUnit blocked. [Result/limits](migration/HAND-STATE-26.3-RESULT.json). Same-source26.2baseline was superseded/cancelled, not a new pass; current launcher-only push source-policy workflow passes but skips mod job. Launcher52982276952Linux actual production packaging SUCCESS (internal artifact18337971301); Windows installer build SUCCESS but final unchanged-input check FAIL, candidate rejected; macOSqueued. Expose only path/status diagnostic metadata and preserve rejection in attempt2/run52984589659, pending behind first run. No reset/allowlist, trusted-signature claim or new public launcher release.

Fresh full26.2workflow dispatch was attempted after81a85ff; GitHub API refused HTTP403 `Resource not accessible by integration`. No dispatch run exists and no fresh full baseline pass is inferred from source-only/skipped jobs. Existing successful baseline54e43d7 does not substitute for that pending acceptance.

Continuation: four explicit26.3render-path adapters prepared (RenderBridge, ItemIcons explicit attachments/cell area, ShaderOverlay submitted depth clear and ShaderEspPass outline pass). No whole-atlas clear or disabled modules; icon-clear and other remaining blockers explicit. [Evidence/limits](migration/EXPLICIT-RENDER-26.3-API.json).88source/20policy/5candidate-check tests PASS locally; complete source682Java/zero exclusions. Launcher firstmacOScandidate also rejected tracked-input changes. Attempt2LinuxPASS/WindowsFAIL, no detailed path in annotationAPI; attempt3 emits explicit escaped failure annotation without weakening gate. Current LiquidLauncher UI/native workflow52984589669SUCCESS is not package/game/signature acceptance.

Fresh5012d95results:26.2run52989480315/job164068409688SUCCESS,115JUnit/0skipped/full Atlas/security/storage;26.3run52989480519/job164068175219FAIL**46errors** (16fewer), JUnitblocked. [Canonical result](migration/EXPLICIT-RENDER-26.3-RESULT.json). RenderBridge/ShaderOverlay/ShaderEspPass absent from compiler inventory, not GPU/runtime acceptance. Icon-clear remains. Next selected read-only bytecode inspection targets actual hand/vanilla icon/backend clear semantics instead of guessing signatures.89source/20policy/5candidate local contracts pass. Attempt3launcher run52989480416UIpassed, Linux/Windows native/build work in progress, macOSqueued. Attempt2cancel request was denied HTTP403 by GitHub integration; no cancellation or success inferred.

Selected6d8a094bytecode inspection52990869104/job164072872313succeeded: icon clear's final int is framebuffer mip level, and map hand rendering delegates to state-driven renderPlayerHand. Prepared bounded mip0cell clear and skin-hand wrapper using snapshot/public model lookup/finally restoration; also preserve minimized privacy cleanup via isIconified and reorder exact RandomState arguments without disabling remaining terrain/carver code. [Semantics evidence](migration/RENDER-SEMANTICS-26.3-API.json).96source/20policy/5candidate local checks pass; fresh full26.2/26.3runs required. Latest measured implementation remains5012d95:26.2SUCCESS115/0,26.3FAIL46. Candidate3launcher LinuxSUCCESS, Windows production packaging still running, macOSqueued; no public release.

Launcher attempt3Windows diagnostic now identifies modified `launcher/ui/yarn.lock`; Linux actual packagesPASS, macOSqueued. Exact Tauri CLI2.13.0 source review finds OS-dependent first-lock selection without npm lifecycle user-agent, despite npm ci installation. Attempt4selects actual npm version before direct-node CLI and retains version/mutation/signing gates; no old locks deleted/reset/accepted. [Evidence and reproduction limits](migration/LAUNCHER-PACKAGE-MANAGER-CANDIDATE.json). Fresh package outcome pending; not a release fix accepted merely from source review.

97f039dfresh baseline52992285099/job164077794545SUCCESS115JUnit/0skipped/full Atlas/security/storage.26.3run52992285128/job164077623911FAIL, but its50annotation cap hides compiler count/inventory; no lower total asserted. [Canonical result](migration/RENDER-SEMANTICS-26.3-RESULT.json). Last authoritative count46at5012d95. Move only historical bulk gameplay/prediction probes to explicit workflow dispatch to preserve default compiler diagnostic budget; keep current blocker/code inspection, complete source compilation and JUnit prerequisites. Local97source/21policy/5candidate/5production-wrapper/89actualUItests pass; frontend build/audit0pass. Candidate4npm-selection fix52993244247UIpassed/native-package work pending. Attempt3macOScancelled by hosted-runner acquisition failure, not accepted. No public launcher release.

Next continuation confirmsdc9f7a6:26.3run52993566796/job164081955981FAIL41errors,5fewer than46, complete compact inventory restored; semantic icon/skin/window/RandomState callsites absent, not isolated/runtime acceptance.26.2run52993566841/job164082266871SUCCESS115JUnit/0skipped/full checks. Read-only geometry phase now targets hand-pass creation/lifetime, material shading/baker namespace, render-type factories and terrain predicates before semantic ports. Current launcher attempt4still LinuxSUCCESS, Windowsproduction packaging in progress, macOSqueued at observation; no signature/package acceptance inferred.

Geometry evidence7e863e8/run52995066730/job164087038995FAIL41 unchanged (diagnostics-only);26.2run52995066737SUCCESS. Actual bytecode proves prepared-frame→pass→bind uniforms→draw→close pass→close frame.26.3GhostBlocks now follows explicit pass ownership, preserves main color/depth without clearing and restores projection/fog/modelview in finally; encoder submitted before frame disposal. No fabricated shade/solidity equivalence: isSolid reads legacySolid; one-argument emissive factory hardcodes true whereas Nova explicitly used false. Those ports remain open. GHOST-PASS-26.3-API.json records source hash/evidence/remaining gates.100source contracts pass; fresh compilation/runtime pending.

Latest observed follow-up:bb0e67d26.3run52995841124/job164089585538FAIL**40errors** (41→40; old ghost submission signature gone, not runtime acceptance);26.2run52995841070SUCCESS. Launcher attempt4run52993244247Windows164081339289FAILtracked launcher/ui/yarn.lock mutation **despite confirmed npm/10.9.9 selection**. Npm pin alone did not fix the mutation. Linux164081339294SUCCESS; macOS164081339324still building production installers. No reset/bypass/public release; next launcher investigation must identify actual lock writer rather than repeat npm hypothesis.

### Hand capture ownership and npm-ci lock writer

26.3HandAura now wraps actual vanilla CommandEncoder.createRenderPass attachment selection and whole renderItemInHand completion. Vanilla still owns/prepares/draws/closes the frame once; composition waits for pass/frame closure and encoder submission. Original-body shader therefore replaces rather than duplicates the hand. Removed global output overrides; exceptions reset capture without composition; inactive/invalid-shader early fallback preserved. Target/path-scoped,26.2unchanged;104source contracts/682Java/zero exclusions; full compile/mixin/GPU pending. HAND-CAPTURE-26.3-API.json records exact bytecode provenance and limits.

Launcher attempt4Windows+macOS both rejected yarn mutation; local npm10.9.9ci alone reproduced platform-native export rewrites with win32/x64 and darwin/arm64 overrides on Linux, scripts disabled. npm11.21.3also reproduces. Root cause in Arborist hidden-lock save also writes previously loaded Yarn export. Exact Yarn export/Bun export config archived outside active npm project; Bun/Nix lock retained, no reset/bypass. Three isolated post-archive npm10.9.9installs (Linux/Windows/macOS overrides) exit0 and preserve all fixture inputs, no root Yarn file generated; not native OS acceptance. Phase checkpoint diagnostics and attempt5fresh packages requested. See LAUNCHER-NPM-CI-LOCK-WRITER.json.

Follow-up e933e37:26.3run52998472723/job164098404685FAIL**34errors** (40→34); HandAura no longer in compiler inventory, not mixin/GPU acceptance. Same-source26.2run52998472883/job164098617792SUCCESS115JUnit/0skipped. Refined capture submission: wrap vanilla RenderPass.close to submit **after pass close but before PreparedFrame disposal**; only compose after whole hand method succeeds/restores matrices, final cleanup resets capture on exceptions.

ShownChunk now uses actual26.3BLOCKS_MOTION_IN_HEIGHTMAP tag for its two former blocksMotion callsites, intentionally current target terrain classification, not guessed legacySolid equivalence. Excludes the vanilla fluid-OR to retain snapshot fluid filtering; packing/limits/terrain whitelist/ice sentinel unchanged. SNAPSHOT-MOTION-26.3-API.json records semantic decision/runtime limits.108source contracts pass; fresh compilation pending. Next read-only materials phase discovers actual FaceBakery/shadeDirectionOverride consumers from class symbols and inspects relevant methods/render-type lambdas, retaining legacy phases selectable and mandatory full compile.
