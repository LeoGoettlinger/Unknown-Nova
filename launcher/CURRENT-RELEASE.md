# Current launcher / requested 1.0 release status

> **Internal beta.2 validation complete:** [Fresh production candidates and installed Linux empty-state/retry/offline restart](BETA2-CANDIDATE.md) — [run53282498330](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53282498330) **9/9jobsPASS**:3OS packages, independent container hashes,3OS install/remove and actual installed Linux UI with4processes/32checkpoints for26.2/26.3. Full source-bound proof reconstructed/hashed;594local testsPASS/build/audit0. Internal unsigned candidate only: existing public beta.1 unchanged; no game/real-provider/other-OS-runtime/physical/signature/stable acceptance.

> **Unreleased source fix:** [Fresh offline/no-client empty state](EMPTY-STATE.md) now explains the missing client instead of endless Loading..., with English/German text, safe retry and disabled launch.580local tests and source CI53200463380/53200463357PASS, including3OSnative workspace tests. Existing public0.3.0-beta.1packages are unchanged and do not contain this fix.

> **New scoped production runtime PASS:** [Published Linux DEB: real offline-profile/settings UI, normal close and new-process restart for26.2/26.3](PRODUCTION-RUNTIME.md), [run53193172676](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53193172676). Four actual release processes,20screenshot checkpoints, unchanged installed payload and preserved world fixtures. No game/real-provider/Windows/macOS-runtime/physical/signature/stable acceptance; release assets unchanged.

> **Current published testing releases:** [Launcher0.3.0-beta.1and exact Minecraft26.2/26.3distributions — downloads, sources and limits](../TESTING-PRERELEASE.md). **All63public assets independently re-downloaded/SHA256-verified PASS** ([read-only CI53179217083](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53179217083)). Windows x86_64NSIS, Linux x86_64DEB, macOS Apple Silicon DMG; AppImage withheld. All prerelease/not-Latest, unsigned/unnotarized, **not stable1.0acceptance**. Earlier no-release/0.2-only/current-development sections below are historical; provider/installed-production-runtime/physical-hardware/signing/full-parity gates remain open.


**Stable1.0 not published or scheduled. The explicit testing-only publication is now public and all63public downloads independently rehashed.** The scoped authorization remains in [`../migration/TESTING-PRERELEASE.json`](../migration/TESTING-PRERELEASE.json); see [`../TESTING-PRERELEASE.md`](../TESTING-PRERELEASE.md) for source/version scope and publication status. Existing candidate reports and stable acceptance flags are not rewritten. The requested1.0deadline and remaining acceptance gates are documented in [`../RELEASE-1.0.md`](../RELEASE-1.0.md). Historical candidate versions below are not new stable releases.

## Latest completed verification

Source9bb96d0, [run53152201458](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53152201458): **both26.2and26.3fresh managed distributions and actual native launcher → managed JVM → Spectre GUI → disposable world → offline new-process restart PASS**.26.2native164594635891:98,320checks/process;26.3native164594635846:213,612checks/process, including isolated display-clock checks and115,200direct original vanilla target-predicate comparisons over all384world heights. Deterministic terrain/tag-isolation sample checks PASS. This is Linux software rendering/simulated input and compressed target applicability, not full prediction/visual/physical/provider/signature acceptance.

Java127tests/zero skipped PASS. Current actual frontend/audit/locked Rust workspace53152201614PASS on Windows/macOS/Linux; native vault fixtures53152210101PASSall3OS. Latest local156migration/241tools/32policy/93UI=522PASS; frontend buildPASS/audit0. Evidence: [`../migration/CURRENT-SPECTRE-NATIVE-ATTEMPT14.json`](../migration/CURRENT-SPECTRE-NATIVE-ATTEMPT14.json).

**Still open:** real Microsoft refresh/persistence, authenticated proxy/native browser, physical GPU/input/full module and generation parity, final installers/remote integrity, trusted platform signing/Smart App Control. Owner-provisioned trusted publisher identity is required; do not post credentials/certificates in chat or bypass OS protections. Existing releases/backups unchanged. Launcher-first priority and deferred26.4.1scope remain.

## Installer payload and download verification — PASS, refreshed in attempt11

First complete scoped pass: source **85dc199**, [attempt9/run53157927083](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53157927083), all5jobsSUCCESS:

- Linux x86_64 job164619372467: production **DEB and AppImage** payloads PASS.
- Windows x86_64 job164619372465: production **NSIS** payload PASS.
- macOS arm64 job164619372385: production **DMG** payload PASS, private readonly mount detached successfully.
- Fresh-runner job164624714533 downloads all3platform artifacts and independently rehashes all4containers. Sizes and SHA256 agree exactly with producer reports/checksums; exact source/version/inventory/false-acceptance flags checked.

The full expected payload hashes are derived from the checked release binary plus only the pinned Tauri2.13.0 first bundle-marker stamp and, for AppImage, pinned linuxdeploy07333c6's RPATH using the same explicit patchelf. Extracted bytes are never normalized. The DMG uses a separate clean info-plist query after successful readonly attach and compares a single canonical private mount identity (/var and /private/var can name the same directory). Missing markers, foreign/additional mounts, unknown differences/layouts, extra files and changed tracked inputs remain rejected. No --no-binary-patching, signature waiver or OS-policy bypass.

Evidence includes full per-format size/SHA256/transformation proofs, separate GitHub ZIP artifact digests and consumer proof: [`../migration/LAUNCHER-INSTALLER-PAYLOADS.json`](../migration/LAUNCHER-INSTALLER-PAYLOADS.json). Historical attempt6/7/8failures remain recorded. Actual current-source frontend/audit/locked Rust workspace53157935595, native vault fixtures53157935632 and exact-source ports53157935676allPASS. Local **156migration +231tools +31policy +93UI =511tests PASS**, frontend buildPASS/npm audit0findings; includes17payload/7download regression tests and actual synthetic DEB extraction. A separate manual GCC ELF/patchelf forward-model check alsoPASS without executing the program.

**Scope remains unsigned internal candidates, version0.3.0-beta.1.** No installer/launcher execution is performed by these checks. Not physical GUI/account acceptance, payload re-extraction on the consumer, reproducible builds, independent publisher authenticity, trusted signatures/SmartAppControl or permission to publish. The same payload/download checks reran successfully in source958aab1/run53169855877, followed by the hosted installation/removal results below. Final signed/user-machine installed runtime, corresponding-source/license completeness and provider/physical/parity gates stay open. Existing releases unchanged; no1.0publication/schedule.

## Actual production installation/removal — all3OS scoped PASS

Source **958aab1**, [attempt11/run53169855877](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53169855877), **all8jobsSUCCESS**, including fresh production packaging3OS and fresh-runner download-integrity164654958138:

- **Windows x86_64NSIS164655067761:** execute actual production installer `/S`, verify exact installed main executable size/SHA256/architecture, execute generated uninstaller synchronously from a verified outside copy, confirm application executables removed.
- **Linux x86_64DEB164655067812:** actual apt installation after refusing any existing Nova package/application files (`--no-remove` forbids removal of other packages), exact installed main executable and pinned per-app GStreamer plugin hash, then actual dpkg removal; all Nova package files gone. AppImage scope is separate private portable placement, executable permission, exact container and re-extracted payload, then removal; **AppImage not executed**.
- **macOS arm64DMG164655067760:** verified readonly exact-image/single-canonical-private-mount, copy complete `.app` into a fresh private location, detach, verify exact installed executable, remove only owned copy. **No Gatekeeper bypass or launcher execution**.

Every fresh installation consumer first rehashes all4downloaded containers and requires complete agreement with the successful prior transport proof. Fresh fixtures in the normal runner user-data location include settings plus26.2and26.3world sentinels; **all inventories/file bytes survive installation and removal**. Existing user data/install/report paths are never adopted. No debug probes, real account data, publisher credentials, policy waivers or release operations.

Attempt10retains actual Windows/macOSPASS and Linux preflight refusal before install. Exact pinned Tauri2.13.0 `gst_plugin.rs` source review identified the additional private asset plugin. Attempt11permits only its exact per-app path/necessary directories, requires its pinned x86_64ELF/fullSHA256 before install and SHA256 after install, and checks removal. No blanket `/usr/lib` exception, arbitrary links/overwrites or skipped Linux gate. Full producer/download/installation proofs, artifact metadata and source references: [`../migration/LAUNCHER-PRODUCTION-INSTALL.json`](../migration/LAUNCHER-PRODUCTION-INSTALL.json).

Local **156migration +241tools +32policy +93UI =522tests PASS**, frontend buildPASS/npm audit0. Current-head launcher PR-run53169863969, native vault53169863897 and source ports53169863951PASS. Duplicate launcher push-run53169855883failed because its macOS job was not acquired by a hosted runner; it is recorded as a capacity failure, not relabelled successful. Same-head full3OSPR/workspace and production/installation macOS checks completed successfully.

**Acceptance limit:** hosted install/remove or portable/app-copy placement only. The installed production launcher/game is not started, no real account/proxy/browser/physical GPU/input/SmartAppControl test is claimed. Still unsigned0.3.0-beta.1candidates; corresponding sources/licenses, final signed/user-machine installed runtime and remaining provider/full-parity gates remain open. No1.0bump/publication/schedule; existing releases unchanged.

## Historical preparation / attempts (not current blockers or acceptance)

### Current launcher release request —0.3.0-beta.1 candidate

User explicitly requested a launcher release as well as continuing26.3 compatibility. The actual LiquidLauncher0.8 frontend and selected Nova artwork/layout are retained. **No new launcher release is published yet.** Historical0.2.0beta packages are not reused or overwritten.

#### Work now prepared

- Candidate version0.3.0-beta.1 synchronized across Cargo workspace/local lock entries, Tauri, UI and npm lock metadata. External dependency resolutions unchanged. No new shell or GUI geometry/layout replacement.
- Separate read-only candidate workflow runs actual89UI tests, production frontend build, audit and full locked native workspace regressions before building actual release-mode DEB/AppImage, Windows NSIS and macOS arm64 DMG candidates.
- Explicit Rust target triples, binary PE/ELF/Mach-O architecture validation, synchronized source versions and unchanged tracked build inputs. Generated installers are uniquely named, checksummed and retained **only as internal CI artifacts marked UNSIGNED-NOT-A-RELEASE**. No signing secrets, publication token, updater promotion or OS policy bypass.
- Four synthetic format/version rejection tests added. Local89UI tests, frontend build and npm audit0findings pass. This is not installer execution, real-account/game or signature acceptance. Candidate CI pending.

#### Concrete blockers to publication

1. Current mod-only26.2beta release505450605 has no `unknown-nova-release.json` distribution descriptor or managed Fabric/Minecraft profiles. The launcher correctly ignores it rather than guessing/loosening hash/manifest validation. A current Spectre distribution must be assembled and accepted first.
2. Historical `tools/build-release.py` still imports removed `unknown-nova/tools/verify-foundation.py`; its old independent-client fixtures are not current Spectre packaging tests. Do not restore the discarded client or silently reuse this verifier. Port the production distribution boundary and tests explicitly.
3. Real managed install/start/restart with current Spectre, real account refresh/proxy/vault and physical GUI checks remain unaccepted.
4. GitHub environment secret/variable metadata requests for `windows-signing` returned404. This does **not** establish that a CA-issued identity is absent; current access cannot verify it. Existing signing/publication locks remain. Trusted publisher identity, timestamps, the actual installer and Smart App Control behavior must be checked without bypasses. No passwords/certificates/private keys are requested in chat.

Request: [`migration/LAUNCHER-RELEASE-REQUEST.json`](../migration/LAUNCHER-RELEASE-REQUEST.json). Global gates stay false. Source/UI/native/package-candidate success is not authorization to label an unsigned Windows installer trusted or publish a nonfunctional current-client integration.

Candidate CI started atba447ed: run52982276952; actual outcomes still pending. No public launcher release is inferred from a queued/running workflow. Fresh local totals:89UI tests,4candidate-format tests,74migration/source checks,20CI-policy checks; frontend build and npm audit0findings pass.

#### First production-package observation (ba447ed/run52982276952)

- UI job164044102986 SUCCESS.
- Linux job164044333386 SUCCESS: actual release-mode DEB/AppImage packaging and ELF architecture/unchanged-input checks. Internal artifact18337971301,105916615bytes, GitHub archive digest `sha256:923f2e900706b394200a2cf7f532e465e8884045c652af0fc05e78e978de3d2c`. Metadata/CI evidence only; no local archive download or installer execution claim.
- Windows job164044333381 FAIL: production installer step succeeded, but the post-build checker reports **Build modified tracked inputs**. No candidate staged or accepted. Root cause still unknown: job-log redirect download returned EOF in this sandbox. Checker now preserves rejection and includes only changed path/status metadata to diagnose the next run; it never resets or silently allows changes. Fifth synthetic checker test verifies rejection before report creation.
- macOSjob164044333397 FAIL: production/native build steps completed but unchanged-input checker rejected modified tracked inputs; no macOS candidate accepted.

Attempt2 is requested to obtain the missing Windows mutation evidence with the same production/native/security gates. No public release or signature/trusted-publisher acceptance.

#### Attempt2 and diagnostic transport correction

Run52984589659/sourcee5da94b: UI164058193838SUCCESS, Linux164058437413SUCCESS, Windows164058437220FAIL at unchanged-input check after successful installer build, macOS164058437195last observed queued. Unfortunately extending a Python exception alone did not expose its path list in the GitHub annotation API; the Windows API had only a generic exit-code failure. Attempt3 prints an explicit escaped `::error::` annotation before raising the same rejection. No resetting, allowlisting or staging rejected inputs. Synthetic test checks exact percent escaping and absence of any candidate report.

The original launcher UI/native regression workflow52984589669at e5da94b completed SUCCESS; this does not override the package rejection or managed-distribution/signature/game gates.

#### Attempt3: mutation identified; npm selection fix prepared

Run52989480416/source5012d95: UI164069773865SUCCESS, Linux164069943940SUCCESS. Windows164069944195installed/native/production build steps passed, then explicit failure annotation identifies **`M launcher/ui/yarn.lock`**; candidate rejected. macOS164069943935last observed queued.

[Supporting source review and limits](../migration/LAUNCHER-PACKAGE-MANAGER-CANDIDATE.json): exact Tauri CLI2.13.0 package selection honors npm user-agent first, otherwise chooses a lock from unsorted OS-dependent directory iteration. Our direct-node invocation had no npm lifecycle marker despite installing with npm ci. Candidate attempt4 exports `npm/$(npm --version)` before invoking the same CLI: actual npm graph selected, full Tauri package-version checking retained. Legacy Bun/Yarn packaging locks remain byte-identical; no git reset, deletion, dependency re-resolution or mutation allowlist. Local isolated Yarn list attempted resolution but failed fetches, so the hosted writer attribution remains an evidence-backed hypothesis pending fresh candidates, not a claimed completed reproduction/fix.

Attempt4/run52993244247/source36d9fb8: UI164081152452SUCCESS; Windows164081339289/Linux164081339294build work in progress, macOS164081339324queued at observation. No package/signature acceptance yet. Attempt3macOS164069943935eventually cancelled because the hosted runner was not acquired, not a pass or a successful manual cancellation. Fresh local89UItests/production frontend build/npm audit0pass;5candidate and5production-wrapper regressions pass, including preserved bounded macOS retry behavior.

Latest observed follow-up:bb0e67d26.3run52995841124/job164089585538FAIL**40errors** (41→40; old ghost submission signature gone, not runtime acceptance);26.2run52995841070SUCCESS. Launcher attempt4run52993244247Windows164081339289FAILtracked launcher/ui/yarn.lock mutation **despite confirmed npm/10.9.9 selection**. Npm pin alone did not fix the mutation. Linux164081339294SUCCESS; macOS164081339324still building production installers. No reset/bypass/public release; next launcher investigation must identify actual lock writer rather than repeat npm hypothesis.

##### Attempt5 — reproduced npm-ci writer, pending hosted confirmation

Attempt4macOS164081339324also completedFAIL with same tracked Yarn mutation. Direct isolated npm10.9.9ci reproduces target-specific Yarn optional dependency rewrites before Tauri, even with scripts disabled; npm11.21.3same. Full source-path/hash evidence and Linux-host emulation limits in migration/LAUNCHER-NPM-CI-LOCK-WRITER.json. Preserve byte-exact Yarn export and Bun export config under packaging/legacy-locks rather than keeping an unsupported second graph in active npm UI project. Canonical npm lock/Bun Nix lock unchanged; no mutation exemption/reset/version-check bypass. Post-archive isolated Linux/win32/darwin override installs preserve all fixture inputs. Added phase checkpoints to fail at first dirty phase. Fresh attempt5requested; installer/runtime/signature/publication gates still pending.

##### Attempt5 hosted Windows/Linux results

Sourcee933e37/run52998472847: UI164098405138, Linux164098608340, **Windows164098608400SUCCESS**. Windows fresh annotations explicitly confirm clean tracked inputs at checkout/npm-ci/frontend/native/production and final PE x86_64 architecture+strict-input checksPASS. Internal unsigned installers only; not installation/game/restart/signature/SmartAppControl acceptance. macOS164098608296in_progress at frontend/native regression step at observation. No new public release; exact evidence in migration/LAUNCHER-NPM-CI-LOCK-WRITER.json.

##### Attempt5 all-platform candidate build complete

Run52998472847 overallSUCCESS on sourcee933e37: UI164098405138, Linux164098608340, Windows164098608400 and macOS164098608296SUCCESS. macOS independently ran native workspace regressions, productionDMG, all clean phase checkpoints and Mach-Oarm64/strict-input checks. No public release or install/game/restart/signature/SmartAppControl acceptance. Separate native migration52998472881macOS164098619751cancelled (run failed), not success; retained separately in evidence.

#### Current status — full26.3compile green; managed-distribution boundary ported

The earlier compiler-error entries above are historical observations. **f661eff/run53005938572/job164123521512SUCCESS**, including the complete26.3source tree, source-built MCEF and115synthetic JUnit integration tests, zero skipped. Same-source26.2foundation run53005938596SUCCESS/115tests, zero skipped. Evidence: `migration/SOURCE-PORT-26.3-COMPILE-RESULT.json`. No modules or GUI excluded; no actual generation/GPU/mixin acceptance inferred.

The removed `verify-foundation.py` import blocker is now replaced explicitly by `launcher/tools/verify-client.py`. The schema2assembler retains pinned origin/hash/Java-lock/no-clobber boundaries and now checks current Spectre identity, source-backed production mixins/access widener, GUI/security/module presence, licenses, selected Nova icon, exact target/API/loader, target-specific SDL isolation, bounded/duplicate-free ZIPs and source-built exact-target MCEF/vault packaging. Staged client bytes are checked again before network requests. Development/unaccepted markers are preserved, never promoted to acceptance by the builder. This is static packaging validation, not a malware audit or release authorization.

Fresh local29schema2builder/Java-catalog/rollback tests and13adversarial current-client tests PASS. Old independent-client fixtures are replaced with explicitly synthetic Spectre ZIP fixtures, not real bytecode. Hosted26.2and26.3workflows now check their actual built JARs; those new checks are pending. No descriptor/current managed distribution has yet been assembled from real artifacts or published; real managed install/start/restart, accounts/proxies/vault, native UI and trusted signing/Smart App Control gates remain blocking. Earlier blocker2is implementation-complete but awaits that hosted package evidence; blockers1,3and4remain. No public launcher release.

##### Hosted current-client boundary follow-up — actual packages PASS

a29b8ca:26.3run53007236128/job164127884760SUCCESS and26.2run53007236201/job164128168674SUCCESS, both including the newly added **actual JAR** static boundary and115JUnit tests/zero skipped.29assembly and13adversarial fixtures ran in the source job. Evidence: `migration/LAUNCHER-SPECTRE-DISTRIBUTION-BOUNDARY-RESULT.json`. The removed-verifier blocker is now resolved with real package evidence, not merely fixtures.

The new read-only managed-distribution candidate workflow will freshly build both targets, assemble real pinned schema2bundles, and run the production core installer/update/repair/offline **probe-process** restart in disposable storage. Internal candidate versions include the workflow run number; no release/tag/catalog promotion and no historical artifact overwrite. Its outcome is pending. Even a successful core probe is not native Tauri/Minecraft launch/restart, real-account/proxy/vault or trusted-signature/Smart App Control acceptance. Public launcher release remains blocked.

#### Superseding user request:1.0.0at New Year Munich midnight

The latest user request is now `migration/RELEASE-1.0-REQUEST.json`, with scope/timing in root `RELEASE-1.0.md`: **2027-01-01 00:00CET /2026-12-31 23:00UTC**. The0.3.0-beta.1history above remains historical candidate evidence, not a1.0release. No release has been scheduled/published and exact-second timing cannot be guaranteed. Launcher/runtime blockers first; further Donut integration after launcher completion.

Both real managed bundles and core install/update/repair/probe-process restart already PASS at6f8829d/run53008083859. The stale launcher-to-game path is now explicitly ported to a separate current-Spectre companion and actual donor frontend readiness. New native workflow checks actual managed JVM/world/ImGui frames and offline launcher/game restart; outcomes pending. Old independent-client tests/runtime results are not reused as acceptance. Production test-code rejection is strengthened; no user GUI/layout replacement, plaintext/session/keyfile fallback or OS security bypass. Real account/proxy/browser/vault and trusted-signature/Smart App Control acceptance remain blocking.

##### Fail-closed Microsoft persistence hardening

Review uncovered launcher-side session-only fallbacks despite the mod's stronger persistence policy. The current correction makes Microsoft persistence mandatory and transactional: original vault entry/selection/live account are retained on failed read/write/activation where rollback succeeds; rollback uncertainty is a hard error, not successful login. A failed refreshed-token save aborts before game startup/live replacement, rather than continuing only in memory. Explicit non-secret offline profiles are not Microsoft fallback accounts. New Rust/bridge/source regressions accompany this change; real provider/token-size/proxy/desktop-vault acceptance remains pending.

GitHub environment inventory currently reports no configured environments, including `windows-signing`. A trusted publisher identity and protected configuration must be supplied by the repository owner through GitHub, never chat. No unsigned/self-signed fallback or Smart App Control bypass is introduced.1.0is still requested, not scheduled/published.

##### First real native attempt: failed, with concrete26.3fix prepared

Current companions/distributions/core checksPASS in e5baba5/run53010114699, but native runtime jobsFAIL.26.3hit a Mixin accessor-interface default-method classification error; fix retains pure getter/setter accessors and moves actual pose logic to the caller, no module/mixin exclusions.26.2exited255after Spectre initialization; visible401from local test identity is not established as fatal cause. Already-redacted debug output and bounded crash/JVM reports are now surfaced for diagnosis, not suppressed. Evidence: `migration/CURRENT-SPECTRE-NATIVE-ATTEMPT1.json`. Nothing in this attempt accepts GUI/world/restart/generation or authorizes1.0publication.

##### Persistence tests pass all three native OS; startup attempt2diagnosed

9389ef6/run53011429040SUCCESS on donor UI and native Linux/macOS/Windows locked Cargo workspace, including five synthetic persistence tests. Not real-provider/OS-vault or size acceptance. Current runtime run53011428996FAIL despite both distribution/core/companion jobsPASS. Crash capture now proves26.2SoundControls generated invalid mixed-case stable IDs during registry initialization; exact control-ID canonicalization plus actual binding tests prepared.26.3passed the previous accessor prepare failure but exposes stale swing-duration/surface Mixin targets; file-scoped corrections preserve strict injections and behavior. Evidence: `migration/CURRENT-SPECTRE-NATIVE-ATTEMPT2.json`; no GUI/world/offline restart/release acceptance.

##### Startup attempt3partial progression, not world acceptance

ccbd159/run53012780101failed both native jobs; distributions/companions/corePASS. SoundControls real binding regressions PASS117/0on both target suites.26.2probe now progresses through title/ImGui to worldBuilder.create but disconnects and times out; earlier cause hidden by repeated loading logs. Bounded distinct-error context capture added, no timeout/gate weakening.26.3remaining swing-animation void-signature/field hook adapted to cached-duration/accepted-boolean semantics. `migration/CURRENT-SPECTRE-NATIVE-ATTEMPT3.json` retains honest failed evidence. Real world/offline restart still blocked.

##### Attempt4remains blocked

baad358/run53014078043FAILURE: fresh distributions/core/companionsPASS;26.2world disconnect unresolved,26.3SneakLocalPlayer field hook0/3. Read-only exact-target input/disconnect API inspection added; no require0or guessed fatal-warning fix. Uncurated tools suite also exposes six stale historical contracts (200tests,5failures/1error); targeted current suites are not represented as that entire suite passing. Evidence `migration/CURRENT-SPECTRE-NATIVE-ATTEMPT4.json`.1.0still not scheduled/published.

##### Exact input/disconnect contract evidence obtained

Both e92f243foundation/sourceport workflowsPASS, including new bounded startup API inspection.26.3moves the same3input-packet reads from tick to sendChanges: exact Sneak retargeting preserves strict3/3requirement and behavior. Test-only companion logs first actual disconnect screen narration for26.2diagnosis, not a world-check waiver.130migration and11harness fixturesPASS; fresh hosted companion/native world/offline restart still pending. Last completed runtimeFAIL; `migration/STARTUP-INPUT-DISCONNECT-API.json` is API inspection, not acceptance. No public release or scheduler configured.

##### Six stale tooling contracts migrated, not skipped

Full Python tools suite201PASS locally,0failures/errors/skips. Contracts now check selected-logo provenance, scoped candidate-version synchronization while retaining historical beta metadata, DEBUG-only legacy bridge isolation rather than nonexistent old UI-driver workflow runs, and real current Spectre target/core/native job boundaries. Full suite added to foundation source CI; hosted confirmation pending. `migration/LAUNCHER-TOOLS-CONTRACT-MIGRATION.json`. Current real runtime run53016623860on0e02db2has passed both actual distribution/companion/core jobs; native world/restart checks remain in progress, not accepted by these unit tests.

##### Full tooling CIgreen; native attempt5still fails

26283bf/run53017058598SUCCESS includes full201tooling checks in source164160846792; six stale contracts resolved without skips/deletions.0e02db2native run53016623860FAIL: both fresh production/companion/core jobsPASS but26.3Window/Freecam callback descriptors require exact new signatures (corrections prepared),26.2actual disconnect narration confirms network-protocol error during world entry. Underlying packet exception remains unknown; bounded packet-report capture added.132migration/202tools/12harness fixturesPASS locally. Evidence `migration/CURRENT-SPECTRE-NATIVE-ATTEMPT5.json`; no world/offline restart or1.0publication acceptance.

##### Attempt6 root cause identified; fresh native verification required

7bc1ccb/run53018147627FAIL:26.2packet report identifies missing sound `interactAt` mixin target during login;26.3fails SDL3 GLX visual/context creation, then unavailable Vulkan surface. d9c098eexact26.2/26.3API CIbothPASS and proves one combined `interact(Player,Entity,EntityHitResult,InteractionHand)`. Hook correction preserves successful local-action tracking once, pins four full descriptors and require1. CItries documented SDL3 EGL OpenGL context plus Mesa EGL libs without bypassing rendering/world/restart checks.134migration/202tools/29policyPASS locally. Evidence `migration/CURRENT-SPECTRE-NATIVE-ATTEMPT6.json`; still not native/world/account/signing/release acceptance.

##### Attempt7:26.2 native create and offline world restartPASS

86f7e99/run53021809253/job164177912746PASS: actual launcher IPC, managed Java25, current unmodified26.2JAR, rendered Spectre GUI, disposable world and new-process offline JVM/world restart. Software Linux/simulated input only; not real accounts/proxy/vault/physical GPU/signing acceptance.26.3creates its SDL OpenGL window with EGL but fails missing GameRenderer.displayItemActivation mixin target. Both distributionsPASS; exact26.3activation API investigation underway. Evidence `migration/CURRENT-SPECTRE-NATIVE-ATTEMPT7.json`. No1.0release/schedule/bump.

##### Attempt8:26.2 world/offline restart revalidated after activation split

d55599a/run53061713871/job164309135153PASS full simulated Linux native create/world/GUI/offline restart again.26.3job164309135120FAIL obsolete color-grading render arguments. Exact9f43API proves render()V and GameRenderState.shouldRenderLevel world gate before unchanged FogRenderer.endFrame boundary; color/motion callbacks corrected26.3only with strict selectors/require1.137migration/202tools/29policy fixturesPASS; fresh native verification pending. Evidence `migration/CURRENT-SPECTRE-NATIVE-ATTEMPT8.json`. Still no release/account/proxy/vault/trusted-signature acceptance.

##### PR3 and attempt9:26.2 remains green;26.3 camera callback corrected

Draft PR https://github.com/LeoGoettlinger/Unknown-Nova/pull/3 opened on request; not release-ready.1238294/run53063136124: distributionsPASS,26.2native164313651521PASS world/GUI/offline restart;26.3native164313651502FAIL Camera.extractRenderState expected DeltaTracker notfloat.26.3only exact callback/selector corrected with TAIL/require1 and all effect/culling gates retained.138migration/202tools/29policy fixturesPASS; fresh native validation pending. Evidence `migration/CURRENT-SPECTRE-NATIVE-ATTEMPT9.json`. No1.0release/version bump/schedule; real-account/proxy/vault/signing gates remain open.

##### Attempt10:26.2 native stillPASS;26.3 cloud color port corrected

4aa7111/run53137584290:26.2native164548748472PASS world/GUI/offline restart,26.3native164548748148FAIL old cloud render color hook0/1. f181exactAPI+ARGB uniform bytecode proves former first-int color now enters CloudRenderer.prepare. Strict26.3only fullselector/HEAD/argsOnly/ordinal0/require1 correction preserves Atmosphere behavior.139migration/202tools/29policy fixturesPASS; fresh native check required. Draft PR3 stays open, not merged/released. Evidence `migration/CURRENT-SPECTRE-NATIVE-ATTEMPT10.json`; no1.0release or automatic schedule.

##### Attempt11: batch correction of remaining callback signatures

26.2native world/offline restart remainsPASS (5a062af/run53139360268/job164554233582).26.3next Weather signature failure led to batch audit:159Inject selectors checked,13real mismatches identified; all13corrected together across weather/sky/falling-block/GUI/clock, with original module gates/effects preserved. Client-clock marking preserves original synchronized objects/ticks/rate and changes only overworld display while enabled.148migration/202tools/29policy fixturesPASS;685Java/zero exclusions. Fresh exact-classfile audit and native world/restart stillrequired; not release acceptance. Evidence `migration/CURRENT-SPECTRE-NATIVE-ATTEMPT11.json` and `migration/MIXIN-CALLBACK-AUDIT-26.3.json`.

Batch source59cfabe exact-classfile validationPASS:161selectors/0issues/0unsupported. Full26.3source compiled. Static verifier rejected reviewed new child mixin until explicit strict allowlist/required-class update; adversarial tests now203toolsPASS,148migration/29policyPASS. Fresh distribution/native stillrequired; external Maven429 also observed in baseline, not conflated with source/runtime acceptance.

Next run53145151137/dda6c3f both distributionsPASS and both foundation/source-port workflowsPASS.26.3native164572568046failed next NoInvLeak non-Inject INVOKE descriptor's old pipeline namespace. File-scoped correction preserves all privacy/stream-overlay behavior. Separate companion extended with actual loaded isolated clock-instance behavior checks and module-state restoration; validator rejects omitted/overclaimed evidence.149migration/205tools/29policyPASS, fresh native pending.

##### Latest: strict worldgen semantic boundary, not a release

Sourcefb14776/run53147830184:both distributionsPASS;26.2native164580942709PASS world/GUI/offline restart.26.3native164580942644progressedthroughactualGUI/world/isolatedclockchecks, completevanilla registrybootstrap andexact3tagvalidation, then correctly rejected newly composite/height-aware ore targets. No26.3world/restartacceptance; no skippedore or parser/tagbypass. Sourceport53147829934andfoundation53147836259PASS; nativevault53147836438PASSall3OSfixtures (not realprovideracceptance).151migration/205tools/29policy localPASS. Evidence `migration/CURRENT-SPECTRE-NATIVE-ATTEMPT12.json`, `migration/ORE-TARGETS-26.3-API.json`; exacttargetpredicates/heightboundaries/compressedblockapplicability stillneedimplementation+validation. Signing, physicalhardware, fullparity andrealaccount/proxy/browsergates remainunaccepted;1.0notpublishedorscheduled.
