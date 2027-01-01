# Installed public Linux launcher: offline profile/settings restart

> **Later source fix:** The empty offline launch pane described below is now [corrected in source](EMPTY-STATE.md), verified by rendered-DOM/source CI. The published binary used by this runtime proof remains unchanged and does not contain that fix.

This is a **scoped production runtime check**, separate from debug-native game probes,
three-OS installer roundtrips, public download integrity and stable 1.0 acceptance.
It does not build or instrument an application. It installs the unchanged **published**
Linux x86_64 DEB for `launcher-v0.3.0-beta.1` (binary source
`958aab16451d765a2c54c84146ce5c2d627241dd`). Release assets/tags are read-only.

## Result

**PASS:** [run 53193172676](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53193172676),
job `164723008947`, harness source `9548d0390c22f33e8a48f89da031820d77bb4b84`.
The binary source remains `958aab1`; the newer source contains only the independent test harness.

| Target | Created profile | RAM change | Create PID | Restart PID | Both normal exits |
| --- | --- | --- | --- | --- | --- |
| 26.2 | NovaPilotA | 4096 → 4352 MB | 4603 | 4828 | 0 |
| 26.3 | NovaPilotB | 5120 → 5376 MB | 4942 | 5158 | 0 |

The complete report includes **20 screenshot checkpoints**. Its five bounded check-annotation
chunks were reconstructed locally and verified against SHA256
`769a1490ec9ac28924eb39852733fa42b99c250b86162757ac6515f899a387de`
(5416 bytes). [Machine evidence](../migration/LAUNCHER-PRODUCTION-RUNTIME.json) includes the
full report, exact source/run/job, screenshot digests, artifact identity and earlier attempts.
Artifact `18422827520` retains actual images, OCR text/coordinates, logs and JSON for 14 days.
The sandbox could not download the blob-hosted artifact directly; images are **not claimed
as independently locally rehashed**. Their hashes are the hosted runtime's report values.

Earlier run `53192354492` failed with incomplete child diagnostics; `53192641016`
identified the harness's dark-placeholder OCR failure. Neither is accepted runtime evidence. Run `53192899480` passed all four processes, but
excess diagnostic notices consumed GitHub's annotation budget. The final run above removes
success-path diagnostic notices and carries the complete digest-bound report within budget.

## What the test does

`launcher-production-runtime.yml` runs on an ephemeral GitHub-hosted Ubuntu 24.04 runner:

1. Check the public release/asset ID, tag, prerelease status, exact source, size and pinned
   SHA256. Check the complete package path inventory and private Tauri GStreamer plugin
   with the existing strict installer preflight; do not overwrite pre-existing files/data.
2. Install through apt, verify the installed executable against the reviewed DEB payload,
   and use the ordinary `/usr/bin/unknown-nova-launcher` release executable throughout.
3. Run Xvfb, a session D-Bus, a window manager and the launcher inside a fresh network
   namespace with **loopback only/no external route**, after dropping root. Keep WebKit's
   sandbox enabled. No debug hook, browser DOM injection, production test command,
   root-launched app, token/account import or OS-policy bypass is used.
4. Make explicitly CI-owned fixtures in the normal Linux launcher data path. Seed a
   `none` profile selection to avoid querying a real/legacy provider. Use ordinary X11
   mouse/keyboard input; OCR **actual screenshots of the owning process's full window**.
   Typed profile names must visibly render before login; the native IPC must persist them.
5. For 26.2, create offline profile `NovaPilotA`, edit memory from 4096 to 4352 MB through
   Settings, hide Settings to save, and click the normal frontend close control. Require
   exit code 0. Start a **new launcher process**, require the restored profile in the main
   UI and restored 4352 MB value in Settings, and close normally again.
6. Repeat separately for 26.3 with profile `NovaPilotB`, memory 5120 → 5376 MB and a new
   process for restart. Require four distinct PIDs; reject crossed profile/settings state.
7. At each checkpoint validate the exact allowed user-data file inventory, both world
   sentinel bytes and target-specific settings/profile contents. Only the reviewed UI
   writes and empty operation locks are permitted. Reject symlinks and unexpected files.
   After runtime, recheck the installed binary, remove the DEB and require all package
   files gone, both worlds preserved and the downloaded package unchanged.
8. Retain screenshots, OCR text/coordinates, ordinary process logs and a digest-bound full
   report. Delete only successfully verified CI-owned user-data fixtures; preserve unknown
   or changed data after failure instead of recursive cleanup. No actual customer data.

The executable SHA256 inside the DEB is
`76335264ebfd47f4d41b5d1128fd8adff9187f805be929d0bcf9b207893a6f7e`;
the public DEB SHA256 is
`393804df12d47c4885d26b43b986054db5ec03d573332aabd0524fc053668966`.
The raw build executable differs by Tauri's already-reviewed bundle-type marker;
this test requires the **DEB's installed payload**, not the raw pre-bundle executable.

## Scope and remaining work

This accepts **installed Linux production launcher UI + local offline-profile/settings
new-process restart**, not installed game or real-account restart. Fixtures contain no
managed distribution or credentials. The empty offline launch pane can still display
`Loading...`; seeing the account header/settings is **not** proof of a ready or playable
Minecraft instance, complete empty-state UX or module/GUI visual parity.

Not accepted here: Windows/macOS production runtime, AppImage execution, real Microsoft
login/refresh and OS-provider behavior, auth proxies/browser integration, physical GPU/input,
actual game execution through the installed release, full world-generation/module parity,
trusted signatures/notarization/Smart App Control/Gatekeeper, or stable 1.0. Do not disable
OS protections to run an unsigned package. No release is republished or promoted by this test.

The local harness tests mock contracts/fixtures and are **not** substituted for the
hosted execution. The earlier three-OS install/remove proof still accurately says
`launcher_executed=false` for that earlier run; it is not retroactively rewritten.

## Local regressions

**570 PASS:**161migration evidence/source tests +254launcher tooling tests (including
13new runtime-harness contracts) +62workflow-policy tests +93frontend tests. Frontend
production build PASS; npm audit0vulnerabilities. These checks do not replace the hosted
installed-release execution above. Full earlier failures remain in the machine record.
