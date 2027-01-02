> **Internal beta.2 validation complete:** [Fresh production candidates and installed Linux empty-state/retry/offline restart](launcher/BETA2-CANDIDATE.md) — [run53282498330](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53282498330) **9/9jobsPASS**:3OS packages, independent container hashes,3OS install/remove and actual installed Linux UI with4processes/32checkpoints for26.2/26.3. Full source-bound proof reconstructed/hashed;594local testsPASS/build/audit0. Internal unsigned candidate only: existing public beta.1 unchanged; no game/real-provider/other-OS-runtime/physical/signature/stable acceptance.

> **Unreleased source fix:** [Fresh offline/no-client empty state](launcher/EMPTY-STATE.md) now explains the missing client instead of endless Loading..., with English/German text, safe retry and disabled launch.580local tests and source CI53200463380/53200463357PASS, including3OSnative workspace tests. Existing public0.3.0-beta.1packages are unchanged and do not contain this fix.

> **New scoped production runtime PASS:** [Published Linux DEB: real offline-profile/settings UI, normal close and new-process restart for26.2/26.3](launcher/PRODUCTION-RUNTIME.md), [run53193172676](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53193172676). Four actual release processes,20screenshot checkpoints, unchanged installed payload and preserved world fixtures. No game/real-provider/Windows/macOS-runtime/physical/signature/stable acceptance; release assets unchanged.

> **Current published testing releases:** [Launcher0.3.0-beta.1and exact Minecraft26.2/26.3distributions — downloads, sources and limits](TESTING-PRERELEASE.md). **All63public assets independently re-downloaded/SHA256-verified PASS** ([read-only CI53179217083](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53179217083)). Windows x86_64NSIS, Linux x86_64DEB, macOS Apple Silicon DMG; AppImage withheld. All prerelease/not-Latest, unsigned/unnotarized, **not stable1.0acceptance**. Earlier no-release/0.2-only/current-development sections below are historical; provider/installed-production-runtime/physical-hardware/signing/full-parity gates remain open.

> **Published26.2 testing beta:** [download, verification and known limits](BETA-26.2.md). Mod only; no stable/launcher/newer-target acceptance. Earlier no-release statements below are revision-scoped or refer to the full migration.

> **Latest request:** [OS-backed encrypted persistence and release gates](migration/PROTECTED-STORAGE.md). The previous plaintext design is superseded. Release is requested, but unfinished target/runtime gates still block publication.

> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

# Unknown Nova

**Active development: migration to the uploaded Spectre foundation and LiquidLauncher0.8.0. Not a new accepted release.**

- **Mod:** actual Spectre source at [`unknown-nova/`](unknown-nova/). Spectre's GUI layout stays with Nova text/logo/icons/purple branding; no replacement ClickGUI.
- **Launcher:** actual new LiquidLauncher UI/components/layout, Nova branding and client-service integration. No old embedded Nova launcher shell.
- **Requested Minecraft targets:**26.2,26.3,26.4.1. The upload contains only a Spectre26.2 target. Exact-target experimental newer source builds are in progress; actual rendering/input/mixin ports and runtime acceptance remain pending; all-three compatibility is **not** claimed.
- **Previous mod:** full verified backup at [`backups/pre-spectre-9ecfb14/unknown-nova/`](backups/pre-spectre-9ecfb14/unknown-nova/). Existing historical releases are unchanged.

## Current documentation

- [Current plan and remaining gates](Plan.md)
- [Measured renderer ports: 151 /321 remaining target compile errors, no release](unknown-nova/ports/PIPELINE-PORT.md)
- [Spectre migration, target and security boundaries](unknown-nova/NOVA-MIGRATION.md)
- [New LiquidLauncher fork and integration limits](launcher/LIQUIDLAUNCHER-FORK.md)
- [Source archive record](migration/SOURCE-IMPORT.json)
- [Source/backup/style regression checks](migration/tests/test_spectre_migration.py)
- [Windows signing preparation — no accepted signed migration package](launcher/WINDOWS-SIGNING.md)

## Development checks

```sh
python3 -m unittest discover -s migration/tests -v
npm ci --prefix launcher/ui --ignore-scripts
npm test --prefix launcher/ui
npm run build --prefix launcher/ui
# Requires a Java25 JDK, Gradle9.5.1 and access to Fabric/Mojang/Maven repositories:
python3 unknown-nova/tools/build-target.py --target 26.2
```

`--target 26.3` and `--target 26.4.1` are rejected without `--experimental`; with it they attempt exact-target full-source builds, which are not yet supported. Source tests, jsdom/IPC doubles and old donor validation records do not certify game behavior, native accounts, physical rendering or distribution safety.

## Sources and licensing

Updated uploads from main944f00f: `Spectre-main.zip`, `LiquidLauncher-main.zip`, `LiquidBounce-main.zip`, `meteor-client-master.zip`, `donut-client-main.zip`. Earlier expanded `upstream/` trees and older archive names are historical references, not the current integration inputs.

Retain Spectre/CCBlueX/Meteor/Donut and dependency copyright/license notices. See the original notices within each uploaded source. New combined mod work is GPL-compatible; this repository does not claim exclusive authorship of donor code. A new release is requested, but blocked while migration acceptance is pending.

The former root overview is preserved at [`migration/history/README.md`](migration/history/README.md).

Active security changes: [persistent local account/proxy credentials and isolated Nova state](unknown-nova/NOVA-SECURITY.md). Experimental builds: [real source ports, not accepted support](unknown-nova/ports/README.md). The uploaded Spectre security report remains historical; it is not a current Nova audit.
