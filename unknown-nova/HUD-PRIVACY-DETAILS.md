# HUD Privacy — six selected Meteor NoRender details

**Implemented; combined affected JVM/native/world validation pending.**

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

## Validation scope (pending acceptance)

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

Pending tests are not acceptance evidence. Controlled integrated singleplayer/
software extraction, synthetic input, not GPU pixels, physical input, naturally
received remote content, external-server, signed release or all-platform proof.
Full NoRender, full donor/all-module parity and anonymity remain false. Sources,
current hashes and exact later evidence: `provenance/privacy-details.json`.
