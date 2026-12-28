# Whole-project progress: measured scope, not a guessed percentage

Updated2026-12-05. **A reliable whole-project completion percentage is not yet available.**

The requested end state includes an independent client, Donut feature coverage, useful consolidation of Meteor/LiquidBounce capabilities, both26.2/26.3, launcher integration and release acceptance. The remaining donor/mode/settings/addon scope has not been completely enumerated or acceptance-weighted. There is no trustworthy denominator. Counts of modules, commits, tests or Plan.md checkboxes cannot substitute for it; historical Plan.md sections also contain superseded milestones.

| Area | Current evidence / remaining scope |
| --- | --- |
| Independent client foundation | Implemented typed settings, canonical registry, lifecycle/error isolation, shared UI/profiles/HUD tools and exact dual-target builds. This is a functioning foundation, not all modules complete. |
| Module coverage |52 canonical modules,36 HUD cards. Many entries are intentionally partial implementations; details and open modes in `provenance/module-worklist.json`.52 is not a percentage or a count of fully ported donor modules. |
| Automated runtime evidence | Aim/Fly code3ae5e98/run52305306384 SUCCESS8/8selected: both26.2/26.3 builds,138screens×30frames /1893world assertions each, both native launcher install-world/update-restart PASS. Core/distribution skipped, not new passes; identical core tree all10suites PASS at07b8cde/run52303152810. Exact scope/prior failures in `provenance/aim-fly.json`. Historical Freecam run52296060838 remains FAILURE10/11, not retroactively green. |
| Current batch | Actual Donut Aim Assist and Fly: six substantive implementation areas before combined checking; all11 Aim settings, actual targeting/smoothing and session-safe flight/save/restoration, no HUD substitutes. Local216source/59policy/27affected launcher tests PASS. Donor builders/Triggerbot call sites and physical/external-server acceptance remain explicit limits. Checklist in `unknown-nova/AIM-FLY-PARITY.md`. |
| Remaining coverage | Combat/build/movement modules, advanced scanner/sound/privacy modes and broader donor consolidation remain incomplete. A named reference module is not a completed integration. |
| Launcher and release acceptance | Significant integration exists; real account, physical input/hardware GPU, broader Windows/macOS/world/modpack/network/error scenarios and signing/publication acceptance remain open. See launcher/ACCEPTANCE.md. |

To produce a defensible percentage, first freeze a versioned release scope, enumerate required features/modes and acceptance gates, assign agreed weights, then count only accepted work. Until then, report concrete implemented/tested/pending scope rather than an unsupported number such as25%,70% or90%.
