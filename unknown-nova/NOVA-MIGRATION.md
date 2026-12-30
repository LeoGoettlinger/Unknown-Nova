# Nova → Spectre foundation migration

## Authoritative decisions

- Active mod foundation is the actual uploaded **Spectre 0.9.1**, not the former Nova core/fabric project.
- **Keep Spectre's GUI/UI.** No new native Nova ClickGUI. GUI Java sources are byte-identical to the uploaded archive.
- Requested targets: **Minecraft 26.2, 26.3 and 26.4.1**. These are requirements, not three accepted builds.
- Port only where necessary to make behavior correct for those targets; do not mechanically port entire donor clients first.
- Launcher layout/components are from the new **LiquidLauncher 0.8.0** archive. Nova supplies branding and client services, not a replacement home/sidebar/news design.
- No new release is authorized.

## What is installed now

`unknown-nova/` was cleared only after copying and hash-verifying the previous complete mod tree to `backups/pre-spectre-9ecfb14/unknown-nova/`. The backup also retains the previous frontend tests, workflows and provenance. `BACKUP.json` records each preserved file. It is reference source, not part of the active Gradle build.

The uploaded Spectre tree, resources, licenses, build tooling and original tests now occupy the original mod directory. Its existing `Spectre-26.2` project and `net.spectre`/asset namespaces remain intact during bootstrap to avoid breaking internal addon/resource lookups. `ClientBrand` and display metadata identify Nova. Upstream authors and notices are preserved.

Spectre's inherited validation files describe upstream evidence only. They are **not fresh Nova acceptance**. Previous Nova module counts, framework tests, geometry tests and game results do not validate this new foundation.

## Target status

| Target | Uploaded foundation | Current Nova evidence / remaining work |
|---|---|---|
| 26.2 | Native Spectre target: Java25, Loader0.19.3, API0.155.2+26.2 | Build and Atlas CPU contracts passed on99577ee/run52854397368. Native GUI/game acceptance remains pending. |
| 26.3 | No Spectre source variant in upload | Port required: first inspect game/rendering/mixin differences and matching browser dependency. Not enabled by relabeling metadata. |
| 26.4.1 | No Spectre source variant in upload | Same requirement. Updated Meteor provides version-specific reference code, not automatic Spectre compatibility. |

The embedded-browser dependency in the uploaded build is explicitly `mcef-modern:0.3.3+mc26.2.jcef146.0.10`. It is not treated as interchangeable with a newer Minecraft artifact. The build-target helper rejects unported targets explicitly rather than compiling 26.2 under a different filename.

## Donor integration queue

Updated archives from main commit `944f00f` are the authoritative new inputs. LiquidBounce targets26.3, Meteor26.4.1, Donut1.21.11. Historical expanded sources in `upstream/` remain historical; do not use them accidentally as the new donors.

Before a first six-feature implementation batch, establish a fresh compile/runtime baseline and map overlapping Spectre modules. Likely overlap candidates include Auto Tool, Sprint, Zoom, Fullbright, Freecam and Auto Totem. **No newly merged six-feature batch is claimed by the source replacement.** Keep one coherent module/settings owner instead of registering duplicate donor modules. Preserve behavior/license attribution and add focused integration tests for each eventual combination.

## Security / release blockers

The uploaded `SECURITY-REPORT.md` explicitly documents plaintext saved account tokens and proxy credentials. Importing the source does not resolve that issue or constitute an independent security review. Do not enter real credentials into an unaccepted development build. Launcher OS-keyring handling is separate from Spectre's ingame account manager.

Before distribution: assess ingame credential persistence, embedded browser/runtime downloads, addon loading, outbound feature connections, target ports, renderer compatibility, native account/launch/mod-management workflows and signing. Release workflows must remain blocked during migration. Never substitute previous Nova evidence for these checks.

The inherited configuration/resource namespace is also still Spectre's during bootstrap. Before real-account/world acceptance, isolate Nova's writable configuration so an existing Spectre installation is not silently modified. Source compilation is not permission to migrate or load a user's saved credentials.

Fresh hosted baseline: [52854397368](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52854397368), revision99577ee — actual Spectre26.2 build and Atlas CPU contracts passed. This is not a GUI/game/account or newer-target result.
