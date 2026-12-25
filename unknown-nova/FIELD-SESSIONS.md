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

**Local source checks passed:**182 client-source,155 launcher-source and53 CI-policy Python tests. The policy checks required installing their pinned PyYAML6.0.3 dependency in a temporary directory; the first attempt could not import it. No Java is installed locally. **JVM and dual-target runtime validation pending.** Historical72-screen/1399-world results validate the previous field baseline, not these new session tools. No physical-input/hardware-GPU/external-server/release/signing/full-project acceptance is claimed.


### First combined attempt and corrections

Run51785936089 on01d2253 passed the two selected Java suites (160233 combined /2228 profile assertions), both default client builds and26.3 distribution. It did **not** pass overall:26.2 no-world rendering exhausted the previous180s tick deadline at phase69 while retaining all30 frames per screen; GitHub API rate limiting interrupted26.2 distribution and26.3 native descriptor preparation. The expanded78-screen probe now has a bounded360s tick budget inside the existing600s wall deadline; neither screens nor frames were reduced. Follow-up also tightens invalid cooldown/glide continuity and hook replacement-gap semantics and exercises actual option-revision clearing against a frozen details snapshot. Follow-up validation pending; failed/incomplete attempts are not acceptance.
