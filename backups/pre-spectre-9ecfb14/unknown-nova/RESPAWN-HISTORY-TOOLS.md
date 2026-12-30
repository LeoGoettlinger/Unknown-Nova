> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Six local respawn-attempt history tools

Access: `-` → Auto Respawn → Respawn-Verlauf. These are tools for the existing
bounded local **attempt** log, not server acknowledgements. They add no module,
setting, profile key, respawn request, listener, clock, scan or automatic IO.
The inventory remains **19 canonical modules / 34 additive profile fields**.

1. **Search**: max64 characters; case/compatibility/accent-normalized all-word
   matching over attempt ID, stored point name/dimension/block coordinates and
   waypoint outcome labels. List stays newest-first. Search is substring matching,
   so `#1` can also match `#10`; use more terms to narrow results.
2. **Outcome views**: all / automatic death waypoint off / point created / point
   not created / position unavailable. These compose with search. A failed/skipped
   point append is not a failed respawn. Missing coordinates remain unknown,
   never substituted with0/0/0. An existing point may later have been deleted;
   CREATED describes the recorded append, not a live book lookup.
3. **Details**: full frozen attempt ID, waypoint outcome, stored point name,
   dimension and block position, or explicit missing-position text. Wrapped,
   paginated, read-only and readable after history removal. No new respawn.
4. **Filtered export**: `Ansicht prüfen` captures ALL matching entries, not just
   the current page; `Versuche kopieren` explicitly writes this reviewed snapshot
   once. Version1/no-server-ack header, ID, outcome, dimension/XYZ/name; missing
   position columns are `-`. Review shows tabs as ` | `; clipboard has actual
   tabs/newlines. Max16 attempts/8192 characters, export-only, no import promise.
5. **Remove one**: `Entfernen` captures one exact attempt identity;
   `Versuch entfernen` separately confirms its removal once. It does not delete
   the independently stored death waypoint or change the selected route.
6. **Clear history**: `Verlauf leeren` previews the WHOLE captured log, including
   search/outcome-hidden entries; `Verlauf bestätigen` confirms history-only
   clearing. No point deletion, module toggle, profile write or counter reset.

Confirmations are owner-thread/full-history-revision/action/identity bound and
one-shot. New attempts, eviction, removal or clear invalidate pending plans.
Focus loss, world/connection change, resize, Back or screen removal discard
pending write/destructive native reviews. Export/removal/clear require a current
player/world. Existing per-entry coordinate copy and separately reviewed waypoint
handoff remain, with current-world/dimension/focus/widget-generation guards.
Attempt IDs are never reused after clear, and query/filter/page stay view-local.
World boundary cleanup still clears retained coordinates through the existing
lifecycle path. No persistence, undo, source attribution, death-cause inference,
hardcore classification, teleport or automatic server-success claim.

## Combined validation boundaries

All six tools are completed before their combined checks. Core contracts cover
sizes1..16, composed search/outcomes, missing positions, immutable order, exact
export, wrong owner/thread/action, forged/duplicate identity, one-shot application,
new-entry/eviction/clear invalidation and independent waypoint/selection retention.
Native fixtures explicitly use an **isolated synthetic history** for all outcome
and no-position controls,320x240/stale callbacks and frozen missing-position
read-only details. They do not claim actual deaths.

The shared world fixture uses three retained records from the existing actual
vanilla death/gated-auto-respawn tests: automatic waypoint off, created, and
full-book-skipped. The tools fixture does NOT fabricate observations or create
additional deaths. It exercises actual native search/filter/detail/export/removal/
clear paths and preserves point book/revision/selection, request count, profile
bytes and module state. The existing post-clear actual attempt and PLAY-disconnect
cleanup check remain. Exact executable evidence is recorded after dual-target CI.
Software frames/callbacks are not physical input/focus/DPI, screenreader, pixels,
hardware/loudspeaker, external-server, cross-OS, account/signing or release proof.

## Recorded executable evidence

Exact implementation `c051a5c17bbd6c77396ec4e61bbaff4ba7070c1b`,
[run51572810990](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51572810990):
**SUCCESS**, all nine selected jobs. **6853 generated CombinedContracts checks**
(other nine core suites not rerun), both26.2/26.3 builds, each**51 native screens
×30 software frames /1124 world assertions**, both launcher production-client-world
and isolated offline restart-world steps successful. Unaffected distribution
skipped, not counted as a new pass. All four new-tool/total native/world markers
read from each runtime annotation, not a full-log or screenshot visual inspection.
Local**150 source /46 CI-policy /6 launcher release-source** tests passed.
[Structured provenance](../provenance/respawn-history-tools.json).
