> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](../migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

# LiquidLauncher 0.8 integration status

The active frontend is the uploaded LiquidLauncher0.8.0 UI, not the removed Nova shell. Donor components, geometry, typography and layout are retained. Nova branding uses the existing logo and a fixed purple color substitution map; see [fork details](LIQUIDLAUNCHER-FORK.md).

## Current verified scope

- Revision `a210bc5`: [hosted run52857869659](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52857869659) **SUCCESS** — frontend and native `cargo test --workspace --locked` on Windows, macOS and Linux. Each native job builds the actual new frontend embedded by Tauri.
- Local current UI suite: **89 passed, zero failed/skipped**, including13 new bridge regressions and the actual client-compiled App/jsdom path. Production frontend build:345modules. Dependency audit:0vulnerabilities.
- Additional local scoped checks: migration/backup/layout8; CI selection/publication-lock14; fork2; signing-source3. Archived old-UI tests are not claimed against the new application.
- Separate real Spectre26.2 build and Atlas CPU contracts succeeded; see [migration validation](../migration/VALIDATION.md). These are not launcher game-start results.

## Fixes verified by the native rerun

The initial combined Cargo lock was stale. Cargo workspace-only offline resolution removed unused donor plugin trees and synchronized workspace references (707→672packages), with no new dependency identities or changed registry checksums. The imported window stack requires Rust1.98; workspace and CI minimums now match. Two Nova offline-account callers were updated for the donor's synchronous constructor. Microsoft asynchronous authentication remains unchanged. Strict `--locked` acceptance was never removed.

## Still not accepted

Real Microsoft-account/OS-keyring interaction, native-window visual interaction, actual game start/stop, complete secure mod-management UI, packaging/signatures/Smart App Control, and all three Minecraft runtime targets remain pending. Passing compilation and unit tests do not establish those behaviors.

Unsupported premium/marketplace services, historical builds/manual loader overrides, arbitrary directory/JVM/window overrides and remaining donor preferences are disabled or explicitly rejected; no fake successful persistence. Some donor-only preferences remain session-only. Backend safety services retained from Nova are not a claim that every donor UI action is integrated.

No new release. Publication and signing remain blocked. Historical Beta is unchanged.
