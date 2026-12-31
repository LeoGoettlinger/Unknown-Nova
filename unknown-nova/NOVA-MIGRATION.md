> **Current Donut/branding batch:** [implementation, validation and remaining gaps](../migration/DONUT-INTEGRATION.md). Current priority: 26.2 + 26.3; 26.4.1 deferred. Earlier all-three-target requirements below are historical; no new package or gameplay acceptance is implied.

> **Published26.2 testing beta:** [download, verification and known limits](../BETA-26.2.md). Mod only; no stable/launcher/newer-target acceptance. Earlier no-release statements below are revision-scoped or refer to the full migration.

> **Latest request:** [OS-backed encrypted persistence and release gates](../migration/PROTECTED-STORAGE.md). The previous plaintext design is superseded. Release is requested, but unfinished target/runtime gates still block publication.

> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](../migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

# Nova → Spectre foundation migration

## Authoritative decisions

- Active mod foundation is the actual uploaded **Spectre 0.9.1**, not the former Nova core/fabric project.
- **Keep Spectre's GUI/UI.** No new native Nova ClickGUI. GUI layout/drawing remains upstream; tests allow only documented writable-root/status and brand literal/resource/color adaptations.
- Requested targets: **Minecraft 26.2, 26.3 and 26.4.1**. These are requirements, not three accepted builds.
- Port only where necessary to make behavior correct for those targets; do not mechanically port entire donor clients first.
- Launcher layout/components are from the new **LiquidLauncher 0.8.0** archive. Nova supplies branding and client services, not a replacement home/sidebar/news design.
- Release is requested after security and all-three-target completion; technical acceptance still blocks publication.

## What is installed now

`unknown-nova/` was cleared only after copying and hash-verifying the previous complete mod tree to `backups/pre-spectre-9ecfb14/unknown-nova/`. The backup also retains the previous frontend tests, workflows and provenance. `BACKUP.json` records each preserved file. It is reference source, not part of the active Gradle build.

The uploaded Spectre tree, resources, licenses, build tooling and original tests now occupy the original mod directory. Its existing `Spectre-26.2` project and `net.spectre`/asset namespaces remain intact during bootstrap to avoid breaking internal addon/resource lookups. `ClientBrand` and display metadata identify Nova. Upstream authors and notices are preserved.

Spectre's inherited validation files describe upstream evidence only. They are **not fresh Nova acceptance**. Previous Nova module counts, framework tests, geometry tests and game results do not validate this new foundation.

## Target status

| Target | Uploaded foundation | Current Nova evidence / remaining work |
|---|---|---|
| 26.2 | Native Spectre target: Java25, Loader0.19.3, API0.155.2+26.2 | Build, security fixtures and Atlas CPU contracts passed on59b54a1/run52887943363. Native GUI/game acceptance remains pending. |
| 26.3 | No source variant in upload | SDL input/platform and native borderless source ports implemented;151 compiler errors remain on59b54a1/run52887943300. Focused SDL platform and media/dialog type-checks pass. Full source preserved, no accepted build/runtime. |
| 26.4.1 | No source variant in upload | SDL input/platform and native borderless source ports implemented;321 compiler errors remain on59b54a1/run52887943300. Focused SDL platform and media/dialog type-checks pass. Full source preserved, no accepted build/runtime. |

The uploaded build used a prebuilt26.2 MCEF dependency. Nova now builds pinned, licensed, hardened MCEF source separately for each exact Minecraft target; see `ports/vendor/SOURCE.json`. No foreign-target browser JAR substitution. The target helper rejects newer targets unless the caller explicitly requests an unaccepted experimental compile.

## Donor integration queue

Updated archives from main commit `944f00f` are the authoritative new inputs. LiquidBounce targets26.3, Meteor26.4.1, Donut1.21.11. Historical expanded sources in `upstream/` remain historical; do not use them accidentally as the new donors.

Before a first six-feature implementation batch, establish a fresh compile/runtime baseline and map overlapping Spectre modules. Likely overlap candidates include Auto Tool, Sprint, Zoom, Fullbright, Freecam and Auto Totem. **No newly merged six-feature batch is claimed by the source replacement.** Keep one coherent module/settings owner instead of registering duplicate donor modules. Preserve behavior/license attribution and add focused integration tests for each eventual combination.

## Security / release blockers

The uploaded `SECURITY-REPORT.md` is historical. The current [storage policy](NOVA-SECURITY.md) persists Microsoft/session tokens and authenticated proxies in **OS-vault-backed encrypted files**. This supersedes the rejected session-only policy and its subsequent plaintext persistence design. Standard JCE AES-GCM protects the entire inner record; persistent secure OS storage holds the key. Real native OS-store fixtures passed on Windows/macOS/Linux. Missing/locked keys never trigger plaintext fallback or key/file replacement. Bounded no-link atomic IO and auth destination/body restrictions remain. Launcher OS-keyring handling stays separate. User-requested release is technically blocked by incomplete newer ports/runtime acceptance.

Before distribution: assess ingame credential persistence, embedded browser/runtime downloads, addon loading, outbound feature connections, target ports, renderer compatibility, native account/launch/mod-management workflows and signing. Release workflows must remain blocked during migration. Never substitute previous Nova evidence for these checks.

Nova writable configuration is now isolated in `config/unknown-nova`, with game data under `unknown-nova/`. Original Spectre asset/mod IDs remain for source compatibility. Existing Spectre files are neither imported nor erased. GUI layout/drawing remains Spectre's; only storage/status references, brand literals/resources and the default accent were adapted. No automatic Spectre/foreign-client credential import occurs; Nova loads its own known file formats.

Fresh hosted baseline: [52854397368](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52854397368), revision99577ee — actual Spectre26.2 build and Atlas CPU contracts passed. This is not a GUI/game/account or newer-target result.

Security batch fresh evidence:0b68f87/[52863270897](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52863270897) passed full26.2 build,53 JVM security checks,10 production-codec serialization checks, Atlas CPU and17 provenance/wiring/GUI-preservation tests. Newer compile attempts [52863270738](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52863270738) failed honestly; neither newer target is accepted.

Current persistence/rebrand build: `bb938df` / [52867562453](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52867562453) **SUCCESS**: full 26.2, 55 security, 31 JSON/codec and 34 production-adapter persistence fixtures plus Atlas CPU/source checks. The account/proxy fixtures are synthetic, not live provider/game/physical GUI acceptance. Newer full-source compile errors decreased to361/543, but both builds still fail. No supported-version promotion.
