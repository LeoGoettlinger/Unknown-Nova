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

**Combined checks pending.** No physical-input, hardware-GPU, external-server,
account, platform-wide launcher, signing/publication or full-project acceptance
is claimed. Historical geometry/adventure evidence keeps its original scope.
