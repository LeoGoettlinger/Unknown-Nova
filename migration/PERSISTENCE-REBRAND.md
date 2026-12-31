> **Current Donut/branding batch:** [implementation, validation and remaining gaps](DONUT-INTEGRATION.md). Current priority: 26.2 + 26.3; 26.4.1 deferred. Earlier all-three-target requirements below are historical; no new package or gameplay acceptance is implied.

> **Published26.2 testing beta:** [download, verification and known limits](../BETA-26.2.md). Mod only; no stable/launcher/newer-target acceptance. Earlier no-release statements below are revision-scoped or refer to the full migration.

> **Newer renderer evidence:** [pipeline port](../unknown-nova/ports/PIPELINE-PORT.md).59b54a1: baseline26.2 passes; actual-classpath SDL, media/dialog and post-effect checks pass on26.3/26.4.1; complete newer builds still fail151 /321. No GPU/native/game acceptance. Release remains blocked. Earlier revision-specific counts below are historical.

> **Latest request:** [OS-backed encrypted persistence and release gates](PROTECTED-STORAGE.md). The previous plaintext design is superseded. Release is requested, but unfinished target/runtime gates still block publication.

# Persistent credentials, Nova mod branding and incremental version work

Updated 2026-12-05. Implementation: `bb938df`. This is development source, not an accepted release.

## Research completed first, as requested

The authoritative updated archives are recorded in `SOURCE-IMPORT.json`. Inspected donor paths:

| Donor | Inspected paths | Finding |
|---|---|---|
| LiquidBounce | `features/account/AccountManager.kt`, `MicrosoftAccount.kt`, `config/ConfigSystem.kt`, `config/gson/adapter/MinecraftAccountAdapter.kt` under `src/main/kotlin/net/ccbluex/liquidbounce/` | Microsoft account embeds auth-manager JSON including refresh/cached tokens. Gson config writer uses atomic file replacement. No encryption seen in this path. |
| Meteor | `systems/accounts/Accounts.java`, `Account.java`, `types/MicrosoftAccount.java`, `systems/proxies/Proxy.java`, `systems/System.java` under `src/main/java/meteordevelopment/meteorclient/` | Microsoft refresh token is inherited account name; account/proxy settings are written as NBT. NBT is not encryption. |
| Donut | Updated source account/alt/token searches | No equivalent persistence implementation established; no conclusion about unrelated code. |

`com.microsoft:credential-secure-storage` and Java Keyring were investigated as OS-store alternatives. Neither was added, vendored or advertised as working. OS-vault availability is not allowed to silently turn the requested persistence back into session-only behavior.

## Implemented convenience and data handling

- Full account and authenticated-proxy records persist in Nova's local JSON files. Microsoft refresh and supplied session access tokens remain distinct, matching the existing account model. Session access-token expiry still requires a replacement token.
- Known Nova format versions 1/2/3 load; writes use format 3. No automatic foreign-client/Spectre-directory scan or import.
- Corrupt/unknown files stay read-only with visible status. A failed save preserves the previous file and reports `NOT SAVED`.
- Existing bounded, no-link, atomic local IO and POSIX private permissions remain. Files are unencrypted and sensitive; same-user processes/mods can access them.
- Installed addons and opening the browser no longer need extra opt-in JVM flags. Optional `unknownnova.disableAddons` / `unknownnova.disableBrowser` switches remain available. Lyrics stays off by default.
- The launcher's own credential vault is separate and unchanged.

## Mod rebranding without rebuilding the GUI

Java visible strings, logger labels, HUD/menu/loading labels and artifact base name now identify Nova. Standard accent is `#A478F2`; existing custom theme choices are not overwritten. Mod/window icons and the shared GUI logo use the **existing Nova logo**, copied from `launcher/ui/public/nova.png` with resized icons.

`NOVA-BRANDING.json` enumerates literal/resource/color transformations. Layout tests compare every inherited GUI/imgui file to the uploaded source with only explicit brand/path/status substitutions. No new ClickGUI, widget geometry rewrite or duplicate module registry was introduced. Class/package/mixin IDs, mod ID `spectre`, resource compatibility namespaces and serialized sharing prefixes remain intentionally compatible. Authors and license texts remain attributed upstream. Procedural mascot/sky artwork is not claimed to have been redesigned.

## Incremental version work, not completed support

- Added evidenced RenderPearl `PrimitiveTopology` and `UniformType` package moves from the updated donors.
- Added an SDL-native window-icon implementation for 26.3/26.4.1. It creates/destroys an SDL surface while keeping decoded pixel memory alive, and never passes an SDL handle to GLFW.
- Source generation now accepts explicit replacement implementations from `unknown-nova/ports/shared/src/main/java`, rejecting overrides of nonexistent source paths. It still emits all 634 production Java files, with no module/GUI exclusions. The shared 26.2 implementation is not changed into SDL code.
- Exact target dependencies and experimental/release blocks remain. ImGui/input, native texture/backend, API signatures and mixins still require work. A window icon and package moves do not complete those ports.

## Evidence

See [VALIDATION.md](VALIDATION.md) for revision-scoped local/hosted results. Earlier successful tests encode the **previous** storage policy and are historical, not proof of this change. Physical GUI/game/account/native-browser acceptance remains pending. No release is authorized.

Fresh hosted implementation result: `bb938df` / [52867562453](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52867562453) **SUCCESS** (full 26.2, 55 security, 31 JSON/codec, 34 production-adapter persistence checks, Atlas/source). Newer [52867562481](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52867562481) **FAILURE**, with361/543 compiler errors; neither target is supported. Follow-up build-script corrections propagate the new archive name and stage baseline MCEF source inputs on Windows; these have source contracts, not fresh Windows staging execution.
