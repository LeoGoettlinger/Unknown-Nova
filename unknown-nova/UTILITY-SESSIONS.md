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

**Combined validation pending.** The previous waypoint-set native26.3 metadata
rate-limit failure retains its exact historical scope; this document does not
turn it into a pass. No physical-input/hardware-GPU/external-server/account/
platform-wide launcher/signing/publication/full-project acceptance is claimed.
