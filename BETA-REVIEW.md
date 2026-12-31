> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

# Beta preparation review — 0.2.0-beta.1

This is a bounded bug/release-readiness review, **not a guarantee of no bugs**.
The current procedure and installation limits are in [BETA-RELEASE.md](BETA-RELEASE.md).
Public beta authorization does not waive tests or certify stable-release readiness.

## Verified publication result (current)

[Run52803497820](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52803497820) **SUCCESS**, source
`a8e2e30a3300fbe493f9bfacdf60959e1a0e920b`. All required client source/core/build,
distribution/runtime/world and launcher native three-OS acceptance passed. Both
client package jobs and all four production installer targets passed, including
ARM64 actual-DMG verification. Publish job163471301643 succeeded: every draft
asset's exact local/remote size and SHA-256 matched before promotion. The separate
UI-only launcher job was skipped, not fresh evidence; native jobs executed UI
checks. No mounted/failed temporary image or old release artifact was reused.

- [Client — Minecraft 26.2](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/client-v0.2.0-beta.1.mc26.2)
- [Client — Minecraft 26.3](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/client-v0.2.0-beta.1.mc26.3)
- [Launcher — Windows/Linux x86_64 and macOS Intel/ARM64](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/launcher-v0.2.0-beta.1)

Independently queried all three public release records after CI: drafts=false,
prereleases=true, direct source tags/CI attribution match,44 uploaded assets in
total (15+15+14), all nonempty and carrying GitHub SHA-256 digests. GitHub's stable
latest designation was not changed. Complete module parity, physical/GPU/account
acceptance, native ARM runtime and signing remain explicitly unclaimed. Earlier
pending/failed investigation sections below are historical; release-embedded
preparation documents are not rewritten or repackaged after publication.

## Historical preparation and investigation record

## Review scope

- Reviewed the reset publication blockers, current client/launcher workflows,
  target catalogs, JAR verifier, distribution builder, installer staging,
  publication metadata checks, version manifests/locks and user documentation.
- All **61 pre-existing first-party tracked Markdown files** now have current
  beta navigation and an explicit distinction between recorded historical
  revisions and current release claims. Primary README/status/progress/Plan and
  launcher release/validation pages have substantive current scope updates.
- Checked local Markdown link destinations: **zero broken destinations** in the
  61-file review. Third-party Markdown under `upstream/` was not rewritten.
- Kept historic accepted/failed/skipped job evidence and incomplete-parity flags.
  Verifier integrity pins now identify its current version-aware implementation;
  old CI job/commit identifiers still refer to their immutable historical bytes.

## Findings and fixes

| Finding | Correction / regression coverage |
| --- | --- |
| Client artifacts still used `0.2.0-port.9`, regardless of current feature scope | One beta config consumed by Gradle and verifier; synchronized Cargo/Tauri/npm and lock metadata; preflight rejects mismatch |
| Verifier diagnostic incorrectly reported 37 modules | Corrected to 54; no change to exact 54-ID package metadata enforcement |
| Old preview publication remains intentionally blocked | Separate explicitly dispatched beta authorization; stable workflows stay blocked; no ordinary code/docs push-triggered publication |
| A naïve two-target release would collide on fixed asset names | Separate `.mc26.2` / `.mc26.3` client release tags/manifests, target/version/URL and byte checks |
| Existing preview remote check only establishes digest presence/shape | Beta additionally requires exact local/remote asset inventory, sizes and SHA-256 values; wrong bytes/extra assets/states rejected |
| Packaging runners could be mislabeled by assumed architecture | Actual OS/CPU validation before native packaging; all four advertised jobs required |
| Risk of test artifacts, dirty sources or stale output being released | Exact production entrypoint/mixin/class boundary, embedded beta version, source SHA markers, clean checkout, same-run accepted artifact inputs and no-clobber staging |
| Risk of an auth/network failure being mistaken for absent release | Successful paginated release and matching-tag API reads required; failures propagate |
| Sandbox gh lacks the newer `--slurp` option | Explicit bounded API pagination; malformed/error responses fail closed; regression fixture covers page two and bound exhaustion |
| Historical MD “current” headings implied stale counts/publication state | Explicit current guide across first-party docs; preserved historical evidence and upstream reference hashes |

## Local combined checks

After implementing the release path as a complete batch:

- **266 client source contracts PASS.**
- **157 launcher Python tests PASS.**
- **80 CI-selection/workflow/beta regression tests PASS**, including exact target
  identity, synchronized versions, API failure/no-clobber behavior, current-commit
  gates, production-only packaging, stable-channel blocking, tampered manifests/
  assets, remote byte mismatch, native architecture and dirty-source rejection.
- **153 UI Node tests PASS**, UI production build PASS, npm audit **0 findings**.
- `git diff --check` PASS; no local Java/Rust toolchain available for native/game
  claims. Python YAML parser installed only in temporary tooling, not a dependency
  of shipped software. These local tests do not prove public publication.

## Required hosted release checks (not yet accepted by this document)

The beta workflow must pass its full current-commit client/JVM/native/world/
distribution acceptance, existing three-OS launcher acceptance, four production
installer builds, both target descriptor packages, complete source/checksums and
remote draft verification. Publication uses prerelease flags and never stable
“latest”. No failed/cancelled/skipped gate is counted as release success.

No production behavior bug fix is inferred from release test success. Outstanding
real-account, physical input, hardware GPU/pixel, macOS game, external-server,
full-module migration and owner signing acceptance remain documented limitations.
GitHub's three-release publication is not atomic; partial publication after a
later API failure must be reported honestly and cannot be silently overwritten.

## Execution status

Read-only preflight against GitHub passed: synchronized `0.2.0-beta.1` version,
clean committed source and no conflicting beta releases/tags. Dispatching the
beta workflow through the Arena GitHub connection returned **HTTP403: Resource
not accessible by integration**. No beta was published and no gate was bypassed.
The owner must reconnect GitHub with workflow-dispatch permission, or manually
run **Publish verified Nova beta** on `arena/3456389a-unknown-nova` with
`publish=true`. The initial automatic push client/launcher runs52742092034 and
52742092125 were still in progress at this status update; they are not release
publication evidence. Follow-up policy-only run52742209001 passed its impact/
workflow tests with product jobs skipped, not newly accepted.


## Explicit push-request alternative

Repeated workflow-dispatch attempts still returned HTTP403. The user asked to
try another method; an explicit version-bound release-request commit now uses
GitHub's supported push event on this fixed working branch. Publication still
requires all existing gates, a strict request/schema/version/branch check at both
preflight and publish, and the same isolated write-permission job. No token,
repository permission or stable-release gate was changed. Routine code/docs
pushes do not match the request-only trigger. New authorization regression
checks cover false/nonboolean confirmation, wrong schema/version/branch/event,
invalid request ID, unrelated refs and default-off manual dispatch. The push
alternative is not publication success; its actual run must finish first.


## First push request outcome and capacity retry

Run52743197580@52aee76 did **not publish**. Every executed client acceptance,
both target descriptor packages, three-OS launcher acceptance and Linux/Windows/
Intel-macOS production packages passed. ARM-macOS package job163241425525 was
cancelled before any step ran: GitHub reported no hosted runner could acquire
the job after multiple attempts and ARM capacity constraints. Publish was skipped,
not a success. The separate UI-only launcher job was intentionally skipped because
its native matrix already exercises the UI; no required suite was dropped.

The CLI could not rerun the unacquired job/run. The explicit request ID was
renewed and ARM packaging pinned to GitHub's documented `macos-15` ARM64 image,
rather than capacity-constrained `macos-latest` (macOS26). Runtime CPU validation
and all four package/acceptance/remote verification gates are unchanged. The
retry must pass independently; previous passing jobs are not relabeled as its
fresh evidence. Runner label source: actions/runner-images README on GitHub.


## ARM capacity second retry and explicit cross-build

Run52746218903@a0ba9c7 also failed closed: ARM package job163251649569 was
cancelled without executing a step, with the same hosted ARM capacity annotation.
All executed product suites/packages passed; no beta was published. The ARM
package is now explicitly cross-built on Intel macOS with Rust/Tauri target
`aarch64-apple-darwin`, rather than requiring a second ARM runner. The separate
native macOS acceptance matrix is retained, not skipped or reclassified.

Host/target validation permits ONLY that explicit cross-build combination.
Before upload, the staged DMG is mounted read-only in a fresh owned mountpoint;
its executable must be thin ARM64 Mach-O and match the independently checked
built application's executable hash. Detach runs even on mismatch. Required
`ARM64-VERIFICATION.json` binds the source commit, exact DMG hash and executable
hash, and is rechecked during assembly/publication. These are packaging checks,
not a claim that the production DMG ran on physical Apple Silicon. Offline tests
reject Intel/fat/non-executable headers, wrong cross-target/host, changed DMG or
source proof and mismatched contained binaries. Synthetic fixtures are not real
binaries/mounted-image acceptance; the CI job must execute the real check.


## Proven compatibility-mirror drift and bounded correction

Run52749470648@2dad609 passed the full executed client/three-OS launcher suites
and Linux/Windows/Intel production packages. The ARM cross-build itself passed,
but staging rejected tracked-source drift; nothing was published. The targeted
non-compiler diagnostic52753244563@c1348d1/job163275213591 identified exactly
`launcher/ui/yarn.lock`: its Linux optional dependency entries were regenerated
for Darwin-x64 during npm/CLI preparation. This was not a code/Cargo/npm-lock
change. The diagnostic is not compilation, game or release acceptance.

The npm-based production path now explicitly restores ONLY this unused
Flatpak/Bun Yarn compatibility export from HEAD after building. If any other
tracked file changed, including package-lock.json, Cargo.lock, source or version
config, it fails without restoring anything. Original/generated export hashes
are logged; the strict clean-source guard remains. The source archive retains
the committed compatibility export; npm continues to consume package-lock.json.
All platforms execute the same post-build source guard before staging. Regression
tests prove real locks/code changes reject without modifying the mirror.


## Windows checkout-filter regression

Run52754689355@0ea752f exposed a Windows-specific restoration bug: replacing the
compatibility mirror with raw Git blob LF bytes under `core.autocrlf=true` leaves
`git status` dirty even when normalized content matches. This was reproduced
locally in a fresh disposable Git repository, not inferred from a green job.
Restoration now uses `git cat-file --filters HEAD:launcher/ui/yarn.lock`, the
normal checkout-filter representation (CRLF where required). The strict clean-
source guard is unchanged. A real-Git offline regression test requires exact
restored CRLF bytes, clean status and empty HEAD diff. Actual npm/Cargo/source
changes still reject; no blanket reset or guard relaxation.


The reusable launcher matrix now accepts an explicit macOS image (default remains
macos-latest for ordinary/manual callers). Beta selects macos-15-intel for the
same complete native macOS test suite. Linux and Windows plus every existing
macOS test remain required, and all four production output targets remain
required. This avoids another scarce ARM runner for an otherwise architecture-
independent three-OS suite; no fresh native ARM execution is claimed. ARM
production output still requires the cross-target/compiler and read-only DMG
architecture/content checks. Prior ARM-native debug evidence remains historical.


The ARM package from52754689355 compiled successfully and passed the clean-source
guard, then exposed another staging assumption: DMG-only bundling did not leave
the intermediate `.app` directory where expected. Verification now compares the
retained independent Cargo ARM64 executable with the executable inside the
actual read-only mounted DMG. No check depends on a disposable intermediate
`.app`; thin ARM64, exact byte hash, DMG hash and source binding remain required.
The mounted-image regression fixture deliberately has no intermediate app tree.
That run also cancelled native ARM macOS acceptance for runner capacity, now
addressed by the explicitly documented full Intel-macOS suite in the next scope.


Production installer packaging is now sequenced after the full native launcher
acceptance call. This prevents a third macOS job waiting behind two long-running
Mac package builds until GitHub cancels its hosted-runner allocation. The
complete native three-OS suite must succeed first, then both Mac production
packages can use the available hosted slots. All product/packaging/source/remote
gates remain; no cancelled queue allocation counts as success. Ordinary pushes
still use affected-path selection; explicit beta requests use the release gates.

## Historical publication request (failed; superseded below)

Latest code/request commit: `4be4afe115b274c0a4dd9d9d5d5a1a35b47ad048`.
Latest gated beta run: https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52759166039
At this status update it is pending behind52757453470; that older run already
failed the now-corrected intermediate-app staging assumption. Its Windows source
restoration/staging passed after the checkout-filter fix. The source-only request
52758373254 was cancelled by GitHub's normal single-pending-run concurrency
replacement, not accepted or published. No beta has been published.

The latest request includes final-DMG versus retained-Cargo-executable ARM64
verification, checkout-filter-aware compatibility-export restoration, the full
Intel-macOS native suite and serialization of packaging after native acceptance.
Local CI/workflow/beta contracts:80 PASS. The first-party Markdown link review
now covers64 files (61 existing plus the three beta documents), with0 broken
local destinations. All product/publication gates still have to finish for this
exact request. GitHub publication, if successful, is automatic after those gates;
a green preflight, diagnostic or earlier run is not a substitute.

## Targeted ARM staging investigation after run52759166039

Run52759166039@4be4afe passed the complete client/native three-OS acceptance,
client distributions and Linux/Windows/Intel production packages. ARM production
compilation passed but staging failed; publication was skipped. The full-log
endpoint is unavailable from this workspace (EOF), and the original annotations
did not include the subprocess traceback, so the cause is not yet established.

The diagnostic workflow now builds/stages ONLY the ARM package, preserves the
original exit status, emits bounded subprocess/traceback annotations, and saves
short-lived diagnostic artifacts even on failure. It has read-only repository
permissions and cannot publish; no release request is renewed until the failure
is isolated. The main beta helper also emits bounded failure annotations for
future runs. Local80 CI/workflow/beta contracts still pass; this does not replace
a successful real ARM staging check or any publication gate.

## GPL-licensed ARM DMG mount fix (hosted verification pending)

Source review found that the established macOS package smoke test supplies
`Y\n` to `hdiutil attach` for the GPL license embedded in our DMG, while the
beta ARM verifier did not. The beta verifier now supplies the same input in text
mode and bounds attachment/detachment to 120 seconds. Read-only mounting,
architecture inspection, retained-executable comparison and exact source/DMG
binding remain mandatory. The targeted diagnostic is being repeated with this
fix before renewing the full release request; its result is not yet known.

The combined offline CI/workflow/beta suite now passes 81 tests. Its new complete
assembly fixture covers both target clients, all platform installer inventories,
Git source archives, ARM proof propagation, final-byte tampering and unexpected
artifact rejection. Fixture installers are not real installers; these tests do
not replace hosted packaging, native acceptance or publication verification.


The first targeted diagnostic (52780360883) stopped before compilation: its
platform preflight ran after npm had regenerated the already-known unused Yarn
export, so the strict clean-source guard rejected it. This was a diagnostic
ordering defect, not new product evidence. The diagnostic now performs the
clean-source/platform preflight before dependency installation, matching the
production workflow; post-build restoration/guard remains unchanged. No source
guard has been relaxed and no skipped build counts as success.


Corrected diagnostic52781876433 passed platform/dependency preparation and
compiled the release ARM64 executable, but Tauri's DMG creation failed while
ejecting its own temporary disk (`hdiutil: Resource busy`). Staging and the fixed
verifier did not execute. A targeted repeat now also records bounded `hdiutil
info` disk state; no failed temporary image is staged or accepted and no full
release request has yet been renewed. Diagnostic ordering is regression-tested.


## Verified ARM fix and renewed full publication request

Targeted diagnostic [52785786905](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52785786905)
at `6395782c530ac83f6f43506b525e653903613161` **succeeded**. Job163386023025
passed real ARM64 production compilation and DMG creation, source/actual-lock
guards, exact staging and the GPL-accepting read-only mounted-image verification.
The actual staged executable matched the retained thin ARM64 Cargo executable;
the source/DMG-bound architecture proof was produced. No native ARM runtime or
complete release acceptance is inferred from this targeted diagnostic.

The release request is now renewed for the corrected source. All full client
and native three-OS launcher acceptance, both client distributions, all four
production installer targets, exact assembly/source/checksum validation and
remote draft verification remain required on this request's exact commit.
Publication is automatic only after those gates; it has not happened at this
update. Local CI/workflow/beta contracts:81 PASS; first-party Markdown:64 files,
0 broken relative file links. The earlier temporary-disk-busy bundler failure
was absent on the successful targeted repeat; no failed image was reused.


## Full request52789616903 and private DMG eject-busy recovery

Request52789616903@9950cbe passed all required client/native three-OS acceptance,
both client packages and Windows/Linux/Intel-macOS production packages. ARM64
compiled but the Tauri temporary DMG eject again failed with `Resource busy`;
publication was skipped. This is distinct from the now-hosted-verified license
mount fix. No beta has been published and no skipped job is accepted as success.

The production command wrapper now permits at most two **bundle-only** retries
for this exact macOS CI / locked unsigned release DMG / Tauri eject-busy error.
It never retries compilation or unrelated failures. Before retrying, disk
inventory is parsed as a plist and cleanup may detach only a regular,
non-symlink `rw.<pid>.Unknown Nova Launcher_*.dmg` inside the current target's
`release/bundle/macos` directory, with an unambiguous whole-disk device. System
images, final images and other directories are excluded; unsafe inventory or
cleanup failure aborts. No mounted or failed temporary image can be staged as a
release. All source, actual-DMG, architecture and remote publication gates remain.
The targeted real ARM diagnostic must pass with this wrapper before another full
publication request. Offline tests cover retry eligibility/bounds, no compiler
retry, unrelated errors, final failure propagation and strictly owned cleanup.


Targeted production diagnostic [52799571368](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52799571368)
at `7ac995157dac14b5b067be442fce1146b3eddbaf` passed real ARM64 release build,
source guard, exact staging and mounted-DMG executable verification with the
new production wrapper. No retry was needed in that successful diagnostic;
retry/cleanup branches have offline regression coverage, not an asserted hosted
failure-injection result. Local suites:81 policy/workflow/beta tests and162
launcher-tool tests PASS. A new full gated publication request now includes the
wrapper; no prior job is substituted for this request's acceptance or packages.
