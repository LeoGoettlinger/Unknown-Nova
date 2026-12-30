> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Six opt-in field session summaries

These six enhancements deepen the existing field modules. The registry stays at **37 modules and24 HUD cards**; there are no lookalike module aliases. Every existing default is preserved. Each module has a new **default-off `session-summary`** option, taking the explicit additive profile allowlist from114 to120 keys. Older profiles require the existing reviewed upgrade; no automatic apply, save, bindings or activation.

| Existing module | New session tool | Interpretation |
| --- | --- | --- |
| Target HUD | Observation-window/tick counts and min/max eye-to-hit distance. | Contiguous object reference only. Miss, GUI/focus gap and reacquisition start a new window; not unique entities or identities. No names/IDs/positions retained in details. |
| Held Cooldowns | Per-hand positive-signal windows, observed ticks and peak received fraction. | A gap/restart can split a window. These are not item uses, elapsed server cooldown duration or readiness. Empty/excluded hands reset active continuity. |
| Fall Monitor | Observed airborne fall ticks, maximum fall distance/descent, observed ground ends and interrupted episodes. | Ground completion is sampled before the default hidden-on-ground HUD gate. GUI/focus/water/glide/vehicle interruptions do not count as landings. No damage attribution or survival prediction. |
| Glide HUD | Eligible observation ticks/windows, cumulative horizontal/descent position intervals and rejected-interval count. | Only contiguous active-glide observations, not official flight statistics. Gaps rebase. Jumps over8 blocks/nonfinite positions split continuity and are rejected; distances cap at1billion blocks per accumulator. No steering/range prediction. |
| Inventory Delta | Session gained/lost totals and up to64 per-registry-type gain/loss pairs, shown in sorted frozen details. | Uses the same36/27-slot samples, no additional reads. Baseline is not a gain. Coherent internal slot moves cancel; partial packet updates can appear separately. No pickup/drop/consumption attribution. Additional distinct types count toward aggregate totals and an untracked-change counter, not an unbounded map. Totals saturate at `Long.MAX_VALUE`. Scope change clears both baseline and summary. |
| Fishing HUD | Own hook observation windows, disappearance versus interruption counts, observed/wet ticks and maximum eye-to-hook distance. | A window is not proof of a cast. Disappearance is not proof of reeling/catching. GUI/focus gaps release the live hook reference without inventing an end. Replacing a still-observed hook records an interruption rather than inventing a disappearance. No bite/loot prediction or automatic fishing. |

## Controls and lifecycle

`-` → module settings → **Lokale Sitzungsstatistik sammeln** enables that instrument's session summary. Its normal HUD gains one summary row; the24-card editor shows explicit fabricated `MUSTER` content and its existing geometry/revision cancellation includes the option.

**Sitzungsdaten ansehen** captures a frozen, wrapped/paginated read-only view through the existing shared review screen. The details do not refresh underneath you and have no confirmation, clipboard, export or file actions. They remain an explicitly captured numeric/registry-type snapshot even if the live session changes. The navigation callback is registry/screen-owner guarded. Looking at details never enables a module or changes settings/profiles.

Disable/re-enable a module or change its session option to reset its summary. Player replacement, invalid/dead/spectator context and actual world/disconnect lifecycle also clear it. Ordinary GUI/focus gaps release continuity references but retain aggregates; the held/inventory modules retain their existing own-data collection contexts. New options off means no session samples are collected. No summaries, live entity references or inventory data are persisted in profiles. Numeric summaries contain no target identities, entity names or coordinates. F1 and Nova HUD privacy continue to suppress drawing, not collection.

## Verification

All six tools were implemented before combined checks. Added deterministic owner-thread/gap/saturation/finite-budget contracts, six-key default-false profile upgrade checks, six real no-world settings-to-frozen-details screens and live-world target/cooldown/fall/glide/inventory/fishing assertions, followed by actual disconnect cleanup.

**Local source checks passed:**182 client-source,155 launcher-source and53 CI-policy Python tests. The policy checks required installing their pinned PyYAML6.0.3 dependency in a temporary directory; the first attempt could not import it. No Java is installed locally. **JVM and dual-target runtime validation completed**, with the exact selected scope below. Historical72-screen/1399-world results validate the previous field baseline, not these new session tools. No physical-input/hardware-GPU/external-server/release/signing/full-project acceptance is claimed.


### First combined attempt and corrections

Run51785936089 on01d2253 passed the two selected Java suites (160233 combined /2228 profile assertions), both default client builds and26.3 distribution. It did **not** pass overall:26.2 no-world rendering exhausted the previous180s tick deadline at phase69 while retaining all30 frames per screen; 26.3 native descriptor preparation hit a confirmed GitHub API rate limit. The26.2 distribution descriptor-preparation step also failed, but detailed log retrieval returned EOF, so its root cause remains unconfirmed (not established as rate limiting). The expanded78-screen probe now has a bounded360s tick budget inside the existing600s wall deadline; neither screens nor frames were reduced. Follow-up also tightens invalid cooldown/glide continuity and hook replacement-gap semantics and exercises actual option-revision clearing against a frozen details snapshot. Follow-up validation passed within the selected scope below; failed/incomplete attempts are not acceptance. Requests to retry the old jobs/run were refused by GitHub; those failures remain recorded.


### Completed follow-up

[Run51786900804](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51786900804), exact **962773e195f5a9a6193828f95ea0962b50f4d390**, completed **SUCCESS: nine selected jobs**. Standalone distribution-smoke was intentionally skipped by the existing path selector.

- **CombinedContracts:160235** deterministic assertions. The first attempt's **ProfileContracts:2228** remains the profile proof; those production/test sources were unchanged in the follow-up and that task was not rerun.
- **26.2 and26.3 default client builds PASS.** Each standalone client passed **78 screens ×30 actual extracted frames** and **1411 disposable singleplayer assertions**. Both FIELD_SESSIONS_SCREEN_PASS and FIELD_SESSIONS_WORLD_PASS markers were read for both targets.
- **Both native launcher paths PASS:** separate test companion/default production artifact, exact unpublished descriptor preparation, managed Java25 production-client world, explicit fixture update and actual restart without external networking. These are actual successful job/step conclusions, not inferred from standalone markers.
- First-attempt26.3 standalone distribution installer proof remains scoped to01d2253. There is **no claim of a latest dual-target standalone distribution run**; both latest native paths did prepare their exact descriptors and complete world/offline restarts.

Exact job IDs, failures, task-selection boundaries and observed markers are in [`provenance/field-sessions.json`](../provenance/field-sessions.json). No signing, release publication, physical-input/hardware-GPU/external-server/account or whole-project acceptance is claimed.
