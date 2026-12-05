# Donut Progress HUD: local milestone/countdown adaptation

Status: [CI 47574807967 passed](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47574807967), exact code `2d4901186366ca632331ea00bcfd20bc4ebe72b8`. All four jobs successful: 82 Python checks, Java 25 build including new progressChecks and packaging, network-isolated development and unchanged production-JAR scenarios. Java/game execution was in CI, not local. Partial adaptation, not Donut visual parity or a complete Donut UI port.

## Use

Right Shift → Donut → **Progress HUD**. No default keybind. Disabled initially; all three countdowns initially paused at one hour. Existing generic module enable persistence applies, but **no countdown starts from loading configuration or enabling the module**.

- Three independent Overworld / Nether / End countdowns, each with duration in seconds (1..359999 = 99:59:59), Start/resume, Pause and Reset actions in the shared settings panel. The dimension names are labels only: no automatic dimension switching or completion detection.
- Start requires an enabled module and a local player/world. Repeated Start does not restart a running timer. Start after expiry explicitly restarts at full duration. Reset and editing a duration pause that timer and restore its full duration.
- Completed stages (0..3) and Bases found (0..999999) are **manual counters**, not base discovery, statistics or server data. No chat command or packet is emitted.
- Scale .5..2, X/Y normalized in available screen travel. The full panel automatically fits even smaller viewports. Placement is through settings or the explicit **Edit HUD position** action described below.
- Normal HUD overlay provider, hidden with the HUD; three milestone labels, remaining HH:MM:SS rounded up, running/paused/expired labels and remaining-time bars. Drawn with existing ImGui/Donut colors, not the upstream custom shader or block icons.

## Position editor

Right Shift → Donut → Progress HUD → **Edit HUD position**. Opens a separate nonpausing screen and returns to the previous screen with **Done** or **Escape**.

- Preview uses the same HUD panel renderer, including live timer values, even if the module is disabled or the normal HUD is hidden. This is rendering only: opening/editing/closing never enables the module, starts/resets/pauses a timer, or invokes Save/Restore snapshots. Previously running real-time timers keep running.
- Left-drag any visible panel area outside the top/bottom control bands. The grab offset is retained; travel is clamped to the viewport. Control bands intentionally cover edge-positioned preview content so the buttons remain reachable; they do not exist in normal gameplay.
- Arrow keys move **one display pixel**; Shift+arrow moves **ten**, not one/ten GUI-scaled units. Tab navigates real vanilla Reset/Done buttons; Enter activates the focused button. Reset changes only X/Y to `.5/.12`, not scale, counters or timers. Escape is Done, not an undo operation.
- X/Y retain their IDs, bounds and defaults but now use continuous normalized values rather than a 1% step, so single-pixel placement is not lost on serialization. Ordinary module configuration persists placement; no separate editor file or timer persistence is introduced. Drag release, arrow moves, Reset and screen removal flush the existing module configuration. The normal configuration store may also save other already-dirty settings.
- GUI-scaled mouse coordinates are explicitly converted to the same display-pixel space as ImGui. Resize/reinitialization or panel-size changes cancel a stale drag; no-travel axes retain their normalized value for a later larger viewport.
- Input stays in vanilla Screen routing, not `ImGuiManager.activate`, which would intercept key presses. A dedicated HUD-renderer early branch schedules the preview even for a disabled module/no world, suppressing the ordinary HUD editor/overlays on that screen. No new keybind, mixin, backend or server dependency.

## Clock and persistence boundaries

Monotonic real time via `System.nanoTime`, independent of the Minecraft movement timer/tick speed. Explicitly running countdowns continue during menus, game pause, focus loss or hidden HUD. No scheduler, thread, sound, network endpoint, auto-start or gameplay action. Expiry stops at zero silently.

Disabling captures and pauses each timer. Re-enabling requires explicit Start to resume. A player/world replacement or disconnect observed on the existing POST tick also captures/pauses, with no automatic resume. Duration, placement, counters and normal module enable flag use the existing local settings format. **Running state is never saved**: an application restart reconstructs paused timers at the saved full durations. Explicit local Save/Restore snapshot actions now checkpoint remaining values and durations; Restore always pauses, does not enable the module and is never performed automatically. [Snapshot format, preservation rules and test status](PROGRESS-SNAPSHOTS.md). Without an explicit snapshot/Restore, remaining values survive toggling the module, not restarting the application. This differs from Donut's automatic configuration-backed remainingMillis; no automatic migration of Donut configuration is added.

No browser, backend or companion server is needed. The explicit snapshot feature optionally writes one local file; normal timer operation still requires no extra file. Vanilla integrated singleplayer is still used in game fixtures.

## Evidence and remaining acceptance

`progressChecks` compiles only the independent countdown/layout/drag and snapshot helpers. Fake monotonic clocks test idempotent Start, independent timers, pause/resume, edit/reset, exact expiry, fractional-second formatting, clamped durations, backward fake clocks and nanoTime wrap; viewport matrices cover scale/position extremes, small/zero sizes and nonfinite inputs.

The earlier verified external `ProgressHudGameChecks` checks registry/HUD-provider membership, all nine ActionSetting callbacks, paused defaults, disabled Start, real monotonic elapsed time on one timer without advancing the other two, Reset, disable capture, no auto-resume and duration-edit reset. A temporary chained/restored ImGui overlay callback invokes the enabled HUD in a real frame and verifies a changed draw-list vertex index (the binding exposes `getVtxCurrentIdx`, which can wrap at 64K). This is a deliberate geometry probe, **not screenshot comparison, proof of readable pixels, or full validation of the normal provider's draw order**. The shared renderer/provider wiring is also checked structurally. Settings/actions are exercised directly, not through real mouse clicks. Only disposable test settings are changed and restored.

The editor extension adds pure checks for grab offset, half-open hit testing, viewport clamping, release/resize/scale/nonfinite cancellation, GUI-to-display conversion at several scales, no-travel axes and exact one/ten-pixel moves. Both game jobs additionally invoke the registered editor action on a disabled module, require inactive ImGui key interception and normal HUD work scheduling, send **synthetic Screen key/mouse events** for arrows/drag/release/Escape, invoke the real Reset button callback, deserialize a sub-percent X value into a fresh module setting, and require unchanged paused timers and parent-screen return. A temporary chained overlay callback invokes the normal HUD renderer's editor branch in an actual ImGui frame and requires geometry. It is not a physical/GLFW input test or full automatic-frame/draw-order certification.

Both network-isolated development and unchanged production-JAR jobs require `progress-hud-game-pass.txt`; the general marker follows this phase. Normal packaging excludes the driver. No new mixin is added.

Open: Donut shaders/hexagons/icons, automatic remaining-time persistence/migration, actual keyboard/mouse/accessibility/visual scale review, all device/font combinations, real disconnect/world/respawn countdown transitions, full render interactions, long-duration real-time drift and Windows/macOS. Pure helper coverage is not proof of those live lifecycle cases. Manual counters deliberately do not detect bases or completed dimensions.

Adapted from `upstream/donut-client-main` ProgressBarSettings/ProgressTimerSettings/ProgressTimers/ProgressBarHud/ProgressBarEditorScreen; Copyright (c) 2026 Donut Client contributors. MIT notice retained in `LICENSE_donut` in the mod resources. No upstream entrypoint or config registry is loaded.
