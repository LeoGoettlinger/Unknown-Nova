> **Current Donut/branding batch:** [implementation, validation and remaining gaps](DONUT-INTEGRATION.md). Current priority: 26.2 + 26.3; 26.4.1 deferred. Earlier all-three-target requirements below are historical; no new package or gameplay acceptance is implied.

> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

# Restart validation evidence — scoped, not full acceptance

## Source and UI invariants

- Verified backup:549 recorded files under `backups/pre-spectre-9ecfb14/`.
- Actual uploaded Spectre foundation installed. The initial import retained73GUI/imgui Java files byte-identically. The security/rebrand batches change only writable-root/status references and enumerated brand string/resource/color substitutions in those GUI files; tests enforce the exact allowed transformations, preserving layout/draw instructions. All other upstream overrides have recorded hashes.
- Actual uploaded LiquidLauncher0.8.0 components and CSS/layout retained, with recorded Nova logo/purple-color substitutions and necessary service/safety adapters. No old NovaWorkspace embedding.
- Earlier import checks (historical revisions, not current totals): migration8/8; launcher UI89/89 (including actual App/jsdom and13 new adapter cases); fork2/2; signing policy3/3; CI selection/release-lock14/14. Frontend production build345modules and npm audit0vulnerabilities. Node tests report zero skipped/failed.

## Hosted results

| Revision | Run | Result and exact scope |
|---|---|---|
| `99577ee` | [52854397368](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52854397368) | First fresh actual Spectre26.2 Gradle build and upstream Atlas CPU contracts passed; source/provenance/backup checks passed. |
| `6ac8ef1` | [52857305582](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52857305582) | Fresh affected Spectre26.2 build/Atlas CPU/source checks passed again. |
| `a210bc5` | [52857869659](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52857869659) | LiquidLauncher UI and Windows/macOS/Linux native `cargo test --workspace --locked` all passed, embedding the new purple-branded donor frontend. |
| `a210bc5` | [52857869734](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52857869734) | Source/backup/GUI/layout checks passed; Spectre build intentionally skipped because no mod build source changed. **Not a fresh Spectre build result.** |

Native migration failures before `a210bc5` were genuine failures, not success: stale manually merged Cargo lock; imported window-stack Rust1.98 MSRV; two obsolete awaits on the upstream now-synchronous offline-account constructor. Corrected and rerun under the strict locked command. No native acceptance gate was disabled.

## Explicit remaining work

- Actual Spectre game/GUI/world runtime validation; no physical rendering proof from jsdom/source/CPU tests.
- Real source/dependency/mixin/render/browser ports and builds/runtime validation for26.3 and26.4.1. Only26.2 builds successfully; experimental newer-target projects are complete-source compile attempts, never a fallback.
- First substantive six-feature cross-client behavior/settings integration batch, then focused combined tests. Uploaded existing modules are not counted as newly merged features.
- Runtime verification of persistent account/proxy credentials and isolated writable paths, plus remaining browser/addon/outbound/native ACL review. Old plaintext files are not automatically migrated/revoked. Do not enter real credentials into an unaccepted build.
- Remaining secure launcher UI bindings, real account/OS-keyring/native-window/game/package acceptance, trusted signing and Smart App Control validation without bypasses.

`SOURCE-IMPORT.json` records the import-time acceptance snapshot, not the later build results above. It does not grant release authorization. No new release is authorized or published; publication/signing remain locked.

## Security/version batch after the initial import

- `15abdad`, [52862267668](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52862267668): full26.2 foundation and hardened source-built26.2 browser compile,53 JVM security cases,10 production-codec serialization cases, Atlas CPU and16 source checks passed.
- `15abdad`, [52862267652](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52862267652): launcher UI and all three native workspace test jobs passed. No launcher runtime/game/account acceptance implied.
- `009285d`, [52862779910](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52862779910): actual full-source newer-target compile attempts failed (652/773 compiler errors for26.3/26.4.1), not skipped or accepted.
- `0b68f87`, [52863270897](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52863270897): full26.2 build/security/serialization/Atlas and17source/GUI-preservation/wiring checks passed again.
- `0b68f87`, [52863270738](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52863270738): explicit RenderPearl type migrations applied to complete copies of all634Java source files; actual compiler errors reduced to394/576. Both newer targets still fail compilation. No GUI/module exclusion, no foreign-target browser JAR, no supported-version claim.

The earlier 53/10 checks above encode the superseded session-only policy. The active policy in `unknown-nova/NOVA-SECURITY.md` persists online tokens and authenticated proxies in sensitive unencrypted JSON, retaining isolated state, guarded IO and bounded exact-destination authentication. Browser/addons no longer need opt-in JVM flags; lyrics remains off. Old plaintext user files are not read/deleted/revoked automatically. Real account/proxy/browser/native ACL and game/mixin/runtime checks remain outstanding. None of this is a newly combined six-feature donor batch or release authorization.


## Persistent credentials / mod rebranding / incremental SDL work

Implementation `bb938df`: donor inspection first, restored persistent local credentials, known-format reads, visible save failures, corrupt/unknown-file preservation, Nova mod text/logo/icons/default purple accent, two additional RenderPearl type moves, and a real SDL window-icon override. Source generation still retains all 634 production Java files. This is not the first six-feature gameplay integration batch.

- Implementation-local checks on `bb938df`: **17 migration/provenance/layout/wiring tests PASS**, **15 CI-policy tests PASS**, **55 JDK security cases PASS**, `git diff --check` PASS. These use disposable synthetic files, not real credentials.
- Hosted `bb938df`: **full 26.2 build, 55 JDK security cases, 31 persistent JSON/codec cases, 34 actual account/proxy adapter persistence cases and Atlas CPU checks PASS**. Adapter fixtures exercise known format reloads, session/refresh-token persistence, authenticated proxy restart/enabled/removal, corrupt/unknown-file preservation and visible write failure, using temporary synthetic data only.
- Baseline [52867562453](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52867562453): **SUCCESS** (source and actual baseline jobs ran). Newer-target run [52867562481](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52867562481): **FAILURE**, with **361 errors for 26.3 / 543 for 26.4.1**, down from 394/576. Both remain unaccepted. The SDL window-icon source no longer contributes GLFW/missing-type errors; the wider renderer/input/mixin port is unfinished.
- Launcher source is unchanged by this implementation. Prior three-OS evidence remains pinned to its recorded revision; it is not a fresh test of this mod change.

Detailed donor paths and implementation boundaries: [PERSISTENCE-REBRAND.md](PERSISTENCE-REBRAND.md). Historical backups, uploaded archives, third-party license texts and old donor/provenance records are not rewritten as current acceptance. No new release.

Follow-up local checks: **19 migration/provenance/branding/build-tool tests PASS**, **15 CI-policy tests PASS**, and `git diff --check` PASS. They also cover exact Nova logo bytes, PNG icon sizes, preserved authorship/mod compatibility ID, archive-name propagation and Windows staging of the source-built MCEF inputs. Windows PowerShell staging and the static packaging verifier have not been executed against a fresh Windows package in this turn; source assertions are not native runtime acceptance.


## Safer persistent storage / release request

The user now requests a release after storage hardening and version completion; older “no release authorization” wording is historical. Technical gates are still enforced by `RELEASE-GATES.json`.

- `63e36ee` / [52871493620](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52871493620): **SUCCESS**, full 26.2 build, 55 security / 31 JSON-codec / 37 actual account-proxy persistence / 26 protected-file functional checks, Atlas and source checks.
- `63e36ee` / [52871493674](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52871493674): **SUCCESS**, synthetic functional and **real native OS vault round-trips on Windows/macOS/Linux**. Disposable test entries/keychains only, no real accounts. All native jobs ran; none is claimed from a skip.
- `63e36ee` / [52871493626](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52871493626): full-source newer builds still **FAIL**, 361 / 543 errors on 26.3 / 26.4.1. Actual-target API inspection passed and revealed that RenderPipeline's package differs between those targets. Further target-specific rules must be measured separately.
- Follow-up local source contracts: **21 PASS**, CI policy **15 PASS** before push. Includes encrypted production wiring and version-specific API rules; not a substitute for actual game/native behavior.

See `PROTECTED-STORAGE.md` and `../unknown-nova/NOVA-SECURITY.md` for the current encrypted design and migration/recovery limits. Earlier plaintext/session-only evidence remains revision-scoped. Versions, mixins, rendering/input, real provider/proxy/browser/game behavior and new artifact acceptance still block publication; no stale beta or foreign-target fallback.


Further measured source port: `cb5aa70` / [52872629249](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52872629249) still **FAILS**, now **347 errors (26.3) / 507 (26.4.1)** after target-specific pipeline, profile-result/block-type and physical-key-polling rules. Its separate baseline [52872629396](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52872629396) **passed**. API signatures are recorded in `../unknown-nova/ports/API-EVIDENCE.json`. Follow-up services-discovery/session, SDL Win32 owner-handle and key-event constructor changes require their own fresh compile; no future result is assumed.


Latest `875bf86` validation:
- [52873096385](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52873096385) **SUCCESS**: full 26.2, source/policy checks, Atlas and 55 security / 31 codec / 37 adapter / 26 protected-file fixtures. Core protected-storage implementation is unchanged from the three-OS native-vault pass on63e36ee.
- [52873096374](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52873096374) **FAILURE**: **321 / 499 compiler errors** remain on 26.3 / 26.4.1. No compiler errors are attributed to the new services-discovery `GameSession` or SDL `OverlayWindow` sources in the per-file diagnostic summaries; whole builds still fail, so this is not native/game acceptance.
- All **636** current production Java source paths remain generated per target, including the two new production storage classes. No GUI/module exclusions.
- No release has been created/published. The user's request is authorized, but all-three-target and game/runtime/artifact gates are still false. Do not conflate a requested release with a verified artifact.

## SDL input/platform continuation — local evidence only

- Port-only source changes retain every one of the636 production paths and add four declared helpers (640 emitted paths per target), rather than excluding GUI/modules. The26.2 foundation's source/resources are unchanged.
- Pure Java input-ID fixture: **171 assertions PASS**,118 mapped keys; negative/unknown values, round trips, right/middle/extra mouse buttons, modifier-side/lock masks. No native libraries are loaded by this fixture.
- Migration/source/provenance contracts **22 PASS**; CI policy contracts **15 PASS**; `git diff --check` clean.
- SDL/ImGui input/text/focus/clipboard/cursor/scaling source implementation is not yet a whole-target/native/game acceptance result. The prior **321 /499** failures still describe875bf86, not an assumed result for this work. CI gains actual input/window bytecode inspection and reruns full target builds.
- RenderPearl/Vulkan, remaining rendering/texture/present/window mixins, dialogs and game API contracts remain blockers. [Input details and limits](../unknown-nova/ports/INPUT-PORT.md). Release gates stay closed.

Measured SDL input batch `a2b2c30`:
- Full26.2/source/policy/Atlas/security baseline [52876804738](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52876804738) **SUCCESS**.
- Exact newer-source builds [52876804670](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52876804670) **FAIL267 /443** errors, down from321 /499, not accepted. No per-file errors attributed to `SdlPlatform` / `SdlInput` / `MixinSdlEvents`; the manager still has an invalid GL-context API owner, corrected in follow-up source. That correction is not assumed to pass without a new build.
- Actual input bytecode confirms SDL scancodes, one-based mouse IDs and SDL modifier masks. Follow-up explicitly separates native Minecraft mapping polling and legacy persisted bind polling, and converts reconstructed events back to native categories.
- Current follow-up local batch: **237 input assertions PASS**, **24 migration/source checks PASS**, **15 policy checks PASS**. A dedicated actual-classpath SDL platform compilation and compact error transport (below GitHub4096-character annotation truncation) are added. Full newer builds still run even if this focused check fails. No release.

Latest measured `0f12a7d`:
- [52877409902](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52877409902): **SDL platform actual-classpath type-check PASS on both targets**; CPU ID checks pass; complete newer builds remain **FAIL266 /442**. These focused passes do not certify rendering or mixin application. Full diagnostics are now available through bounded indexed annotations as well as the log artifact.
- [52877409869](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52877409869): baseline **SUCCESS**, including source/policy checks.
- Follow-up source uses the evidenced native Window borderless transition and a tested key-event ownership state machine; all636 baseline paths plus four helpers remain. Local current **253 input assertions PASS**, **25 migration/source PASS**, **15 CI-policy PASS**. Target compile/application/native behavior of this follow-up is pending, not inferred from0f12a7d. No release.

## Previous SDL/window batch result —543a33b

- Baseline 543a33b / [52877969007](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52877969007): **SUCCESS** (full26.2, Atlas, source/policy,55 security /31 codec /37 persistence /26 protected-file checks).
- Newer targets 543a33b / [52877969037](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52877969037): SDL platform actual-classpath type-check and253 CPU assertions **PASS on both**; whole builds **FAIL256 (26.3) /432 (26.4.1)**.
- No compiler errors attributed to the SDL manager/platform/input helpers, event-routing mixin or new native-borderless override. That does not prove required mixin application or native rendering/input behavior.
- All636 baseline production source paths retained, plus four declared helpers; zero module/GUI exclusions. Current local migration/source25 and policy15 checks pass.
- RenderPearl/Vulkan, texture/present/render pipelines, dialogs, remaining Minecraft contracts and real-game acceptance still block support and release. Complete compact diagnostics are available for the next port batch. No release published.

## Previous media/dialog batch result —2408764

- Baseline [52881960817](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52881960817): **SUCCESS** (full26.2, Atlas, source/policy and55 security /31 codec /37 persistence /26 protected-file fixtures). Protected storage is unchanged.
- Newer targets [52881960815](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52881960815): **FAIL203 (26.3) /379 (26.4.1)**. Both actual-classpath SDL platform and media/dialog integration compilations **PASS on both**;253 input and2074 pixel/puffer CPU assertions pass. Full builds are not accepted.
- All636 inherited production source paths retained, plus seven declared helpers (643 total); no GUI/module exclusions. Local30 migration/source and15 CI-policy checks pass.
- [Media/dialog implementation](../unknown-nova/ports/MEDIA-INTEGRATION.md) retains existing profile/image/proxy UI and behavior at the integration boundary. GPU/native-dialog/game/mixin acceptance remains pending. Fresh exact-target public renderer API inspection also passes, as evidence for subsequent adapters, not functional renderer acceptance.
- No release created/published. Still blocked on full newer builds, real gameplay/GUI/native/browser/account/proxy acceptance and artifact/signing controls.

## Latest pipeline/encoder batch result —59b54a1

- Baseline [52887943363](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52887943363): **SUCCESS** (full26.2, Atlas, source/policy and55 security /31 codec /37 persistence /26 protected-file fixtures). Storage and26.2 sources/resources are unchanged.
- Full newer builds [52887943300](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52887943300): **FAIL151 (26.3) /321 (26.4.1)**, previously203 /379. Actual-classpath `compilePostEffects` (AuraBlur, ColorGradingPass, MotionBlurPass), SDL platform and media/dialog compilations **PASS on both**. CPU input/media checks253 /2074 also pass. Whole builds are not accepted.
- Pipeline-cache/subpass/layout/uniform/format adaptations and explicit encoder submission are described in [the renderer port](../unknown-nova/ports/PIPELINE-PORT.md). No errors are attributed to AuraBlur, ColorGradingPass, MotionBlurPass or SkyMesh in either full-target report. This is not shader compilation, GPU, native or visual/game acceptance.
- All636 inherited production Java paths plus seven declared helpers retained (643 total), no module/GUI exclusions. Local35 migration/source and15 CI-policy contracts pass.
- First55cf9e8 run52887181008:26.3 stopped on a dependency HTTP429 (not a compiler acceptance result);26.4.1 compiled with335 remaining errors but failed the isolated effect check. Rerun requests were rejected by GitHub; corrected source has the separate fresh run above. Earlier inventory steps are now manual-dispatch only to keep routine compiler reports within GitHub's aggregate annotation budget. Mandatory tests/full builds are not made optional.
- Remaining gates: complete source builds, hand/outline capture and other Minecraft APIs, actual native/GPU/game/mixin/provider/proxy/browser tests, packaging and signing. No release created/published.

## Published26.2 testing beta — scoped exception, not global acceptance

See [beta verification/limitations](../BETA-26.2.md) and [machine-readable result](BETA-26.2-RESULT.json). Original52943826532 source/build/package/native-Linux/native-Windows/native-macOS jobs all succeeded; publication failed on untagged draft lookup. Follow-up52944410174 **SUCCESS** verified original jobs/inputs and seven remote file hashes before publishing the unchanged draft as a prerelease, then checked it again. Source2ff2345 retains the same production tree as59b54a1. Local follow-up45 migration/source /17 policy tests pass. No real game/account/graphics acceptance; full migration gates remain false. Fresh newer run52943826304 still fails151 /321, not published.

## Latest explicit-seed Block ESP enhancement — c2435e4

See [canonical result](ORE-PREDICTION-RESULT.json) and [behavior/limits](ORE-PREDICTION.md).26.2run52978253601/job164030953748SUCCESS: full build, Atlas/security/storage fixtures and115integrationJUnit tests/0skipped (26new).26.3run52978253589/job164030907179FAIL113errors. No new prediction files in error inventory; this is not isolated/mixin/runtime acceptance.65migration/source/GUI provenance and17policy tests pass locally. Actual generation/tag isolation/lifecycle/game/GUI/config-restart acceptance pending. Launcher unchanged/not retested; historical beta untouched; no new release.
