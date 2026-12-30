> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Six frozen waypoint-set analyses

`-` → Wegpunkte → select a source → Werkzeuge → **Mengen …**.

The source chooses the dimension, not a new navigation target. All tools read a
single immutable snapshot of the existing at-most64-point session book. They add
no module, settings, scanner, movement actions, persistence or export. The registry
remains **37 modules /24 HUD cards /127 additive profile keys**.

| Tool | Semantics |
| --- | --- |
| Dimensionen | Counts all captured points by exact dimension ID, sorted lexically. This is a census of stored entries, not loaded worlds or discovered places. |
| Hüllquader | Componentwise minimum/maximum over captured points in the source dimension, inclusive extents and exact BigInteger bounding volume. Empty set has no bounds; one point has volume1. Not materials, occupied volume or terrain. |
| Schwerpunkt | Unweighted arithmetic coordinate mean, RMS XYZ distance from that mean and maximum radius. Coincident entries each count once. No rounding or point creation; six displayed decimals are approximations. Not a geometric median, safe position or route center. |
| Nächstes Paar | Minimum direct XYZ separation among distinct point IDs in the source dimension. Coincident entries are allowed and yield zero. |
| Fernstes Paar | Maximum direct XYZ separation in the source dimension. Both pair tools use exact long squared-distance comparison and lexicographically smallest ascending ID pair for ties. Displayed roots/XZ distances are approximate; no terrain/path distance. |
| Speicherfolge | Open polyline through the source-dimension subsequence in existing book order. Foreign points are omitted, so consecutive retained points are joined explicitly. Reports legs/zero legs, XZ and direct XYZ sums, coordinate ascent/descent, and a separate last-to-first direct distance **not included** in totals. No reordering, optimization, safe route, travel history, navigation or implicit return leg. |

All spatial tools exclude other dimensions with an explicit omitted count. Census
alone uses all dimensions; it never compares their coordinates. Pair tools require
two points; empty/singleton states have explicit output. At most2016 unordered pairs
are compared. Full ±30000000 coordinate differences/squares are safe in long;
inclusive enclosing volume uses BigInteger. Coordinates are the stored integer
values without block-center offsets. Raw captured input IDs/names/coordinates are
listed in each paginated result (census: all; spatial tools: source dimension).

## Snapshot lifecycle

The hub captures book revision, full immutable points and actual world/connection
context. Its six buttons require current screen/focus/widget generation and the
unchanged book/context. A rename/selection/edit/removal/clear including ABA or world
replacement makes the hub stale; reopen it. Resized/removed widget callbacks cannot
open results or navigate through the old hub. No-world actions are disabled even
when invoked directly by a test.

Each result is a shared wrapped, paginated **read-only** review with only previous,
next and Back controls. It does not refresh if the book/world changes; captured
coordinates remain visible until closed. Resize rewraps the same complete lines.
Returning to a stale hub does not silently recapture. No action or clipboard button
is available; analysis never mutates the source/book/order/target, modules, profiles
or player. Normal disconnect semantics still clear the live session book.

## Validation status

All six implemented before combined testing. Added executable core fixtures for
empty/singleton/mixed/full/duplicate-coordinate sets, exact ties, full-range volume
and squared distances, immutable snapshots, post-clear frozen reviews and500 seeded
randomized64-point-bounded independent BigInteger pair oracles/reversal/bounds/
polyline checks. Added a native320×240 guarded/nonoverlapping hub and six frozen
review screens, plus all six workflows via actual world-screen entry, expected
arithmetic, foreign-dimension exclusion, resize/ABA stale callbacks, actual world
replacement and source/target/profile/module/player/clipboard isolation.

### Observed results and remaining gate

Exact source `bfe0c6f1dfd94c8e8645f332a995431f8eb4ddf0`,
[run51952977657](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51952977657):
**10/11 selected jobs passed, no skipped jobs; overall run FAILURE**.

- One affected Java suite: **ViewContracts284716** assertions, not all core suites
  or that many gameplay scenarios.
- Both26.2 and26.3: builds/JAR boundary checks, **110screens ×30frames** and
  **1555 integrated-world assertions**, plus distribution installer/probe checks.
- Native26.2 descriptor/install/production-world/update/offline restart passed.
- **Native26.3 remains unvalidated for this commit**: descriptor preparation failed
  resolving official Java release metadata (`HTTP403: rate limit exceeded`). Native
  installation/world/offline steps were skipped, not passed. No game assertion
  failed in that job because it did not reach game launch. Rerun requests were
  refused and manual workflow dispatch returned403 (integration permissions).
- Local combined suites:194client /155launcher /55CI-policy tests PASS.

Exact job identities, observed screen/world markers and failed/skipped native
steps: `provenance/waypoint-sets.json`. The dedicated early set-world marker is
outside retained annotation tails; the invoked workflow is covered by the successful
world fixture, not independently retrieved marker evidence. Separate launcher
workflow51952977571 was impact-only. Retry native26.3 when rate limiting and rerun
access permit; no checks or metadata validation were weakened to get green status.

No physical-input, hardware-GPU, external-server, account, platform-wide launcher,
signing/publication or full-project acceptance is claimed. Historical
geometry/adventure evidence keeps its original scope.
