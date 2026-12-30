# Launcher status — LiquidLauncher0.8 migration

Active UI is newly imported LiquidLauncher0.8.0, with its actual components, layout, CSS and window frame. No old NovaWorkspace or bespoke Nova home is embedded. Nova integration is a separate closed service bridge.

See [fork details and explicit unconnected functions](LIQUIDLAUNCHER-FORK.md). Native upstream imports/merges require new three-OS compilation/unit acceptance. Real-account, game-start, full secure mod-management UI and package acceptance remain pending. New local UI tests are not equivalent to the former UI's archived145-test suite.

No new release or trusted Windows package. Historical acceptance records apply only to their recorded revisions. The complete former UI/tests are in `../backups/pre-spectre-9ecfb14/launcher-ui/`.

Latest local phase checks:89 Node tests passed (including13 new service-bridge regressions and the actual new-App DOM path), production build345modules succeeded, npm audit0vulnerabilities. Separate migration source/layout/backup checks:8; CI selection/release-lock checks:14; fork/signing-source checks:5. No current Fabric/native compilation result is claimed by these local checks.

Hosted99577ee: Spectre26.2 build and Atlas CPU contracts passed in run52854397368. Launcher UI passed in52854397391; native builds failed on all three OSes. Native integration is not accepted; bounded diagnostics are being added before resolving the failure.

Native failure diagnosis: Cargo rejected the manual combined lock as stale. Reviewed Cargo1.95 workspace-only offline resolution from hosted run52856473817:707→672packages, no added dependency identities or changed registry checksums; removed unused upstream plugin trees and synchronized workspace dependency lists. Regenerated lock is committed; a fresh `--locked` native build is still required.

The first locked rerun progressed past resolution and exposed an MSRV requirement in the imported native window stack: registry window-vibrancy0.9 requires Rust1.98. Workspace/CI toolchain minimum is now1.98 rather than bypassing Rust compatibility checks. Native acceptance remains pending.

Rust1.98 hosted compilation progressed to the launcher bridge and found two legacy awaits on the newly synchronous upstream offline-account constructor. Both callers are updated to the donor API; Microsoft async flow remains unchanged. Final compile/tests still require a fresh run. Purple Nova branding is now applied via fixed color-only substitutions; donor geometry/layout/style properties remain otherwise unchanged. Local UI89tests/build and migration8/fork2 rechecked successfully.
