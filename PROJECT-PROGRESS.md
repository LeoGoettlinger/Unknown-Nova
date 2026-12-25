# Whole-project progress: measured scope, not a guessed percentage

Updated2026-12-05. **A reliable whole-project completion percentage is not yet available.**

The requested end state includes an independent client, Donut feature coverage, useful consolidation of Meteor/LiquidBounce capabilities, both26.2/26.3, launcher integration and release acceptance. The remaining donor/mode/settings/addon scope has not been completely enumerated or acceptance-weighted. There is no trustworthy denominator. Counts of modules, commits, tests or Plan.md checkboxes cannot substitute for it; historical Plan.md sections also contain superseded milestones.

| Area | Current evidence / remaining scope |
| --- | --- |
| Independent client foundation | Implemented typed settings, canonical registry, lifecycle/error isolation, shared UI/profiles/HUD tools and exact dual-target builds. This is a functioning foundation, not all modules complete. |
| Module coverage |37 canonical modules,24 HUD cards. Many entries are intentionally partial implementations; details and open modes in `provenance/module-worklist.json`.37 is not a percentage or a count of fully ported donor modules. |
| Automated runtime evidence | Latest completed production run51836049502 on26e8f20: both103screens ×30frames /1481world assertions, distribution installers and Linux native world/offline paths; all11 selected jobs succeeded, no skips. One affected Java suite passed (ViewContracts265623). Exact scope in `provenance/waypoint-geometry.json`. |
| Current batch | Six manual waypoint geometry tools implemented and passed recorded automated checks. The previous adventure batch retains its own historical evidence. Neither is whole-project release acceptance. |
| Remaining coverage | Combat/build/movement modules, advanced scanner/sound/privacy modes and broader donor consolidation remain incomplete. A named reference module is not a completed integration. |
| Launcher and release acceptance | Significant integration exists; real account, physical input/hardware GPU, broader Windows/macOS/world/modpack/network/error scenarios and signing/publication acceptance remain open. See launcher/ACCEPTANCE.md. |

To produce a defensible percentage, first freeze a versioned release scope, enumerate required features/modes and acceptance gates, assign agreed weights, then count only accepted work. Until then, report concrete implemented/tested/pending scope rather than an unsupported number such as25%,70% or90%.
