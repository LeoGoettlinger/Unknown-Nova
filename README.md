# Unknown Nova

**Active development: migration to the uploaded Spectre foundation and LiquidLauncher0.8.0. Not a new accepted release.**

- **Mod:** actual Spectre source at [`unknown-nova/`](unknown-nova/). Spectre's GUI stays; no replacement Nova ClickGUI.
- **Launcher:** actual new LiquidLauncher UI/components/layout, Nova branding and client-service integration. No old embedded Nova launcher shell.
- **Requested Minecraft targets:**26.2,26.3,26.4.1. The upload contains only a Spectre26.2 target. Exact-target experimental newer source builds are in progress; actual rendering/input/mixin ports and runtime acceptance remain pending; all-three compatibility is **not** claimed.
- **Previous mod:** full verified backup at [`backups/pre-spectre-9ecfb14/unknown-nova/`](backups/pre-spectre-9ecfb14/unknown-nova/). Existing historical releases are unchanged.

## Current documentation

- [Current plan and remaining gates](Plan.md)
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

`--target26.3` and `--target26.4.1` (with the space shown in the command above) fail explicitly until real source ports exist. Source tests, jsdom/IPC doubles and old donor validation records do not certify game behavior, native accounts, physical rendering or distribution safety.

## Sources and licensing

Updated uploads from main944f00f: `Spectre-main.zip`, `LiquidLauncher-main.zip`, `LiquidBounce-main.zip`, `meteor-client-master.zip`, `donut-client-main.zip`. Earlier expanded `upstream/` trees and older archive names are historical references, not the current integration inputs.

Retain Spectre/CCBlueX/Meteor/Donut and dependency copyright/license notices. See the original notices within each uploaded source. New combined mod work is GPL-compatible; this repository does not claim exclusive authorship of donor code. No new release is authorized while migration acceptance is pending.

The former root overview is preserved at [`migration/history/README.md`](migration/history/README.md).

Active security changes: [session-only account/proxy secrets and isolated Nova state](unknown-nova/NOVA-SECURITY.md). Experimental builds: [real source ports, not accepted support](unknown-nova/ports/README.md). The uploaded Spectre security report remains historical; it is not a current Nova audit.
