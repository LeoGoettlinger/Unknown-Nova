# Donut Progress HUD: local milestone/countdown adaptation

Status: [CI 47570446608 passed](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47570446608), exact code `acf8712ce0221840d6976cf9a7426f5bddf645fe`. All four jobs successful: 76 Python checks, Java 25 build including new progressChecks and packaging, network-isolated development and unchanged production-JAR scenarios. Java/game execution was in CI, not local. Partial adaptation, not Donut visual parity or a complete Donut UI port.

## Use

Right Shift → Donut → **Progress HUD**. No default keybind. Disabled initially; all three countdowns initially paused at one hour. Existing generic module enable persistence applies, but **no countdown starts from loading configuration or enabling the module**.

- Three independent Overworld / Nether / End countdowns, each with duration in seconds (1..359999 = 99:59:59), Start/resume, Pause and Reset actions in the shared settings panel. The dimension names are labels only: no automatic dimension switching or completion detection.
- Start requires an enabled module and a local player/world. Repeated Start does not restart a running timer. Start after expiry explicitly restarts at full duration. Reset and editing a duration pause that timer and restore its full duration.
- Completed stages (0..3) and Bases found (0..999999) are **manual counters**, not base discovery, statistics or server data. No chat command or packet is emitted.
- Scale .5..2, X/Y normalized in available screen travel. The full panel automatically fits even smaller viewports. Placement is through settings, not a new drag editor.
- Normal HUD overlay provider, hidden with the HUD; three milestone labels, remaining HH:MM:SS rounded up, running/paused/expired labels and remaining-time bars. Drawn with existing ImGui/Donut colors, not the upstream custom shader or block icons.

## Clock and persistence boundaries

Monotonic real time via `System.nanoTime`, independent of the Minecraft movement timer/tick speed. Explicitly running countdowns continue during menus, game pause, focus loss or hidden HUD. No scheduler, thread, sound, network endpoint, auto-start or gameplay action. Expiry stops at zero silently.

Disabling captures and pauses each timer. Re-enabling requires explicit Start to resume. A player/world replacement or disconnect observed on the existing POST tick also captures/pauses, with no automatic resume. Duration, placement, counters and normal module enable flag use the existing local settings format. **Running state is never saved**: an application restart reconstructs paused timers at the saved full durations. Explicit local Save/Restore snapshot actions now checkpoint remaining values and durations; Restore always pauses, does not enable the module and is never performed automatically. [Snapshot format, preservation rules and test status](PROGRESS-SNAPSHOTS.md). Without an explicit snapshot/Restore, remaining values survive toggling the module, not restarting the application. This differs from Donut's automatic configuration-backed remainingMillis; no automatic migration of Donut configuration is added.

No browser, backend or companion server is needed. The explicit snapshot feature optionally writes one local file; normal timer operation still requires no extra file. Vanilla integrated singleplayer is still used in game fixtures.

## Evidence and remaining acceptance

`progressChecks` compiles only the independent countdown/layout helpers. Fake monotonic clocks test idempotent Start, independent timers, pause/resume, edit/reset, exact expiry, fractional-second formatting, clamped durations, backward fake clocks and nanoTime wrap; viewport matrices cover scale/position extremes, small/zero sizes and nonfinite inputs.

The earlier verified external `ProgressHudGameChecks` checks registry/HUD-provider membership, all nine ActionSetting callbacks, paused defaults, disabled Start, real monotonic elapsed time on one timer without advancing the other two, Reset, disable capture, no auto-resume and duration-edit reset. A temporary chained/restored ImGui overlay callback invokes the enabled HUD in a real frame and verifies a changed draw-list vertex index (the binding exposes `getVtxCurrentIdx`, which can wrap at 64K). This is a deliberate geometry probe, **not screenshot comparison, proof of readable pixels, or full validation of the normal provider's draw order**. The shared renderer/provider wiring is also checked structurally. Settings/actions are exercised directly, not through real mouse clicks. Only disposable test settings are changed and restored.

Both network-isolated development and unchanged production-JAR jobs require `progress-hud-game-pass.txt`; the general marker follows this phase. Normal packaging excludes the driver. No new mixin is added.

Open: Donut shaders/hexagons/icons, drag editor, automatic remaining-time persistence/migration, actual keyboard/mouse/accessibility/visual scale review, all device/font combinations, real disconnect/world/respawn countdown transitions, full render interactions, long-duration real-time drift and Windows/macOS. Pure helper coverage is not proof of those live lifecycle cases. Manual counters deliberately do not detect bases or completed dimensions.

Adapted from `upstream/donut-client-main` ProgressBarSettings/ProgressTimerSettings/ProgressTimers/ProgressBarHud; Copyright (c) 2026 Donut Client contributors. MIT notice retained in `LICENSE_donut` in the mod resources. No upstream entrypoint or config registry is loaded.
