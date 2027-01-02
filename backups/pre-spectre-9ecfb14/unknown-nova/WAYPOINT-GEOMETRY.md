> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Six manual waypoint geometry tools

`-` → Wegpunkte → select a source → Werkzeuge → **Geometrie …**.

These tools extend the existing session waypoint book. They add **no module, profile setting, scanner, packet, mixin, dependency, file or clipboard path**. The framework remains37 canonical modules /24 HUD cards /127 additive profile keys. Existing copy/offset/nominal-dimension tools remain available.

| Mode | Result and exact semantics |
| --- | --- |
| **Messen** | Two-point horizontal XZ/direct XYZ distance, signed ΔY, Vanilla yaw0S/90W/180N/270E. Same XZ means no meaningful yaw, not an invented direction. Point-center offsets cancel between the two points. Pure measurement, no path length/terrain claim. |
| **Mittelpunkt** | A newly named point from componentwise mean X/Y/Z, rounded toward negative infinity. Negative half coordinates are deliberately not truncated to zero. New point only after explicit separate review. No safe-height claim. |
| **Peilversatz** | New named point at integer Vanilla yaw0..359 and nominal XZ distance0..4096 from source, with unchanged Y. Each X/Z coordinate rounds to nearest integer, exact halves toward positive. Integer rounding can change actual resulting distance/bearing. No steering, portal or obstacle lookup. |
| **Raster** | New named point at nearest global X/Z multiple of spacing1..512, unchanged Y. Exact half ties choose the more positive multiple, including negatives. Results outside ±30000000 reject rather than clamp/wrap. No build-height/border/terrain validity claim. |
| **Quader** | Inclusive block extents `abs(B-A)+1` and exact geometric volume. Volume uses BigInteger because the full coordinate range exceeds long. Counts mathematical block positions, **not** actual blocks/materials/containers. No region loaded or scanned. |
| **Linienabstand** | Captures your own current XYZ and projects XZ onto the closed segment between waypoint block centers; clamps before/after endpoints, reports XZ distance/along distance and own Y offset from linearly interpolated Y. Same-XZ endpoints reject as degenerate. No live tracking, terrain clearance, safe route or arrival/automation claim. |

## Reference picker and review

Pair tools require an explicitly chosen reference from the bounded64-point session list. The picker is frozen and paginated with stable IDs, never changes the active navigation target and does not reorder the book. All pair calculations require identical dimension IDs; no implicit Overworld/Nether scaling, foreign-dimension comparison or portal prediction.

Three tools (measurement/box/projection) show the shared wrapped/paginated **frozen read-only** review. It has no confirm/export action. Coordinates and the projection's own position remain explicitly visible in that captured screen even if the live world/book later changes, until you close it. The screen is not a live observation cache.

Three tools (midpoint/radial/grid) stage a new named point through the existing book-bound atomic append plan and require **Geometriepunkt anhängen**. Original points and active target stay unchanged. Duplicate names, full64-point book, bad inputs and out-of-bound results reject before mutation. Confirm is one-shot. Any book revision (including source/reference/name/target ABA), world/session/focus change, resize, removal or Back invalidates the captured mutation. After a successful append the old source form is stale; reopen it for the next operation. There is no undo or implicit save/activation.

Reference rows, mode switches, input responders and prepare buttons are generation/current-screen guarded. Stale picker/resize callbacks cannot select a different source or mutate a new screen. Context includes the actual ClientLevel identity, so dimension changes invalidate pending forms/reviews while the same PLAY session's waypoint book survives. Disconnect clears points normally. The geometry forms do not retain their own entity/player references or collect periodic data.

## Validation

All six tools were implemented before combined checks. Added deterministic cardinal/negative-half/grid-idempotence/property/projection/large-volume/full-book/one-shot/ABA/ownership contracts, six native forms plus a bounded picker and six frozen review screens, and an actual-world six-tool workflow with paged reference choice, successful reviewed copies, invalid input/dimension rejection, state/target/profile/player/clipboard isolation and actual dimension-boundary invalidation.

**Combined validation passed** at exact `26e8f2054f805f03488c375878cfc1be45fcf15c`,
[run51836049502](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51836049502):
all11 selected jobs succeeded, no skips. The affected `ViewContracts` JVM suite
passed265623 assertions (generated arithmetic/view cases, not gameplay scenarios;
not all core suites). Both26.2 and26.3 built and passed103themed screens ×30frames
and1481integrated-world assertions, distribution installer/probe checks, and native
production install/update/world/network-isolated offline restart paths. Local
combined suites:190client /155launcher /54CI-policy tests PASS. Exact jobs,
observed marker text and limitations: `provenance/waypoint-geometry.json`. The
earlier geometry-world marker is outside the retained annotation tail; its invoked
workflow is covered by the successful world fixture, not independently retrieved
marker evidence. Separate launcher run51836049471 was impact-only.

Prior adventure/field evidence retains its historical scope. No physical-input/hardware-GPU/external-server/account/signing/publication/full-project acceptance is claimed.
