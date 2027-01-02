# 0.3.0-beta.2 production candidates: installed empty-state UI

This is an **internal unsigned candidate**, not a new GitHub release or stable1.0.
The old public `launcher-v0.3.0-beta.1` binaries/tags/source companions remain unchanged.
The candidate includes the [offline empty-state source fix](EMPTY-STATE.md).

## Fresh candidate chain

- Candidate version **0.3.0-beta.2** is synchronized across the Cargo workspace/lock,
  Tauri configuration and npm package/lock. This avoids reusing the public beta.1 label
  for changed application bytes. No dependency versions were changed.
- The existing `launcher-candidate.yml` producer builds actual release-mode DEB/AppImage,
  NSIS and Apple Silicon DMG packages, after frontend/native tests. The updater remains
  disabled; unsigned packages are not promoted. Existing strict binary format,
  Tauri bundle-marker forward prediction, private plugin and path-inventory gates stay.
- A separate fresh runner independently downloads and rehashes all three same-run
  platform artifacts/four containers, validating exact source/version and complete
  producer-report agreement.
- Existing three-OS consumers repeat actual DEB/NSIS install/remove and readonly DMG
  app-copy/remove. Their original install-only scope remains distinct from execution.
- A **new separate Linux consumer** downloads those same-run artifacts and the independent
  transport report again. It rehashes/reconciles everything before touching the package
  manager. It does not fetch the historical public beta.1 DEB or trust an unbound boolean.

## Installed Linux candidate execution

The consumer uses `candidate-runtime-smoke.py` and the ordinary installed
`/usr/bin/unknown-nova-launcher` release executable. It shares only the ordinary desktop,
fixture and UI-driving helpers with the [pinned published-beta.1 runtime test](PRODUCTION-RUNTIME.md).
That published test keeps its original source/package/asset pins and default entrypoint.
The candidate has a separate entrypoint and exact same-run source/transport context;
there is no new application/production debug hook or alternate binary path.

The actual launcher/session runs **nonroot, loopback-only/no external route**, in Xvfb
with ordinary D-Bus and a window manager. WebKit's sandbox remains enabled. The session
rechecks the candidate source, synchronized version, all downloaded containers and the
transport report before running the UI. No credential/token import, real provider,
root app, DOM/script injection or OS-policy/security-control bypass.

For each target, 26.2 and 26.3:

1. Type an offline profile through the actual rendered login UI and require native
   persisted profile selection plus its displayed name.
2. OCR the real owning window's **No client available**, offline-installation explanation,
   **Try again** and launch action. Reject residual Loading..., undefined labels or a
   first-run launch dialog. Click Try again and require the completed empty state again.
3. Click the launch action and require the empty state to remain, without a launch
   dialog. This is a real input/visible-result check; the complementary DOM tests verify
   the actual disabled property. It is not an installed-game-start acceptance claim.
4. Through ordinary Settings, change RAM, close normally with exit0, then start a new
   process. Require the restored offline profile, the same completed empty/retry/blocked
   state and RAM value, and another normal close. Four distinct launcher processes total.
5. Require the exact installed DEB payload before and after each process; validate exact
   allowed profile/settings writes, target isolation, empty operation locks and both
   existing-world sentinel bytes. Reject symlinks, special entries and unexpected files.

Finally recheck downloaded bytes, remove the actual package and require all installed
package files gone while user-data fixtures remain intact. Delete only successfully
verified CI-owned fixtures. On failure, still attempt package removal but retain unknown
or changed user data and never emit a completed runtime acceptance report.

Screenshots, OCR text/coordinates, process logs, input reports and a full source-bound
runtime proof are retained as an artifact. Bounded indexed/digest-bound check annotations
allow reconstructing the complete JSON without direct blob-host access.

## Limits

A pass of this check is **installed Linux production candidate UI/empty-state/offline
profile/settings restart**, not actual game execution. No managed game distribution or
Microsoft credential is seeded. Windows/macOS production runtime, real account refresh/
vault/provider/proxy/browser behavior, physical GPU/input, complete module/generation
parity, trusted signing/notarization/Smart App Control/Gatekeeper and stable1.0 remain open.
AppImage is still inspection/portable-placement only, not executed or source/license
complete for publication. No new public release or latest/updater promotion is made here.

## Preliminary hosted capacity failure (not acceptance)

Attempt12/sourcefafa400/[run53268610019](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53268610019): frontend and fresh Windows/Linux production package checks passed, but GitHub never acquired the macos-latest ARM64 runner. macOS was cancelled; all dependent download/install/runtime consumers were skipped. [Exact failed attempt](../migration/LAUNCHER-BETA2-CANDIDATE-ATTEMPT12.json). This is not an accepted beta.2 runtime result.

The integration rejected manual Actions rerun operations (403 for the job endpoint); no
permission expansion or credential workaround was attempted. The regular source workflow
now pins **macos-15 ARM64** for both package producer and app-copy/removal consumer,
retaining the aarch64-apple-darwin output and every gate. This documented ARM64 label is
listed by [GitHub runner-images](https://github.com/actions/runner-images#available-images),
not an Intel substitute or self-hosted machine. A new source must build a fresh complete
artifact set; previous-source Windows/Linux successes are not adopted into it.

## Actual installed UI attempt13: strict checkpoint failed

[53271353002](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53271353002), source857fe9f: **8/9jobs passed** including all three package producers, independent transport rehash and three install/remove consumers. macOS15 ARM64 was acquired and completed successfully. The separate actual installed Linux UI consumer failed at its first empty-state checkpoint: OCR read the full explanation and New instance, but did not detect No client available/Try again/Launch Unknown Nova. [Exact proof/error inventory](../migration/LAUNCHER-BETA2-CANDIDATE-ATTEMPT13.json). No completed runtime acceptance report.

The runtime screenshots remain in artifact18456070478, but direct local blob download
returned EOF; they have not been visually inspected or locally rehashed. A temporary
local Chromium rendering of the real compiled App with explicit IPC fixtures at1000x670
placed all three missing labels in bounds. That is a diagnostic fixture only, not proof
of the native WebKit window or an accepted installed result. The precise cause remains
unconfirmed. Do not infer invisible controls solely from a missing OCR word.

Candidate-only OCR now additionally reads a grayscale/60%-threshold/inverted copy of the
**same screenshot** to handle white glyphs over the donor purple backgrounds. Original
screenshot hashes, exact labels, confidence threshold35, owning-window coordinate
bounds, real input and full empty-state/retry/blocked-launch checks are retained.
Co-located duplicate glyph detections are one action; spatially distinct duplicate
labels remain ambiguous and fail. Original published test defaults stay single-pass;
no application styles/layout, production instrumentation or historical pins changed.
A new complete same-source package set and actual runtime result are required.

A further temporary local Chromium1000x670/real-App fixture reproduced the OCR failure
on both the original raster and a merely normalized inverted raster, despite all
controls being visibly present. Reading a grayscale **60%-threshold/inverted** copy of
that exact fixture screenshot recognized all three labels exactly, including disabled
launch. This local Tesseract-WASM diagnostic is not native/WebKit/package acceptance.
The candidate uses that thresholded second raster pass (not invented text, substitution
or lower confidence). Its hosted installed result is still required.
