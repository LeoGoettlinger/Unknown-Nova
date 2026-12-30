# LiquidLauncher-Fork für Unknown Nova

## Was jetzt tatsächlich aktiv ist

Ausgangspunkt ist die bereits hochgeladene **`LiquidLauncher-main.zip`**, UI-Version **0.7.1**, Copyright CCBlueX und Mitwirkende, GPL-3.0-or-later. Eine neue ZIP ist hierfür nicht erforderlich.

Die bisherige eigenständige Nova-Launcher-Oberfläche in `ui/src/App.svelte` wurde entfernt. Es gibt **keine eingebettete `NovaWorkspace.svelte` und kein altes Home-/Sidebar-Layout**. `App.svelte` ist wieder der unveränderte Einstieg aus der ZIP:

`App → Window → MainScreen → MainHeader + ContentWrapper → LaunchArea / Instances + NewsArea`

Auch LoginScreen/Facts/LoginModal, SettingsContainer/Tabs und ClientLog/VirtualList/LogMessage sind die vorhandenen LiquidLauncher-Komponenten, für Nova angepasst. `LIQUIDLAUNCHER-FORK.json` dokumentiert die Original- und Fork-Dateihashes. Der N-/Stern-Logoasset `nova-public/nova.png` bleibt unverändert.

| Ursprünglicher Pfad | Nova-Anpassung |
|---|---|
| `Window.svelte` | Native Nova-Initialisierung, Fehler, Browser-Vorschau und optionaler ursprünglicher LoginScreen. Kein `setup_client`, fremder Übersetzungsdownload oder unsicherer Servermodus. |
| `MainScreen.svelte` | Tatsächliche ursprüngliche Header-/Start-/Instanz-/News-/Settings-/Log-Komposition. Nova-Manifest statt LiquidBounce-Builds/Branch-API. |
| `LaunchArea.svelte`, `Instances.svelte` | Nova-Version, exaktes Minecraft-Ziel, echte Prozess-ID, Vorbereitung abbrechen, Stop und Log. Changelog als Text statt ungeprüftem HTML. Nur der tatsächlich unterstützte Einzelprozess; kein vorgetäuschter Mehrfachstart. |
| `LoginScreen`, `LoginModal`, `Account` | Cancellable Microsoft-Device-Code-Anmeldung oder explizites Offline-Profil; OS-Keyring statt serialisierter Tokens. Lokaler Avatarbuchstabe statt fremdem Avatarserver. Kein Passwort-/Premiumkonto. |
| `NewsArea`, `News` | Nova-Release-/Installationsstatus und echte Verwaltungsaktionen statt LiquidBounce-Blog. Keine erfundenen Nachrichten oder Veröffentlichungsdaten. |
| `SettingsContainer`, Settings-Tabs | Java 25/RAM, Offline-/Updatepräferenzen, Konto, eigene Distribution und Instanzwahl. Native Fokusbegrenzung und gesperrtes Schließen während einer Aktion. |
| `ModsSettings.svelte` | Die bewährten Nova-Mod-/Modpack-Sicherheitsabläufe als **einzelner Client-Einstellungsbereich**, ohne altes Launcher-Home, Login, Sidebar oder eingebettete App. Getrennte Vorschau, Zustimmung, Download und Aktivierung bleiben erhalten. |
| `ClientLog` | Ursprüngliche lokale Filter-/Such-/VirtualList-Ansicht. Fremder Log-Upload entfernt; begrenzter nativer Logpuffer, keine HTML-Ausführung. |

## Client und Startkern

`lib/nova-launcher.js` verbindet die aktive LiquidLauncher-Oberfläche mit `nova_*`-Befehlen. **Nicht** mit `run_client`/LiquidBounce-Builds und nicht mit einem Gradle-Spielstart. Der native Nova-Adapter in `crates/launcher/src/nova.rs` installiert die verifizierte Nova-Distribution und verwendet weiterhin den übernommenen `liquidlauncher-minecraft`-Start-/Java-/Asset-/Bibliotheks-/Authentifizierungskern. Dieser Unterbau und die vorhandenen Integritäts-/Offline-/Instanzprüfungen wurden nicht unnötig verworfen.

Es werden keine LiquidBounce-Client-JARs, Premiumdienste, Updaterschlüssel, Avatarserver oder Logdienste angeschlossen. Fremde nicht aktive Upstream-Dateien und Lizenzhinweise bleiben als nachvollziehbarer Fork-Quellstand erhalten; ihr bloßes Vorhandensein ist keine aktive Funktion.

## Grenzen und Abnahme

- Lokal: UI-Produktionsbuild, tatsächliche client-kompilierte DOM-/IPC-Double-Regressionen und getrennte native Treibertests. Das ist noch keine frische Drei-OS-/Spielabnahme dieses Fork-Stands.
- Authentifizierungs- und Minecraft-Kern sind übernommen; eine echte Microsoft-Konto-Gesamtabnahme wird nicht aus lokalen Doubles abgeleitet.
- Kein LiquidBounce-Marketplace, Premiumkonto, freier Minecraft-Mehrversionsmanager oder gleichzeitiger Mehrfachstart. Diese nicht angeschlossenen Dienste werden nicht als Feature-Parität ausgegeben.
- Windows-Signierung: [WINDOWS-SIGNING.md](WINDOWS-SIGNING.md). Ein Quellcode-/Brandingwechsel ändert nicht die Vertrauensstellung bereits veröffentlichter unsignierter Installer.
- Bisherige Beta-Artefakte bleiben unverändert. Kein neuer Release durch diesen Umbau.
