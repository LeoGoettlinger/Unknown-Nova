# Whole-project progress: measured scope, not a guessed percentage

Updated2026-12-05. **A reliable whole-project completion percentage is not yet available.**

The requested end state includes an independent client, Donut feature coverage, useful consolidation of Meteor/LiquidBounce capabilities, both26.2/26.3, launcher integration and release acceptance. The remaining donor/mode/settings/addon scope has not been completely enumerated or acceptance-weighted. There is no trustworthy denominator. Counts of modules, commits, tests or Plan.md checkboxes cannot substitute for it; historical Plan.md sections also contain superseded milestones.

| Area | Current evidence / remaining scope |
| --- | --- |
| Independent client foundation | Implemented typed settings, canonical registry, lifecycle/error isolation, shared UI/profiles/HUD tools and exact dual-target builds. This is a functioning foundation, not all modules complete. |
| Module coverage |49 canonical modules,36 HUD cards. Many entries are intentionally partial implementations; details and open modes in `provenance/module-worklist.json`.49 is not a percentage or a count of fully ported donor modules. |
| Automated runtime evidence | **65b80bb /52168682978 SUCCESS:** both26.2/26.3 builds and135screens ×30frames PASS;6selected jobs PASS,3skipped. Core/distribution/native-world and separate world steps skipped on screen-only fix. At implementationa2150f1 /52167851226:Combined204143, both builds/distribution/native install-world+update-restart PASS, but both screen jobs failed ambiguous1px snap fixture (corrected65b80bb). No aggregate world count claimed from unavailable full logs. Exact scope in `provenance/survival-modules.json`. |
| Current batch | Six new default-off own-player survival/orientation modules: Armor Condition, Air Supply, Effect Timers, Heading HUD, Recovery Position, Attack Cooldown.49modules/36cards/175additive fields;24 new explicit upgrade keys. Local206client/155launcher/58policy PASS; Java/core, dual-target screen and native-world passes scoped to the commits above. No whole-project/release acceptance. |
| Remaining coverage | Combat/build/movement modules, advanced scanner/sound/privacy modes and broader donor consolidation remain incomplete. A named reference module is not a completed integration. |
| Launcher and release acceptance | Significant integration exists; real account, physical input/hardware GPU, broader Windows/macOS/world/modpack/network/error scenarios and signing/publication acceptance remain open. See launcher/ACCEPTANCE.md. |

To produce a defensible percentage, first freeze a versioned release scope, enumerate required features/modes and acceptance gates, assign agreed weights, then count only accepted work. Until then, report concrete implemented/tested/pending scope rather than an unsupported number such as25%,70% or90%.
