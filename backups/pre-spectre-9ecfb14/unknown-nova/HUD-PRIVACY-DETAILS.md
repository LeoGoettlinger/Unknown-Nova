> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# HUD Privacy — six selected Meteor NoRender details

**Selected six-detail continuation validated; not full NoRender/donor parity.**

Extends existing `hud-privacy`, not a new module, HUD card or renderer. Its seven
original broad switches keep their true defaults. All six new selectors default
false; the module remains default-off and unbound.

|Independent selector|Required ordinary HUD boundary|What remains unchanged|
|---|---|---|
|Crosshair|extractCrosshair|F1 state, aim, input and target selection|
|Potion icons|extractEffects|Received effects, duration, showIcon flags and gameplay|
|Vignette|extractVignette|Lighting, fog, world border and saved graphics options|
|Spyglass overlay|extractSpyglassOverlay|Actual use/scoping, FOV and saved options|
|Titles/subtitles only|extractTitle|Actionbar and other messages unless the original broad Messages group is selected|
|Held-item name only|extractSelectedItemName|Hotbar and items unless the original broad Hotbar group is selected|

The original broad Hotbar and Messages wrappers remain stronger independent
outer gates. Individual options do not force a hidden layer visible or override
Zoom/F1. The details suppress calls only with a local player/world on the client
thread; otherwise exact delegation. Screens, world names, inventories, chat
history, item/effect content and identity exposure are not sanitized. This is not
NameProtect, Blur, full privacy/anonymity, or removal of server state.

Normal tick/enable publishes the six choices as one integer mask; disable resets
it immediately. No render-time Setting reads. Only two fixed six-element scalar
counter arrays, no retained player/world/frame/content objects. Reuses existing
required ZoomHudMixin; same31 mixins/archive cap374. **54 IDs /36 HUD cards /
366 additive keys /13 actual native controls**. Explicit review alone adds the
six false-default profile keys; strict import still rejects missing keys.

## Validation scope

All six implemented before combined checks. Pure selectors exhaust64 masks,
6 surfaces and8 context combinations plus malformed bounds. Profiles cover all63
nonempty missing-detail subsets, strict rejection, explicit false defaults,
typed malformed values, round trips and original-key protection. Native fixture
reaches/toggles/restores all13 actual controls at320x240, validates six-key upgrade
and no-world delegation/counters even with all six selections on.

World fixture requires ordinary HUD extraction to advance per-detail decisions:
received icon-bearing Speed effect, real server title/subtitle/actionbar, actual
held-item changes and synthetic Vanilla held-use of a received spyglass, plus
ordinary crosshair/vignette callbacks. Default delegation, independent selection,
peer isolation and reversal are tested for all six. It checks original broad
groups, title-versus-message and name-versus-hotbar coexistence, disabled normal
crosshair extraction, preserved received effect/showIcon and scoping/use, F1 and
saved options, inventory budget/clipboard and exact owned-settings restoration.
No direct successful bridge call, forced module tick or forged render state can
substitute for ordinary world callbacks.

Controlled integrated singleplayer/
software extraction, synthetic input, not GPU pixels, physical input, naturally
received remote content, external-server, signed release or all-platform proof.
Full NoRender, full donor/all-module parity and anonymity remain false. Sources,
current hashes and exact later evidence: `provenance/privacy-details.json`.

## Exact affected evidence

Accepted fixture `4e1ff6e16d8248fd59c97a437d8bc3bdb7a26913`:
[run52612912330](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52612912330)
**SUCCESS, eight selected jobs**. Core/distribution correctly skipped here;
skips are not fresh passes.

|Path|26.2 job|26.3 job|Result|
|---|---|---|---|
|Build|162807660447|162807660536|373/374 and374/374 archive entries|
|Native controls + integrated world|162808370781|162808370693|Both markers PASS;2,482 /2,479 total world assertions|
|Native launcher world + isolated restart|162808370684|162808370750|Install/production-world/explicit fixture update and actual updated-descriptor restart all PASS|

Impact162807496788/source162807583254 PASS. Both runtimes emit
`UNKNOWN_NOVA_PRIVACY_DETAIL_SCREEN_PASS` and
`UNKNOWN_NOVA_PRIVACY_DETAIL_WORLD_PASS`. All13 controls at320x240, explicit
six-false-default upgrade, all-six-on no-world delegation, original seven broad
surfaces/all128 masks,140 themed screens each30 software frames. Totals include
transitive fixtures, not independent fresh acceptance of unrelated modules.

Two affected JVM suites passed in implementation
[run52610405548](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52610405548)
@`1272273e7e754cf0318a275273456437857021e5`, job162799038301:
**Visual68,499 /Profile4,164**. Exact unchanged core tree
`3e46768ca91416ab99c53e9017815f90411b15f7`. Distribution26.2/job162800074166,
26.3/job162800074222 PASS in that initial run; production main tree
`5e7d6a1526c1df15b2fc4a8649a2d55536010b6e`, core and NOTICE unchanged in
final run. Initial run as a whole failed, not accepted whole-run evidence.

Initial native test retained an outdated7-total-settings assertion. Updated to
exact13 settings with exact original7 IDs/surfaces and preserved128-mask test.
Separate world companion compilation found a saved-options local shadowing three
Vanilla-input lambda parameters; renamed the local. Cleanup was tightened to
avoid resurrecting an expired finite Speed effect as infinite and to establish
a deterministic received effect. No production changes or waived assertions.

Local **263 source contracts PASS**, diffcheck PASS; no local Java toolchain.
Only affected/transitive paths tested. No physical input/GPU pixels/anonymity,
external server, natural remote content, signed release or all-platform acceptance.
Full NoRender/all-donor/all-module completion remains false.
