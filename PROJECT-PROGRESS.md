# Whole-project progress: measured scope, not a guessed percentage

Updated2026-12-05. **A reliable whole-project completion percentage is not yet available.**

The requested end state includes an independent client, Donut feature coverage, useful consolidation of Meteor/LiquidBounce capabilities, both26.2/26.3, launcher integration and release acceptance. The remaining donor/mode/settings/addon scope has not been completely enumerated or acceptance-weighted. There is no trustworthy denominator. Counts of modules, commits, tests or Plan.md checkboxes cannot substitute for it; historical Plan.md sections also contain superseded milestones.

| Area | Current evidence / remaining scope |
| --- | --- |
| Independent client foundation | Implemented typed settings, canonical registry, lifecycle/error isolation, shared UI/profiles/HUD tools and exact dual-target builds. This is a functioning foundation, not all modules complete. |
| Module coverage |43 canonical modules,30 HUD cards. Many entries are intentionally partial implementations; details and open modes in `provenance/module-worklist.json`.43 is not a percentage or a count of fully ported donor modules. |
| Automated runtime evidence | Current2f52c42 /51958854514: both123screens ×30frames /1627world assertions,203905 affected Java assertions, native26.3 and distribution26.2 passed. **Run FAILURE,9/11 jobs passed**: native26.2 descriptor metadataHTTP403; distribution26.3 preparation failed with cause not exposed. Exact scope/gates in `provenance/utility-sessions.json`. Last all-selected-green production run remains51836049502 on26e8f20. |
| Current batch | Six NEW default-off item/location modules implemented, raising registry37→43 and HUD24→30; explicit24-key profile upgrade. Local202/155/57PASS.18bc32b/run52139599440 both builds/runtimes/native-worldPASS (129screens×30frames,1705world assertions each); core/distribution skipped there, PASS at implementation06170e2. Prior gaps remain historical evidence, not current failures. No whole-project release acceptance. |
| Remaining coverage | Combat/build/movement modules, advanced scanner/sound/privacy modes and broader donor consolidation remain incomplete. A named reference module is not a completed integration. |
| Launcher and release acceptance | Significant integration exists; real account, physical input/hardware GPU, broader Windows/macOS/world/modpack/network/error scenarios and signing/publication acceptance remain open. See launcher/ACCEPTANCE.md. |

To produce a defensible percentage, first freeze a versioned release scope, enumerate required features/modes and acceptance gates, assign agreed weights, then count only accepted work. Until then, report concrete implemented/tested/pending scope rather than an unsupported number such as25%,70% or90%.
