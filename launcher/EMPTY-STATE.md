# Launcher: completed offline/no-client check is not loading

> **Subsequent installed candidate validation:** [Internal0.3.0-beta.2](BETA2-CANDIDATE.md), source18cafd1/run53282498330 **all9jobsPASS**, now verifies this empty-state/retry/blocked-launch fix in the actual installed Linux release executable with four normal26.2/26.3create/restart processes and32screenshot checkpoints. This later proof is separate from the source-only checks below and does not change public beta.1 packages or establish game/provider/physical/signature/stable acceptance.

## Corrected source behavior

A fresh offline profile can have **no managed client installed** for its selected
Minecraft target. The Nova bridge correctly returns `null` from `request_build` in
that case, without catalog network access, but the retained MainScreen previously
used the same `Loading...` fallback for both pending work and that completed result.
The installed public Linux runtime check exposed this UX defect.

The source now distinguishes a pending check from a completed empty result:

- Pending: `aria-busy=true`, loading text, launch disabled; no stale version selector.
- Empty: **No client available / Kein Client verfügbar**, a bundled English/German
  explanation that offline play requires a verified client installed for the selected
  Minecraft target, and the donor-styled **Try again / Erneut versuchen** button.
  Launch remains disabled. No phantom release version, date or `undefined` labels.
- Retry: check availability again through the existing bridge. Do not install a client,
  change offline mode, query the network in offline mode, change account selection or
  write unchanged settings. An installation that becomes available is recognized.
- Installed: retain the actual manifest's client/Minecraft versions and normal launch
  eligibility. No invented release date or fallback from 26.3 to a 26.2 installation.
- Failure: status, changelog and initial mod-loading failures go to the existing error
  screen, not a false empty-state success or an unhandled endless loader.
- Ordering: obsolete build results/errors cannot overwrite a newer check or clear its
  loading flag. Invalidate older custom-mod reads when a new build check begins.
  Both launch entry points guard pending/absent builds.

The original App/MainHeader/ContentWrapper/LaunchArea/NewsArea/Settings composition,
upstream styles, fonts, logos and licenses remain in place. Retry reuses the donor
`ButtonLaunchArea`, without a custom CSS replacement. Only five adapted source/catalog
hashes are updated in `LIQUIDLAUNCHER-FORK.json`, with their prior adapted hashes and
an explicit correction record; original upstream archive paths/digests are unchanged.
No checksum or source-provenance tests are removed or bypassed.

## Validation

`ui/tests/build-availability.test.js` compiles and mounts the actual App and Nova bridge
in jsdom with explicit IPC fixtures. Nine rendered scenarios (ten Node-reported tests,
including their parent) cover:

1. Pending → empty, English 26.2, live-region explanation, no phantom metadata and
   no network/settings/install/account/game mutation, including a repeated check.
2. German 26.3 empty state, no target fallback.
3. Installed 26.2 offline manifest.
4. Installed 26.3 offline manifest.
5. Pending retry → newly available installation, no UI restart required.
6. Failed status read → actual error screen.
7. Failed changelog → actual error screen.
8. Older failed request cannot clear the newer pending state.
9. Older installed result cannot revive a client after a newer empty result.

Local regressions: **580 PASS** =161 migration +254 launcher tools +62 workflow policy
+103 frontend tests. Frontend production build PASS. These are source/DOM tests with
mocked IPC, **not** a native desktop or installed-new-package acceptance claim.

## Hosted source CI

Source `737dd001bf8563acb22d86f25da753de2c1e74c6`:

- [Launcher run53200463380](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53200463380) **all five jobs SUCCESS**: real frontend tests/build/audit (`164746240153`) and locked native workspace builds/tests with the new frontend on Linux (`164746343513`), macOS (`164746343519`) and Windows (`164746343536`), plus impact selection. These are not installed-production UI tests.
- [Foundation run53200463357](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53200463357) **all three jobs SUCCESS**: provenance/source/tooling (`164746230385`), original Spectre baseline (`164746398604`) and impact selection.
- [Machine evidence](../migration/LAUNCHER-EMPTY-STATE.json) records exact source hashes, jobs, local checks and limitations. npm audit: **0 vulnerabilities**.

The first local provenance run correctly rejected unrecorded adaptations; a new retry CSS
block also failed the strict upstream-style comparison. The fix records only the exact
five adapted hashes and reuses the existing donor button, leaving the strict checks intact.

## Published release distinction

This is a new **source fix**, not a silent edit of `launcher-v0.3.0-beta.1`. The public
DEB/NSIS/DMG, source companions and tags stay unchanged. Therefore an already downloaded
0.3.0-beta.1 package does **not** acquire this correction. A later package built from this
source must be tested separately before any new release/promotion.

The [earlier installed production Linux proof](PRODUCTION-RUNTIME.md) remains accurate:
its binary source was `958aab1`, and it verified profile/settings restart, not this new
empty-state UI. Existing game/real-provider/Windows/macOS-runtime/physical-hardware/
signature/stable 1.0 gates remain separate and unaccepted by this change.
