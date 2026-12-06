# Zoom: optional Meteor-inspired scroll sensitivity

Status: code `1d5942577cc0b132281748f2641e172f1001c3f3` verified by [CI 47655331372](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47655331372), all four jobs passed: 101 Python tests, Java 25 build/policies/package checks, network-isolated development and unchanged production-JAR game suites. No full Meteor Zoom or device/platform parity claim.

## Use

Right Shift → **Visuals → Zoom** (`zoom`). Existing **C hold key**, Zoom 4, Smoothness 60, Scroll on, Lower Sensitivity on and Cinematic Camera off remain unchanged.

- **Scroll response → Legacy** (default): retain the old sign-only behavior exactly, multiplying the current target by 1.2 for any positive event or .8333333 for any negative event. Fractional/multiple notches still count as one event-step. Hidden sensitivity is ignored in Legacy.
- **Scaled**: use actual vertical wheel magnitude, factor `1.2^(delta × sensitivity)`. A half-delta gives a half step; two half-deltas approximately equal a full step. Negative deltas reverse it. Unlike Meteor's linear `.25 × sensitivity × value` formula, exponential scaling makes split deltas composable and avoids negative factors.
- **Scroll sensitivity** only appears when Scroll is on and response Scaled: 0…3, default 1, step .1. Zero **does not consume** Zoom's wheel input, allowing vanilla hotbar/other existing handlers. Controls are hidden, not reset, when Scroll is off or Legacy selected.
- Existing scroll zoom bounds **1.1…50** remain (the activation Zoom slider remains 1.5…20). At either bound the wheel stays consumed while zoom owns it; no accidental hotbar change at the limit. Each new enable starts at configured Zoom as before.

Only enabled Zoom with Scroll on, a current player/world, no screen/overlay, no pause and an active window may own wheel input. Missing context, nonfinite/zero deltas, unknown response or invalid/nonpositive Scaled sensitivity do not consume/change target. The existing mouse hook additionally requires the correct window and keeps **Zoom before Freecam**, not two handlers stacked. Zero sensitivity releases Zoom, but Freecam can still consume under its existing policy. Guards block wheel changes; they do not promise zoom deactivation or a camera reset on world/focus changes.

FOV still uses the existing Camera return hook: Custom Fov first, Zoom division second; panoramic behavior is unchanged. Existing smoothing, turn scaling and Cinematic Camera ownership are **not redesigned**. In particular, the old Cinematic option still temporarily writes/restores `smoothCamera`; the new wheel policy does not touch saved mouse sensitivity, camera preferences, packets or world/server state. No new backend/server mod/network path, keybind, registry or settings file.

## Verification design and limits

- Pure `ZoomScrollChecks` in `renderPolicyChecks`: bit-exact legacy steps over several signs/magnitudes/targets, fractional/split deltas, sensitivity/exponent/reversal, bounds/extreme finite input, invalid/null/unknown/zero unconsumed cases and boundary ownership.
- Python source contracts for defaults/sole registration/visibility/guards, mandatory original onScroll hook/priority, package/task wiring and game marker gates. Source tests alone do not verify physical input or camera semantics.
- `ZoomScrollGameChecks` invokes the game's **registered GLFW scroll callback** (restoring registration before invocation and never freeing the callback), then checks on later real client ticks. Camera's actual transformed `calculateFov` is called on the main camera, not a direct policy replacement, with Custom Fov 110 and Smoothness 0 for deterministic measurements. Unsupported signatures fail rather than skip.
- Passed game matrix: Legacy fractional event, two Scaled half-deltas, sensitivity 2, zero/off/disabled vanilla hotbar handoff, upper/lower bounds and boundary ownership, menu/focus rejection, reenable target and Custom Fov surviving Zoom release. Settings, slot, focus and inactive modules restored. Mouse sensitivity and Cinematic preference must remain unchanged with Cinematic disabled in this fixture.
- Both network-isolated development and unchanged production-JAR game jobs require `zoom-scroll-game-pass.txt` before the general marker; helper/game entrypoints are excluded from production packaging.

The checks above passed in both Linux/Xvfb/software-renderer game suites. Registered callback invocations are **synthetic**, not physical/OS-generated wheel/touchpad events. No complete hold-key/release/focus lifecycle, smoothing/turn/cinematic fade, panorama/HUD/culling projection, actual world/dimension transitions, native device/scroll option/GUI-scale/platform/renderer matrix or screenshots certified. Scroll 0/off hands off to vanilla/Freecam, it does not globally disable scrolling. No HUD/hand-hiding or full upstream camera system port. [Exact results/history](VALIDATION.md).

Scroll sensitivity concept adapted from Meteor Client `Zoom.java`, Copyright Meteor Development, GPL-3.0; packaged `LICENSE_meteor`. Nova retains Spectre's FOV/smoothing implementation and legacy defaults instead of loading another event/module registry.
