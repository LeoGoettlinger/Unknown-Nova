# Ohne eigenen Server / Offline-Abnahme

## Verifizierter begrenzter Zoom-Scroll-Teilschritt

Nur vorhandenes Zoom/Input-/Kamera-System erweitert, kein neuer Netzwerkpfad/Companion-Server. Beide netzisolierten Spieljobs verlangen zusätzlich `zoom-scroll-game-pass.txt` nach synthetischen registrierten GLFW-Scrollcallbacks, tatsächlicher Kamera-FOV-Komposition und Hotbar-/Guardprüfungen. [CI 47655331372](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47655331372) alle vier Jobs auf `1d59425` bestanden. Produktions-JAR unverändert aus demselben Build, externer Treiber; keine physische Geräte-/Offline-Gesamtzertifizierung. [Details](ZOOM-SCROLL.md).

## Verifizierter begrenzter Fullbright-Teilschritt

Donut-Preset im bestehenden Fullbright ohne neue Netznutzung/Backend-/Servermodpflicht. Beide netzisolierten Spieljobs verlangen zusätzlich `fullbright-game-pass.txt` nach tatsächlichem Lightmap-Extractor-Tick/Extract, Custom/Donut-/Xray-/Updateflagprüfungen, unveränderten gespeicherten Gammawerten und leeren lesenden Client-/Servereffektsamples. [CI 47653689745](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47653689745) alle vier Jobs auf `88d1d7b` bestanden. Originaloption/Settings werden durch Testcleanup wiederhergestellt; dies ist kein Effekt-/Pixel-/Offline-Gesamtzertifikat. [Details](FULLBRIGHT.md).

## Verifizierter begrenzter Niederschlags-Teilschritt

Spectre Sky bekommt rein visuelle Server/Clear/Rain/Snow-Spalten mit Stärke und No-Render-Vorrang. Kein neuer Netzwerkpfad oder Companion-Server; Client-/Server-Wettergetter und Spielregeln bleiben unverändert. Beide netzisolierten Spieljobs verlangen jetzt zusätzlich `precipitation-game-pass.txt` nach tatsächlicher Rendererextraktion und lesenden Client-/Serverwetterprüfungen. [CI 47651119462](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47651119462) hat alle vier Jobs auf Code `a68dc3f` bestanden; keine neue Offline-Gesamtzertifizierung. [Umfang und Prüfgrenzen](PRECIPITATION.md).

## Verbindliche Bedeutung

- Unknown Nova soll als Fabric-**Client-Mod** in Minecraft **26.2 / Java 25** laufen, ohne eigenen Webservice, Lizenzserver, Mod-Server oder verpflichtenden Launcher-Backend-Dienst.
- Einzelspieler nutzt Minecraft-intern einen integrierten Server. Das ist kein zusätzlicher Server, den der Benutzer einrichten muss.
- Ein externer Minecraft-Server ist nur nötig, wenn der Benutzer Multiplayer spielen möchte. Die Mod muss dafür nicht auf dem Server installiert werden. Funktionen unterliegen weiterhin den Regeln und Möglichkeiten der Spielwelt; ein Client kann keine fehlenden Serverfunktionen ersetzen.
- „Ohne eigenen Server“ ist nicht gleich „erstmalige Installation ohne Internet“. Spieldateien, Fabric, Fabric API, Java und ihre Abhängigkeiten müssen bereits legal vorhanden sein. Offline-Nutzung ist kein Ersatz für einen gültigen Spielbesitz oder die offizielle Anmeldung.

## Geprüfte Quellstellen und noch offene Netznutzung

| Funktion | Zweck / Netzwerk | Default / Grenze |
|---|---|---|
| Client-Entrypoint | Fabric-Clientinitialisierung, Module, UI, lokale Konfiguration | Kein Nova-Backend-Endpunkt hinzugefügt; kein Server-Entrypoint. Keine Laufzeit-Netzwerkaufzeichnung durchgeführt. |
| Microsoft-/Session-Anmeldung | Microsoft Live, Xbox, Minecraft Services zur ausdrücklich gestarteten Anmeldung/Profilvalidierung | Online-Funktion. Übernommene lokale Tokenablage unverschlüsselt; wird nicht migriert. |
| Skin Change | Mojang-Profil-/Sessiondienste und zurückgelieferte Skin-URLs | Nur bei entsprechender Nutzung. Nicht für Offline-Abnahme aktivieren. |
| Media Player | YouTube/SoundCloud; JCEF/Chromium kann beim ersten Start seine Laufzeit herunterladen | Fensteröffnen bleibt lokal; explizites Go/YouTube/SoundCloud erlaubt Chromium samt möglichem Download. Gepinnter MCEF-Entrypoint im Quelltext geprüft; Paketvertrag und netzisolierter Entwicklungs-Smoke-Test ergänzt (Details unten). Produktions-/Plattformabnahme weiterhin offen. |
| Desktop-Medien-HUD | Lokale System-Mediensitzung und optional Lyrics-Suche | `Lyrics Online` ist in Modul und Service jetzt standardmäßig aus. Bereits vorhandene Nova-Konfigurationen werden nicht heimlich umgeschrieben; Import aus Spectre setzt den Wert aus. |
| Online-Lyrics | Track-/Künstlerdaten an `lrclib.net` | Nur nach expliziter Aktivierung; optional. Ausschalten beendet laut Quellpfad Online-Nutzung, noch per Mitschnitt zu verifizieren. |
| Proxyprüfung | Verbindung durch den gewählten Proxy zu `1.1.1.1:443` | Benutzeraktion/Proxy-Funktion; nicht für Offline-Abnahme aktivieren. Proxy-Passwörter werden nicht migriert. |
| Module für einen bestimmten Spielserver | In-Game-Befehle/Interaktionen, z. B. serverbezogene Donut-Funktionen | Keine Funktionszusage im Einzelspieler; für UI-Erreichbarkeit von ihrer tatsächlichen Verfügbarkeit unterscheiden. |
| Anti AFK | Jump/Swing und optional sichtbarer Client-Spin; normale Vanilla-Spielkommunikation, kein neuer Webdienst | Spin Default aus; Aktivierung nicht persistent. Keine Chat-/Hotbar-/Strafe-Aktionen. [Umfang und Tests](ANTI-AFK.md). |
| Addons | Installierter fremder Fabric-Code | Beliebiger Code; nicht von diesem Testumfang abgedeckt. |
| Vorhandener LiquidLauncher | LiquidBounce-API, Buildauswahl, Marketplace, Updates, Anmeldung | Noch **kein Nova-Launcher**. Nicht für Nova-Offline-Abnahme verwenden. |

Dies ist eine Übersicht eigener bekannter Pfade, **keine vollständige Firewall-Allowlist**. Bibliotheken, Minecraft, Redirects, eingebettete Webseiten und fremde Mods können weitere Verbindungen verwenden. Der historische `SECURITY-REPORT.md` gilt nur für die dort beschriebene Spectre-Version, nicht pauschal für Nova.

## Manuelle Abnahme – bisher nicht ausgeführt

Für jeden Durchlauf OS, CPU-Architektur, JDK-/Minecraft-/Loader-/API-Version, Git-Commit, JAR-SHA-256, Schritte und tatsächliches Ergebnis protokollieren. Keine Kontentokens, privaten Weltstände, Screenshots mit Geheimnissen oder vollständigen Konfigurationsordner veröffentlichen. Nur Wegwerf-Welten verwenden.

| Fall | Durchführung | Erwartung / Freigabekriterium | Stand |
|---|---|---|---|
| Frischer Start | Neue isolierte Instanz mit bereits installierten Zielabhängigkeiten; nur Nova und Fabric API | Titelmenü, Right Shift und Modulregistrierung ohne Nova-Dienst erreichbar; keine Mixin-/Classloading-Fehler | OFFEN |
| Kein eigener Backend-Server | Alle nicht offiziellen Dienste blockieren, Netzwerk beobachten; Browser/Lyrics/Skins nicht aktivieren | Keine Pflichtabfrage an Maintainer-/Nova-/LiquidBounce-Dienste | OFFEN |
| Vollständig offline | Nach Vorbereitung Netz trennen; frische Nova-Konfiguration, bestehende gültige lokale Spielsitzung | Start und lokale Welt funktionieren; fehlende Medienlaufzeit blockiert nicht das ganze Spiel | OFFEN |
| Erstlauf ohne Browsercache | Noch kein `config/unknown-nova/media/runtime`, Netzwerk blockiert, Player geschlossen halten | Keine Browserdownload-Pflicht beim normalen Start. Falls MCEF dies erzwingt: Integration ändern, keine Offline-Freigabe | Entwicklungs- und Produktions-JAR-Smoke-Test bestanden; Launcher-/Kontositzungsabnahme OFFEN |
| Offline-Fehlerbehandlung | Player/Lyrics ausdrücklich offline öffnen/aktivieren | Verständlicher Fehler, kein Hängen/Crash; Schließen und normales Weiterspielen möglich | OFFEN |
| Einzelspieler | Neue flache Creative- und Survival-Welt öffnen, Module zunächst aus | Grundspiel und UI funktionieren, kein externer Server nötig | Creative-Start im Entwicklungs- und Produktionsmodus bestanden; Survival/Bedienabnahme OFFEN |
| Double Jump | Modus wählen, Boden berühren, abspringen, einmal neu Jump drücken, danach erneut drücken | Genau ein Zusatzsprung pro Landung; gehaltene Taste/Keyrepeat gewährt keinen weiteren | Client-Eventmatrix und natürlicher Physikbogen bestanden; echte Geräte/manuelle Abnahme OFFEN |
| Eingabegeräte | Jump auf Tastatur, dann Maus binden; GUI öffnen/schließen, Fokus verlieren | Kein doppelter Extrasprung über zwei Eingabepfade; keine Sprünge beim Bedienen eines Menüs | OFFEN |
| Moduswechsel | Free verwenden, in der Luft nach Double Jump wechseln | Kein durch Moduswechsel geschenkter Zusatzsprung; Maintain Level nur Free | Kontrollierte Client-Eventmatrix für Free → Double/Double-Hold bestanden; vollständige Abnahme OFFEN |
| Reset | In der Luft deaktivieren/aktivieren, sterben/respawnen, Welt/Dimension wechseln | Budget wird zurückgesetzt; kein übertragener Sprung ohne neuen Bodenkontakt | Deaktivieren/Reaktivieren kontrolliert geprüft; Death/Welt-/Dimensionswechsel OFFEN |
| Konkurrierende Bewegung | Fly, Freecam, Elytra, Spectator, Reiten, Air Jump, Auto Jump, Anti Void und Fast Climb gezielt kombinieren | Kein unerwartetes Überschreiben von Bewegung/Eingaben; Guards prüfen; sonst Konflikt explizit lösen | OFFEN |
| Migration | Synthetische Legacy-Dateien, Dry-run/Apply, Neustart, Rollback ohne/mit Änderungen | Original unverändert, getrennte Pfade, keine fremden Dateien überschrieben; dokumentierte Verweigerungen | Python-Dateisystemtests vorhanden; Spieltest OFFEN |
| Spectre parallel | Beide Test-JARs installieren | Fabric weist auf inkompatible Kombination hin, statt beide Pakete/Mixins zu laden | OFFEN |
| Betriebssysteme | Unterstützte Windows-/Linux-/macOS-Architekturen einzeln starten | UI, Eingabe, natives ImGui/MCEF und Speicherpfade geprüft; keine pauschale Plattformzusage | OFFEN |

**Keine Veröffentlichung als fertiger Offline-Gesamtclient, solange diese Abnahme und die übrigen Planpunkte offen sind.**

## Browser-Abgrenzung und automatischer Smoke-Test (neuer Teilstand)

### Bewusste Online-Aktion statt Download beim Fensteröffnen

- Das Öffnen des Media-Player-Fensters ist jetzt eine passive lokale Aktion. Erst **Go**, **YouTube** oder **SoundCloud** nach erfolgreicher URL-Prüfung erlaubt das Starten von Chromium. Der Fensterhinweis nennt den möglichen Laufzeitdownload.
- **Close**, normales Schließen ohne Pin und **Stop player** widerrufen die Freigabe. Ein später erneut geöffnetes, gestopptes Fenster benötigt wieder eine Navigationsaktion. Ein bereits bewusst gepinnter Player bleibt bis Stop/Schließen online.
- Ein generationsbasierter Gate verwirft verspätete Initialisierungs-Callbacks nach Stop, Schließen oder Spielende. Das verhindert, dass eine alte Anfrage in einem später geöffneten Fenster einen Browser erzeugt.
- **Grenze:** Ein ausdrücklich gestarteter `CefAppBuilder.build()`-Download lässt sich mit der aktuellen Bibliothek nicht zuverlässig abbrechen. Stop unterdrückt den Browser/Seitenstart, garantiert aber keinen sofortigen Netzwerkabbruch eines bereits laufenden Installers. Der Runtime-/Profilcache bleibt erhalten. Kein nachträgliches Löschen fremder Daten.
- `mediaChecks` prüft die echte Gate-Logik isoliert (Default aus, einmalige Anfrage, Stop, veraltete Rückmeldung, neue Generation und endgültiges Shutdown). Diese Helfertests laden weder Minecraft noch Chromium.

### MCEF-Quellprüfung und Prüfung des tatsächlichen Pakets

Geprüfte Referenz: [MCEF Modern, MC-26.2-Commit `df61843bfee919c218192335906cc15aff2a9f7d`](https://github.com/DimasKama/mcef-modern/tree/df61843bfee919c218192335906cc15aff2a9f7d), dessen `gradle.properties` zur eingebetteten Version `0.3.3+mc26.2.jcef146.0.10` passt. Die dortige `fabric.mod.json` registriert nur den Client-Entrypoint `MCEFModern`; dieser registriert einen Shutdown-Handler, startet aber keinen Browser. Die ebenfalls vorhandene Klasse `MCEFModernPreLaunch` ist dort **nicht** als Entrypoint registriert. Eine vorhandene Klasse ist kein Beleg dafür, dass sie ausgeführt wird.

Zusätzlich prüft `verify-release.py` die **wirklich eingebettete JAR** auf genau diese Version und Entrypoint-Metadaten und protokolliert ihren SHA-256. Das schützt vor einer bloßen Annahme über Upstream `master`, ersetzt aber weder einen vollständigen Bytecode-/Native-Audit noch einen Laufzeittest. Die MCEF-Abhängigkeit bleibt enthalten, weil `VideoBrowser` deren Renderer erbt; sie wird nicht blind entfernt oder umgeschrieben.

### Automatischer netzisolierter Entwicklungsstart

Der neue CI-Job `offline-smoke` bereitet Abhängigkeiten/Spieldateien online vor, **ohne das Spiel auszuführen**. Erst danach startet er eine frische Wegwerf-Instanz mit Software-Rendering/Xvfb und `--offline` in einem Linux-Netzwerk-Namensraum, der nur Loopback und keine Routen enthält. Gradle und Spiel laufen darin wieder als normaler Runner-Benutzer. Loopback bleibt für Gradle und Minecrafts integrierten Einzelspieler-Server verfügbar; externe Verbindungen sind nicht verfügbar.

Der opt-in Harness (`-PofflineSmokeTest`, getrennt unter `src/offlineSmokeTest`) verlangt: Titelmenü, gefüllte Modulregistry, neue lokale Creative-Welt, geöffneter Workspace, passiv geöffnetes/geschlossenes Player-Fenster und keine angefragte Browserinitialisierung. Nur nach allen Schritten schreibt er `offline-smoke-pass.txt`; Timeout, Fehler und fehlender Marker schlagen fehl. Keine Authentifizierung, Kontendaten, Multiplayer-Verbindung oder Benutzerspielstände sind Bestandteil dieses Tests. Produktionsmetadaten und Paketprüfung verbieten den Test-Entrypoint im normalen Artefakt.

**Status und exakter geprüfter Commit:** [VALIDATION.md](VALIDATION.md). Ein vorbereiteter Entwicklungsstart allein ist keine Abnahme eines installierten Produktions-JARs, einer gültigen Offline-Kontositzung, des Launchers, sämtlicher Module oder aller Betriebssysteme. Auch ein grüner Smoke-Test würde diese Freigaben nicht ersetzen.

## Zusätzlicher Test der unveränderten Produktions-JAR

`production-offline-smoke` ergänzt den Entwicklungsstart, ersetzt ihn aber nicht:

1. Der separate CI-Job lädt **aus demselben Workflow-Lauf** `unknown-nova-development-client` herunter und vergleicht die beiden JARs mit `SHA256SUMS.txt` des Build-Jobs. Damit werden versehentliche Verwechslungen/Änderungen erkannt, keine signierte Herkunft oder allgemeine Sicherheit bewiesen.
2. Looms `ClientProductionRunTask` startet Minecraft/Fabric ohne Entwicklungsmodus. Als Nova-Eingabe ist ausschließlich die heruntergeladene Haupt-JAR erlaubt, nicht `sourceSets.main.output`, ein Dev-Klassenverzeichnis oder eine im Testjob neu gebaute Nova-JAR. Fabric API kommt als gepinnte zusätzliche Mod hinzu; Nova bringt die gepackten Bibliotheken mit.
3. Die Fahrbefehle liegen in einer **separaten Test-Mod-JAR** (`unknown-nova-offline-harness`), mit eigener Metadatei und Abhängigkeit auf Nova. Dafür wird der gemeinsame Harness in einem eigenen `productionSmoke`-SourceSet kompiliert. Weder Nova-Metadaten noch Nova-JAR werden verändert; das Testpaket gehört nicht zur normalen Distribution.
4. Eine Online-Vorbereitung löst die Launch-Inputs einschließlich Assets auf. `-PprepareProductionSmoke` stoppt die Task vor ihrem Spielstart. Der eigentliche Lauf verwendet anschließend denselben netzisolierten, unprivilegierten Linux-Pfad wie der Entwicklungstest, mit **frischer, getrennter** Instanz unter `build/production-offline-instance`.
5. Vor dem ersten Testtick verlangt der Harness `FabricLoader.isDevelopmentEnvironment() == false`, einen Nova-Ursprungspfad exakt auf die erwartete heruntergeladene JAR, übereinstimmenden SHA-256 und eine davon getrennte Test-Mod. Danach gelten dieselben Titel-/Creative-Welt-/Workspace-/passiven-Player-/Browser-nicht-gestartet-Prüfungen. Der Passmarker enthält Modus, Artefaktnamen und SHA-256.

Die Task ist nur mit `-PproductionOfflineSmoke` verfügbar und darf nicht mit den alten Smoke-Modi kombiniert werden. Normales `build` verpackt den zusätzlichen SourceSet nicht. CI-Nachweise heißen `unknown-nova-production-offline-evidence` (Vorbereitungs-/Startlog, Passmarker und Instanzlog). **Bestanden:** [CI-Lauf 47543374125](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47543374125), Code `20ab6c9469721a7bb7893b2cb4e88fcdf7695c25`. Der exakte Umfang steht in [VALIDATION.md](VALIDATION.md).

**Weiterhin kein Launcher-/Kontentest:** Die Produktions-Task nutzt Fabric `KnotClient` mit `fabric.addMods`, keinen installierenden Endnutzer-Launcher. Ein zusätzlicher Testtreiber und eine synthetische, nicht authentifizierte Sitzung steuern die Wegwerf-Welt. Der Test belegt bei Erfolg den getesteten Produktions-JAR-Ladepfad, nicht Microsoft-Anmeldung, rechtmäßigen Offline-Kontocache, `mods/`-Installation durch einen Launcher, Survival/Combat, sämtliche Module, visuelle Donut-Gleichheit oder Windows/macOS. Diese Abnahmen bleiben separat offen.

## Erweiterung: Air-Jump-Szenarien im selben Spieltest

Seit Code `e49e5e86bfa53f3dcb5e91782d3a70ccb42ab8f9` verlangen beide Spieljobs nach dem bisherigen Start-/UI-Pfad auch kontrollierte Air-Jump-Eventchecks und einen natürlichen Client-Sprung-/Landebogen in einer flachen Creative-Wegwerf-Welt. `air-jump-game-pass.txt` ist zusätzlich zwingend und liegt in beiden Evidenzartefakten; auch der allgemeine Passmarker entsteht erst nach diesen Checks. [CI 47548316493 bestanden](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47548316493). Die Produktions-JAR bleibt unverändert; die Erweiterung liegt im separaten Testtreiber. Exakter Umfang und wichtige Geräte-/Physikgrenzen: [MOVEMENT.md](MOVEMENT.md), [VALIDATION.md](VALIDATION.md).

## Erweiterung: opt-in Anti-AFK-Client-Rotation

Seit Code `7922d167808beaf53fe0ea19aecd5f6c77c2b4de` verlangen beide Spieljobs außerdem die Anti-AFK-Client-Spin-/Guard-/Timer-Matrix und einen echten PRE-Tick. `anti-afk-game-pass.txt` ist zusätzlich zwingend und liegt in beiden Evidenzartefakten; der allgemeine Passmarker entsteht erst danach. [CI 47550349142 bestanden](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47550349142). Eingaben/Fokuscallbacks und lange Tick-Intervalle sind im Kontrollteil simuliert; keine vollständige Fokus-/Dauerabnahme. Der Funktionsport benötigt keinen eigenen Dienst; der sichtbare Blickwinkel und andere normale Spielaktionen können von Vanilla über eine gewählte Minecraft-Verbindung übertragen werden. [Bedienung und Grenzen](ANTI-AFK.md).

## Erweiterung: Fast-Climb-/Speed-Timerzuständigkeit

Seit Code `afa85f2529b09a53988c7d2a9963561df963cfdf` verlangen beide Spieljobs außerdem die kontrollierte Fast-Climb-Leiter-/Timer-Matrix und eine isolierte Instanz der tatsächlich injizierten Vanilla-Timerklasse. `fast-climb-game-pass.txt` ist zwingend in beiden Evidenzartefakten; der allgemeine Passmarker entsteht erst nach dieser Phase. [CI 47552739750 bestanden](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47552739750). Die Leiter und Teleports stammen vom integrierten Vanilla-Server; die Prüfung setzt kontrollierte lokale Key-/Kollisionszustände und simuliert Fokus über den vorhandenen GLFW-Callback. Keine natürliche Langzeit-/Geräteprüfung. Der neue Timer benötigt keinen Begleitdienst und ändert nicht die Server-Tickrate. [Bedienung und genaue Grenzen](FAST-CLIMB.md), [Prüfprotokoll](VALIDATION.md).

## Erweiterung: Anti-Void-Jump und natürlicher Fall an der unteren Weltgrenze

Seit Code `94aa3572bb909e1f2a06d39e78e3f31412eb60aa` verlangen beide Spieljobs eine kontrollierte Anti-Void-Grenzwert-/Guardmatrix und einen natürlichen Fall in einen auf dem integrierten Server freigeräumten Creative-Schacht. Passive PRE-Beobachter verlangen den registrierten lokalen Sprungimpuls beim Grenzübertritt und dessen Fortbestand nach der Vanilla-Physik. `anti-void-game-pass.txt` ist in beiden Evidenzartefakten zwingend; der allgemeine Passmarker entsteht erst danach. [CI 47566786094 bestanden](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47566786094). Kein neuer Begleitdienst. Der natürliche Clientimpuls ist ausdrücklich kein Survival-/Serverakzeptanznachweis und keine Rettungsgarantie; Flight-Modus fehlt weiterhin. [Bedienung/Testgrenzen](ANTI-VOID.md), [Prüfprotokoll](VALIDATION.md).

## Erweiterung: echte Todes-/Respawn-Folgen und optionaler Delay

Seit Code `ec685b50d7f8ab33f9318dfeb7d13b8973609f75` verlangen beide Spieljobs zwei echte Vanilla-`/kill`-/Todesbildschirm-/Serverrespawn-Folgen samt 0/20-Tick-Delay, Screen-/Disable-Abbruch und passiver Zählung der `PERFORM_RESPAWN`-Anfragen. Vor dem zweiten Kill werden mindestens 100 tatsächliche Server-Ticks nach dem ersten Respawn abgewartet, ohne Vanilla-Schutz zu verändern. `auto-respawn-game-pass.txt` ist in beiden Evidenzartefakten zwingend, der allgemeine Passmarker entsteht erst nach dieser Phase. [CI 47568505647 bestanden](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47568505647). Keine neue Netzwerkquelle oder neuer Serverdienst; ausschließlich Vanilla-Einzelspieler. Kein natürlicher Survival-/Combat-/Hardcore- oder Endnutzerkontotest. [Bedienung/Ticksemantik und Grenzen](AUTO-RESPAWN.md), [Prüfprotokoll](VALIDATION.md).

## Erweiterung: lokales Donut Progress HUD

Seit Code `acf8712ce0221840d6976cf9a7426f5bddf645fe` verlangen beide Spieljobs nach den bisherigen Szenarien registrierte Progress-HUD-Aktionen, echten monotonen Zeitablauf und eine gezielte Geometrieprobe innerhalb eines realen ImGui-Frames. `progress-hud-game-pass.txt` ist in beiden Evidenzartefakten zwingend; der allgemeine Marker entsteht erst danach. [CI 47570446608 bestanden](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47570446608). Kein neuer Dienst/Download/Pakettyp; Timer und manuelle Zähler sind vollständig lokal, die Timer starten nicht selbst. Der Test ist keine Screenshot-/Lesbarkeits-/Eingabegeräte- oder vollständige normale Provider-Zeichenpfadabnahme. [Bedienung/Restzeit-Speichergrenzen](PROGRESS-HUD.md), [Prüfprotokoll](VALIDATION.md).

## Erweiterung: explizite lokale Timer-Snapshots

Seit Code `58bec076a4160527b7af224ccbcffc9093346000` enthält die zwingende Progress-HUD-Phase zusätzlich echte lokale Save/Restore-Aktionen, frische unregistrierte Objektkonstruktion mit pausiertem Restore und Schutz gegen einen absichtlich extern veränderten Snapshot. Beide netzisolierten Jobs und Datei-/Schema-/Clockchecks bestanden ([CI 47571864244](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47571864244)). Derselbe `progress-hud-game-pass.txt` entsteht nur nach allen erweiterten Checks, allgemeiner Passmarker danach. Die optionale Datei `config/unknown-nova/progress-timers.json` wird nicht automatisch angelegt oder geladen; kein Serverdienst oder neuer Netzverkehr. Die Objektneukonstruktion ist kein echter Minecraft-Prozessneustart. Dateisystem- und Plattformgrenzen: [PROGRESS-SNAPSHOTS.md](PROGRESS-SNAPSHOTS.md), [Prüfprotokoll](VALIDATION.md).

## Erweiterung: expliziter Progress-HUD-Positionseditor

Code `2d4901186366ca632331ea00bcfd20bc4ebe72b8` erweitert dieselbe zwingende Progress-HUD-Phase um die registrierte Editoraktion bei deaktiviertem Modul, synthetische Screen-Maus-/Tastaturereignisse, 1/10-Displaypixel-Schritte, Drag/Release, Reset, Subprozent-Setting-Rundlauf, unveränderte pausierte Timer und Rückkehr zum vorherigen Screen. Beide netzisolierten Jobs sowie Java-25-Helfer-/Build-/Paketchecks und 82 Python-Tests bestanden ([CI 47574807967](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47574807967)). Die tatsächliche ImGui-Geometrie des normalen Renderer-Editorzweigs wird zusätzlich geprüft; der Pflichtmarker entsteht erst danach. Kein neuer Dienst/Download/Server oder Timer-Autostart; Position speichert sich in der bestehenden Modulkonfiguration, nicht in einer weiteren Datei. Kein Test echter Eingabegeräte/GLFW-Ereignisse, keine Screenshot-/Lesbarkeits-/vollständige Zeichenreihenfolge-/Plattformabnahme. [Bedienung](PROGRESS-HUD.md), [Prüfprotokoll](VALIDATION.md).

## Erweiterung: Editor-Fokus-/GLFW-/Fensterprüfung

Code `97633275ad4f4bc918d67a02d4dae25644ace455` verlangt vor demselben Progress-HUD-Pflichtmarker zusätzlich synthetische **registrierte GLFW-Tastaturcallbacks**, beobachteten Fokusverlust über einen echten Screen-Tick und native Fensteränderung 960×640 → 880×600 → 960×640. Beide netzisolierten Spieljobs samt 85 Python-Tests, Java-25-Build/erweiterten Maskottchen-/Helfer-/Paketchecks bestanden ([CI 47631402832](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47631402832)). Fokusverlust beendet Ziehen, inaktive Editor-Eingaben ändern nichts; Refokus setzt den Grab nicht fort. Timer-/Modulzustand bleiben unverändert, Fokus/Fenstergröße werden wiederhergestellt. Dabei aufgedeckter Workspace-Renderabsturz durch fehlende Progress-HUD-Maskottchen-Art behoben; keine neue Netzwerkquelle oder serverseitige Installation. Callbacks bleiben synthetisch, keine Hardware-/OS-Tastatureingaben oder vollständige Plattform-/Vollbild-/DPI-Abnahme. [Bedienung](PROGRESS-HUD.md), [Prüfprotokoll](VALIDATION.md).

## Erweiterung: lokale Time-Changer-Vorgaben

Code `3087df50c25a0736969750c7efe5944ef20681d8` erweitert das bestehende Modul um sechs LiquidBounce-Zeitvorgaben und Live-Serverzeit-Durchleitung bei erhaltenem Custom-Default. Projektion ausschließlich im aktuellen clientseitigen Overworld-Uhrgetter, kein neuer Mixintarget, Paket-/Serverzeit-Schreibpfad, Dienst oder Download. Beide netzisolierten Spieljobs verlangen jetzt zusätzlich **`time-changer-game-pass.txt`** vor dem allgemeinen Marker: echte registrierte Getter, mindestens zwei fortschreitende Vanilla-GameTime-Pakete, unveränderter Clientuhr-/GameTime-Zuwachs nach der Projektion, Disable ohne Rücksprung und lesende Serveruhr-/GameTime-Samples. Fixture erzeugt keine Zeitpakete/Serverbefehle oder Clock-Updates. 89 Python-Tests, Java-25-Build/Helfer-/Paketprüfung und beide Spieljobs bestanden ([CI 47641743884](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47641743884)). Keine serverseitige Modinstallation; der bereits verwendete Vanilla-integrierte Server genügt. Der Test ist keine visuelle Tageslicht-/Mondphasen- oder Multiplayer-/Plattformfreigabe. [Bedienung/Scope](TIME-CHANGER.md), [exakte Evidenz samt Testkorrektur](VALIDATION.md).
