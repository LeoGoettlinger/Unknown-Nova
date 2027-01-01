# Requested Unknown Nova 1.0 release

**Target: 1 January 2027, 00:00:00 Munich (Europe/Berlin/CET), equivalent to 31 December 2026, 23:00:00 UTC.** The user explicitly confirmed this timestamp. Version requested: **1.0.0** for the current26.2/26.3mod and Nova launcher scope;26.4.1remains deferred.

**Not published, not scheduled, not technically accepted.** Exact-second publication cannot be guaranteed by GitHub Actions runner/cron/API/network timing. No early/late publication or weakened acceptance is authorized by the machine request (`migration/RELEASE-1.0-REQUEST.json`). Do not call a request or queued workflow an actual release.

## Order of work

1. Finish the current launcher/runtime path, not the discarded independent client.
2. Establish actual current-client launch/restart and native GUI/mixin/generation evidence, real persistent account/proxy/vault behavior, complete package/source/integrity checks and trusted Windows signing/Smart App Control without bypasses.
3. Prepare synchronized1.0versions/fresh release candidates and publish only with accepted gates and honest timing.
4. Resume substantive missing Donut modules after the launcher is finished; enhance equivalents rather than inflate module counts. Spectre GUI/layout and actual LiquidLauncher frontend remain retained.

## Current runtime evidence

Latest detailed record: [`migration/CURRENT-SPECTRE-NATIVE-ATTEMPT12.json`](migration/CURRENT-SPECTRE-NATIVE-ATTEMPT12.json). Historical failures remain under `migration/CURRENT-SPECTRE-NATIVE-ATTEMPT*.json`, not silently rewritten as passes.

- `fb14776`, run53147830184: fresh26.2and26.3managed distributions **PASS**, including exact-JAR package boundaries and production core install/update/repair/probe-process restart checks.
- **26.2 native launcher IPC → managed Java25 → actual Spectre GUI → disposable world → offline new-process restart PASS**, job164580942709. Each game process performed98,320checks, generated32,250non-air sample blocks and derived30ore specifications; live sample ore tags remained unchanged. This is Linux software rendering/simulated input, not full generation parity or physical hardware acceptance.
- **26.3 not accepted:** job164580942644passed startup, title/world GUI, isolated display-clock checks, complete vanilla registry bootstrap and strict three-tag validation, then rejected a newly composite/height-aware ore target in `OreSpec`. No complete26.3world/restart proof was produced. The parser remains fail-closed; no ore, terrain or tag check was skipped. Exact failing predicate and dependency tag JSON/hashes: [`migration/ORE-TARGETS-26.3-API.json`](migration/ORE-TARGETS-26.3-API.json).
- Complete vanilla world lookup factory `createWorldLookup()` and26.3-only exact deepslate tag expectation are now confirmed by dependency API/resource inventory and actual native execution. The previous obsolete `createLookup()` factory failed compilation and is not acceptance.
- Read-only structural audit now checks161Inject selectors and86non-Inject target-method selectors, with0issues/0unsupported. It does **not** validate every INVOKE site, local capture, field target, handler or rendered module behavior and never replaces native tests.
- Local regressions: **151migration +205launcher/tools +29workflow-policy tests PASS**. Test-only companion classes remain forbidden in production packages. All original module gates/privacy controls and strict mixin/package checks are retained.

## Remaining release gates

- Complete26.3native world/restart and current-artifact integrity/package validation.
- Real Microsoft login/refresh/persistence, authenticated proxy, native browser and real account/OS-vault/token-size acceptance. Locked transactional persistence fixtures passed on all3desktop OSes; fixtures are not real-provider acceptance.
- Correctly implement the26.3composite/height-specific ore targets without flattening boolean/height conditions, skipping ores or weakening tag checks. Validate compressed block categories and target applicability before claiming prediction parity.
- Physical GPU/input and full generation/module visual parity. CI software rendering and deterministic samples do not establish these.
- Trusted platform signing and Windows Smart App Control. Repository environment inventory currently contains no configured environments; this says nothing about the presence of individual repository secrets. A trusted publisher identity must be provisioned securely by the owner. The signing workflow remains fail-closed while migration acceptance is pending; no self-signing, unsigned fallback or security bypass.
- Final synchronized1.0versioning, candidate provenance/corresponding source/licenses, explicit accepted release checks and publication timing.

No account password, token, certificate or private key should be posted in chat. Existing historical releases, prereleases and the verified old-client backup remain unchanged. Draft [PR3](https://github.com/LeoGoettlinger/Unknown-Nova/pull/3) carries this work; it is not a stable release.
