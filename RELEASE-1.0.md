# Requested Unknown Nova 1.0 release

**Target: 1 January 2027, 00:00:00 Munich (Europe/Berlin/CET), equivalent to 31 December 2026, 23:00:00 UTC.** The user explicitly confirmed this timestamp. Version requested: **1.0.0** for the current26.2/26.3mod and Nova launcher scope;26.4.1remains deferred.

**Stable1.0 not published, not scheduled, not technically accepted.** Separate explicitly authorized [testing prereleases are now public](TESTING-PRERELEASE.md), with all63public assets independently downloaded/hashed in read-only run53179217083. Exact-second publication cannot be guaranteed by GitHub Actions runner/cron/API/network timing. No early/late publication or weakened acceptance is authorized by the machine request (`migration/RELEASE-1.0-REQUEST.json`). Do not call a request or queued workflow an actual release.

## Later explicit testing-publication authorization

The user subsequently directed actual publication after feasible preparation, not another status-only hold. [`migration/TESTING-PRERELEASE.json`](migration/TESTING-PRERELEASE.json) authorizes a separate **testing-only, prerelease/not-latest** publication of exact already-tested builds, superseding the original time restriction for that scope only. Stable1.0acceptance and all original candidate flags remain false. The source-bound workflow includes matching full sources, locked Rust/npm dependency sources and original licenses, exact target/tag URLs, draft download/rehash and public download/rehash. Launcher DEB/NSIS/arm64DMG first, then26.2/26.3managed distributions. AppImage withheld for additional bundled-library source/license/runtime work. Those scoped testing releases are now actually published and independently public-byte-verified: [`TESTING-PRERELEASE.md`](TESTING-PRERELEASE.md), machine result [`migration/TESTING-PRERELEASE-RESULT.json`](migration/TESTING-PRERELEASE-RESULT.json). Failed preliminary publication/recovery attempts remain recorded; stable1.0gates were not waived.

## Order of work

1. Finish the current launcher/runtime path, not the discarded independent client.
2. Establish actual current-client launch/restart and native GUI/mixin/generation evidence, real persistent account/proxy/vault behavior, complete package/source/integrity checks and trusted Windows signing/Smart App Control without bypasses.
3. Prepare synchronized1.0versions/fresh release candidates and publish only with accepted gates and honest timing.
4. Resume substantive missing Donut modules after the launcher is finished; enhance equivalents rather than inflate module counts. Spectre GUI/layout and actual LiquidLauncher frontend remain retained.

## Current runtime evidence

Latest detailed record: [`migration/CURRENT-SPECTRE-NATIVE-ATTEMPT14.json`](migration/CURRENT-SPECTRE-NATIVE-ATTEMPT14.json). Historical failures remain recorded, not silently rewritten as passes.

- **Both targets PASS:** source `9bb96d0`, [run53152201458](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53152201458), fresh26.2and26.3managed distributions and actual native launcher IPC → pinned managed Java25 → Spectre GUI → disposable world → offline new-process restart.
- **26.2:** native job164594635891,98,320checks per game process. **26.3:** native job164594635846,213,612checks per game process, including isolated client display-clock behavior. Both derive30ore specifications and generate32,250non-air sample blocks, with repeated terrain deterministic and live sample ore tags unchanged.
- **Independent26.3target oracle PASS:** execute original vanilla RuleTest objects for30features ×384world heights ×10actual block states =115,200comparisons in EACH create/restart process.40actual height-predicate nodes are exercised; target evaluation leaves RNG unchanged. Stone/deepslate ore variants can differ by height while their compressed ORE applicability is constant. This is not full decoration/generation parity. Exact predicates/tag JSON/hashes and implementation evidence: [`migration/ORE-TARGETS-26.3-API.json`](migration/ORE-TARGETS-26.3-API.json).
- **Java127tests/zero skipped PASS**, including10new predicate/height/compression/uncertainty tests. Read-only structural audit checks161Inject and86non-Inject target-method selectors; it does not replace invocation-site, local-capture, visual or runtime checks.
- **Current launcher frontend/audit and locked Rust workspace tests PASS on Windows, macOS and Linux**, current-head PR-run53169863969 (958aab1). Native OS vault fixtures also PASS on all3OSes, run53169863897; these are not real-provider/token lifecycle acceptance or final installer/signature checks.
- Local regressions: **156migration +241launcher/tools +32workflow-policy +93UI =522tests PASS**, frontend buildPASS/npm audit0findings.686Java sources generated, zero module/GUI exclusions.26.2production source remains unchanged;26.4.1is deferred. All strict package, tag, unknown-format and compression gates remain active; production packages reject companion test classes.

## Current unsigned installer bytes and downloads — scoped PASS

Source85dc199, [run53157927083](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53157927083): actual Windows x86_64NSIS, Linux x86_64DEB/AppImage and macOS arm64DMG **allPASS exact full predicted release-binary payload checks**. Model only pinned Tauri bundle-marker stamping and same-tool AppImage RPATH; no extracted-byte normalization, no disabled bundler patching or OS protections. Fresh-runner download-integrity job164624714533 independently downloads all3platform artifacts and confirms all4container hashes/sizes match source-bound reports/checksums. Full evidence: [`migration/LAUNCHER-INSTALLER-PAYLOADS.json`](migration/LAUNCHER-INSTALLER-PAYLOADS.json).

These remain internal unsigned0.3.0-beta.1candidates, not final installed1.0packages. No installer execution, consumer payload re-extraction, reproducible-build or publisher-authenticity/signature claim. This does not establish independent remote integrity for all managed client/JRE/distribution assets. Historical failed attempts stay recorded.

## Production installation/removal — scoped hosted PASS

Source958aab1, [attempt11/run53169855877](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53169855877), **all8jobsSUCCESS**: fresh3OSproduction payloads/download rehash againPASS, then separate new3OSinstallation consumers rehash all4containers before installation. WindowsNSIS164655067761 executes actual installer/uninstaller; Linux164655067812 uses actual apt/dpkg with strict existing-path/package refusal and pinned private asset-plugin SHA256 before/after install, then confirms all Nova package files removed; macOS164655067760 copies from verified readonly DMG, detaches, checks exact installed app executable and removes only owned copy. AppImage is portable placement/permissions/container/payload re-extraction/removal only, not execution. All installed main binary digests/architectures match, and normal runner user-data fixtures preserve settings plus26.2/26.3world sentinels. Source review corrected the exact per-app Tauri plugin path, not a blanket filesystem or integrity waiver.

Evidence: [`migration/LAUNCHER-PRODUCTION-INSTALL.json`](migration/LAUNCHER-PRODUCTION-INSTALL.json). Earlier Linux preflight rejection remains recorded. Same-head full launcher PR53169863969/vault53169863897/sourceports53169863951PASS; duplicate launcher push53169855883had a hosted macOS capacity/acquisition failure, not a test pass. **No installed launcher/game/account execution, physical user machine, publisher/signature/Gatekeeper/SmartAppControl or complete stable-release acceptance is claimed.** Still unsigned0.3.0-beta.1candidates.

## Remaining release gates

- Final signed/user-machine production installer and installed launcher/game/account restart acceptance, corresponding sources/licenses, trusted publisher integrity and remaining managed-distribution independent remote asset checks. Unsigned payload/download consistency and scoped hosted install/remove now PASS, not complete stable installed-runtime acceptance. Managed game bundles/native world/restart now pass for both targets; this is not final installer acceptance.
- Real Microsoft login/refresh/persistence, authenticated proxy, native browser and real account/OS-vault/token-size acceptance. Locked transactional persistence fixtures passed on all3desktop OSes; fixtures are not real-provider acceptance.
- Physical GPU/input and full generation/module visual parity. CI software rendering and deterministic samples do not establish these.
- Trusted platform signing and Windows Smart App Control. Repository environment inventory currently contains no configured environments; this says nothing about the presence of individual repository secrets. A trusted publisher identity must be provisioned securely by the owner. The signing workflow remains fail-closed while migration acceptance is pending; no self-signing, unsigned fallback or security bypass.
- Final synchronized1.0versioning, candidate provenance/corresponding source/licenses, explicit accepted release checks and publication timing.

No account password, token, certificate or private key should be posted in chat. Existing historical releases, prereleases and the verified old-client backup remain unchanged. Draft [PR3](https://github.com/LeoGoettlinger/Unknown-Nova/pull/3) carries this work; it is not a stable release.

## Installed production Linux UI follow-up (scoped PASS)

[Run53193172676](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53193172676)
executes the unchanged **public** Linux0.3.0-beta.1DEB, rather than debug code: actual
offline-profile/settings UI, normal exits and fresh-process restoration on26.2/26.3,
with exact installed-binary hashes and preserved world fixtures. Four processes and
20screenshot checkpoints; complete locally reconstructed/digest-verified report in
[`migration/LAUNCHER-PRODUCTION-RUNTIME.json`](migration/LAUNCHER-PRODUCTION-RUNTIME.json).
[Method and explicit limits](launcher/PRODUCTION-RUNTIME.md). This closes only that Linux
launcher UI subset of the installed-runtime gate. Installed game/real-provider restart,
Windows/macOS runtime, physical hardware, trusted signatures and stable1.0remain open.
Fresh offline/no-distribution empty-state UX may still show Loading..., not game readiness.
Historical install-only reports remain unchanged. No public asset mutation or new release.
