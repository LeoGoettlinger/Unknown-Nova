> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Six independent own-player survival/orientation modules

Current batch: **49 canonical modules /36 HUD cards /175 additive profile keys**.
The six additions are original Nova modules, default-off/unbound, with independent
activation, options and shared HUD placement. They are not full donor-port claims.
Some information can also appear in the aggregate Status HUD or World Info;
these cards offer independent placement and more detailed bounded views, not six
new scanning engines. Aggregate cards/defaults are unchanged.

| ID | Behavior | Specific option |
| --- | --- | --- |
| `armor-condition` | Exactly four own armor slots: empty/non-damageable/invalid states, registry IDs and exact remaining/max/floored percent. Inclusive warning uses exact integer ratio, not rounded display. No offhand, armor effect calculation, repairs or equip action. | `warning-percent=10`,0..100;0 disables warning |
| `air-supply` | Own received/local air and maximum, eye-in-water flag, optional nominal ten-bubble scale. Negative air remains explicit; percentage clamps0..100. No timer to drowning/damage or automatic surfacing. | `bubbles=true` |
| `effect-timers` | Own first32 effects plus one lookahead; registry ID, amplifier+1, raw remaining ticks and nominal seconds. End finite durations first, stable ID ties, infinite last; up to6 rows. No hidden effects, equipment scan, efficacy or server expiration guarantee. | `rows=4`,1..6 |
| `heading-hud` | Own yaw normalized0..360, eight cardinal/intercardinal sectors and pitch; optional mathematical unit vector. Positive pitch points down. No aim target, entities, movement or chunk query. | `vector=false` |
| `recovery-position` | Own last-death field delivered by the server, if available; dimension, block coordinates and own horizontal/XYZ distance to its block center only in same dimension. No grave/item presence, route, waypoint, dimension scaling or saved history. | `horizontal=true` |
| `attack-cooldown` | Own local vanilla attack-strength fraction with inclusive adjustable mark. Invalid signals explicit. No target, damage calculation, server-readiness promise or attack generation. | `threshold-percent=100`,0..100 |

Only Armor Condition reads item stacks (exactly4); Effect Timers examines at most33
entries. Others read own scalar fields or the own last-death optional. No world
scans, IO, packets, input writes, inventory changes, names/lore or persistence.
Recovery coordinates may expose a location in recordings when explicitly enabled.
Immutable display snapshots clear on disable, world replacement and disconnect.
Frames are numeric diagnostics only. All render through shared clipped cards,
F1 and Nova HUD privacy gates. Samples are explicitly MUSTER, pure, option-aware
and independent from live values. Shared editor gestures cover all36 cards;
magnetic targets remain finitely bounded at35. No auto-save or auto-activation.

Each module adds exactly four reviewed profile keys: false favorite, option,
`hud-x` and `hud-y`. Exactly24 additions to the existing explicit allowlist.
Strict import/loading remain strict. Older profiles require existing separate
preview/create-only upgrade, filled from built-in not edited values. No module
activation, player/equipment/effect/death data or cooldown state is serialized.

## Validation

All six implemented before combined checks. Added pure duration ordering/infinite
levels, overflow/negative/invalid inputs, exact armor thresholds, negative yaw
periodicity, dimension-safe center distances and inclusive attack thresholds;
explicit24-key upgrade and36-card/35-target bound contracts. Native no-world tests
exercise all six option controls/defaults/read guards,24-field preview and MUSTER
bounds at320/640/960; six settings screens each require30 extracted frames.
World tests cover authoritative own damaged helmet and luck, actual own air,
last-death field from earlier real respawn, negative-yaw vector, **fixture-only**
local attack-strength reset without an attack, read caps, clipped panels, actual
F1/privacy gates, profile/equipment restoration and actual disconnect cleanup.
Effect restoration uses captured test values, not claims of naturally elapsed time.

### Executed results and exact-SHA scope

- Local **206 client-source /155 launcher-tools /58 CI-policy** tests PASS;
  whitespace check PASS. Python source/policy checks are not Java/game evidence.
- Implementation **a2150f1c929d0392ff69d00422b87ba1ee2ae67c** /
  [run52167851226](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52167851226):
  Combined204143, Profiles2281, View284716 and Milestone274248 Java checks PASS;
  both production builds and distribution-smoke jobs PASS. Both native launcher
  jobs PASS install/managed-Java/world and updated-descriptor restart/world.
  The native companion directly executes the shared WorldInventorySmoke suite,
  including all six new module fixtures, against the production mod.
- That implementation run is **FAILURE,9/11 jobs PASS**: both screen-runtime
  jobs failed an existing magnetic-edge fixture. Its pointer was1px off the
  intended edge; an added card supplied a legitimately closer snap anchor.
- Correction **65b80bb5f3916eca0c6996a3a131f7ed9b36c786** /
  [run52168682978](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52168682978):
  **SUCCESS,6 selected jobs PASS,3 skipped**. Exact-edge pointer fixture keeps
  the strict expected edge/guide assertion. Both production builds and both
  screen runtimes PASS: **135 screens ×30 extracted frames each**, explicit
  survival-module/no-world/options/profile/MUSTER PASS markers.
- Core, distribution and native launcher-world jobs were **skipped** on the
  screen-only correction, as were its separate integrated-world steps. Their
  passes belong to a2150f1, not65b80bb. Production features, rules, profiles and
  shared world suite did not change between these commits. Full signed logs
  could not be downloaded; native job/step success is observed, but no aggregate
  world-assertion count is claimed from those unavailable logs.
- Machine-readable exact job/selected-step record: `provenance/survival-modules.json`.

 No natural-drowning, actual attack/damage, grave existence,
external-server, physical-input, hardware-GPU, account/signing/publication or
whole-project completion claim.
