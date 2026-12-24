# Six new utility modules

These are **six separately registered, independently toggleable modules**, not
history-screen tools. All start **disabled**, with **unbound** toggle hotkeys.
Use `-` → UTILITY → module → Einstellungen. Each has editable bounded HUD X/Y
percentages in the existing settings editor. Existing hotkey conflict checks,
favorites, defaults review and explicit profiles apply. No new mixin/dependency.

| Module | ID | Behavior and limits |
| --- | --- | --- |
| Inventory Summary | `inventory-summary` | Counts occupied/free slots and total items across exactly the own36 main/hotbar slots per tick. No armor/offhand/container/nested shulker reads, item moves or clicks. |
| Keystrokes | `keystrokes` | Current Vanilla W/A/S/D/jump/sneak/sprint mapping states. Includes automated holds; not physical keyboard events. GUI, focus loss or pause shows no active gameplay keys. No mouse/text logging, replay, or input synthesis. |
| Session Timer | `session-timer` | Monotonic elapsed time for this enable period while a world/player exists and the client is not paused. Only intervals whose sampled endpoints are eligible count; transitions can omit one tick. Unpaused menus count. Disable/world change resets; no persisted history/account/server tracking. |
| World Clock | `world-clock` | Received default-world clock mapped to Minecraft HH:MM (tick0=06:00). Not the camera-only Time Changer override or real civil time; fixed-time dimensions explicitly labeled, no sunlight/sleep/server prediction. |
| FPS HUD | `fps-hud` | Current Vanilla-reported client FPS.0 is a value; a negative/unavailable report stays unavailable. No frame-time histogram, GPU benchmark, server TPS or performance guarantee. |
| Connection HUD | `connection-hud` | Received latency from the own PlayerInfo record. Missing/negative is unknown,0 is valid. No probes/packets/IPs/server lists, TPS inference or other players' telemetry. |

## Lifecycle, display and profiles

- All use the existing clipped Nova card renderer, Vanilla F1 visibility and
  Nova HUD privacy gate. Disabled/no-world data is empty; actual world/connection
  transitions disable the modules and clear snapshots/session time.
- Positions are edited in the existing numeric settings editor. These six cards
  are **not** added to the older six-card drag-layout editor in this batch.
  If several chosen cards overlap on a small viewport, adjust their positions or
  enable fewer cards. Clipping is not a claim of pixel/layout approval.
- Inventory is read-only; the key display never sets/releases a mapping. No
  respawn request, gameplay options edit, command, automatic file/clipboard IO,
  entity/world scan or network request is introduced.
- Canonical inventory grows **19→25 modules**. Profile compatibility grows
  **34→52 explicitly allowlisted additive fields**:12 HUD-position settings and6
  favorites. This is not52 new settings; historical34 settings remain unchanged.
- Old19-module profiles remain strict-load/import incompatible until the existing
  **explicit Nova ergänzen** review creates a new upgraded copy. The18 additions
  use built-in positions and favorite=false, never current values/favorites.
  No auto-load/migration/activation or source overwrite. Unknown missing fields
  and missing favorites of older modules remain rejected.
- Existing metadata key `portedModules` now records25 canonical registered
  module subsets. The six new modules are **original Nova implementations**,
  not six new donor-source ports or a claim of whole-client parity.

## Combined validation scope

All six were completed before combined checks. Pure core contracts cover all128
key masks, inventory counts/long totals, negative/large world-clock values,
unknown vs0 telemetry, duration boundaries and elapsed pause/reset/backward/wrap/
thread behavior. Profile contracts cover18-field explicit upgrade, all individual
new-key omissions, built-in defaults/false favorites, strict import rejection,
no activation and continued rejection of unknown/older missing favorites.

Native fixtures cover all25 canonical searches/default-off/unbound states,
no-world suppression, six actual existing settings screens and nonmutating
18-field upgrade preview. World fixtures use actual own inventory and server-given
stacks, synthetic held Vanilla key mapping, live session time, real clock versus
visual override, actual Vanilla FPS/own received latency, HUD extraction/bounds,
F1/privacy, disable and actual PLAY-disconnect cleanup. Screenshots are captured
by the fixture, not assumed visually inspected. Exact CI evidence follows in
structured provenance; source tests alone are not execution evidence.
