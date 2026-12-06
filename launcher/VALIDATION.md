# Launcher: nachgewiesene Ergebnisse und Grenzen

Geprüfter **Codecommit `498f24e1c7723655b7bba4af712255f6e5e3cb15`** auf Branch `arena/6cb35b11-unknown-nova`. Spätere reine Dokumentationsänderungen ändern nicht den nachgewiesenen Codeumfang.

## Bestandene Prüfungen

| Prüfung | Ergebnis / Nachweis |
| --- | --- |
| Linux, Windows, macOS: UI-Tests/-Build, Rust-Coretests, native Compilerprüfung und nativer Debugbuild | Alle drei Jobs erfolgreich: [Launcher-CI 47658961633](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47658961633) |
| Linux: echte native Tauri-Oberfläche aus eingebetteten Produktionsassets unter Xvfb | Im selben Lauf erfolgreich. Tatsächlicher `nova_status`-Aufruf aus der sichtbaren UI, Rückevent an Rust; erwartetes frisches Datenverzeichnis, kein Konto/Client, Standardeinstellungen. Keine Browserattrappe. |
| Linux: Debian-Debugpaket | Im selben Lauf erfolgreich: Tauri-Bundling, `dpkg --install`, Start der installierten `/usr/bin/unknown-nova-launcher` mit echtem UI-/IPC-Check, `dpkg --remove`. Sentinel in einer eigenen Testwelt bleibt erhalten. **Kein signierter Produktionsinstaller.** |
| Installations-/Dateisicherheit | Rusttests decken Manifest-/Origin-/Pfadvalidierung, Lock, Hash-/Zeigerprüfung, symlinkablehnende Pfade, abgebrochenes Staging, unveränderte alte Aktivierung, Downgrade-/Sequenzkonflikte und Reparatur mit erhaltener beschädigter Kopie/unerwarteten Dateien ab. |
| Java/Prozesskern | Java-Major wird am ausführbaren Programm geprüft (nicht nur am Cachenamen); Unix-Tests für gültiges/falsches Java, geschlossene Ausgabepipes, Fehlerexit und Stop mit beendetem Kindprozess. Runtime-Lease bleibt im vorbereiteten Offlinepfad erhalten. |
| Aktive UI | Drei SSR-/Verdrahtungstests, Vite-8-Produktionsbuild; keine bekannten npm-Advisories im überprüften Lockstand. Keine allgemeine Sicherheitszertifizierung. |
| Release-/Updatertooling | Sechs netzfreie Pythonprüfungen: Maven-/Artefakt-/Lizenz-Eingaben, vollständiger Descriptor mit Fixtures, kaputtes Mojang-Profil, signierte-Bundle-Eingaben, eigene Update-URLs, ungültige Targets/Versionen, kein Überschreiben. Fixture-Signaturen werden **nicht** als kryptografisch gültig behauptet; das macht der native Updater mit Eigentümerschlüssel. |
| Client-Regression und echte Releasevorbereitung | Alle fünf Jobs erfolgreich: [Client-CI 47658961648](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47658961648): 101 Source-/Migrationstests, Build/Packaging, Entwicklungs- und Produktionsspiel netzisoliert sowie Releasebuilder mit dem tatsächlich geprüften Client und öffentlichen Fabric-/Mojang-/Temurin-Metadaten. Nur CI-Artefakte, **keine Veröffentlichung**. |

Rust-CI läuft mit eingechecktem `Cargo.lock` und `--locked`; temporärer Locktransport wurde wieder entfernt. npm-, Bun- und Yarn-Locks sind erneuert. Der aktive UI-Build nutzt npm; lizenzierter, nicht eingebundener alter LiquidLauncher-UI-Quellcode bleibt als Referenz erhalten und hat keine zugesagte separate Buildfähigkeit mit dem reduzierten aktiven Dependencyset.

### Nicht verschwiegene Vorläuferfehler

- Erste native CI fand einen macOS-Testpfad über den normalen `/var`-Symlink und eine Namenskollision zwischen Nova-State und serialisiertem Microsoft-State. Behoben; oben aufgeführte Plattformjobs danach erfolgreich.
- Ein Zwischenstand des neuen UI-Offlinetests prüfte einen nur auf der Einstellungsseite sichtbaren Text auf der Startseite. Testkorrektur vor dem oben nachgewiesenen Stand; kein Überspringen des Tests.
- Clientlauf [47658410074](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47658410074) scheiterte im Entwicklungs-Spielharness an `PROGRESS_HUD_GAME: fixture / inactive registry module`, während sein Produktionsspieltest bestand. Keine Client-Module wurden dafür geändert oder Prüfungen deaktiviert; der spätere oben aufgeführte Lauf bestand beide Spieljobs. Das intermittierende Fixture-/Harnessproblem bleibt vor einer allgemeinen stabilen Clientfreigabe zu untersuchen. Launcherpriorität bleibt bestehen.

## Weiterhin ausdrücklich NICHT nachgewiesen

- Echte Microsoft-Anmeldung, Kontospeicherung/Refresh/Logout auf allen OS, OS-Store-Fehlerszenarien.
- Tatsächlicher Nova-Launcher → Minecraft mit echtem Konto → Welt → nach Neustart netzisolierter Offline-Wiederstart. Die vorhandenen Client-Spieljobs verwenden andere vorbereitete Startharnesses.
- Windows-/macOS-Installerinstallation/-deinstallation und physische UI-/Bedienungs-/Barrierefreiheitsabnahme. Dort wurden native Binärdateien gebaut, keine Benutzerabläufe getestet.
- Eigener veröffentlichter Client-/Launcherkanal, signierte reale Upgrades, manipulierte Signaturen/Downgrades über installierte Pakete, Windows-Authenticode oder Apple-Notarisierung.
- Vollständige Fehlerabnahme für Stromausfall, Datenträger voll, OS-Rechtefehler, adversariales Dateisystem sowie alle Abbruch-/Crashzeitpunkte. Die Unit-/Smokeprüfungen sind begrenzte Nachweise.

**Fazit: technisch deutlich weiter und CI-grün, aber nicht „komplett fertig“.** Ein sicherer Release lässt sich nicht durch Browserdesign oder grüne Compilerchecks ersetzen. Eigentümerschritte und verbindliche weitere Abnahme: [RELEASING.md](RELEASING.md). Kein Release wurde durch diese Arbeit veröffentlicht; keine privaten Signierschlüssel erzeugt, im Repository abgelegt oder im Chat angefordert. Zugriff auf Actions-Secretverwaltung wurde mit HTTP 403 abgewiesen.
