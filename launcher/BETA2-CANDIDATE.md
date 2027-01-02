# 0.3.0-beta.2 production candidates: installed empty-state UI

## Completed internal candidate validation — attempt19

**[Run53282498330](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53282498330): 9/9jobsSUCCESS**, exact producer/harness source
`18cafd11f6496f9e09a1bac8f8fda73701ccc3d1`, internal version0.3.0-beta.2.
[Complete machine evidence](../migration/LAUNCHER-BETA2-CANDIDATE.json) binds every
producer/container/installation and the actual installed Linux runtime to that source.
Later docs-only commits do not replace the package source.

- Actual release-mode LinuxDEB/AppImage, WindowsNSIS and AppleSiliconDMG built after
  frontend/native regressions; exact predicted executable payload checks passed.
- Fresh independent same-run download/hash check passed for all4containers. All3OS
  production install/remove consumers passed (their original install-only scope).
- Installed Linux DEB runtime **job165016366176SUCCESS**, including the final reviewed
  tracked-input gate. Four distinct normal-exit processes,32full screenshot checkpoints,
  completed empty explanation/retry/blocked launch, native profile/RAM persistence and
  new-process restoration for both26.2/26.3, world preservation and package removal.

| Target | CreatePID | RestartPID | Offline profile | Restored RAM |
|---|---:|---:|---|---:|
|26.2|4654|5090|NovaPilotA|4352MiB|
|26.3|5370|5780|NovaPilotB|5376MiB|

The complete **8381byte/7chunk** runtime report was reconstructed and SHA256-checked locally:
`d2f0de91ade3b33da99389826f20ed9cc552e23f82bfb63171fe114d9c16240d`.
DEB SHA256: `b02103765574efc5291c0246e9a13a98f75b5d085c22729bc48e13c990bdea30`.
Installed executable20855712bytes SHA256:
`0fe4e260db9bd73ab98d4579a542e95946418929099cdd558b5af8ae6ad54ae9`.
Runtime artifact **18460264206**, `launcher-current-linux-production-ui-runtime-NOT-A-RELEASE`,
retains actual screenshots/OCR/process logs/full proof. Actual screenshot bytes were not
locally downloaded/viewed/rehashed; their hashes are in the reconstructed hosted report.
The final clean-input notice exceeded the step's retained annotation budget, but the
unconditional final checker completed successfully in the set-euo-pipefail step; this is
recorded as job/step completion evidence, not a reconstructed final notice.

Fresh local **594PASS=268tools+161migration+62policy+103UI**, frontend buildPASS/audit0.
Cargo is not installed locally; native compilation/regressions were hosted.
Earlier failed experiments/capacity cancellations below stay failed, including attempt18's
completed harness followed by postcheck failure. No public release/tag/asset mutation,
latest/updater promotion or stable/game/provider/physical/signature acceptance.

---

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

## Subsequent OCR experiments (not accepted runtime)

The [interim record](../migration/LAUNCHER-BETA2-CANDIDATE-INTERIM.json) retains
attempt14/53273529763 (same-pass ambiguity regression correctly failed),
attempt15/53273575558 (normalized inversion still missed purple labels), and
attempt16/53274084749 (all8 package/transport/install jobs passed; thresholded native
raster detected empty title/retry, but not the dim disabled launch label). None of those
runs is counted as completed runtime acceptance. The same-pass ambiguity regression is
retained; only independent OCR passes of co-located glyphs can deduplicate.

The current candidate additionally OCRs a bounded **270x70+50+545** lower-left crop of
the same captured 1000x670 window, normalizing the disabled action's 0.6-opacity glyphs,
then thresholding60%, inverting and reading with Tesseract page-segmentation6. Crop-local
coordinates are validated and offset back into the owning window. Exact action labels
and normal X11 input remain required; there is no blind launch click or text synthesis.
Original full screenshots/checkpoints/hashes are retained. On failure only, a bounded
CI-owned control-region thumbnail may be emitted in indexed/digest-bound notices for
visual diagnosis when blob downloads are unavailable; no environment/provider store is
included. This does not change application behavior or OS controls.

A full32checkpoint fixture caught that repeating global OCR-mode strings per screenshot
could overflow the existing eight-notice proof budget. The final candidate reports
those modes **once** at report level; every screenshot hash and checkpoint stays intact.
The original eight1800-character chunk limit is unchanged and tested with32checkpoints.
Local validation: **593PASS=267tools+161migration+62policy+103frontend**, frontend
production buildPASS/npm audit0 (frontend unchanged since its earlier validation).
Local Cargo/native execution is unavailable; hosted native/package checks are separate.

- Attempt17/a28ff0c [53277032437](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53277032437): bounded crop, before removal of repeated OCR-mode metadata. Windows/Linux package checks passed; GitHub never acquired the macos-15ARM64 runner, cancelled it, and skipped dependent consumers. No runtime acceptance.
- **Attempt18/5bf4329 [53277106487](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53277106487)**: complete proof-budget correction; historical pending state, superseded by the completed attempt19 above. The attempt18 enclosing job ultimately failed as documented below.

## Attempt18: actual four-phase harness completed, enclosing job failed postcheck

Source5bf4329/[53277106487](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53277106487),
job165006123019: the actual installed same-run production DEB **completed** all four
26.2/26.3 create/restart phases,32screenshot checkpoints, visible empty/retry/blocked-launch,
profile/RAM persistence, exact binary checks, world preservation and package removal.
The complete7chunk8381byte report was reconstructed and SHA256-verified locally:
`8705b485640466517f5bbdf94c3c10e0a7934974a71ead5c7debd3d05714b190`.
[Full bound report, producer/transport proof and failure boundary](../migration/LAUNCHER-BETA2-CANDIDATE-ATTEMPT18.json).
Actual screenshot bytes were not downloaded or locally visually inspected/rehashed.

**The enclosing job is still FAILED, not accepted**: after the harness completed, its
final tracked-input checkpoint used `candidate-production-runtime`, which had not been
added to the checker's fixed reviewed PHASES. argparse exited2. The fix adds precisely
that reviewed phase without skipping/weakening tracked-status/lock checks, plus a
regression asserting all literal workflow checkpoint names are in the fixed choices.
A fresh full pipeline is required; prior failure is not relabelled successful.
