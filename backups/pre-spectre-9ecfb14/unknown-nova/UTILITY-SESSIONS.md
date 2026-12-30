> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Six bounded utility session tools

`-` → existing utility module → Details → **Nutzwerkzeuge** →
**Erfasste Auswertung**. The six existing IDs remain independently default-off.
Opening a tool never activates its module or reads game data. It calculates from
already copied observations; no extra settings/profile keys, mixins, dependencies,
network requests, file or clipboard paths. Still **37 modules /24 HUD cards /127
additive profile keys**. Existing HUD contents/defaults remain unchanged.

| Existing module | New tool and exact scope |
| --- | --- |
| Inventory Summary | Stack-size histogram of the most recent copied36 main/hotbar slot counts, nonempty minimum/maximum/mean and whole item total. Reuses the same36 reads; no item IDs/components, armor/offhand/container contents, capacity inference or inventory action. At most36 histogram bins. |
| Keystrokes | Seven saturating aggregate held-mapping tick counters, observed eligible ticks/windows/gaps, ticks with any/opposing directional mappings, maximum simultaneous mappings. GUI/focus loss/pause interrupt eligibility. No key/chord sequence, timestamps, physical presses, CPS, text or mouse collection. Synthetic/automated Vanilla holds are indistinguishable. |
| Session Timer | At most8 explicitly reviewed manual laps of the existing monotonic module timer, with total and delta seconds. Captured time may advance during review; only the frozen captured seconds are appended after **Runde speichern**. History-only clearing requires separate **Runden leeren** confirmation and does not reset/stop the timer. |
| World Clock | Six strictly-next nominal clock markers (0/6000/12000/13000/18000/23000), ordered by positive cyclic tick offset1..24000. Exact marker means next cycle, not zero. Uses received default clock, not visual Time Changer. Fixed dimensions suppress schedule. No wall-time/daylight/sleep/weather forecast. Extreme long clock values use modulo offsets without adding to the original long. |
| FPS HUD | Min/mean/max and nearest-rank P10/P50/P90 of up to60 latest Vanilla FPS **tick reports**. Unknown reports age out old values; zero is valid. Repeated readings are not independent samples. Not frame durations,1%-lows, GPU performance or server TPS. Independent of the existing optional on-HUD statistics window; toggling that option keeps its original reset behavior. |
| Connection HUD | Same bounded60-report statistics for the own received PlayerInfo latency. Null/negative unknowns are counted and age out old values. No remote identity retention, ping, jitter, packet-loss, server-list or TPS measurement. |

Nearest-rank is `ceil(p*n/100)` in sorted valid observations. For an even count,
P50 is the lower middle value, not the arithmetic mean of two values. Integer
comparison is exact; displayed means are rounded to three decimals. FPS/latency
rings are collected only while their existing modules are explicitly enabled;
tools do not start collection. Details show empty/unavailable state if disabled.
The key counters and cached inventory/clock data use that same activation window.
All six caches/history clear on disable, actual world-object change or disconnect.

## Review and lifecycle

Details are immutable wrapped/paginated snapshots with only previous/next/Back.
They do not refresh underneath the user; resize only rewraps. Old captured values
remain visible until closed, even after collection stops. There is no export.
The hub uses current screen/widget generation, focus and actual level/player/
connection identity guards; resized/removed callbacks cannot open a new review.

Laps are owner-thread, revision-bound and one-shot. Another committed lap/clear or
timer reset invalidates a pending plan; observation of later elapsed seconds alone
does not. The native review additionally captures registry lifecycle, both timer
rule revisions (including ABA), level/player/connection, and discards confirmation
on observed focus loss, resize, Back/removal or context replacement. Session Timer
must remain enabled. Seconds resolution means two explicit laps can have a zero
segment; this is not a duplicate auto-record. After history clearing, the next
segment is relative to the captured clear-time; the underlying timer is untouched.
The oldest lap is evicted at8, with monotonic lap numbers until explicit clearing.
No automatic laps, labels, notifications, undo, activation or persistence.

## Validation status

All six tools implemented before combined checks. Added deterministic histogram,
all128 mapping masks,2000 seeded ring/order-statistic oracles, unknown aging,
negative/extreme-long clock offsets, eight-entry lap eviction, capture-while-time-
advances, history-only clearing, competing plans/reset/one-shot/owner-thread tests.
Native fixtures cover six actual settings-to-hub entries, six frozen details and
one disabled no-world lap review at320×240. World fixtures cover all six populated
actual screen workflows, real mapping/GUI eligibility,36-read reuse, reviewed lap
append/clear/resize/rule-ABA/restart guards, fixed Nether clock suppression, context
replacement and cleanup/profile/module/player/clipboard isolation.

### Observed results and remaining gates

Exact source `2f52c4298c4ba0434d382a052f1ba69ac8e6cd7a`,
[run51958854514](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51958854514):
**overall FAILURE;9/11 selected jobs passed, two failed, no skipped jobs**.

- Affected Java suite: **CombinedContracts203905** assertions, not all core suites
  or that many gameplay scenarios.
- Both26.2 and26.3: builds/JAR boundaries, **123screens ×30frames** and **1627
  integrated-world assertions**. Dedicated utility screen **and world** markers
  were retrieved from both runtime jobs.
- Native26.3 descriptor/install/production-world/update/offline restart passed.
  Distribution26.2 installer/probe checks passed.
- **Native26.2 incomplete**: descriptor preparation failed on official Java release
  metadata HTTP403 rate limiting; install/world/update/offline steps skipped.
- **Distribution26.3 incomplete**: preparation failed with exit1; annotations expose
  no detailed cause, and full logs redirect to storage unavailable here. This is
  not claimed to be the same rate-limit issue without evidence. Installer/probe
  step skipped. The passing native26.3 path is not substituted for this check.
- Rerun request refused. Local combined checks:198client /155launcher /56CI-policy
  tests PASS. Separate launcher workflow51958854493 was impact-only.

Exact job identities, retrieved marker text, failed/skipped steps and remaining
gates are in `provenance/utility-sessions.json`. Prior waypoint-set native26.3
failure remains historical; the newer native26.3 success does not rewrite that
old run. No physical-input/hardware-GPU/external-server/account/platform-wide
launcher/signing/publication/full-project acceptance is claimed.
