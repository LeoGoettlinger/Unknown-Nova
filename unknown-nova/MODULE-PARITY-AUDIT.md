# Module parity: registration is not a complete three-client port

**No: not every imported module contains every feature from Donut, Meteor and
LiquidBounce, and we do not have universal functional acceptance for them.**

The explicit per-ID inventory is `../provenance/module-parity-audit.json`, covering
all54 registered IDs with no omissions. The legacy `portedModules` metadata field
counts registrations; it is not a count of complete ports.

## Categories before this batch's runtime checks

- **30 original Nova instruments**: useful standalone features, not replacements
  for missing donor modules. Examples: inventory-summary, fishing-hud, effect-timers.
- **17 partial or not fully audited donor adaptations**: sprint, auto-tool,
  auto-respawn, progress-timers, player-esp, hud-privacy, auto-replenish, zoom,
  world-info, sound-detector, time-changer, staff-detector, amethyst-scanner,
  status-hud, tnt-timer, break-progress, camera-comfort.
- **5 previously validated pinned-Donut checklists**: Freecam, Aim Assist, Fly,
  Triggerbot, Anchor Macro. Those specific settings/controller checklists and
  documented integrations were validated; that does not certify all variants from
  Meteor/LiquidBounce, missing builder/aura integrations, or natural external play.
- **2 expansions in this batch**: Auto Totem and Fullbright; implementation and
  fixtures written, combined checks pending. They are not silently labelled as
  complete three-client ports.

## Auto Totem expansion

All8 Donut controller settings: mode, hotbar-refill, hotbar-slot1–9,
reaction-delay0–10, swap-delay1–10, close-delay0–10,
switch-back-delay0–10, jitter0–3. The existing conservative3-setting SWAP behavior
is retained as default mode0. Donut Inventory and Hotbar modes are explicit opt-ins.

- Exact five-state IDLE/INVENTORY_SWAP/INVENTORY_CLOSE/HOTBAR_SWAP/HOTBAR_RETURN
  sequence; manual offhand-totem observation arms it. Initial shields are not guessed
  to be consumed totems. Optional reserve refill has its independent donor semantics.
- Reaction/swap/close/return/jitter timing, two inventory SWAPs maximum per pass,
  main-inventory priority, reserve preservation/fallback, displaced-item conservation.
- Actual owned InventoryScreen, carried-cursor/menu/creative checks, user-screen
  retention; close only the module's own screen with an empty cursor.
- Actual Vanilla hotbar select/settle/swap-hands action, latency-derived10–40tick
  confirmation window,4tick retry cooldown, and ownership-checked slot return.
- Focus/pause freezes pending ownership without sending actions. Mode changes,
  Freecam and player/world/death/disable boundaries cancel/clean up; shared one-action-per-tick budget and inventory priority with Replenish,
  AutoTool, Aim Assist, Triggerbot and Anchor Macro.
- Typed bounded native controls, favorites/keybinds through existing shared systems,
  and explicit additive profile upgrade. Unrelated conservative settings remain
  editable but only affect conservative mode. Donor GUI artwork/layout/autosave is
  deliberately replaced with Nova's common settings and explicit persistence.

**Not included:** an exhaustive Meteor/LiquidBounce offhand health/item-selection
policy port, and Donut AutoBuilder busy coordination while AutoBuilder is absent.

## Fullbright expansion

One existing module, not duplicate Gamma/Potion entries. All modes are native
settings: fixed Gamma, Potion420, Luminance, upward-only Gamma Ramp, Night Vision1337.
Existing gamma16 default and1–1000 bound retained. Ramp brightness1–15, independent
block/sky selection and minimum render light0–15 (default8).

- Fixed render gamma and LiquidBounce's upward-only0.1/tick ramp with target clamp;
  never overwrite or save the user's gamma preference.
- Actual local night-vision effects for both420/1337 policies. Ownership cleanup
  preserves an aged existing real effect and its attributes, and must not remove an
  authoritative replacement. This intentionally fixes donor unconditional deletion.
- Required Vanilla render-coordinate and entity-light floor hooks; no fake HUD
  counter, world light storage modification or server lighting change. Rebuild
  geometry on mode/channel/floor changes and disable.
- Mode switches, world/player replacement, disable and close release local effects;
  defaults remain off/unbound. Shared typed settings/profile/reset/browser support.

**Not included:** Meteor's distinct GPU-white lightmap Gamma backend, optional Sodium
lighting adapters, shader/render-mod compatibility acceptance or pixel equivalence.
Fixed Gamma follows the existing Donut-style gamma hook, not a claim that those
backends are identical. Hidden effect-chain timing/interactions with arbitrary third-
party effect writers require broader testing beyond the owned top-level lease.

## Six substantive areas before combined tests

1. Inventory-mode arming, reserve planning, owned GUI and real SWAP sequence.
2. Hotbar-mode swap/confirmation/return/manual-selection lease.
3. Shared action budget, lifecycle/priority and full typed settings/profile upgrade.
4. Fixed/ramped gamma and option-preserving transition lifecycle.
5. Two real local potion modes with authoritative-effect-preserving cleanup.
6. Real Vanilla block/sky/entity luminance hooks and geometry rebuild.

Combined source/JVM/native/game validation is pending. Written fixtures cover real
server inventory conservation, cursor/user-screen guards, lethal-damage totem pop
and refill, manual slot changes, both effect policies/cleanup/replacement, render-
bridge execution and stored light/option isolation. A written fixture is not a pass.
Even a passing hosted synthetic fixture is not physical input, GPU/pixel equivalence,
external-server, arbitrary modpack, or whole-client acceptance.
