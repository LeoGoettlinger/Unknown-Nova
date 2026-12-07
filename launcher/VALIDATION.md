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

## Erweiterte native Abnahme: Codecommit `e419e8e3085077df2814a425670c179c6cbb0794`

[Erweiterte Launcher-CI 47856649274](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47856649274): **Windows und Linux erfolgreich; macOS-Paketprüfung noch nicht abschließend bestätigt.** [Client-/Distributions-CI 47856649267](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47856649267): alle fünf Jobs erfolgreich. Keine neuen Client-Module.

Die neue Abnahme startet die echte native Anwendung je dreimal vor und nach der Installation in einem frischen, ausschließlich für Tests angelegten Datenverzeichnis:

1. Standardwerte lesen, RAM auf 6144 MiB und Offline-Modus setzen; zu kleiner RAM und Java-Pfad mit Zeilenumbruch müssen abgelehnt werden und dürfen bestehende Einstellungen nicht verändern.
2. Prozessneustart: gespeicherten RAM/Offline-Modus lesen; auf 7168 MiB und normalen Start zurückstellen.
3. Weiterer Prozessstart mit `--offline`: wirksamer Offline-Modus trotz deaktiviertem gespeicherten Modus, ohne die CLI-Überschreibung in die Einstellungsdatei zu schreiben.
4. In allen drei Phasen müssen echte Aufrufe von `nova_latest`, `nova_login`, `nova_install` und `nova_update_launcher` am nativen Offline-Gate scheitern. Der Test prüft konkrete Antworten; er fälscht keine Anmeldung oder Spielinstallation. Das ist keine Messung sämtlicher OS-Netzwerkpakete und kein Offline-Spielstart.

**Windows:** unsigned NSIS-Debuginstaller erstellt, still in einen neuen Runner-Testpfad installiert, dort alle drei nativen Phasen erfolgreich ausgeführt, anschließend synchron deinstalliert. Hauptprogramm und installierte `uninstall.exe` müssen entfernt sein; die separate Testwelt und gespeicherter RAM bleiben erhalten. Der Test führt die unveränderte Deinstallationsdatei von einer temporären Kopie aus, damit Windows nicht die gerade laufende installierte EXE gegen Löschung sperrt.

**Linux:** Debian-Debugpaket erstellt, mit `dpkg` installiert, dieselben drei Phasen mit der installierten Anwendung unter Xvfb ausgeführt und mit `dpkg` entfernt. Testwelt bleibt erhalten.

**macOS:** Die native Drei-Phasen-Probe hat im Vorlauf [47855231509](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47855231509) bestanden. Das neue DMG wurde erzeugt, aber das anschließende Einhängen scheiterte an der interaktiven Zustimmung zur mitgelieferten GPL-Lizenz. Der Treiber erteilt nun ausdrücklich `Y` über stdin; die Lizenz wurde nicht entfernt. Der vollständige DMG-Lauf (read-only mounten, App in einen neuen Testpfad kopieren, native Phasen, entfernen, Testdaten erhalten) ist noch zu bestätigen.

Zusätzliche lokale Prüfungen: **7 UI-/Skriptverträge und 14 Pythonprüfungen**, Vite-Produktionsbuild und npm-Audit erfolgreich. Davon verwenden die Orchestrierungs-/Skript-Unitprüfungen ausdrücklich Mocktransporte und Paketfixtures; nur die oben genannten nativen CI-Schritte sind echte OS-/Installationsnachweise. Paketinstallations- und Paketdatenpfade müssen neu sein und direkt unter `RUNNER_TEMP` liegen; bestehende/fremde Verzeichnisse werden vor Installationsaktionen abgelehnt. Der eigenständige native Treiber akzeptiert explizit gewählte neue Datenverzeichnisse, niemals ein bestehendes Verzeichnis. Der Debughook ist aus Releasebuilds durch `cfg(debug_assertions)` ausgeschlossen.

Auch ein echter Bedienungsfehler wurde verhindert: Benutzeraktionen bleiben während der nativen Initialisierung gesperrt; die interne Startinitialisierung besitzt einen ausdrücklichen Zugang zum Aktions-Gate. So können frühe Klicks das Laden von Konto und Einstellungen nicht mehr verdrängen. Folgeprüfungen derselben Launcher-Branch-Versionen ersetzen künftig überholte CI-Läufe, statt identische Desktopjobs unnötig weiter aufzureihen.

## Weiterhin ausdrücklich NICHT nachgewiesen

- Echte Microsoft-Anmeldung, Kontospeicherung/Refresh/Logout auf allen OS, OS-Store-Fehlerszenarien.
- Tatsächlicher Nova-Launcher → Minecraft mit echtem Konto → Welt → nach Neustart netzisolierter Offline-Wiederstart. Die vorhandenen Client-Spieljobs verwenden andere vorbereitete Startharnesses.
- Signierte Produktionsinstaller und physische UI-/Bedienungs-/Barrierefreiheitsabnahme auf allen Plattformen. Windows-NSIS- und Linux-Debian-Debugzyklen sind jetzt automatisiert geprüft; der abschließende macOS-DMG-Zyklus ist noch offen. Reale Kontoabläufe bleiben davon getrennt.
- Eigener veröffentlichter Client-/Launcherkanal, signierte reale Upgrades, manipulierte Signaturen/Downgrades über installierte Pakete, Windows-Authenticode oder Apple-Notarisierung.
- Vollständige Fehlerabnahme für Stromausfall, Datenträger voll, OS-Rechtefehler, adversariales Dateisystem sowie alle Abbruch-/Crashzeitpunkte. Die Unit-/Smokeprüfungen sind begrenzte Nachweise.

**Fazit: technisch deutlich weiter und CI-grün, aber nicht „komplett fertig“.** Ein sicherer Release lässt sich nicht durch Browserdesign oder grüne Compilerchecks ersetzen. Eigentümerschritte und verbindliche weitere Abnahme: [RELEASING.md](RELEASING.md). Kein Release wurde durch diese Arbeit veröffentlicht; keine privaten Signierschlüssel erzeugt, im Repository abgelegt oder im Chat angefordert. Zugriff auf Actions-Secretverwaltung wurde mit HTTP 403 abgewiesen.

## Neue bestätigte Desktop-Abnahme: `cdfcc76`

[Launcher-CI 47868902289](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47868902289) ist **vollständig erfolgreich**: Windows, macOS und Linux sowie die separate Versions-Verfügbarkeitsprüfung. Dies ersetzt die oben noch offene macOS-DMG-Bestätigung, nicht die weiterhin offenen Produktions-/Kontonachweise.

- Auf allen drei Plattformen: UI-/Tooltests, Rust-Coretests, native Compilerprüfung und Debugbuild, native Drei-Phasen-Prüfung sowie Wiederholung mit der installierten Anwendung erfolgreich.
- Windows: NSIS; Linux: Debian; macOS: DMG mit GPL-Zustimmung, schreibgeschütztem Mount, kopierter App, nativen IPC-Phasen und Bereinigung. Eigene Testwelt und Nutzereinstellungen bleiben erhalten.
- Neue Phasen prüfen außerdem das gespeicherte lokale Profil `Local_Nova`, den nur für die Sitzung gewählten Namen `SessionOnly` und den anschließenden Start ohne wiederhergestelltes Profil. Ungültige Namen werden abgelehnt; Prozessscan liefert ausschließlich freigegebene Felder und keine behauptete Live-Injection.
- **Dies sind Debugpakete und native IPC-Nachweise, keine signierten Produktionsinstaller, kein realer Microsoft-Login und kein Launcher-zu-Spiel-Offlinewelttest.** Der Prozessscan muss auf einem leeren Runner keine laufende Minecraft-Instanz finden; die Klassifikationsfälle sind zusätzlich Unit-getestet.

Client-Branding-Code `724239d`: [Client-CI 47869426781](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47869426781) vollständig erfolgreich, einschließlich netzisoliertem Entwicklungs- und Produktionsspiel. Dies bestätigt die vorhandenen Spielharnesses, nicht eine manuelle visuelle Gesamtabnahme aller Menüs.

### Stand des getrennten 26.3-Experiments

Der erste Lauf [47869674663](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47869674663) ist **fehlgeschlagen**, unter anderem wegen fehlender GLFW-/Blaze3D-/Authlib-Klassen im Compilerpfad (657 Compilerfehler). Das ist kein bestandener Port und wurde nicht als Erfolg verborgen. Der isolierte Targetpfad verwendet nun fest Loom `1.19.7` statt der unveränderten Default-Toolchain. Der Folgelauf muss erst seine tatsächliche Build- und später Laufzeitkompatibilität belegen. Default-Metadaten bleiben `~26.2`; keine 26.3-Freigabe oder Veröffentlichungsartefakte aus diesem Experiment.

**26.3-Folgeergebnis:** [47870562595 / Code a694a83](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47870562595) läuft mit Loom `1.19.7` und dem dafür erforderlichen, nur experimentell verwendeten Gradle `9.8.0`, scheitert jedoch weiterhin mit 657 Compilerfehlern. Jetzt ausdrücklich sichtbar sind reale API-Unterschiede, etwa `PoseStack.mulPose(Quaternionf)`, `RandomState.create` und private Entity-Felder. Die Toolchainänderung allein genügt also nicht. Der vorangehende Versuch mit Gradle 9.5.1 scheiterte bereits an Looms Mindestversion. Keine weiteren Modulinkremente oder riskanten Massenersetzungen gegen die 26.2-Basis; der 26.3-Port bleibt eine offene, eigene Aufgabe nach der Launcherpriorität.

Die normale 26.2-Clientprüfung für `1e2c389` [47869674583](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47869674583) bestand hingegen alle fünf Jobs, einschließlich beider isolierter Spieljobs und Distributionsvorbereitung. Lokaler letzter Prüfstand: **105 Client-Python-, 16 Launcher-Python- und 8 Node-Tests sowie Vite-Produktionsbuild erfolgreich**. Source-Vertragstests sind keine zusätzlichen Laufzeitnachweise.

## Echte native Launcher-zu-Welt-Abnahme unter Linux: `d4974e3`

[Client-/Distributions-/Launcher-Spiel-CI 47881935008](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47881935008) ist **vollständig erfolgreich: alle sechs Jobs**, einschließlich des neuen `launcher-game-smoke` ([Job 146853979100](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47881935008/job/146853979100)). Das ist erstmals ein tatsächlicher Spielstart **aus dem nativen Nova-Launcher** statt nur aus dem Gradle-Spielharness.

Nachgewiesener Ablauf:

1. Neues ausschließlich für CI erstelltes Datenverzeichnis; vorhandene Verzeichnisse werden abgelehnt. Ein fremder Welt-Sentinel wird angelegt. Die vier Dateien des zuvor gebauten/geprüften Nova-Distributionsartefakts werden durch einen Debughook mit normaler Manifest-/Hashprüfung lokal aktiviert. Dies ersetzt mangels veröffentlichtem Kanal nur den GitHub-Download dieser vier Inputs, nicht den Spielstart.
2. Die echte Tauri-Oberfläche initialisiert sich und stellt `Local_Nova` aus der nicht geheimen Profildatei wieder her. Das UI-Testskript ruft das reguläre **`nova_play`-IPC** auf. Der normale Launcher prüft die verwalteten Dateien, merged die Fabric-/Mojang-Profile und installiert Minecraft-Bibliotheken und Assets in seinem eigenen Cache. Kein Gradle als Spielstarter, keine alternativen Startargumente aus einem vorbereiteten Gradle-Spielcache.
3. Eine **unveränderte Produktions-Client-JAR** lädt durch Fabric; der separate CI-Testmod prüft ihren wirklichen Ursprung und SHA-256, Produktionsmodus und die erwartete OfflinePlayer-UUID von `Local_Nova`. Er erstellt eine lokale Flat-Welt, setzt serverseitig einen Goldblock, prüft ihn und beendet Minecraft regulär. Der Launcher wartet auf den erfolgreichen Kindprozess-Exit.
4. Der gesamte Launcherprozess wird neu gestartet – jetzt mit **`--offline` in einem neuen Netzwerk-Namespace mit ausschließlich Loopback und ohne externe Route**, nach dem Namespaceaufbau wieder als normaler Runner-Nutzer. Der Treiber prüft die tatsächlichen Netzwerkschnittstellen/Routen zusätzlich selbst.
5. Wiederhergestelltes lokales Profil, tatsächlicher zweiter `nova_play`-Aufruf, unveränderte aktive Releaseversion und Clientdateien. Der Testmod öffnet **dieselbe gespeicherte Welt** und prüft erneut die UUID sowie den aus dem ersten Prozess gespeicherten Goldblock auf dem integrierten Server. Beide Spiele enden erfolgreich; `level.dat`, native Ergebnisdateien und beide Spiel-Passmarker müssen vorhanden sein. Die fremde Sentinel-Welt bleibt unverändert.

Evidenzartefakt: `nova-real-launcher-world-evidence-NOT-A-RELEASE`. Der Testtreiber, Weltprüfer und die native Automatisierung sind keine Bestandteile eines normalen Releaseclients; die Launcherhooks sind durch `cfg(debug_assertions)` ausgeschlossen. Die Java-Testklasse liegt ausschließlich im opt-in Testquellbaum und besitzt einen eigenen externen Testmod-Einstiegspunkt.

**Genaue Grenzen:** Linux/Xvfb/Software-Rendering, lokales Testprofil und explizit ausgewähltes Java 25 des Runners. Kein Microsoft-Login, kein authentifizierter Multiplayer, keine automatische Temurin-Neuinstallation und kein Download vom noch unveröffentlichten eigenen GitHub-Releasekanal. Profilauswahl/-validierung/-Speicherung über IPC sind bereits durch die getrennte native Drei-Phasen-Prüfung gedeckt; dieser Weltlauf startet mit einer vorbereiteten nicht geheimen Profildatei. Kein Windows-/macOS-Spielstartnachweis, keine manuelle visuelle/Barrierefreiheitsabnahme oder Produktionssignierung.

Die separate [Desktop-CI 47881935029](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47881935029) für denselben Code bestand Linux und Windows einschließlich Debugpaketen; **macOS wurde abgebrochen**, deshalb ist dieser gesamte Desktoplauf nicht grün. Der vollständig erfolgreiche Drei-Plattform-Nachweis bleibt `cdfcc76` / 47868902289; den neuen abgebrochenen Job nicht als bestanden zählen.

Lokaler Prüfstand dieses Inkrements: **21 Launcher-Python-, 11 Node- und 105 Client-Python-Tests**, Shellsyntax und Diffprüfung erfolgreich. Die Python-/Node-Neuzugänge prüfen Treibersicherheit und IPC-Verträge mit Mocktransport; die oben verlinkte echte native CI ist der Spielnachweis. 26.3 bleibt aufgrund der bereits dokumentierten API-Compilerfehler ausdrücklich nicht unterstützt; keine Modulinkremente.

## Öffentliche Preview `0.1.0-preview.1` für Mod und Launcher

Release-Code: **`2b2da44c94748779b84e22ec1f3e52fe34f7f521`**. [Releaseworkflow 47888337734](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47888337734): **vier Installerjobs und alle sechs Verifikationsjobs erfolgreich**, darunter der tatsächliche netzisolierte Linux-Launcher-Welt-Wiederstart. Gebaut und veröffentlicht:

- Windows x86_64 NSIS (`.exe`), Linux x86_64 Debian/AppImage.
- macOS Intel x86_64 und Apple Silicon aarch64 DMG. Beide auf Intel-macOS-15 gebaut, für Apple Silicon ausdrücklich mit Rust-Target `aarch64-apple-darwin`/Xcode-SDK crosskompiliert; kein Apple-Silicon-Laufzeittest behauptet.
- Unveränderte geprüfte Standalone-Mod für **26.2**, Fabric API, Startprofile und gepinntes Manifest. Entsprechendes Quellarchiv, Lizenz, Installationsanleitung und SHA-256-Listen auf beiden Release-Seiten.
- [Öffentliche Mod-Vorabversion](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/client-v0.1.0-preview.1), [öffentliche Launcher-Vorabversion](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/launcher-v0.1.0-preview.1). Beide ausdrücklich `prerelease=true`, `draft=false`, Tags auf obigem geprüftem Codecommit. Endgültige Asset-URLs und GitHub-SHA-256 für alle Dateien nach Veröffentlichung über API erneut erfolgreich geprüft.

Der Publishjob hielt **vor** der Veröffentlichung an, weil GitHub unveröffentlichte Draft-Assets unter `untagged-*`-URLs führt. Der korrigierte Validator akzeptiert das nur für Entwürfe im eigenen Repository mit exakt passendem Dateinamen. Nach erneuter Prüfung der vollständigen Entwürfe erfolgte die bewusste Veröffentlichung über `gh`; danach bestanden die strikten öffentlichen Tag-/URL-/Digestprüfungen. **Der CI-Publishjob selbst bleibt fehlgeschlagen; nicht den gesamten Lauf als grün ausgeben.** Die hochgeladenen Binärdateien wurden nicht verändert oder neu verpackt.

Im ersten abgelösten Releaseversuch 47886589450 scheiterte der Linux-Java-Installationstest sporadisch an `ETXTBSY` nach asynchroner Extraktion. Behoben durch ausschließlich Linux-spezifisches, begrenztes Wiederholen von *vor erfolgreichem exec* gemeldetem Fehler 26 (höchstens zehn Versuche mit 20-ms-Abstand); JVM-Fehlerexits und andere IO-Fehler werden nicht wiederholt/unterdrückt. Neuer realer Regressionstest hält einen Schreibdescriptor absichtlich offen, prüft vorübergehende Freigabe sowie bleibenden Fehler. Im veröffentlichten Code bestanden die Rusttests aller vier Installerjobs. Kein Ignorieren des fehlerhaften Tests.

Lokale Tool-/Sourceprüfungen nach der Draft-URL-Korrektur: **27 Launcher-Python-, 11 Node-, 105 Client-Python-Tests** erfolgreich. Der Toolfix betrifft nicht die bereits gebauten Releasebinärdateien; die zugehörigen Quellen im Release bleiben unverändert beim tatsächlich geprüften Codecommit.

**Keine neue Gesamtfreigabe:** Betriebssystem-Identitätssignaturen/Notarisierung und Launcher-Selbstupdate fehlen; Preview-Launcher dürfen ausdrücklich Client-Prereleases laden, stabile Launcher weiterhin nicht. Reale Microsoft-Konto-/Windows-/macOS-Spiel-/physische UI-Abnahme und automatische Temurin-Neuinstallation im E2E bleiben offen. 26.3 bleibt inkompatibel, echte Live-Injection fehlt, vollständige Upstream-Parität bleibt unvollständig.

## Automatische Java-Neuinstallation und Profilanlage im echten Spielablauf: `0163712`

[CI 47895826014](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47895826014) ist **vollständig erfolgreich, alle sechs Jobs**. Der tatsächliche native Launcher-Spieljob [146900747479](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47895826014/job/146900747479) erweitert den bisherigen Linux-Nachweis um zwei bisher offene Punkte:

1. **Profilanlage statt vorbereiteter Profildatei:** Erststart ohne Profilpräferenz; sichtbare native UI muss nach ihrer Initialisierung `account=null` melden. Der Treiber ruft den regulären `nova_offline_profile`-Befehl mit `Local_Nova` und `remember=true` auf. Kein direktes Schreiben der Profildatei mehr durch den Testtreiber. Vor dem zweiten Spielstart muss die normale UI-Startinitialisierung das lokale Profil bereits wiederhergestellt haben; der Test legt es nicht erneut an. Die persistierte nicht geheime Profildatei und die erwartete OfflinePlayer-UUID im echten Spiel werden unabhängig geprüft.
2. **Echte automatische Temurin-25-Neuinstallation:** Neues Testdatenverzeichnis ohne Minecraft-/Java-Cache, `settings.java_path` bleibt leer. Keine Java-Installation per Actions-Setup im Launcher-Spieljob; `JAVA_HOME` wird für beide nativen Starts absichtlich auf einen nicht existierenden Pfad gesetzt. Der normale Java-Installer lädt das im Manifest für Linux/x64 gepinnte Temurin-Archiv, prüft dessen SHA-256/Version und startet damit Minecraft. Keine Übernahme des Java-Pfades aus dem Runner oder Gradle-Spielharness.
3. **Nachweis aus der laufenden JVM:** Der separate externe Testmod meldet `ProcessHandle.current().info().command()`, `java.home`, tatsächliche Java-Majorversion 25 und vollständige Runtime-Version. Der Treiber verlangt die echte Programmdatei unter dem richtigen `<temurin-cache>/<manifest-archive-sha256>/.../bin/java` sowie den passenden aktiven Cachezeiger. Pfade außerhalb der eigenen Testdaten, andere Majorversionen und unpassende/mehrdeutige Plattformpakete werden abgelehnt. Ein Cacheordner oder eine Konfigurationseinstellung allein reicht nicht.
4. **Vollständiger Offline-Neustart:** Beide Prozesse enden regulär. Der neue Launcherprozess läuft mit `--offline` im loopback-only Namespace als normaler Nutzer. Dieselbe Welt und der serverseitige Goldblock müssen erhalten sein. Zusätzlich werden Java-Programmpfad, SHA-256 der ausführbaren Datei, Java-Home und tatsächliche Runtime-Version zwischen den beiden Spielen exakt verglichen. Verwaltete Clientdateien, aktive Releaseversion und die fremde Sentinel-Welt bleiben unverändert.

Evidenz im Artefakt `nova-real-launcher-world-evidence-NOT-A-RELEASE`: zusätzlich `managed-java-proof.json` und `launcher-java-create.json`/`launcher-java-restore.json`. Die Dateien enthalten nur CI-Testpfade, Versionen und Hashes, keine Anmeldetokens. Neue netzfreie Python-/Nodeprüfungen testen unter anderem abweichende aktive Java-Zeiger, Runner-/Fremdpfade, falsche Majorversion, fehlende/doppelte Plattformpakete und einen verbotenen eigenen Java-Pfad. Lokaler Prüfstand: **30 Launcher-Python-, 11 Node- und 105 Client-Python-Tests** erfolgreich; nur die oben verlinkte echte CI ist der Laufzeitnachweis.

**Grenzen:** Linux/Xvfb/Software-Rendering und lokales, nicht authentifiziertes Profil. Microsoft-Login/Refresh/Stores, Windows-/macOS-Spielstarts, vollständige physische UI-Abnahme und Signierung bleiben offen. Die vier Client-Verteilungsdateien stammen weiterhin aus dem aktuellen geprüften Buildlauf und werden lokal aktiviert; dieser Test ist kein Downloadtest des veröffentlichten GitHub-Clientkanals. Java kommt tatsächlich über den normalen Downloadpfad aus dem gepinnten offiziellen Paket. Der Hashvergleich ist ein begrenzter Test auf unveränderte JVM-Dateien zwischen den beiden Läufen, keine Sicherheitszertifizierung des gesamten Dateisystems.

Der veröffentlichte Preview-Release `0.1.0-preview.1` und seine beiden Tags bleiben **unverändert auf `2b2da44`**. Dieses Inkrement erweitert ausschließlich die Entwicklungsabnahme und den separaten Testtreiber; keine neue Veröffentlichung oder Freigabe von 26.3/Live-Injection/weiteren Modulen.
