# Unknown Nova: Release- und Abnahmeweg

**Kein Release ist derzeit veröffentlicht. Keine vollständige Launcher-Abnahme.** CI- oder Browser-Vorschauen sind keine installierbaren, freigegebenen Produkte.

## Clientkanal (ohne Nova-Backend)

1. Workflow **Prepare verified Nova client release** auf dem gewünschten geprüften Commit starten; Version `x.y.z`. Die wiederverwendete Client-CI muss Source/Build und beide netzisolierten Spieljobs bestehen.
2. Der Builder prüft Nova-Metadaten und Upstream-Lizenzen. Er packt `unknown-nova.jar`, Fabric API, gepinnte Fabric-/Mojang-JSON-Profile, Manifest und entsprechendes Quellarchiv. Minecraft-Binaries/Assets werden nicht mitverteilt. Java-25-Pakete kommen aus Temurins offiziellem GitHub-Repository; Plattform/Hash werden gepinnt. Fabric-Libraries erhalten explizite Prüfsummen.
3. Der Workflow erzeugt nur einen **Entwurf** `client-vx.y.z`. Dateien, Lizenzen, Plattform-/Launcherkompatibilität prüfen und erst dann bewusst veröffentlichen. Keine automatisch als fertiger Client ausgegebenen Entwicklungsartefakte.
4. Der Launcher liest nur veröffentlichte stabile `client-v*`-Releases im festgelegten Repository. GitHubs SHA-256 des Manifest-Assets ist Pflicht; anschließend werden Größe/SHA-256 aller vier verwalteten Dateien geprüft. Dies vertraut GitHub/TLS und den Releaseberechtigten, ist **keine unabhängige Signatur des Clientmanifests**.
5. Sequenzen steigen monoton (Workflow-Run-ID); automatische Downgrades und wiederverwendete Sequenzen mit verändertem Inhalt werden verweigert. Die jüngste Sequenz innerhalb der letzten 100 GitHub-Releases wird gewählt. Ein sehr großes gemischtes Releasearchiv benötigt vor Erreichen dieser Grenze einen paginierten Katalog.

Installationen werden in temporären eigenen Verzeichnissen vorbereitet. Erst nach vollständiger Prüfung wird der aktive Zeiger atomar ersetzt. Alte Releaseverzeichnisse bleiben bestehen; kein pauschales Leeren von `mods`, keine Saves-/Configmigration oder Vanilla-Verknüpfung. Bei Netzwerk-/Hashfehlern bleibt der vorherige aktive Zeiger erhalten. Bei beschädigten eigenen Releaseverzeichnissen lädt die Reparatur zunächst alle vier Dateien in ein neues Stagingverzeichnis. Erst nach Prüfsummenprüfung verschiebt sie das gesamte alte Verzeichnis (einschließlich unerwarteter Dateien) unter `recovery/` und aktiviert den Ersatz. Bei Downloadfehlern bleibt die alte Installation unverändert; bei fehlgeschlagenem Austausch wird sie zurückverschoben. Backups werden nicht automatisch gelöscht. Kein adversarialer Dateisystem-Lock/freier Speicher-/Power-Loss-Gesamtbeweis.

## Launcherpakete und Selbstupdates

- Workflow **Package Unknown Nova Launcher**, zunächst unsigniert, erzeugt native Entwicklungspakete als Artefakte. Diese müssen pro Zielplattform installiert und getestet werden. Ohne Signierung bleibt das Selbstupdate deaktiviert.
- Für signierte Pakete muss der Repository-Eigentümer einen **eigenen Nova-Updaterschlüssel** erzeugen und folgende Actions-Secrets über GitHub Settings → Secrets and variables → Actions hinterlegen:
  - `NOVA_UPDATER_PUBLIC_KEY` (öffentlicher Minisign/Tauri-Schlüssel)
  - `TAURI_SIGNING_PRIVATE_KEY` (privater Signierschlüssel)
  - optional `TAURI_SIGNING_PRIVATE_KEY_PASSWORD`
- Schlüssel ausschließlich auf einem vertrauenswürdigen Eigentümergerät erzeugen (Tauri `signer generate`), außerhalb des Repositorys sichern. Niemals private Schlüssel, Passwörter oder GitHub-Tokens in Chat, Quellcode oder Release-Assets kopieren. Den Upstream-Schlüssel nicht übernehmen. Die aktuelle Agent-GitHub-Verbindung hat für Secretverwaltung **HTTP 403** geliefert; daher wurde hier kein ungesicherter Ersatzschlüssel erzeugt.
- Signierten Paketworkflow starten. `tools/build-updater.py --version x.y.z --platform target=/path/to/bundle --out latest.json` verknüpft existierende Bundles mit ihren `.sig`-Dateien. Explizite Targets: `linux-x86_64`, `windows-x86_64`, `darwin-aarch64`, `darwin-x86_64`. Nur tatsächlich gebaute/getestete Plattformen aufführen.
- Versionierte Bundle-Assets unter `launcher-vx.y.z` veröffentlichen. Erst danach `latest.json` unter dem eigenen Updatekanal-Tag `launcher-stable` bereitstellen. Der native Updater prüft Bundles mit dem eingebauten öffentlichen Schlüssel. Kein LiquidLauncher-Updateendpunkt/Schlüssel im aktiven Nova-Pfad.
- Tauri-Updatersignaturen sind **nicht** Windows-Authenticode bzw. Apple-Code-Signing/Notarisierung. Diese Vertrauensketten benötigen zusätzliche Eigentümerzertifikate und eigene Plattformabnahmen; sie wurden hier nicht erstellt oder gekauft.
- Vor neuen Launcher-Releases Cargo-Workspace-, Tauri- und UI-Version gemeinsam erhöhen, Lockdateien prüfen. Private Signierschlüssel dauerhaft und sicher sichern; Verlust lässt sich nicht durch stille Schlüsselrotation reparieren.

## Konto und Offline

Microsoft-Device-Code verlangt ein gültiges Minecraft-Java-Profil. Keine Passwortfelder, keine Nova-/LiquidBounce-Premiumkonten. Tokens werden nicht an die Oberfläche zurückgegeben. Ohne „merken“ nur Sitzung; mit „merken“ OS-Credential-Store, kein Klartext-Fallback. Abmelden entfernt den lokalen Eintrag, ist keine serverseitige Tokenrevokation. OS-Speicherfehler werden angezeigt; Linux benötigt eine laufende Secret-Service-Sitzung, Windows/Mac ihre jeweiligen Kontospeicher. Echte Anmeldung/Refresh/Neustart/Logout auf allen Plattformen noch manuell abnehmen.

Für einen Launcherstart ohne automatische Netzaufrufe vorher den Offline-Modus in den Einstellungen speichern oder die native Anwendung mit `--offline` starten. Dieser Modus sperrt auch die nativen Online-Kommandos; Abmelden/lokaler OS-Kontospeicher bleiben verfügbar. Ein ausdrücklich gewählter Offline-Spielstart allein verhindert nicht die Onlineprüfung eines zuvor normal gestarteten Launchers. Offline verlangt ein bereits gültig angemeldetes Profil und vorher vollständig online vorbereitete Spieldateien/Java. Keine anonyme Offlinekonto-Erzeugung im aktiven Nova-Pfad. Der Launcher ruft offline keinen Release-/Refreshpfad auf; Downloadhelfer verweigern fehlende Dateien und Assets werden lokal geprüft. Das ist noch kein geprüfter netzisolierter **Launcher→Spiel**-End-to-End-Start. Bereits vorhandene Client-Spiel-CI ersetzt diesen neuen Launcher-Abnahmepunkt nicht.

## Zusätzlicher automatisierter Paketstand

Die Debug-CI prüft jetzt echte Drei-Start-Settings-/Offline-IPC-Verläufe vor und nach Paketinstallation. Windows-NSIS und Linux-Debian einschließlich Deinstallation und erhaltener Testwelt sind auf `e419e8e` bestanden; macOS-DMG wird weiter geprüft. Das ist keine Signierung/Notarisierung und ersetzt keine reale Konto-/Minecraft-/Update-Abnahme. Die native Testintegration wird nicht in Releasebuilds kompiliert. [Genaue Protokolle und Vorläuferfehler](VALIDATION.md).

## Noch zwingende Gesamtabnahme

- [ ] Native Builds und Installer aller beanspruchten Plattformen grün, Installation/Deinstallation/Neuinstallation mit fremden Daten geprüft.
- [ ] Eigene Signierung, veröffentlichter Client- und Launcherkanal, gültige sowie manipulierte/veraltete Updates über echte installierte Versionen geprüft.
- [ ] Microsoft-Anmeldung, optionaler OS-Speicher, Refresh, Prozessneustart, Logout und fehlende/gesperrte Stores geprüft.
- [ ] Frische Onlineinstallation bis Minecraft-Titel/Einzelspieler über **diesen** Launcher, anschließend netzisolierter Offline-Wiederstart.
- [ ] Abbruch, zweiter Prozess, Downloadunterbrechung, kaputte Dateien, Datenträger voll, Rechtefehler, Repair/Rollback, Launcher-/Gamecrash geprüft.
- [ ] Physische Tastatur-/Maus-/Skalierungs-/Screenreader-/Plattform-UI-Abnahme und sichere Protokolle geprüft.

Erst danach darf der Launcher „komplett fertig“ heißen. Die vollständige Client-Modulzusammenführung ist davon unabhängig weiterhin offen.
