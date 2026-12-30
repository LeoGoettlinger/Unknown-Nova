> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Six HUD layout workflow tools

Open `-` → **HUD Layout** (or `/nova hud`) → **Werkzeuge**. All six tools
were implemented together before combined testing. Still **12 editor cards,
25 modules, 59 allowlisted additive profile fields**; no new profile key.

1. **Karte suchen:** direct card selection by ID/title, normalized NFKC and
   case-insensitive all-word matching, at most64 query characters. Stable ordered,
   paged metadata results. Old query/page/resize/closed-screen row callbacks cannot
   navigate. Choosing a card does not enable it.
2. **Vorschau: alle Karten / nur Auswahl:** editor-local focus mode. Only the
   selected sample is drawn/hit; hidden samples are not snapping targets. The
   selector/search still reaches every card. Default remains all12. This is not a
   live HUD visibility switch, privacy feature or saved preference.
3. **X bearbeiten / Y bearbeiten:** reveal the selected existing numeric setting
   in the existing bounded typed editor, with the correct page/focus. Sound uses
   its existing `x-percent`/`y-percent`; other cards use `hud-x`/`hud-y`. Numeric
   edits are external to the layout journal, not automatically undoable there.
4. **Quelle / Achsen / Kopie prüfen:** choose another card as source; choose X,
   Y or XY. The shared wrapped review shows captured source/target, both before/
   after percentages and copied axes. **Position übernehmen** commits once.
   This copies percentages, not pixels or alignment edges—different live card
   widths still produce different absolute positions. No clipboard is involved.
5. **Position-Standard prüfen:** review only the selected card's **built-in X/Y
   defaults**, never current values or other module settings. Scale, palette,
   opacity, telemetry options, module state, timers, bindings/favorites and profile
   files are unchanged. May position an already enabled HUD without toggling it,
   consistent with ordinary drag placement; not a full module-default reset.
6. **Rückgängig / Wiederholen:** up to64 editor-owned position changes across
   cards, including drag, arrow nudge, centering and reviewed copy/reset. Both
   coordinates are restored as a pair. A new actual edit clears redo; a same-value
   no-op does not. An external position edit, including change-and-restore/ABA,
   drops that card's undo/redo entries **without overwriting it**, preserving
   unrelated cards' history. Undo/redo of owned changes remains chainable.

## Safety and lifecycle

- Copy/reset plans capture **both** coordinate revisions of source/target, even
  for an X-only/Y-only copy; any coordinate change invalidates conservatively.
  Other cards or presentation settings do not invalidate a pure position plan,
  but any registry lifecycle change invalidates its UI review. Different journal
  owners and reused plans are rejected. No-op valid review is consumed once.
- Both typed coordinates validate before either write. Reviews are immutable,
  owner-thread confined and one-shot. Existing common review cancels on focus
  loss, world/connection boundary, resize, Back or removal; source/target ABA also
  prevents stale confirmation even before a client tick. No automatic save.
- Layout opening/reentry, selection, modes and tool navigation cancel pending
  drags rather than committing them. Presentation/position/snap-target guards
  from the preceding layout batch remain. Hidden-card changes may conservatively
  cancel an in-progress snap gesture, even though hidden cards are not targets.
- Journal/focus mode belong to one layout-screen instance. Returning from its
  tools preserves them; leaving and opening a new layout starts fresh. Profiles
  save only existing settings explicitly, not search/focus/undo/redo history.
  Active modules continue their normal ticks behind this nonpausing screen;
  tools themselves read metadata/settings only, not player/world telemetry.
- Samples remain explicitly **MUSTER**. No automatic collision avoidance,
  redistribution, new scale controls, physical input/focus, pixel/layout/GPU,
  cross-OS, signing/accounts/release or full-client acceptance is implied.

## Validation

Core fixtures exercise all copy axes and numeric boundaries, captured review
one-shot/foreign/source-target ABA, atomic validation rejection, thread ownership,
64-entry history/redo branching/no-op behavior, and10,000 deterministic operations
against an independent position/history reference model. Native callbacks exercise
search/stale rows, focus view, both existing numeric editors, copy/reset and
undo/redo/ABA. Three additional screen-extraction cases cover tools, picker and
review (60 total screen cases). Live-world fixtures use active FPS HUD, X-only
copy preserving Y, reviewed reset/undo/redo and actual live percentage consumption,
with restored profile/module/clipboard/request-count isolation. These assertions
are backed by the exact execution evidence below.

## Recorded execution evidence

Implementation `b5af6fba7c78ec45482cafd0dc703cf4e72652f7`, packaging correction
`94771029f121a83f3c56e0ea1d40b229645cd507`, final fixture confirmation
`2917cc4a499b343c59d24349baa30c45e85f51ee`:
[run51613536852](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51613536852)
**SUCCESS, all8 selected jobs**. Both26.2/26.3 builds, each**60 native screen cases
×30 software frames /1265 world assertions**, both Linux native launcher
production-world and offline restart-world steps passed. New workflow native/world
markers and overall totals read fully from both runtime check annotations. No
full-log, exact archive-entry-count or screenshot pixel inspection claimed.

Unchanged core job159521368096 in run51610459969 passed **88740 ViewContracts /
274248 MilestoneContracts /1555 ProfileContracts**; the complete core subtree is
identical at final confirmation, not rerun or counted twice. Other7 suites not new
passes. That first overall run **failed** the old256-entry packaging budget.
Budget deliberately increased to finite**320**, with both-target319/320 acceptance,
321/duplicate/missing workflow-class rejection tests.16MiB/unsafe-path/foreign-class/
asset/default-test-code/exact-target/metadata/mixin guards remain. Separate
[run51611139835](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51611139835)
passed both real distribution installer/offline **probes**, not game launches;
default Fabric main/core source and verifier unchanged at final confirmation.

Native fixture follow-ups call a captured consumed confirmation directly (normal
active-only click helper intentionally rejects disabled buttons) and bound the
expanded60-screen smoke at**3600 ticks / nominal180s**, previously2400/120s. The
mandatory30 actual extracted frames per screen remains. Earlier native-only run
failed26.2's old deadline despite passing the workflow marker; failures/partial
runs are not overall green evidence. Final world test also covers chosen source,
source-coordinate ABA and consumed-confirmation rejection. Local**166 source /
49 CI-policy /6 launcher release-source** tests pass. Manual dispatch was forbidden
by integration permissions; normal branch-push validation was used.

[Structured evidence and exact job IDs](../provenance/hud-workflow-tools.json).
No physical/focus/pixel/GPU/cross-OS/account/signing/release/full-project approval.
