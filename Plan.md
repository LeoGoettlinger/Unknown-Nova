# Unknown Nova — current migration plan

## User-approved foundation and UI decisions

1. Keep a verified complete copy of the pre-Spectre mod, then replace the original mod directory with the uploaded Spectre source.
2. Keep **Spectre's ingame GUI/UI**. The previous request to design another Nova ClickGUI is superseded.
3. Rebuild launcher from uploaded **LiquidLauncher0.8.0**. Keep donor layout/components; adapt branding and Nova client services only. No bespoke Nova home/sidebar/news cards.
4. Required versions: **26.2, 26.3, 26.4.1**. Port code only where actual integration/version differences require it.
5. Use updated LiquidBounce, Meteor and Donut archives from main944f00f. Combine meaningful existing behavior/settings on Spectre, not three independent duplicate registries.
6. Prefer a batch of six substantive combined features before joint tests. First establish a fresh foundation baseline; an imported module count is not six newly combined features.
7. Test affected and transitive paths. Old/skipped tests are not current acceptance. No new release authorization.

## Completed source changes in this phase

- Verified full old mod backup: `backups/pre-spectre-9ecfb14/unknown-nova/`.
- Actual Spectre source installed at `unknown-nova/`; GUI/imgui Java sources unchanged.
- New LiquidLauncher0.8 UI restored, including donor CSS/layout. Closed Nova service adapter, original components, no older embedded shell.
- Updated native upstream code imported/merged while retaining Nova integrity, keyring, offline and instance boundaries. Native compilation/workspace tests passed on Windows/macOS/Linux (a210bc5/run52857869659); account/game/package acceptance remains pending.
- Source/backup/style provenance checks, real client-compiled new-App test and new bridge regressions added. Prior old-UI safety tests preserved in the backup, not claimed against the new UI.
- Publication and signing blocked during unaccepted migration.

## Next acceptance gates (not completed)

- Spectre26.2 build and Atlas CPU baseline passed (99577ee/run52854397368); actual game/GUI validation remains pending. Unchanged upstream validation files are historical evidence only.
- Actual Spectre source/browser/render/mixin ports and runtime tests for26.3 and26.4.1. No version-string-only fallback.
- Finish secure mod-management and remaining supported launcher settings in original donor surfaces; current unsupported bridge actions fail explicitly.
- Real-account/OS-keyring/native-window/game/package acceptance. Native three-OS compilation/unit checks are passed, not a substitute for those runtime checks.
- Resolve inherited plaintext ingame account/proxy storage and assess browser/addon/outbound connections before distribution.
- Compare overlapping Spectre/donor behavior, implement the first coherent six-feature merge batch, then its focused tests.

See `unknown-nova/NOVA-MIGRATION.md`, `migration/SOURCE-IMPORT.json` and `launcher/LIQUIDLAUNCHER-FORK.md`. The previous plan is retained at `migration/history/Plan.md`.

Scoped current evidence: [`migration/VALIDATION.md`](migration/VALIDATION.md). The first substantive six-feature donor integration is still outstanding, not silently counted from imported source.
