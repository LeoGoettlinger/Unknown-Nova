# Requested Unknown Nova 1.0 release

**Target: 1 January 2027, 00:00:00 Munich (Europe/Berlin/CET), equivalent to 31 December 2026, 23:00:00 UTC.** The user explicitly confirmed this timestamp. Version requested: **1.0.0** for the current26.2/26.3mod and Nova launcher scope;26.4.1remains deferred.

**Not published, not scheduled, not technically accepted.** Exact-second publication cannot be guaranteed by GitHub Actions runner/cron/API/network timing. No early/late publication or weakened acceptance is authorized by the machine request (`migration/RELEASE-1.0-REQUEST.json`). Do not call a request or queued workflow an actual release.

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
- **Current launcher frontend/audit and locked Rust workspace tests PASS on Windows, macOS and Linux**, run53152201614. Native OS vault fixtures also PASS on all3OSes, run53152210101; these are not real-provider/token lifecycle acceptance or final installer/signature checks.
- Local regressions: **156migration +207launcher/tools +29workflow-policy tests PASS**.686Java sources generated, zero module/GUI exclusions.26.2production source remains unchanged;26.4.1is deferred. All strict package, tag, unknown-format and compression gates remain active; production packages reject companion test classes.

## Remaining release gates

- Final current-source installers, corresponding sources/licenses, independent remote artifact-integrity and installer execution validation. Managed game bundles/native world/restart now pass for both targets; this is not final installer acceptance.
- Real Microsoft login/refresh/persistence, authenticated proxy, native browser and real account/OS-vault/token-size acceptance. Locked transactional persistence fixtures passed on all3desktop OSes; fixtures are not real-provider acceptance.
- Physical GPU/input and full generation/module visual parity. CI software rendering and deterministic samples do not establish these.
- Trusted platform signing and Windows Smart App Control. Repository environment inventory currently contains no configured environments; this says nothing about the presence of individual repository secrets. A trusted publisher identity must be provisioned securely by the owner. The signing workflow remains fail-closed while migration acceptance is pending; no self-signing, unsigned fallback or security bypass.
- Final synchronized1.0versioning, candidate provenance/corresponding source/licenses, explicit accepted release checks and publication timing.

No account password, token, certificate or private key should be posted in chat. Existing historical releases, prereleases and the verified old-client backup remain unchanged. Draft [PR3](https://github.com/LeoGoettlinger/Unknown-Nova/pull/3) carries this work; it is not a stable release.
