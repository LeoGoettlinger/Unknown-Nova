# Restart validation evidence — scoped, not full acceptance

## Source and UI invariants

- Verified backup:549 recorded files under `backups/pre-spectre-9ecfb14/`.
- Actual uploaded Spectre foundation installed. The initial import retained73GUI/imgui Java files byte-identically. The later security batch changes only writable-root references and privacy status text in those GUI files; tests enforce the exact allowed transformations, preserving layout/draw instructions. All other upstream overrides have recorded hashes.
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
- Real source/dependency/mixin/render/browser ports and builds/runtime validation for26.3 and26.4.1. Only26.2 builds successfully; experimental newer-target projects are complete-source compile attempts, never a fallback.
- First substantive six-feature cross-client behavior/settings integration batch, then focused combined tests. Uploaded existing modules are not counted as newly merged features.
- Runtime verification of the new session-only credential policy and isolated writable paths, plus remaining browser/addon/outbound/native ACL review. Old plaintext files are not automatically migrated/revoked. Do not enter real credentials into an unaccepted build.
- Remaining secure launcher UI bindings, real account/OS-keyring/native-window/game/package acceptance, trusted signing and Smart App Control validation without bypasses.

`SOURCE-IMPORT.json` records the import-time acceptance snapshot, not the later build results above. It does not grant release authorization. No new release is authorized or published; publication/signing remain locked.

## Security/version batch after the initial import

- `15abdad`, [52862267668](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52862267668): full26.2 foundation and hardened source-built26.2 browser compile,53 JVM security cases,10 production-codec serialization cases, Atlas CPU and16 source checks passed.
- `15abdad`, [52862267652](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52862267652): launcher UI and all three native workspace test jobs passed. No launcher runtime/game/account acceptance implied.
- `009285d`, [52862779910](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52862779910): actual full-source newer-target compile attempts failed (652/773 compiler errors for26.3/26.4.1), not skipped or accepted.
- `0b68f87`, [52863270897](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52863270897): full26.2 build/security/serialization/Atlas and17source/GUI-preservation/wiring checks passed again.
- `0b68f87`, [52863270738](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52863270738): explicit RenderPearl type migrations applied to complete copies of all634Java source files; actual compiler errors reduced to394/576. Both newer targets still fail compilation. No GUI/module exclusion, no foreign-target browser JAR, no supported-version claim.

The active security policy is described in `unknown-nova/NOVA-SECURITY.md`: no persisted online tokens or authenticated-proxy credentials, isolated Nova writable state, guarded metadata IO, bounded exact-destination authentication, opt-in browser/addons, and lyrics-off defaults. Old plaintext user files are not read/deleted/revoked automatically. Real account/proxy/browser/native ACL and game/mixin/runtime checks remain outstanding. None of this is a newly combined six-feature donor batch or release authorization.
