# Freecam: six camera/input donor additions

**Implemented; local core checks pass. New dual-target game validation is pending.**
This continues the existing `freecam` module, not a new module or HUD card.
The earlier [movement/guard expansion](FREECAM-EXPANSION.md) retains its historical
evidence; it does not validate these new changes. Exact source fingerprints and
limits: [provenance](../provenance/freecam-continuation.json).

| Feature | Implementation and boundary |
|---|---|
| Retained sneaking | Optionally keep the sneak key held at activation through the owned input lease. Later sneak presses still control only the camera. Never forces flight descent; does not freeze physics. |
| Static view | Local movement/use-item FOV modifier becomes 1 and view bob is suppressed through existing comfort hook. No saved FOV/bob option changes. Does not suppress hurt tilt or every fluid/base-FOV effect; other modules still apply. |
| Correction exit | Observe a completed own-player position correction on the current client connection/thread, including Y-only corrections and while a GUI is open. Vanilla packet application and acknowledgement remain unchanged. |
| Requested-motion exit | Independently observe finite requested X/Z motion at `LocalPlayer.move` before collision. Camera key intent and Y-only gravity do not trigger it. Existing observed-displacement exit remains separate. |
| Rotation interpolation | Optional shortest-arc yaw and bounded pitch interpolation through the required detached-camera hook. Body angles remain unchanged. |
| Camera-only pick jump | The bound pick/middle-click action moves the **virtual camera only** 90% toward an outline ray result, fluids ignored. Range defaults to 64 and is bounded 1–128 (donor uses 200). Requires received chunks along a one-block horizontal halo, at most 516 presence probes. A miss uses the bounded endpoint. No player teleport, block interaction, entity targeting or chunk request. |

All six flags default **off**, preserving the previous ten controls/defaults.
The range setting makes **17 actual native controls** and seven explicit additive
profile fields. Strict imports still reject missing/unknown/wrongly typed keys;
reviewed upgrade supplies six false flags and range64 without changing live state.
Transient camera positions, entry sneak, input leases and counters are not saved.

Automatic exits drain held camera movement before returning only the owned input
lease. Death, disconnect, world/player/camera/input replacement cleanup remains.
All attack/use/pick/drop/offhand/hotbar interaction blocks remain mandatory,
including when hands are visible or camera jumping is enabled. Production code
never writes player position/velocity/abilities, saved Options or outgoing packets.
The real body remains vulnerable and normal physics continues.

## Combined validation

All six features were implemented before the combined test batch.

- Java25 core and test sources compiled locally with ECJ3.46.100 (from
  coc-java1.56.0), running on jdk4py25.0.2.1. 72 compiler warnings, no errors.
  This is **not** a Gradle or Fabric build.
- CombinedContracts: **6,403,462** checks; ProfileContracts: **4,664** checks.
  Covers rotation seam/fractional/bounds, finite requested motion, camera jump
  standoff/range and invalid input, individual/all-seven upgrades, strict types,
  live-state isolation and rejection of transient profile fields.
- **271 source/integrity checks +28 distribution-tool tests PASS.** First source
  run found twelve stale exact372 schema-count fixtures; updated to reviewed379.
  No behavioral checks removed or made optional. Source checks are not game execution.
- Native fixture now exercises all17 controls at320x240, bounds, no-world
  rejection, all15 post-baseline fields and the distinct seven-field upgrade.
- Required world fixture adds ordinary retained-input ticks, actual FOV/bob and
  interpolated camera render consumers, a real applied Y-only correction in GUI,
  a server-established received push and bound pick action toward a received wall.
  Checks local/server body and inventory/action/Options/profile isolation.
  **These new game fixtures have not yet passed hosted execution.**

Current development boundary: **54 IDs,36 HUD cards,379 additive keys,
38 required mixins, archive cap381**. Exactly three reviewed required classfiles
were added; cap/cap+1, mandatory hooks and namespace restrictions stay enforced.

Full three-client Freecam parity remains incomplete: no pathfinder/navigation,
player-rotation framework or CameraInteract/LookAt integration. No universal
physical-input, GPU pixel, account or external-server acceptance is claimed.
Published beta assets are unchanged; this development batch is not a new release.
