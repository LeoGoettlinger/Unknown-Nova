# Unknown Nova Launcher

**In aktiver Umsetzung, noch nicht als fertiger Launcher abgenommen.** Native Tauri-Oberfläche und Minecraft-Startkern basieren auf LiquidLauncher (CCBlueX, GPL-3.0). Der aktive Nova-Einstieg ist `crates/launcher/src/nova.rs`; die alten LiquidBounce-Kommandos/UI-Teile bleiben vorerst nur als nicht eingebundene Referenz im Quellbaum.

- Eigene App-ID `net.unknownnova.launcher`, getrennte Daten unter `UnknownNovaLauncher`.
- Eigener GitHub-Releasekanal `LeoGoettlinger/Unknown-Nova`, keine LiquidBounce-Build-/Premium-/Marketplace-/Update-API im aktiven Pfad.
- Verwaltete, gehashte Nova-/Fabric-Dateien getrennt von `instances/default`; fremde Mods und Saves werden nicht gelöscht.
- Microsoft-Gerätecode-Anmeldung; optionale Tokens nur im OS-Kontospeicher, kein Klartext-Fallback.
- Clientupdates vor dem Start, expliziter Offline-Start für vorbereitete Instanzen, Prozessprotokoll und Stop-Aktion.
- Launcher-Selbstupdate nur bei eingebautem eigenem `NOVA_UPDATER_PUBLIC_KEY`, niemals mit dem LiquidLauncher-Schlüssel. Öffentliche Releases/Signierung/Live-Anmeldung/Plattformabnahmen noch offen.

## Entwicklung

Node 22.12+, Rust 1.95+, Tauri-2-Systemabhängigkeiten. `cd ui && npm ci && npm run launcher -- dev`. UI separat: `npm run dev -- --host 0.0.0.0`; Browseransicht ist ausdrücklich nur Vorschau, keine simulierte Installation/Anmeldung.

Aktive UI: Svelte 5 / Vite 8; npm-, Bun- und Yarn-Lockdateien erneuert. Nicht verwendete Abhängigkeiten der alten GUI sind nicht mehr Bestandteil des aktiven Frontend-Builds. `npm audit` meldet für diesen Lockstand keine bekannten Advisories; dies ersetzt keine Sicherheitsprüfung.

Prüfungen: `cargo test --locked -p unknown-nova-core -p liquidlauncher-minecraft --features liquidlauncher-minecraft/auth`, `cargo check --locked -p unknown-nova-launcher`, `npm test --prefix ui`, `npm run build --prefix ui`, `python3 -m unittest discover -s tools/tests -v`.

**Codecommit `498f24e`: alle drei nativen Plattformjobs und alle fünf Client-/Distributionsjobs erfolgreich.** Linux hat zusätzlich die echte Fenster-/IPC-Probe und Debian-Debuginstallation/-deinstallation mit erhaltener Testwelt bestanden. Windows/macOS-Builds sind keine dortigen Installer-/Konto-/Spielstartabnahmen. Kein Release publiziert. [Genaue Nachweise und Grenzen](VALIDATION.md), [Freigabeweg und Eigentümerschritte](RELEASING.md).

### Erweiterte native Prüfungen

Auf `e419e8e` sind Windows-NSIS- und Linux-Debian-Debugzyklen einschließlich dreier echter Prozessstarts vor/nach der Installation, Einstellungsvalidierung/-wiederherstellung, nativer Offline-Gates und erhaltener Testwelt nach Deinstallation erfolgreich. Die entsprechende macOS-DMG-Probe ist noch nicht abschließend bestätigt; der native macOS-Drei-Phasen-Test bestand im Vorlauf. [Aktuelle Ergebnisse und Einschränkungen](VALIDATION.md).

Das Testwerkzeug `python3 tools/native-smoke.py --binary /absoluter/pfad/zum/debug-launcher --data /neues/testverzeichnis` benutzt ausschließlich neue Testdaten, meldet sich nicht an und braucht eine native Desktop-/WebView-Sitzung (Linux in CI: Xvfb). Es führt drei Prozesse aus; Tests mit einem bestehenden Datenverzeichnis werden verweigert. Nicht gegen normale Benutzerdaten richten. In Releasebuilds ist der Debughook nicht enthalten. Windows-/macOS-Paketprüfung: `tools/package-smoke.py`, ausschließlich neue direkte Unterpfade von `RUNNER_TEMP`.

## License

This project is subject to the [GNU General Public License v3.0](LICENSE). This does only apply for source code located directly in this clean repository. During the development and compilation process, additional source code may be used to which we have obtained no rights. Such code is not covered by the GPL license.

For those who are unfamiliar with the license, here is a summary of its main points. This is by no means legal advice nor legally binding.

You are allowed to

- use
- share
- modify

this project entirely or partially for free and even commercially. However, please consider the following:

- **You must disclose the source code of your modified work and the source code you took from this project. This means you are not allowed to use code from this project (even partially) in a closed-source (or even obfuscated) application.**
- **Your modified application must also be licensed under the GPL**

Do the above and share your source code with everyone; just like we do.

## Icons

We use [Clarity Line Icons](https://www.svgrepo.com/collection/clarity-line-icons/) for this project.

## Compile it yourself!

LiquidLauncher is using Tauri and is written in the programming language Rust, so make sure that it is installed properly. Instructions can be found on [Rust's website](https://www.rust-lang.org/learn/get-started). It also requires NodeJS and bun.

```sh
git clone --recurse-submodules https://github.com/CCBlueX/LiquidLauncher
cd LiquidLauncher/ui
bun install && bun run build
bun run launcher dev    # start the launcher
bun run launcher build  # or build it
```

## Contributing

We appreciate contributions. So if you want to support us, feel free to make changes to LiquidLauncher's source code and submit a pull request.

## Commits

`type(scope): subject`, lowercase, no trailing period.

`feat` `fix` `refactor` `chore` `docs`

Add a short body when the subject alone leaves the next reader guessing.
