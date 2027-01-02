> **Current Donut/branding batch:** [implementation, validation and remaining gaps](../migration/DONUT-INTEGRATION.md). Current priority: 26.2 + 26.3; 26.4.1 deferred. Earlier all-three-target requirements below are historical; no new package or gameplay acceptance is implied.

> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](../migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

# Unknown Nova — LiquidLauncher0.8.0 fork

## Actual source base and unchanged design

The updated user upload `LiquidLauncher-main.zip` from main944f00f contains UI0.8.0. The prior adapted UI was removed, not used as the new base. Production follows the actual donor entrypoint:

`App → Window → WindowFrame → LoginScreen / MainScreen → MainHeader + ContentWrapper → LaunchArea / Instances + NewsArea`

Original settings tabs, client/build/mod views, news components, native-window frame, fonts, transitions and component CSS/layout remain. **No bespoke Nova home, sidebar, replacement news-card grid or hidden NovaWorkspace.** Source tests compare every donor component's CSS against the archive (allowing only the documented fixed Nova purple color substitutions and trailing whitespace). `LIQUIDLAUNCHER-FORK.json` records original/adapted hashes. Existing N/star logo retained. The donor blue accent/hover/disabled colors are replaced with purple (including alpha-preserving banner/selection tints), without changing component geometry, typography or layout.

## Necessary service/safety adaptations, not a UI redesign

- Donor service imports route to `src/nova/bridge.js` through explicit local wrappers. No command falls through to LiquidBounce IPC/API.
- Nova status, account summaries, OS-keyring boundary, cancellable Microsoft device-code login, offline profile, installed/release metadata, verified native launch, real running PID, terminate, local log and RAM/Java-path settings use Nova native commands.
- Both original Microsoft sign-in choices use the actual cancellable Nova device-code service. No fake webview login or token serialization.
- Keep local avatars; no foreign avatar lookup. No invented news, release dates or donor download counts.
- Changelog is text, not remote HTML. External log-upload control remains in the donor layout but is disabled and its network implementation is removed.
- Component listener/timer cleanup and bounded log buffers; Svelte5 mounting compatibility. These fixes do not change layout/CSS.
- Native window geometry/decorations/transparency are the new donor values. Retain Nova identity, hardened CSP, updater trust policy and restricted capabilities.
- New native upstream files were copied or merged, with manual resolutions documented in `UPSTREAM-080-IMPORT.json`. Retain prior offline guards, Cocoa first-thread requirement, pinned Java/integrity checks and secure Nova services. Revisiona210bc5 passed native workspace compilation/unit tests on Windows/macOS/Linux in run52857869659; real account/game/package acceptance remains pending.

## Explicitly unfinished

This is an integration phase, **not complete feature parity**. Marketplace/premium services are not Nova services. Secure custom-mod/pack management, historical build/manual-loader selection, arbitrary directory/JVM/window overrides and remaining donor preferences are not yet fully bound. Unsupported actions fail explicitly or are disabled; they do not claim successful installation, saving or migration. Original secure native mod/pack services and former UI regression scenarios remain preserved for the next integration step, not hidden in another old UI tab.

Some donor-only preferences (language/first-run acknowledgement) are session-only; native supported settings still use the Nova settings file. No real Microsoft-account, game, physical-layout, packaging or Smart-App-Control acceptance is derived from JS doubles/source tests. Native compilation/unit evidence is recorded separately in `../migration/VALIDATION.md`. Historical Beta unchanged; new publication and signing blocked during migration.
