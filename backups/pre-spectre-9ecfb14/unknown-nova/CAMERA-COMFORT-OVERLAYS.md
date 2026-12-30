> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Camera Comfort — six selected Meteor NoRender overlays

**Selected six-overlay continuation validated; not full NoRender/donor parity.**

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

## Validation scope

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

These are controlled server fixtures
and software extraction, not GPU pixels/colorimetry, physical input, naturally
occurring effects, external servers, signed release or all-platform validation.
Full Meteor NoRender and all-module/all-donor parity remain false. Pinned sources,
current implementation hashes and exact evidence: `provenance/comfort-overlays.json`.

## Exact affected evidence

Implementation `c41cae37353a18ca257683d1cdbbbf5767230ba2`:
[run52603122422](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52603122422)
**SUCCESS, eleven selected jobs**. No failed runtime or waived assertion.

|Path|26.2 job|26.3 job|Result|
|---|---|---|---|
|Build|162774501929|162774502231|373/374 and374/374 archive entries|
|Native settings + integrated world|162775072742|162775072635|Both markers PASS;2,429 /2,426 total world assertions|
|Native launcher world + isolated restart|162775072708|162775072638|Install/production-world/explicit fixture update and actual updated-descriptor restart all PASS|
|Distribution|162775072675|162775072728|Both transaction/offline-restart checks PASS|

Impact162773876364/source162773960203 PASS. Two affected JVM suites in
job162774085221: **View297,828 /Profile3,715** PASS. No unrelated core suites
rerun as new evidence. Totals above include required transitive world fixtures,
not an independently refreshed acceptance claim for every previous module.
Native fixture confirms all8 controls at320x240, six-key explicit false-default
upgrade and no-world delegation;140 themed screens each30 software frames.

Local **260 source contracts PASS**, diffcheck PASS; no local Java toolchain.
The first local source run identified an old overbroad `Thread(` substring ban
matching `isSameThread()`. Narrowed to `new Thread(`: actual thread-allocation
ban retained; production thread eligibility guard preserved.

Core tree `7a86d76a9f97dff5bf15ad65d0364d41d35617a5`, production Fabric main
`912abc9c9c60f60162ee1740a1d5616e5cc7094d`. No production change after this run.
Neither software extraction nor native DEBUG launcher success is GPU-pixel,
physical-input, naturally occurring effect, external-server, signed-release or
all-platform acceptance. Full donor/all-module completion remains false.
