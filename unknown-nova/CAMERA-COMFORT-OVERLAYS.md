# Camera Comfort — six selected Meteor NoRender overlays

**Implemented; combined affected JVM/native/world validation pending.**

Extends the existing `camera-comfort` identity, not a new module or HUD. Original
Damage Tilt and Walking Bob settings retain their true defaults; all six new
switches default false. The module itself remains default-off and unbound.

|New independent option|Required ordinary renderer boundary|Does not change|
|---|---|---|
|Fire overlay|ScreenEffectRenderer.submitFire|Received on-fire flag, damage, fire protection|
|Liquid overlay|ScreenEffectRenderer.submitWater|Actual water/fluid, air supply, fog or drowning|
|In-wall overlay|ScreenEffectRenderer.submitBlockSprite|World blocks, collision, occlusion or suffocation|
|Portal overlay|Hud.extractPortalOverlay|Portal contact, travel, timer, nausea/portal distortion|
|Pumpkin overlay|Hud.extractTextureOverlay, exact vanilla pumpkin texture|Equipped helmet, enchantments, spyglass or arbitrary mod equipment overlays|
|Powdered-snow border|Hud.extractTextureOverlay, exact vanilla snow-border texture|Frozen ticks, actual powder snow, freeze damage, weather or fog|

Only an existing world/local player, first-person, own-player camera is eligible.
A detached Freecam never inherits these overlays; its existing mandatory whole-
body suppression is unchanged. Third-person, external camera, module disable and
no-world calls delegate. Zoom's whole-HUD policy and original motion hooks remain
independent. No saved options, packets, blocks, inventory, effects or player flags
are written by the implementation; this is not immunity or visibility through
world geometry. Close fog, nausea, lava fog and all other NoRender features remain.

The six booleans publish as one immutable integer mask on normal tick/enable,
with immediate mask reset on disable. No render-time Setting reads. Only fixed
six-element scalar callback counters, no world/entity/frame/texture references.
Same31 required mixins and archive cap374: reuses existing FreecamOverlayMixin
and ZoomHudMixin. **54 IDs /36 HUD cards /360 additive keys /8 native controls**.
Strict profiles reject missing fields; explicit review alone supplies six built-in
false defaults. Original tilt/bob keys cannot be silently upgraded.

## Validation scope (pending acceptance)

All six implemented before combined tests. Pure tests exhaust64 masks,6 surfaces
and32 context combinations, exact namespaced texture whitelist and invalid bounds.
Profiles cover all63 nonempty missing-field subsets, strict rejection, explicit
false defaults, typed malformed values, snapshot round trips and legacy-key guards.
Native fixture toggles/reverts all8 actual controls at320x240, checks six-key
upgrade/no-world delegation/no counter mutation and exact settings restoration.

The integrated helper arranges authoritative fire ticks, actual water/solid blocks,
a real equipped pumpkin, real powder snow with explicit server frozen ticks and
brief contact with a framed Nether portal. It requires ordinary rendering to
advance per-overlay delegation/suppression counters; no successful direct bridge,
forced module tick or fake render state substitutes for a callback. Independent
reversal/peer isolation, third-person, disabled callbacks, original saved options,
inventory action budget/clipboard and owned-profile cleanup are checked.

Pending tests are not acceptance evidence. These are controlled server fixtures
and software extraction, not GPU pixels/colorimetry, physical input, naturally
occurring effects, external servers, signed release or all-platform validation.
Full Meteor NoRender and all-module/all-donor parity remain false. Pinned sources,
current implementation hashes and exact evidence: `provenance/comfort-overlays.json`.
