# Existing Block ESP: explicit-seed original ore prediction

## Scope

The received-block scanner remains the default in **the existing `block-esp` module**, with its color list, EspStyle, merging and tracer behavior. The new `Seed prediction` source is an opt-in alternative, not another registry entry. Spectre's GUI/layout and selected Nova branding are unchanged.

Adapted from the uploaded Donut Client (`donut-client-main.zip`), MIT, copyright 2026 Donut Client contributors: `BlockEspSettings`, `OreMarker`, `VanillaOreGenerator` and controller lifecycle concepts. License remains `unknown-nova/LICENSE_donut-client.txt`; adapted hashes are in `DONUT-INTEGRATION.json`. Exact-target constructor evidence is in `ORE-PREDICTION-API.json`.

## Behavior and limits

- An explicitly supplied **signed 64-bit decimal seed**, stored as text to avoid floating-point loss; invalid/overflowing input is reported rather than replaced. No seed recovery. Seed setting is private in ordinary module shares, but remains in normal local Spectre configuration; this is not credential-vault storage.
- Overworld only; exact deepslate emerald/coal variants, independent colors/toggles, chunk radius1–8, opacity, tracers and status HUD. HUD says **original positions**, not current blocks or proof of live server state. Custom terrain/datapacks, different generation versions, wrong seeds, mined/placed blocks and server modifications can invalidate predictions.
- One lazily opened, worker-owned vanilla generation context. FULL chunks, not FEATURES-only; vanilla resource packs only; no server loop, listener, players or gameplay ticks requested. Static tags are not committed over the connected client's registries. Every8 requests expire chunk tickets; generation context recycles after128 chunks.
- At most one pending chunk; nearest-first scheduling; revision invalidation on level/seed change, disable, rescan or disconnect. Worker closes its own generation resources. Nonblocking client shutdown queues worker cleanup; abrupt process termination cannot guarantee deletion of scratch files.
- Bounded cache512 chunks/250,000 markers, nearest8192 published markers, default2048 rendered boxes and128 tracers (configurable upper limits8192/512). Loaded air suppresses a marker; no real chunk requests are issued by the controller. Cached results are original generation positions, never current-world verification.
- Scratch worlds live only in uniquely owned `generation-*` directories under Nova's `.cache/ore-prediction`; no existing saved world is opened. Cleanup traverses without following symlinks and does not delete sibling generations. Failures stop scheduling until an explicit rescan; diagnostics go to the normal log without logging the seed.

## Validation status before integrated CI

- Actual26.2/26.3 dependency declarations inspected at42cb984: foundation run52976233810/job164024224562 SUCCESS;26.3 run52976233771/job164024070007 FAILED. These preimplementation runs are **API evidence, not tests of this feature**.
- Pure helper compilation (queue, scheduler, scratch, settings plus LocalFiles) passes ECJ Java25. This is not the integrated generator build.
- Added26 JUnit cases:13 queue/concurrency/cache/shutdown,7 seed/scheduler,4 scratch ownership/link isolation,2 exact ore/immutable marker. These are synthetic CPU/block-registry tests, never a generation server or live client. Execution pending fresh integrated build.
- Local migration/source/provenance contracts65PASS; CI-policy17PASS. Five new contracts cover integration and target-specific boundaries, not runtime behavior.
- Fresh full26.2/26.3 source builds required. Live generation parity, no-tag mutation, actual resource lifecycle, world-switch/disconnect, config restart and GPU/HUD/mixin behavior remain **unaccepted**. No supported26.3 artifact, launcher change or release claim.

### First integrated compile

00880ff/run52977283112/job164027736645 failed at Java compilation: PackRepository does not implement AutoCloseable. The attempted method-reference fix at ed6fc8f/run52977730211/job164029216673 also failed because this target has no PackRepository.close() method. That extra cleanup call is removed: opened pack resources belong to WorldStem / its resource manager. The donor did not close PackRepository either. Repository declarations added to exact API diagnostics. JUnit did not execute in either failed build. Fresh rerun required.

## Fresh integrated result — c2435e4

[`ORE-PREDICTION-RESULT.json`](ORE-PREDICTION-RESULT.json) is the canonical scoped result, superseding the pending-build wording above:

- **26.2 [52978253601](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52978253601)/job164030953748 SUCCESS**: full build, Atlas and security/storage fixtures. **115 JUnit passed,0skipped** (89previous +26added). CPU tests do not initialize a generation world or game client.
- **26.3 [52978253589](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52978253589)/job164030907179 FAILED:113 compiler errors**. No new prediction or BlockEspModule files occur in the reported error inventory. This is not isolated compilation, mixin or runtime acceptance.
- Local migration/source/provenance/GUI contracts65PASS; CI-policy17PASS; pure-helper ECJ25 compilation and diff check pass.
- Exact26.2/26.3 PackRepository declarations now confirm no AutoCloseable/close() API. WorldStem/resource manager owns opened pack resources; API follow-up is recorded separately from the earlier42cb984 report.
- Generation parity, static-tag isolation and real lifecycle/GUI/config-restart behavior remain unaccepted. Full26.3, all-module parity and launcher package/signature/account/game gates remain open. Launcher and published26.2beta unchanged; no publication.
