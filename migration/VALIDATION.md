# Restart validation evidence — scoped, not full acceptance

## Source and UI invariants

- Verified backup:549 recorded files under `backups/pre-spectre-9ecfb14/`.
- Actual uploaded Spectre foundation installed. Its73 GUI/imgui Java files remain byte-identical to the upload; only recorded branding metadata overrides differ in upstream source.
- Actual uploaded LiquidLauncher0.8.0 components and CSS/layout retained, with recorded Nova logo/purple-color substitutions and necessary service/safety adapters. No old NovaWorkspace embedding.
- Local current checks: migration8/8; launcher UI89/89 (including actual App/jsdom and13 new adapter cases); fork2/2; signing policy3/3; CI selection/release-lock14/14. Frontend production build345modules and npm audit0vulnerabilities. Node tests report zero skipped/failed.

## Hosted results

| Revision | Run | Result and exact scope |
|---|---|---|
| `99577ee` | [52854397368](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52854397368) | First fresh actual Spectre26.2 Gradle build and upstream Atlas CPU contracts passed; source/provenance/backup checks passed. |
| `6ac8ef1` | [52857305582](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52857305582) | Fresh affected Spectre26.2 build/Atlas CPU/source checks passed again. |
| `a210bc5` | [52857869659](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52857869659) | LiquidLauncher UI and Windows/macOS/Linux native `cargo test --workspace --locked` all passed, embedding the new purple-branded donor frontend. |
| `a210bc5` | [52857869734](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52857869734) | Source/backup/GUI/layout checks passed; Spectre build intentionally skipped because no mod build source changed. **Not a fresh Spectre build result.** |

Native migration failures before `a210bc5` were genuine failures, not success: stale manually merged Cargo lock; imported window-stack Rust1.98 MSRV; two obsolete awaits on the upstream now-synchronous offline-account constructor. Corrected and rerun under the strict locked command. No native acceptance gate was disabled.

## Explicit remaining work

- Actual Spectre game/GUI/world runtime validation; no physical rendering proof from jsdom/source/CPU tests.
- Real source/dependency/mixin/render/browser ports and builds/runtime validation for26.3 and26.4.1. Only26.2 has a foundation project; helper refuses newer-target fallback.
- First substantive six-feature cross-client behavior/settings integration batch, then focused combined tests. Uploaded existing modules are not counted as newly merged features.
- Ingame plaintext account/proxy credential storage, writable configuration isolation, and browser/addon/outbound safety review. Do not enter real credentials into the imported client.
- Remaining secure launcher UI bindings, real account/OS-keyring/native-window/game/package acceptance, trusted signing and Smart App Control validation without bypasses.

`SOURCE-IMPORT.json` records the import-time acceptance snapshot, not the later build results above. It does not grant release authorization. No new release is authorized or published; publication/signing remain locked.
