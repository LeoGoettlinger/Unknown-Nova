# Unknown Nova – Entwicklungsplan

Projektleitung: SampleCraft. Ziel: ein Fabric-Client für Minecraft **26.2** mit Donuts UI, zusammengeführten Funktionen und einem auf LiquidLauncher basierenden Launcher. Der aktuelle Stand ist ein **unfertiger Entwicklungsstand**, kein fertiger gemeinsamer Client.

## Aktuelle Priorität: Launcher vollständig vor weiteren Modulports

**Nutzerentscheidung:** Launcher zuerst komplett fertigstellen; weitere Modul-Erweiterungen pausieren.

- [x] Aktiven LiquidBounce-GUI-/API-Pfad durch eigene Nova-Oberfläche/-Kommandos ersetzt; Minecraft-/Fabric-/Java-Kern von LiquidLauncher weiterverwendet. Eigene App-ID, Icons, isolierte Instanz-/Release-/Cachepfade.
- [x] Repositorygebundener Client-Releasekanal, Manifest-/Dateiprüfungen, Staging/atomarer aktiver Zeiger und Downgrade-/Sequenzschutz implementiert. Keine fremden Mods/Saves gelöscht; kein Nova-Backend.
- [x] Microsoft-Device-Code, optionale OS-Tokenablage ohne Klartext-Fallback, Einstellungen, Start-/Stop-/Protokollpfade und explizite Offline-Vorbereitung implementiert. **Live-Abnahme noch offen.**
- [x] Getrennte manuelle Workflows für verifizierte Client-Releaseentwürfe und native Launcherpakete, eigener signaturpflichtiger Selbstupdatepfad, erste UI-/Releasebuilder-/Rust-Coretests und Linux-/Windows-/macOS-CI ergänzt. **Codecommit `498f24e`: alle drei nativen CI-Jobs grün, einschließlich Linux-Fenster-/IPC- und Debian-Installations-/Deinstallationsprobe. Keine Produktfreigabe.**
- [x] Client-Regression und echte Distributionsvorbereitung auf `498f24e`: alle fünf CI-Jobs grün; keine Veröffentlichung. [Detaillierte Nachweise und verbleibende Grenzen](launcher/VALIDATION.md).
- [x] Launcher-Abnahme erweitert: RAM-/Java-Eingabevalidierung, persistierte Einstellungen und vier native Offline-Sperren über drei echte Prozessstarts; Windows-NSIS- und Linux-Debian-Debuginstallation/-deinstallation auf `e419e8e` grün. Frühe Benutzeraktionen während Initialisierung gesperrt. macOS-DMG-Gesamtlauf weiterhin zu bestätigen; keine Produktfreigabe. [Aktualisierte Nachweise](launcher/VALIDATION.md).
- [ ] Eigene Signierschlüssel/Releasekanäle durch Eigentümer konfigurieren; Agent-Verbindung darf Actions-Secrets nicht verwalten (403). Keine fremden Schlüssel wiederverwenden oder private Schlüssel im Chat abfragen.
- [ ] Installer, reale Konto-/OS-Speicher-/Updatefolgen und Launcher→Minecraft→Offline-Neustart abnehmen. [Verbindlicher Freigabeweg und offene Punkte](launcher/RELEASING.md).

## Verifizierter Teilschritt: optionale Meteor-Zoom-Scrollempfindlichkeit

- [x] Bestehendes Zoom um Scroll response Legacy (Default, altes sign-only Raster exakt erhalten) / Scaled und bedingte Sensitivität 0…3 erweitert. Scaled wertet Rad-/Touchpad-Deltas exponentiell aus; 0 gibt Zooms Scrollbesitz frei. Keine neue Taste/Registry, alte Zoom-/Smoothness-/Holddefaults erhalten.
- [x] Nur aktiver Spieler/Welt ohne Menü/Overlay/Pause/Fokusverlust darf Scrollziele verändern. Bestehender Mousehook zwingend, Zoom-vor-Freecam-Reihenfolge und 1.1…50-Grenzen erhalten; am Limit kein Hotbar-Leak.
- [x] Reine Grenz-/Kompatibilitätschecks und registrierte GLFW-Scroll-/echte Kamera-FOV-/Hotbar-Spielchecks ergänzt. **101 Python-Tests**, Java-25-Build/Helfer-/Paketchecks und beide netzisolierten Spieljobs im [CI 47655331372 bestanden](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47655331372) (Code `1d59425`, **120 Module / 845 Controls**). [Details](unknown-nova/integration/ZOOM-SCROLL.md).
- [ ] Vollständiges Meteor-Zoom, physische Geräte-/Smoothing-/Kamera-/Weltwechsel-/Plattformabnahme und Launcher bleiben offen.

## Verifizierter Teilschritt: Donut-Fullbright im gemeinsamen Modul

- [x] Bestehendes Fullbright um Modus **Custom** (alter Default Gamma 8 / 1…16 / .5) und **Donut** (Lightmap-Gamma 1000) erweitert. Gamma nur Custom sichtbar und erhalten; keine zweite Registry/Taste oder automatische Aktivierung.
- [x] Vorhandenen Lightmap-Tailhook behalten, Xray-Vorrang/No-Render-Koexistenz erhalten. Aktive und erste freigegebene vollständige Vanilla-Extraktion zum Update markiert; kein Umgehen des Clean-Early-Return, Rückkehr im normalen Tick-/Extraktionsablauf. Keine Option-/Potion-/Serverlichtwrites durch Produktionscode.
- [x] Reine Policy-/Quellverträge und echte Extraktions-/Optionsdatei-/Xray-/Effektprüfungen ergänzt. **97 Python-Tests**, Java-25-Build/Helfer-/Paketchecks und beide netzisolierten Spieljobs im [CI 47653689745 bestanden](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47653689745) (Code `88d1d7b`, **120 Module / 843 Controls**). [Bedienung und Prüfgrenzen](unknown-nova/integration/FULLBRIGHT.md).
- [ ] Donut-Darkroom-/Pixel-/UI-/Plattformabnahme, vollständiges Xray-/Effekt-/Rendererverhalten und Launcher bleiben offen; keine Gesamtfertigmeldung.

## Verifizierter Teilschritt: visuelle Niederschlagsspalten

- [x] LiquidBounce-CustomAmbience-Konzepte in bestehendes **Visuals → Spectre Sky** adaptiert: Server (Default), Clear, Rain, Snow; Stärke 0…1 (Default .7) nur für Rain/Snow sichtbar und bei Moduswechsel erhalten. Kein zusätzliches Modul/Keybind und kein globaler Wetteroverride.
- [x] Nur Extraktion der aktuellen Client-Overworld: originale Getter werden einmal gelesen, No Render Weather hat Vorrang. Keine Wetter-/Paket-/Serverzustandswrites, keine Backendpflicht. Logische Nässe, Gewitter, Geräusche/Partikel und andere Wetterverbraucher bleiben unverändert; bestehende Sky-Funktionen bleiben Teil desselben Moduls.
- [x] 93 lokale Python-Tests und generierte Referenz/Inventar (120 Module / 842 Controls) bestanden; Java-25-Build, reine Renderpolicy-/Paketchecks und beide netzisolierten Spielextraktionsprüfungen im [CI 47651119462 bestanden](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47651119462) (Code `a68dc3f`). [Bedienung/Prüfgrenzen](unknown-nova/integration/PRECIPITATION.md).
- [ ] Vollständiger CustomAmbience-Port, natürliche Wetterwechsel-/Dimensions-/Pixel-/Plattformmatrix, Donut-Gesamtoberfläche und Launcher bleiben offen. Dies ist keine Fertigmeldung.

## Bereits vorhanden

- [x] Spectre 0.9.1 als Client-Basis importiert; angezeigter Modname und Projektleitung angepasst. Fabric-ID und Datenpfade wurden inzwischen auf `unknown-nova` getrennt (noch nicht im Spiel verifiziert). Java-/Ressourcen-/Profilformatnamen bleiben vorerst `spectre`; parallele Spectre-Installation wird ausdrücklich blockiert.
- [x] Ursprungsprojekte und Lizenztexte entpackt: Donut, Meteor und LiquidBounce unter `upstream/`, LiquidLauncher unter `launcher/`.
- [x] Spectres Workspace an Donuts Farbpalette angelehnt; inzwischen lokales Progress HUD mit drei Countdowns adaptiert, weiterhin keine vollständige Donut-UI.
- [x] Aus Meteor übernommen bzw. adaptiert: Auto Respawn (ohne Todespunkt-Wegpunkt), Air Jump, Parkour als Auto-Jump-Option, Anti Void (abgesicherter Sprungmodus; Flight fehlt), Fast Climb (Geschwindigkeitsmodus und optionaler Client-Timer) und Anti AFK (Springen/Schwingen und inzwischen optionaler Client-Spin; weitere Upstream-Aktionen offen).
- [x] GitHub-Actions-Build und ein Grenzwerttest für Anti Void eingerichtet. Ein erfolgreicher Build ist kein Nachweis für Funktion im Spiel.

## Umsetzungsschritt 2026-12-05

**Teilumsetzung, keine Fertigmeldung:** Die folgenden Änderungen liegen im Quellcode. Java-25-Build, Bewegungschecks und Paketprüfung sind in [GitHub Actions bestanden](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47515979912); Offline-Start und Spieltests stehen aus. [Prüfprotokoll](unknown-nova/integration/VALIDATION.md). Der Launcher und der vollständige Donut-UI-/Modulport sind weiterhin offen.

- [x] Verbindliche Zielversionen und Bedeutung von „ohne eigenen Server“ dokumentiert: [README](README.md), [Offline-Abnahme](unknown-nova/integration/OFFLINE.md). Kein eigener Backend-Dienst hinzugefügt.
- [x] Reproduzierbares **statisches** Inventar der Modul-/Settings-Quellen samt Imports, Quellhashes, Vergleichskandidaten, Teilportstatus und Mixin-Zielausdrücken erstellt. [Inventar](unknown-nova/integration/INVENTORY.md); dynamische/geerbte Einstellungen und semantische Konfliktanalyse noch offen.
- [x] Fabric-ID, Artefaktnamen und Datenpfade getrennt; explizites lokales Migrationswerkzeug mit Dry-run/Allowlist/Formatprüfung und verlustfreiem Rollback für unveränderte Importe ergänzt. Keine Konten-/Proxy-/Browserdatenübernahme. Spieltest und vollständiges Branding-/Addon-Upgrade bleiben offen.
- [x] LiquidBounce DoubleJump in bestehendes Air Jump integriert; Free bleibt Standard, Height Hold nur Free, kein GhostBlock-Port. Gemeinsames Sprungbudget und zusätzliche Bewegungs-Guards. Isolierte Java-Logiktests ergänzt und im CI ausgeführt/bestanden.
- [x] Online-Lyrics in Modul und Service standardmäßig deaktiviert. Vollständige Netzwerk-/MCEF-Startprüfung bleibt offen.
- [x] Python-Dateisystem-/Quellvertragstests und CI-Prüfungen für generierte Dateien ergänzt; Paketprüfung auf Nova-Metadaten/Lizenztexte umgestellt. Diese Tests sind kein Nachweis für Kompilierbarkeit oder Funktion im Spiel.

Entscheidungen, Grenzen und nächste Freigabeschritte: [Integrationsstatus](unknown-nova/integration/README.md). **Die großen Abnahmepunkte unten bleiben offen**, auch wenn einzelne Grundlagen umgesetzt sind.

## Zweiter Umsetzungsschritt: Workspace-Teilport

- [x] Donuts Favoriten-/Filterkonzept an die gemeinsame Registry adaptiert; Suchindex für Modul-/Kategorie-/Einstellungsmetadaten statt nur Modulnamen. Keine Einstellungswerte oder Kontendaten im Index.
- [x] Fixierte Modulauswahl, kompakte Einstellungsseite, scrollbare Kategorien, getrennte Builder-Modulkategorie/Werkzeugansicht und grundlegende native ImGui-Tastaturnavigation ergänzt. Kein vollständiger Donut-Renderer-/HUD-Port und noch keine visuelle Spielabnahme.
- [x] Lokalen UI-Zustand in `config/unknown-nova/workspace.json` getrennt gespeichert; Format-/Größen-/Typprüfung, Erhalt fremder/kaputter/zukünftiger Dateien und Abbruch bei erkannten externen Änderungen. Das Wiederherstellen der Ansicht aktiviert keine Module.
- [x] Screen-Cleanup von der Escape-Entbindeaktion getrennt; Schließen verwirft die Tastenerfassung, ohne dabei vorhandene Keybinds absichtlich zu löschen.
- [x] Java-Helferchecks für Suche, Auswahl, Layoutgrenzen und UI-Persistenz an Gradles `check` angeschlossen; insgesamt 40 Python-Tests, Java-Build, Bewegungs-/Workspace-Checks und Paketprüfung im [CI bestanden](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47524184860). Details siehe Prüfprotokoll.

Bedienung, Datenschutzgrenzen und offene manuelle Tests: [UI-Integrationsstand](unknown-nova/integration/UI.md). Die vollständigen UI-Abnahmepunkte in Abschnitt 2 bleiben offen.

## Dritter Umsetzungsschritt: optionale Medien und Offline-Testpfad

- [x] Media-Player-Fenster vom Browserstart getrennt: Chromium und möglicher Download erst nach ausdrücklicher Navigationsaktion; Stop/Schließen invalidieren verspätete Rückmeldungen. Bereits laufender Installer ist nicht zuverlässig abbrechbar.
- [x] Gepinnte MCEF-26.2-Quellversion statt nur Upstream-`master` geprüft; Paketprüfung um die tatsächlich eingebettete Version, Client-Entrypoint und Abwesenheit eines PreLaunch-Entrypoints erweitert.
- [x] Isolierte Java-`mediaChecks` und zusätzliche Python-Quell-/Shellverträge ergänzt; neuer opt-in Entwicklungs-Smoke-Test und CI-Job für Titelmenü, lokale Welt, Workspace und passives Player-Fenster in einem extern netzgetrennten Linux-Namensraum eingerichtet.
- [x] Neuer Build und netzisolierter Linux-Entwicklungs-Smoke-Test bestanden: Titelmenü, lokale Creative-Welt, Workspace und passives Player-Fenster ohne Browserinitialisierung; 45 Python-Tests und Java-Medienchecks grün. Produktions-JAR-/Konto-/Plattformabnahme bleibt separat offen. Aktueller Nachweis: [VALIDATION.md](unknown-nova/integration/VALIDATION.md); kein fertiger Offline-Gesamtclient.

## Vierter Umsetzungsschritt: Produktions-JAR ohne Entwicklungsmodus

- [x] Eigenen CI-Job für die unveränderte Nova-JAR aus dem Build-Artefakt ergänzt; SHA-256-Bericht geprüft, separater Testtreiber statt Testcode/zusätzlichem Entrypoint im Nova-Paket.
- [x] Produktionsnahen Fabric/KnotClient-Ladepfad mit `fabric.development=false`, geprüftem Mod-Ursprungspfad und erneutem SHA-256-Abgleich umgesetzt. Vorbereitung lädt Assets/Launch-Inputs online, der eigentliche Start bleibt netzisoliert und darf nie als up-to-date übersprungen werden.
- [x] Linux-Spielstart der Produktions-JAR bis Titelmenü, lokale Creative-Welt, Workspace und passives Player-Fenster bestanden; keine Browserinitialisierung. Entwicklungsstart erneut grün, insgesamt 50 Python-Tests sowie Java-Build/Helferchecks/Paketprüfung bestanden. [CI 47543374125](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47543374125), [Prüfprotokoll](unknown-nova/integration/VALIDATION.md).
- [ ] Endnutzer-Launcher-/`mods/`-Installation, gültige Offline-Kontositzung, vollständige Modul-/Bedienungsabnahme und weitere Plattformen separat prüfen. Produktionsnaher Test mit separatem Treiber ist keine Gesamtfreigabe.

## Fünfter Umsetzungsschritt: Air Jump in einer laufenden Welt

- [x] Beide netzisolierten Spielstarttests um einen separaten Live-Air-Jump-Testtreiber erweitert; normale Nova-JAR bleibt frei von Testcode. Zusätzlicher Bewegungs-Passmarker ist in beiden CI-Jobs zwingend.
- [x] Kontrollierte Public-Event-Szenarien am echten Spielerobjekt ergänzt: gemeinsames Tastatur-/Mausbudget, Repeat/Release, Menü/Flug/Fly-Guards, Deaktivieren/Reaktivieren, Free-Wiederholung, Moduswechsel und Height-Hold-Abgrenzung. Die hierbei gesetzten Boden-/Geschwindigkeitswerte sind ausdrücklich Testfixtures, keine echten Landungen.
- [x] Natürlichen Client-Physikbogen in flacher Wegwerf-Welt geprüft: Absprung, erlaubter Extrasprung, keine weiteren Impulse, echte Kollision/Landung und erneut freigegebener Maus-Extrasprung. Im Entwicklungs- und Produktions-JAR-Spieltest bestanden; 55 Python-Tests und Java-Build/Helferchecks/Paketprüfung ebenfalls grün. [CI 47548316493](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47548316493), [Umfang und Grenzen](unknown-nova/integration/MOVEMENT.md).
- [ ] Echte Eingabegeräte/GLFW, Fokusverlust, Death/Respawn, Welt-/Dimensionswechsel, weitere Bewegungszustände/Modulkonflikte, serverseitige Prüfung und vollständige manuelle Abnahme separat durchführen.

## Sechster Umsetzungsschritt: Meteor Anti AFK – Client-Spin

- [x] Meteors sichtbare Client-Rotation in das bestehende Modul `anti-afk` adaptiert; standardmäßig aus, aktuelle Blickrichtung statt gecachtem Aktivierungswinkel, Geschwindigkeit −30…+30 Grad/Tick, keine Pitch-Manipulation. Kein zweiter Eventbus, keine eigenen Rotationspakete oder externen Dienste.
- [x] Gemeinsame Stop-/Resetbedingungen für Menü/Overlay, Pause/Fokusverlust, Angriff/Benutzung, Freecam/Fly und besondere Spielerzustände ergänzt. Volles Jump/Swing-Intervall nach Guard, Reaktivierung, Spieler-/Weltwechsel und Intervalländerung; reine Timerlogik mit Java-Grenzwertchecks. Bestehende IDs/Defaults bleiben, Modulaktivierung weiterhin nicht persistent.
- [x] Kontrollierte Live-Modulchecks und ein normaler PRE-Tick im Entwicklungs- und Produktions-JAR-Spieltest bestanden; Fokus über simulierten vorhandenen GLFW-Callback statt privaten Minecraft-Setter geprüft. Zusätzlicher Anti-AFK-Passmarker in beiden Jobs zwingend. 60 Python-Tests, Java-Build/Helferchecks/Paketprüfung grün. [CI 47550349142](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47550349142), [Bedienung und genaue Testgrenzen](unknown-nova/integration/ANTI-AFK.md).
- [ ] Server-Spin, Sneak/Strafe/Hotbar-/Chataktionen und vollständige Konflikt-/Geräte-/Plattformabnahme sind nicht portiert bzw. nicht abgenommen. Kein pauschaler AFK-Bypass und keine vollständige Anti-AFK-Portierung behauptet.

## Siebter Umsetzungsschritt: Fast-Climb-Timer ohne konkurrierende Overrides

- [x] Optionalen Meteor-Timermodus in das vorhandene Fast Climb adaptiert; Velocity bleibt Standard, bestehende Speed-ID/Default erhalten. Neue Einstellungen bedingt sichtbar, Aktivierung weiterhin nicht persistent.
- [x] Bestehenden Speed-Timer-Hook auf gemeinsame Live-Auswertung umgestellt: Fast Climb hat bei zulässigem Klettern Vorrang, sonst Speed, keine Multiplikation. Speed-Timerreste bei Stopbedingungen beseitigt; gemeinsame Menü-/Fokus-/Bewegungs-Guards, keine zweite Timerinjektion oder eigener Dienst.
- [x] Reine Zuständigkeits-/Grenzwertchecks und kontrollierte Spieltests mit serverseitig aufgebauter Leiter, Mode-/Disable-/Guardprüfungen, Speed-Rückkehr nach Verlassen und echtem isoliertem Timer-Mixin-Probe bestanden. Beide netzisolierten Entwicklungs-/Produktions-JAR-Jobs grün; 64 Python-Tests, Java-25-Build und Paketprüfung bestanden. [CI 47552739750](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47552739750), [Bedienung/Testgrenzen](unknown-nova/integration/FAST-CLIMB.md).
- [ ] Natürliches Langzeitklettern, Vines/Powder Snow/Ausrüstung, vollständige Lebenszyklen und alle Speed-/Modulkonflikte separat abnehmen. Keine Garantie für Multiplayer oder serverseitige Beschleunigung.

## Achter Umsetzungsschritt: Anti-Void-Sprungmodus absichern und im Spiel prüfen

- [x] Bisheriges Höhenfenster/Modul-ID beibehalten; Impuls nur bei tatsächlichem Abstieg ohne Bodenkontakt. Kein wiederholter Jump-/Sprintimpuls während Aufstieg/Stillstand. Zusätzliche Menü-/Overlay-/Pause-/Fokus-/Spieler-/Flugzustands-Guards; kein Warteschlangen- oder Fly-Aktivierungszustand.
- [x] Reine Randwertchecks und kontrollierte Live-Modulmatrix ergänzt; natürlicher Fall durch die untere Weltgrenze in einem serverseitig freigeräumten Wegwerf-Schacht mit passiv beobachtetem registriertem PRE-Sprungimpuls geprüft. Keine künstlichen Physikimpulse oder Positionsschreibzugriffe während dieses Fallabschnitts durch den Treiber.
- [x] Beide netzisolierten Entwicklungs-/unveränderten Produktions-JAR-Spieltests samt verpflichtendem neuem Anti-Void-Marker bestanden; 68 Python-Tests, Java-25-Build/Helferchecks und Paketprüfung grün. [CI 47566786094](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47566786094), [Verhalten/Testgrenzen](unknown-nova/integration/ANTI-VOID.md).
- [ ] Flight-Modus mit sicherer Zuständigkeit für Fly, Survival-Schaden/Rettung, vollständige Lebenszyklus-/Modulkonflikt- und Serverakzeptanzprüfungen bleiben offen. Ein Creative-Clientimpuls ist keine Rettungsgarantie.

## Neunter Umsetzungsschritt: LiquidBounce-Respawn-Delay im gemeinsamen Modul

- [x] Vorhandenes Auto Respawn um 0…20 Client-Ticks Wartezeit erweitert; Default bleibt sofort. Modul-ID und normale Aktivierungs-Persistenz erhalten; kein zweites Respawn-Modul oder asynchroner Job.
- [x] Wartezeit an Spieler/Welt/Todesbildschirm gebunden; Reset bei Guard/Screenwechsel/Delayedit/Disable. Pro beobachtetem toten Leben und kontinuierlicher Aktivierung eine Vanilla-Anfrage; gesunder Spieler mit DeathScreen wird nicht respawnt.
- [x] Reine Grenz-/Identitäts-/Abbruchchecks und zwei echte Todes-/Serverrespawn-Folgen mit passiver Paket-/POST-Zählung bestanden: Screen-/Disable-Abbruch, voller Delay 20, zweiter Tod mit Delay 0 und keine Zusatzanfragen. Zweiter Kill erst nach Vanilla-Respawn-Schutzphase; keine Gesundheitsflags gefälscht. Beide netzisolierten Spieljobs samt neuer Pflichtmarker grün; 72 Python-Tests und Java-25-Build/Helfer-/Paketchecks bestanden. [CI 47568505647](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47568505647), [Ticksemantik und Grenzen](unknown-nova/integration/AUTO-RESPAWN.md).
- [ ] Meteors Todeswegpunkt, natürliche Combat-/Survival-Tode samt Inventar/Hardcore, reale Übergänge während der Wartezeit und sämtliche Modulkonflikte separat prüfen. Keine Gesamtfreigabe.

## Zehnter Umsetzungsschritt: Donut-Progress-HUD als lokales Modul

- [x] Donuts drei Countdowns, manuelle Meilenstein-/Basiszähler und normalisierte Position/Skalierung in ein neues `progress-hud` der gemeinsamen Donut-Kategorie adaptiert. Vorhandene ActionSettings und HUD-Provider statt zweitem UI-/Modsystem, keine zusätzliche Taste oder Netzwerkquelle.
- [x] Explizite Start-/Pause-/Reset-Aktionen je Timer, monotone Echtzeit unabhängig vom Spieltimer, Default pausiert. Kein Autostart beim Konfigurationsladen/Einschalten. Disable und beobachtete Sessionwechsel pausieren; Daueredit setzt den betreffenden Timer zurück. Laufzustand/Restzeit nur im Speicher, keine neue Datei und keine stillen Serveraktionen.
- [x] Neue reine Java-Clock-/Layoutchecks und externe Spielchecks für registrierte Aktionen, echten Zeitablauf, Unabhängigkeit, Pausieren/Edit sowie Geometrie in einem wirklichen ImGui-Frame bestanden. Beide netzisolierten Entwicklungs-/unveränderten Produktions-JAR-Jobs grün, verpflichtender neuer Marker, 76 Python-Tests und Java-25-Build/Paketprüfung bestanden. **120 Module / 836 modulbezogene Controls.** [CI 47570446608](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47570446608), [Bedienung und Grenzen](unknown-nova/integration/PROGRESS-HUD.md).
- [ ] Donut-Shader/Icons, automatische Restzeit-Persistenz/Migration, echte visuelle und Eingabe-/Barrierefreiheitsabnahme, laufende Sessionwechsel und weitere Plattformen separat umsetzen/prüfen. Manuelle Stufen/Basen sind keine automatische Erkennung; keine vollständige Donut-Portierung behauptet.

## Elfter Umsetzungsschritt: explizite lokale Timer-Checkpoints

- [x] Progress HUD um manuelles Save/Restore von drei Dauer-/Restzeitpaaren erweitert. Wiederherstellung immer pausiert und ohne Modulaktivierung; kein versteckter Start, Autoload, Shutdown-/Profil-Autosave oder Begleitdienst. Bestehende Timer-/HUD-IDs/Defaults erhalten.
- [x] Kleine separate lokale Snapshotdatei mit Schema-/UTF-8-/Größen-/Zahlen-/Duplicate-Key-/Symlinkprüfung, Baselinevergleich vor Restore/Save und atomarem Schreiben ohne nichtatomaren Fallback. Unbekannte/kaputte oder erkannt extern veränderte Daten werden bewahrt statt still überschrieben.
- [x] Datei-/Modellchecks und erweiterte registrierte Spielaktionen bestanden: Speichern eines laufenden Timers, frische unregistrierte Objektinstanz ohne Autoload, exakte pausierte Wiederherstellung und Schutz bei externem Edit. Beide netzisolierten Entwicklungs-/Produktions-JAR-Jobs grün; 80 Python-Tests, Java-25-Build/Helfer-/Paketchecks bestanden. **120 Module / 838 modulbezogene Controls.** [CI 47571864244](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47571864244), [Bedienung/Dateigrenzen](unknown-nova/integration/PROGRESS-SNAPSHOTS.md).
- [ ] Echten Prozessneustart/Profilwechsel und sämtliche Dateisystem-/Plattformfehler abnehmen. Automatische Donut-Restzeitpersistenz/Migration und visuelle Gesamtfreigabe bleiben offen; lokale Bytevergleiche sind kein adversarialer Dateisystem-Lock.

## Zwölfter Umsetzungsschritt: expliziter Progress-HUD-Positionseditor

- [x] Aktion **Edit HUD position** im bestehenden Modul: gemeinsame Live-Vorschau auch bei deaktiviertem Modul, Mausziehen mit Greifversatz/Viewportbegrenzung, Pfeile 1 Displaypixel bzw. Shift+Pfeile 10, Reset nur auf X/Y `.5/.12`, Done/Escape zurück zum vorherigen Fenster. Keine automatische Modul-/Timeraktivierung oder Snapshotaktion; bewusst laufende Timer laufen weiter.
- [x] Vanilla-Screen-Eingabe von ImGui-Key-Interception getrennt; GUI-Mauskoordinaten in Displaypixel umgerechnet. Veralteter Drag bei Resize/Skalenwechsel abgebrochen. X/Y-IDs/Defaults erhalten, bisheriges 1%-Raster für pixelgenaue serialisierbare Position durch stufenlose Normalwerte ersetzt. Bestehende Modulkonfiguration statt zusätzlicher Persistenzdatei.
- [x] Reine Drag-/Koordinaten-/Pixelgrenztests, synthetische Screen-Maus-/Tastatureingaben im Spiel, Reset-/Parent-/Paused-Timerchecks, Subprozent-Setting-Rundlauf und tatsächliche ImGui-Geometrie über den normalen Renderer-Editorzweig bestanden. **82 Python-Tests**, Java-25-Build/Helfer-/Paketchecks und beide netzisolierten Entwicklungs-/unveränderten Produktions-JAR-Spieljobs grün. **120 Module / 839 modulbezogene Controls.** [CI 47574807967](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47574807967), [Bedienung und Grenzen](unknown-nova/integration/PROGRESS-HUD.md).
- [ ] Physische Geräte-/OS-Eingaben, Screenshots/Lesbarkeit an verschiedenen Auflösungen/GUI-Skalen, vollständige Barrierefreiheit/Zeichenreihenfolge und Plattformen bleiben separat abzunehmen. Die Editor-Kontrollleisten überdecken absichtlich Randbereiche der Vorschau, nicht des normalen HUDs. Keine vollständige Donut-UI oder Gesamtfreigabe.

## Dreizehnter Umsetzungsschritt: Editor-Eingaberoute und Fokus-/Resize-Regression

- [x] Progress-HUD-Drag bei beobachtetem Fokusverlust auf dem normalen Screen-Tick beendet, Vanilla-Dragzustand geleert und Position gespeichert. Inaktive Editor-Maus-/Tastatureingaben abgewiesen; Refokus setzt den Grab nicht fort. Keine Timer-/Modul-/Snapshotaktivierung oder neue Datei.
- [x] Synthetische registrierte GLFW-Keycallbacks für Pfeile/Shift/Tab/Enter/Escape mit Press/Release und erhaltenen Registrierungen ergänzt; Reset/Done und Parent-Rückkehr über mehrere echte Clientticks geprüft. Fokuscallback mit Verlust über einen tatsächlichen Screen-Tick und native Fensteränderung 960×640 → 880×600 → 960×640 samt Screenmaßen, normalisierten Positionen, Grababbruch/frischem Grab und Cleanup geprüft. Pausierte Timer bleiben exakt unverändert.
- [x] Dabei aufgedeckten Workspace-Renderabsturz durch fehlende `progress-hud`-Maskottchen-Art behoben. Neue reine Java-Checks führen alle 115 katalogisierten Identitäten über Prop-/Rigpfade mit endlichen Geometriekommandos aus, einschließlich animierter/reduzierter Darstellung. Fehlende unbekannte exakte Art wird weiterhin nicht still versteckt; CI zeigt künftig Crashbericht-Anfänge und bewahrt die Berichte im Evidenzartefakt.
- [x] **85 Python-Tests**, Java-25-Build/Helfer-/Paketchecks und beide netzisolierten Entwicklungs-/unveränderten Produktions-JAR-Spieljobs bestanden ([CI 47631402832](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47631402832), exakter Code `97633275ad4f4bc918d67a02d4dae25644ace455`). Modulzahl/Controls unverändert 120/839. [Bedienung](unknown-nova/integration/PROGRESS-HUD.md), [Vorläufe und Grenzen](unknown-nova/integration/VALIDATION.md).
- [ ] Physische/OS-generierte Tastatur-/Mauseingaben, vollständige Fokus-/DPI-/Vollbild-/Plattformmatrix und visuelle/Barrierefreiheitsabnahme bleiben offen. 115 katalogisierte Identitäten bedeuten nicht eigene Props für alle 120 registrierten Module; keine Gesamtfreigabe oder vollständige Donut-Portierung.

## Vierzehnter Umsetzungsschritt: LiquidBounce-Zeitvorgaben ohne zweite Uhrzuständigkeit

- [x] Sechs feste CustomAmbience-Zeiten und Live-**Server**-Durchleitung im bestehenden Time Changer ergänzt. `Custom` bleibt Standard, bisherige `time`-ID/0/−20000…20000 erhalten; Custom-Slider nur dort sichtbar, Wert bleibt beim Wechsel gespeichert. Keine zweite Registry/Modulinstanz oder Taste; Urheber-/Lizenzhinweise ergänzt.
- [x] Bestehenden `ClientClockManager.getTotalTicks`-Returnhook auf aktuelle Level-Manageridentität und Overworld-Clockkey begrenzt. Kein Schreiben/Cachen/Wiederherstellen synchronisierter Uhrstände, kein Unterdrücken von Zeitpaketen, kein Serverzeit-/Tickrateeingriff. Mode-/Zeitänderung invalidiert Environment-Tickcache sofort, Disable beendet Projektion ohne alte Uhr zurückzuschreiben.
- [x] Neue reine Java-Policychecks, echte registrierte Getter für Custom und alle sechs Presets, Werterhalt/Sichtbarkeit/Mode-/Disable-Wechsel, mindestens zwei natürlich eintreffende fortschreitende GameTime-Pakete und exakte Client-/Serveruhr-gegen-GameTime-Deltas in beiden Spieljobs bestanden. Neuer Pflichtmarker vor allgemeinem Abschluss; Fixture liest nur und erzwingt keine Zeitpakete/Serverzeitbefehle.
- [x] **89 Python-Tests**, Java-25-Build/Helfer-/Paketchecks und beide netzisolierten Entwicklungs-/unveränderten Produktions-JAR-Spieljobs grün ([CI 47641743884](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47641743884), Code `3087df50c25a0736969750c7efe5944ef20681d8`). **120 Module / 840 modulbezogene Controls.** [Bedienung/Scope](unknown-nova/integration/TIME-CHANGER.md), [Vorlauf-/Protokollkorrektur](unknown-nova/integration/VALIDATION.md).
- [ ] Keine vollständige CustomAmbience-Portierung: Wetter/Nebel/Partikel/Lightmap fehlen; Donuts separater Kamera-Environment-Sampler nicht übernommen. Uhrgetterprojektion ist nicht ausschließlich Kamera-Rendering und erhält bei festen absoluten Werten nicht die Tagesnummer. Visuelle/Dimensions-/Sonderuhren-/Worldwechsel-/Plattform-/Multiplayerabnahme bleibt offen; keine Gesamtfreigabe.

## 1. Grundlage und Qualität

- [ ] Minecraft 26.2, Java 25, Fabric Loader und Fabric API als verbindliche Zielumgebung dokumentieren und regelmäßig auf Kompatibilität prüfen.
- [ ] Inventar aller Module und Einstellungen aller drei Client-Quellen erstellen: Ursprung, Version, Abhängigkeiten, Äquivalent, Unterschiede, Portierungs- und Teststatus.
- [ ] Konflikte für doppelte Module, Keybinds, Mixins, Pakete und Einstellungen analysieren. Gemeinsam nutzbare Funktionen in ein Modul mit klaren Modi integrieren; alte Einstellungen bei Bedarf migrieren.
- [ ] Automatisierte Modul-, Konfigurations- und Regressionstests ergänzen; isolierte Einzelspieler-Welten für Spieltests verwenden. Besonders Bewegung, Inventar, Netzwerk und konkurrierende Module testen.
- [ ] Interne Mod-ID, Speicherpfade, Branding und Konfigurationsmigration auf Unknown Nova umstellen. Migrations- und Rollbackpfade testen; parallele Installation mit Spectre erst danach erlauben.

## 2. Donut-UI

- [ ] Donuts UI-Komponenten, Interaktionen, Einstellungseditoren, Suchfunktion, Profile und HUD für 26.2 portieren und an die Spectre-Modulregistrierung anbinden.
- [ ] Alle Module und Einstellungen aus einer Oberfläche zugänglich machen; Eingabe, Skalierung, Drag-and-drop, Persistenz und Barrierefreiheit testen.
- [ ] Darstellung und Bedienung mit Donut vergleichen; an mehreren Fenstergrößen und im Spiel prüfen.

## 3. Module zusammenführen

- [ ] Fehlende Donut-Module und ihre Abhängigkeiten portieren; vorhandene Spectre-Äquivalente auf Funktionsunterschiede prüfen.
- [ ] Meteor- und LiquidBounce-Module für 26.2 einzeln portieren bzw. mit Äquivalenten kombinieren. Die Ausgangsversionen von Meteor und LiquidBounce zielen auf 26.3, Donut auf 1.21.11; APIs und Mixins müssen angepasst werden.
- [ ] Teilportierungen vervollständigen (z. B. Meteor Anti AFK, Fast Climb und Anti Void) und das Zusammenspiel von Bewegungs- und Combat-Modulen testen.
- [ ] Datenflüsse, Netzwerkzugriffe und mitgebrachte Sicherheitsberichte prüfen; externe Dienste transparent dokumentieren und nur bei Bedarf verwenden.

## 4. Launcher

- [ ] LiquidLauncher als Basis behalten, aber LiquidBounce-spezifische Build-Auswahl, API, Marketplace und Updates nicht als Unknown Nova ausgeben.
- [ ] Ein echtes Unknown-Nova-Verteilungsformat und vertrauenswürdige Downloadquelle definieren; Client, Fabric Loader und Fabric API passend zu Minecraft 26.2 installieren und aktualisieren.
- [ ] Microsoft-Anmeldung, Instanzen, Java, Fortschritt, Fehlermeldungen und Offline-Verhalten testen. Bestehende Nutzerdaten und fremde Mods dürfen nicht unbeabsichtigt überschrieben oder gelöscht werden.
- [ ] Eigenes Branding, isolierte Datenpfade, Build und Tests für unterstützte Betriebssysteme ergänzen. Der aktive `launcher/`-Einstieg wurde auf Nova umgestellt; signierte Distribution sowie native Konto-/Installations-/Update-/Spiel-Gesamtabnahme bleiben offen.

## 5. Veröffentlichung

- [ ] Upstream-Copyright, Lizenzen und erforderliche Quellenangebote für alle übernommenen Teile beibehalten; Lizenzverträglichkeit und Drittanbieter-Abhängigkeiten prüfen.
- [ ] Saubere Builds, automatisierte Tests und dokumentierte Spieltests auf Zielplattformen bestehen lassen.
- [ ] Erst nach funktionsfähiger Client- und Launcher-Integration versionierte Artefakte und Installationsanleitung veröffentlichen.

## Aktualisierter Launcher-Nachweis und getrennte 26.3-Prüfung

- [x] Lokale Offline-Profile, gespeicherte/ephemere Auswahl und read-only Inject-Scan in echter nativer UI auf Windows, macOS und Linux automatisiert geprüft; auch NSIS-, DMG- und Debian-Debuginstallationszyklen bestanden. [CI 47868902289 / Code cdfcc76](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47868902289). Keine echte Live-Injection, Microsoft-Anmeldung oder Launcher-zu-Offlinewelt-Abnahme daraus ableiten.
- [x] Gemeinsame sichtbare Unknown-Nova-Wortmarken, Start-/Menüsymbol und Fenstericons: Client-Build und beide bisherigen isolierten Spielharnesses bestanden. [CI 47869426781 / Code 724239d](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47869426781). Bestehende Namespaces/Lizenzen bleiben erhalten; keine vollständige visuelle Abnahme behauptet.
- [ ] Getrennte experimentelle 26.3-Buildprüfung erfolgreich bekommen und danach API-/Mixin-/Spielkompatibilität abnehmen. Erster Lauf 47869674663 fehlgeschlagen; isolierte Loom-1.19.7-Toolchain als nächster Prüfschritt. 26.2-Standard und Releaseformat bleiben unverändert; Verfügbarkeit offizieller Abhängigkeiten ist kein Portierungsnachweis.
- [ ] Launcherpriorität unverändert: reale Konto-/Spiel-/Offlineabläufe, Produktionssignierung und UI-Gesamtabnahme abschließen, bevor weitere Modulinkremente fortgesetzt werden. Siehe [präzise Nachweise und Grenzen](launcher/VALIDATION.md).
- 26.3-Nachprüfung [47870562595 / a694a83](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47870562595): auch mit isoliertem Loom 1.19.7 / Gradle 9.8.0 fehlgeschlagen; tatsächliche Render-/Worldgen-/Entity-API-Anpassungen nötig, 657 Compilerfehler. Kein Supportversprechen und keine pauschale Metadatenfreigabe. Normale 26.2-Clientprüfung 47869674583 vollständig grün.

## Launcher zuerst: echter Offline-Welt-Wiederstart nachgewiesen

- [x] Linux: echte native Nova-Oberfläche → reguläres `nova_play` → normale Minecraft-/Assetinstallation → unveränderte Produktionsmod → lokale Welt; vollständiger Launcher-Neustart mit `--offline` im loopback-only Netzwerknamespace → dieselbe gespeicherte Welt und derselbe serverseitig gesetzte Block/OfflinePlayer-UUID. Fremde Welt und verwaltete Dateien unverändert. **Alle sechs Jobs erfolgreich:** [CI 47881935008 / d4974e3](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47881935008). Kein Gradle-Ersatzstarter im neuen Launcher-Spieljob.
- [ ] Windows-/macOS-Spielmatrix, reale Microsoft-Kontoabläufe, automatische Java-Neuinstallation im Spiel-E2E, signierter veröffentlichter Kanal und visuelle/Barrierefreiheitsabnahme bleiben offen. Dieser Linux-Test verwendet ein lokales Profil, explizites Runner-Java 25, einen externen CI-Weltprüfer und lokal aktivierte, zuvor geprüfte Releaseinputs, nicht einen bereits veröffentlichten Nova-Kanal. [Präzise Nachweise und Grenzen](launcher/VALIDATION.md).
- Separate Desktop-CI 47881935029 für d4974e3: Windows und Linux erfolgreich, macOS abgebrochen (kein Erfolg behauptet). Vollständiger älterer Drei-Plattform-Installer-Nachweis cdfcc76 bleibt gültig für dessen Code.

## Erste öffentliche Vorabveröffentlichung auf ausdrücklichen Benutzerwunsch

- [x] **0.1.0-preview.1**: [Standalone-Mod 26.2](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/client-v0.1.0-preview.1) sowie [Launcher Windows/Linux x86_64 und macOS Intel/Apple Silicon](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/launcher-v0.1.0-preview.1) veröffentlicht. Native Releasebuilds, Prüfsummen, Installationsanleitung und entsprechende Quellen; keine Debugpakete als Release ausgegeben. Release-Code `2b2da44`.
- [x] Separater sichtbarer Preview-Kanal; stabile Launcher nehmen weiterhin keine Client-Prereleases an. Alle vier Installer- und sechs Verifikationsjobs im Releaseworkflow 47888337734 erfolgreich. Draft-URL-Prüfung hielt den Publishjob an; korrigierte Prüfung, bewusste Veröffentlichung und strikte öffentliche Endprüfung anschließend erfolgreich. Nicht den gesamten ursprünglichen CI-Lauf als grün zählen.
- [ ] Weiterhin Vorabversion: keine OS-Identitätssignaturen/Notarisierung, kein Launcher-Selbstupdate, keine vollständige Konto-/Windows-/macOS-Spielabnahme. Apple-Silicon-Build auf Intel-Mac crosskompiliert, nicht auf Apple Silicon ausgeführt. 26.3, Live-Injection und vollständige Modulzusammenführung nicht freigegeben. Launcherpriorität bleibt bestehen.

## Launcher zuerst: automatische Java-Installation und echte Profilanlage abgenommen

- [x] Linux-Spiel-E2E startet ohne Java-/Minecraft-Cache und ohne Profildatei: lokales Profil über `nova_offline_profile` anlegen, gepinntes Temurin Java 25 automatisch herunterladen/prüfen, Produktionsclient starten und Welt speichern. `java_path` bleibt leer, `JAVA_HOME` absichtlich ungültig. Nach vollständigem Launcher-Neustart ohne externes Netzwerk: gespeichertes Profil automatisch wiederhergestellt, dieselbe Welt und derselbe Goldblock, dieselbe tatsächliche Java-Datei samt SHA-256/Runtime-Version. [Alle sechs CI-Jobs grün: 47895826014 / 0163712](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47895826014).
- [x] Tatsächliche laufende JVM über OS-Prozesspfad und Java-Home nachgewiesen, gegen den manifestgepinnten Temurin-Cache/aktiven Zeiger geprüft; nicht bloß Cacheexistenz oder Runner-Java behauptet. Fremde Welt und verwaltete Dateien unverändert. 30 Launcher-Python-, 11 Node-, 105 Client-Python-Tests lokal erfolgreich.
- [ ] Reale Microsoft-Kontoabläufe, Windows-/macOS-Spielmatrix, physische UI-/Barrierefreiheitsabnahme, Produktionssignierung und tatsächliche Installation über den veröffentlichten GitHub-Kanal bleiben separat offen. Der vorhandene `0.1.0-preview.1`-Release wird nicht überschrieben; dieses Inkrement ist Entwicklungsabnahme, keine neue Veröffentlichung. Module/26.3 bleiben hinter der Launcherpriorität zurückgestellt.


## Launcher zuerst: öffentlicher Installationspfad und Windows-Spiel geprüft

- [x] Öffentlichen GitHub-Previewclient tatsächlich über reguläres `nova_install` in eine leere native Testinstallation laden; keine lokal vorbereitete Releasekopie. Linux und Windows x64 bestehen anschließend automatische Temurin-25-Installation, lokale Profilanlage über IPC, Welterstellung und Wiederöffnung derselben Welt mit unveränderter JVM nach Launcher-Neustart. [CI 48073652931: einzelne Linux-/Windows-Jobs erfolgreich, Gesamtlauf wegen macOS fehlgeschlagen](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48073652931).
- [x] Linux-Wiederstart im OS-Netzwerknamespace ohne externe Route; Windows-Wiederstart im Offline-Modus mit vier geprüften nativen Netzwerkgates. Windows ist **nicht** OS-netzisoliert.
- [x] Separate native Drei-OS-Desktop-/Paketmatrix `e316d7b` [48077635483](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48077635483) vollständig erfolgreich. Kein Ersatz für macOS-Spielstart.
- [x] UI-Tastatur-/Navigationssemantik, Fokus und Statusansagen verbessert; Kontospeicher-Wiederherstellungsfehler sichtbar. 14 Node-, 32 Launcher-Python-, 105 Client-Python-Tests und UI-Build lokal bestanden; keine physische Barrierefreiheitsfreigabe daraus ableiten.
- [ ] macOS-Spielabnahme: ursprünglichen SIGABRT über Apple-Crashbericht auf Metal-Argument-Encoder eingegrenzt und mit CI-only MoltenVK-Option vermieden. Der neueste Lauf [48084235395 / 8d08064](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48084235395) scheitert weiterhin: virtuelle GPU ohne funktionsfähigen OpenGL-Kontext und Vulkan-Pufferallokation. Kein bestandener Spieltest; echte Intel-/Apple-Silicon-Zielgeräte weiter erforderlich.
- [ ] Eigentümerinteraktive Microsoft-/OS-Kontospeicherabläufe, physische UI-/Screenreaderabnahme und eigene Signierung/Notarisierung anhand [konkreter Abnahmeliste](launcher/ACCEPTANCE.md) durchführen. Kein Simulieren von Accounts, Zertifikaten oder bestandenen manuellen Tests.
- Öffentliche Preview `0.1.0-preview.1` bleibt unverändert. Keine neue Veröffentlichung, kein Modulinkrement, keine 26.3-Freigabe. [Details](launcher/VALIDATION.md#öffentlicher-clientkanal-und-windows-spielnachweis).


## Fortsetzung: LiquidLauncher-Funktionsabgleich statt neuer Starterbasis

**Nutzerauftrag bestätigt:** LiquidLauncher bleibt die Basis. Alle hilfreichen Funktionen einschließlich Mod-/Modpackverwaltung systematisch übernehmen; danach vollständige Zusammenführung aller beabsichtigten Clientmodule. Keine Einschränkung des Gesamtziels auf die bisherigen 120 Module.

- [x] [Quellgenauen LiquidLauncher-Abgleich](launcher/UPSTREAM-REUSE.md) erstellt: aktiv genutzte Installer-/Java-/Auth-/Prozessfunktionen, neu adaptierte Modzustände und offene Modrinth-/Empfehlungs-/Instanzfunktionen. Fremde Premium-/Build-/Updateidentitäten und das destruktive `clear_mods` bleiben bewusst ersetzt.
- [x] Lokale Fabric-Zusatzmods und benannte Nova-Modpackauswahl mit Hashprüfung, Import/Export, expliziter Zustimmung zu neuen/geänderten Dateien und atomarer Auswahl ohne Löschen von JARs/Welten implementiert. Eigener Tab in aktiver Nova-UI; normaler LiquidLauncher-Startpfad, kein zweiter Starter.
- [x] Dateiprüfung und Reparatur der **installierten** Version getrennt vom Update, fünf native Offline-Gates. `f185db2`: [native Drei-OS-/Paketmatrix vollständig erfolgreich](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48089503216); [Spielmatrix mit erfolgreichen Linux-/Windows-Zusatzmod-/Welt-/Java-Neustarts, macOS-Grafikfehler bleibt](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48089503249).
- [x] Deutsche Upstream-Fortschrittstexte und Downloadgeschwindigkeits-Sampler in aktive Nova-UI eingebunden; 22 Node-, 32 Launcher-Python-, 105 Client-Python-Tests und UI-Build lokal bestanden. Aktuelle Nachprüfung `1b6b4e9` / [48094207885](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48094207885): alle nativen Drei-OS-/Paketjobs und Zielprüfung vollständig bestanden. Build-/Spielnachprüfung `48094207962`: Windows/Linux öffentlich erfolgreich, macOS Grafikfehler, Fixturejob abgebrochen; kein insgesamt grüner Buildlauf.
- [ ] Weitere hilfreiche Upstream-Funktionen fertig anbinden und abnehmen: geprüfte optionale Modempfehlungen/-Downloads, Modrinth mit expliziter Datenverbindung, vollständige Abhängigkeits-/Updateabläufe sowie ggf. Mehrinstanzen-/standardisierte Modpackimporte. Lokales Nova-JSON nicht als vollständigen Modrinth-/`.mrpack`-Port ausgeben.
- [ ] macOS-Spiel auf echter geeigneter Grafik, reale Microsoft-/OS-Store-/Signatur-/physische UI-Abnahmen abschließen. [Konkrete Eigentümerabnahme](launcher/ACCEPTANCE.md). Kein Account-/Signierschlüsselersatz im Chat.
- [ ] Danach Client einschließlich Donut-UI und aller vorgesehenen Module/Settings vervollständigen, Duplikate zusammenführen und tatsächliche Spiel-/Interaktionstests durchführen. Aktueller statischer Umfang (120 registrierte Nova-Module; 170 Meteor-/238 LiquidBounce-Modulquellen sowie 21 Donut-Settingsgruppen) ist keine bereits erreichte Gesamtparität. 26.3 bleibt bis echter Portierung inkompatibel.


## Fortsetzung: lokale Modpack-Bibliothek

- [x] Mehrere gespeicherte Zusammenstellungen behalten (max. 64), idempotente unveränderliche Inhalts-IDs, explizites Laden mit erneuter JAR-/Fabric-Prüfung, unabhängiger Manifestexport und bestätigtes Entfernen nur des Bibliothekseintrags. Aktive Auswahl/JARs/Welten werden beim Entfernen nicht gelöscht. Gemeinsamer gesperrter Aktivierungspfad statt Prüfungsumgehung.
- [x] Beschädigte Einträge sichtbar, strikte IDs, begrenztes Manifestlesen, nichtreguläre Dateien vor Open verweigert; sechs Rustregressionen ergänzt. Nativen Drei-Prozess-/Installerprüfablauf um Bibliothekssicherung, Neustart/Wechsel/Export und datenerhaltendes Entfernen erweitert.
- [x] Lokal 25 Node-, 32 Launcher-Python-, 105 Client-Python-Tests und Produktions-UI-Build erfolgreich. Neue Rust-/Desktop-/Paketmatrix `c5826e4` / [48122719004](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48122719004) inzwischen vollständig erfolgreich auf Windows/Linux/macOS einschließlich Bibliotheks-Neustarts und installierter Debugpakete. Separater Buildlauf `48122718995`: acht Jobs erfolgreich, macOS-Intel-Spieljob inzwischen fehlgeschlagen. Acht übrige Jobs erfolgreich; insgesamt nicht grün.
- [ ] Standardpack-/Modrinth-/optionale Empfehlungen sowie offene reale Konto-/Mac-Spiel-/Signier-/physische UI-Abnahmen bleiben unerledigt; Bibliothek ist ausdrücklich keine Mehrinstanzenverwaltung. Launcherpriorität unverändert, keine weiteren Clientmodule in diesem Inkrement.


## Fortsetzung: lokale Modrinth-Archivvorschau und explizite JAR-Übernahme

- [x] `.mrpack`-Archiv direkt offline lesen, eindeutigen begrenzten Format-1-Index prüfen, feste Zielversion/Loader, lokale JARs über Größe/SHA-512 zuordnen. Erforderliche, optionale und reine Serverdateien getrennt. Vorschau ohne Zustandsänderung/Downloads/Extraktion; UI zeigt Grenzen und optionale Auswahl.
- [x] Explizite Übernahme über bestehenden Nova-Hash-/Fabric-Prüfpfad statt neuer ungeschützter Aktivierung. Fehlende Pflichtdateien/Client-Overrides blockieren; ungültige Ziele, Pfade, Duplikate und Indexgrenzen werden verweigert. Lokale Bibliothek bleibt unabhängig.
- [x] Sieben neue Rust-/ZIPtests ergänzt, native Drei-Prozess-/Installer- und tatsächliche Weltprüfabläufe auf `.mrpack`-Zuordnung erweitert. Lokal 30 Node-, 32 Launcher-Python-, 105 Client-Python-Tests und UI-Build erfolgreich; neue native CI [48135329974](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48135329974): Windows und Linux vollständig erfolgreich einschließlich Installer, macOS inzwischen abgebrochen (`cancelled`), nicht bestanden. Native Matrix deshalb nicht vollständig grün. [Spielmatrix 48135329882](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48135329882) abgeschlossen: acht Jobs einschließlich Fixture-/öffentlicher Windows-/Linux-Weltneustarts mit `.mrpack`-Beleg erfolgreich; macOS-Intel-Grafikfehler, insgesamt nicht grün.
- [ ] Vollständiger Standardpackinstaller mit benötigten Downloads/Overrides/Abhängigkeits-/Updateverwaltung bleibt offen. Dies ist eine begrenzte Offline-Übernahme bereits vorhandener JARs, keine vollständige Modrinthintegration. Reale Konto-/Signier-/Mac-Spiel-/physische UI-Abnahmen weiter offen, Clientmodule erst nach Launcherabnahme.


## Fortsetzung: kontrollierter Download fehlender Modpack-JARs

- [x] Separate Dateiauswahl und einmalige ausdrückliche Modrinth-Netzwerkzustimmung; Vorschau bleibt offline, keine heimlichen Hash-Lookups. Nur direkte freigegebene HTTPS-CDN-JAR-Pfade, keine Weiterleitungen/anderen Hosts. Fingerprint des neu gelesenen Archivs verhindert stale Vorschau. Keine automatische Aktivierung.
- [x] Begrenztes Streamingstaging, Größe/SHA-512/SHA-256, Fabric-Metadatenprüfung und exklusive Ablage. Vorhandene/anders geschriebene Ziele und noch aktive fehlende Referenzen blockieren. Abbruch/Fehler verändert aktive Auswahl nicht; vollständige geprüfte Downloads bleiben deaktiviert erhalten. Sechstes natives Offline-Gate ergänzt.
- [x] Sieben neue Rust-HTTP-/Hash-/URL-/Staging-/Cancellation-/Kollisionsregressionen ergänzt; native Vorprüfungen und Welt-/Paket-Offlinetests erweitert. Lokal 32 Node-, 32 Launcher-Python-, 105 Client-Python-Tests plus UI-Build erfolgreich. Neue Rust-/Desktop-/Paketmatrix `83d561f` / [48334109510](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48334109510) vollständig erfolgreich auf Linux/Windows/macOS, einschließlich sieben neuer HTTP-/Staging-/Cancellationregressionen und sechs Offline-Gates. [Spielmatrix 48334109557](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48334109557): sieben Jobs erfolgreich inklusive Windows öffentlich/Linux-Fixture; öffentlicher Linux-Lauf vor Spielstart durch GitHub-Katalog HTTP 403 blockiert, macOS-Intel erneut virtueller Grafikfehler. Insgesamt nicht grün.
- [ ] Echte öffentliche CDN-/TLS-/Proxy-/physische Download-/Abbruchabnahme zusätzlich durchführen; Loopback-Transporttests sind kein solcher Nachweis. Standardpack-Overrides, vollständige Modrinth-Suche/Updates/Empfehlungen und Eigentümerabnahmen bleiben offen. Clientmodule bleiben bis Launcherabnahme zurückgestellt.


## Fortsetzung: echter öffentlicher CDN-Downloadnachweis statt Testdouble

- [x] Separaten Drei-OS-Prüflauf implementiert: stabile Sodium-26.2/Fabric-Version aus öffentlichen Metadaten vorab konkret pinnen; JAR ausschließlich durch normalen nativen zustimmungspflichtigen Downloader laden, unabhängig hashen und nach Offline-Prozessneustart unverändert/deaktiviert wiederfinden. Keine Modausführung/automatische Aktivierung.
- [x] Debug-Liveausnahme nur explizit für dedizierte Fetchphase in frischem gekennzeichnetem Testverzeichnis; normale Smokes und Releasebuild unverändert gesperrt/ohne Testhook. Sechs Netzwerkgates und Ablehnung erneuten Downloads. Getrennte JSON-Evidenz, keine JAR-Weiterverteilung.
- [x] Percentkodiertes `+` in echten CDN-JAR-Dateinamen nach striktem Leaf-Decoding unterstützt; kodierte Separatoren/NUL/Reservierungen bleiben verweigert. Lokal 36 Node-, 39 Launcher-Python-, 105 Client-Python-Tests und UI-Build erfolgreich, einschließlich Windows-Zeilenendenregression für den Eigentumsmarker.
- [x] Echter CDN-Erfolg inzwischen auf allen drei Betriebssystemen bestätigt: [48369521972 / `aa9eda5`](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48369521972) vollständig erfolgreich einschließlich tatsächlichem nativen Download, deaktiviertem Offline-Neustart, unabhängigen Datei-/Hashprüfungen und Installerzyklen. Erster Windows-Testtreiberfehler (Text-Zeilenenden im Eigentumsmarker) bytegenau behoben, nicht die Prüfung abgeschwächt. Lokale Vertrags-/Mocktests weiterhin nicht mit Livebeleg verwechseln.
- [ ] Kein vollständiger Pack-/Modrinth-Such-/Update-/Overrideabschluss und keine zusätzlichen Proxy-/physischen UI-/Eigentümerabnahmen daraus ableiten. Keine Ausführung/Kompatibilitätsfreigabe von Sodium; Module/26.3 weiterhin zurückgestellt.

- Abschließende separate [Spielmatrix 48369522141](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48369522141): acht Jobs erfolgreich einschließlich öffentlicher Windows-/Linux-Weltneustarts und separatem Fixture-Weltjob; macOS Intel weiterhin bestätigter virtueller Grafikfehler (GLFW/Vulkan/Exit 255), insgesamt nicht grün. Der vorherige Linux-GitHub-403 wiederholte sich hier nicht. Kein Ersatz für physische Mac-Spiel-/Konto-/Signier-/UI-Abnahme.

## Fortsetzung: Modrinth-Suche und gepinnte Versionsentwürfe

- [x] Aktive Such-/Versionsauswahl aus LiquidLauncher-Konzept adaptiert: bewusste API-Zustimmung, Fabric-26.2/stabil/clientfähig, feste API ohne Redirects, begrenzte Antworten, Lizenz-/Abhängigkeitsanzeige. Keine lokalen Hash-Uploads oder Hintergrundabfragen.
- [x] Explizite Version plus SHA-256-Metadatenpin; vor lokalem Ein-Mod-`.mrpack`-Entwurf erneut abfragen/vergleichen. Erforderliche Abhängigkeiten/Konflikte brauchen Kenntnisnahme; kein automatischer Resolver. JAR-Download und aktive Auswahl weiterhin getrennt.
- [x] Quellstand `c621f6e`: lokal 184 Tests/UIbuild bestanden. Native Launcher-CI [48396385618](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48396385618) auf Windows/Linux/macOS vollständig erfolgreich, einschließlich Rusttests, Installer, neun Offline-Gates und bestehendem realem CDN-Transfer/deaktiviertem Neustart.
- [ ] Separate neue Such-/Versions-/Entwurfs-Live-API-Abnahme, vollständige Pack-Overrides/Abhängigkeits-/Updateverwaltung, Empfehlungen und Eigentümer-/physische Abnahmen bleiben offen. Launcher ist noch nicht vollständig abgeschlossen; keine neuen Clientmodule oder 26.3-Portierung in diesem Inkrement.

## Fortsetzung: echte native Modrinth-Suchabnahme

- [x] `cd7fb40`: [Launcher-CI 48406969381](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48406969381) vollständig erfolgreich auf Windows/Linux/macOS, inklusive Installer und **echter produktiver Suche → Versions-/Lizenzabfrage → gepinntem lokalem Entwurf → ZIP-Vorschau**. Zustimmungsverweigerung, falscher Metadatenpin, Wiederholung und unveränderter Entwurf nach Offline-Neustart abgedeckt; ZIP-Index/Hashes gegen unabhängigen Vorab-Pin geprüft. Keine JAR vor separater Downloadzustimmung, keine Aktivierung oder Modausführung.
- [x] Lokal 187 Tests und UIbuild bestanden; drei Schema-2-Evidence-Artefakte vorhanden. Keine neue Releaseveröffentlichung/Überschreibung.
- [ ] Vollständige Pack-Overrides/Abhängigkeits-/Updateverwaltung, Empfehlungen und Eigentümer-/physische Abnahmen bleiben offen. Separater öffentlicher Linux-Spieltest `48406969384` erneut GitHub-Katalog HTTP 403; Ursache/Robustheit untersuchen, nicht als Rate-Limit-Fix ausgeben. Launcherpriorität unverändert.

## Fortsetzung: GitHub-Katalogdiagnose und CI-Kontingentisolierung

- [x] Wiederkehrenden Linux-Katalog-403 mit neuen geprüften Antwortheadern untersucht: bei `3a43b8f` tatsächlich anonymes Kontingent 60/Rest 0. Kein bloß vermuteter Rate-Limit-Befund mehr für diesen konkreten Fehler.
- [x] Produktion: eigener begrenzter HTTPS-Katalogtransport ohne Redirects, Status-/Headerdiagnose, selektive maximal drei Wiederholungen, ETag-Prozesscache ausschließlich nach HTTP 304; niemals stale-on-error oder stiller Offline-Fallback. Keine Tokens/Backenddienste im Releasepfad.
- [x] Nur öffentlicher Debug-CI-Erststart: kurzlebiges nur lesendes Jobtoken über stdin, aus Child-Environment entfernt, fester API-Endpunkt, keine Asset-/UI-/Spiel-/Dateiweitergabe. Neue Header-/Socket-/Scopeprüfungen; Windows-Fixturemodus explizit blockierend.
- [x] `1f51348`: lokal 188 Tests/UIbuild, [native Matrix 48417161449](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48417161449) vollständig grün auf drei OS; [Spielmatrix 48417161444](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48417161444) acht Erfolge, nur bekannter MacIntel-GLFW/Vulkanfehler. Öffentliche Windows-/Linux-Erstinstallation/Spiel/Offline-Neustart jetzt bestanden.
- [ ] Anonyme Produktionskontingente werden dadurch nicht aufgehoben. Vollpack-/Overrides-/Abhängigkeits-/Updateverwaltung, Mac-Spiel-/Eigentümer-/physische Abnahmen weiter offen; Launcher vor neuen Clientmodulen/26.3. Keine neue Releaseveröffentlichung.

## Fortsetzung: explizite Modrinth-Abhängigkeitssammlungen

- [x] Sitzungssammlung bis 16 bewusst gewählte gepinnte Versionen; direkte bewusste Projekt-/exakte Versionsnavigation auch ohne Projekt-ID oder außerhalb normaler 20 Treffer. Keine automatische Versionswahl, keine Hintergrundrekursion oder Installation.
- [x] Native erneute Prüfung aller Pins (120s gesamt), deklarierte transitive Pflicht-/exakte Verweise innerhalb der Sammlung, optionale exakte Vorgaben bei bewusster Mitwahl, Konflikte, eingebettete Projektdubletten und maximale Größe prüfen. Nova-verwaltete Fabric API nicht verdoppeln oder mit erfundenen exakten Modrinth-IDs freigeben. Kanonischer gemeinsamer Entwurf, Download/Aktivierung getrennt.
- [x] `788fff4`: lokal 192 Tests/UIbuild bestanden, [native Drei-OS-Matrix 48494917457](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48494917457) vollständig erfolgreich mit fünf neuen Graphprüfungen/zehn Offline-Gates. [Spielmatrix 48494917560](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48494917560) acht Erfolge, nur bekannter MacIntel-GLFW/Vulkanfehler.
- [ ] Eigener Live-Mehrmod-Sammlungs-/exakter Abhängigkeitsnavigationsnachweis, vollständiger Versionsbereichs-/Modkompatibilitätsresolver, Pack-Overrides/Updateverwaltung und Eigentümer-/physische Abnahmen weiter offen. Graphprüfung nicht als vollständige Launcherfreigabe ausgeben; keine neuen Clientmodule oder 26.3-Portierung.

## Fortsetzung: Live-Nachweis der Zwei-Projekt-Sammlung

- [x] `6907ad7`: [native Drei-OS-Matrix 48730214227](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48730214227) vollständig erfolgreich. Iris/Sodium-Metadaten einschließlich Iris-Pflichtverweis vor Appstart unabhängig gepinnt, genaue Versionsnavigation ohne Projekt-ID, Zustimmung-/stale-Pin-/fehlende-Pflichtabhängigkeits-/Dublettenverweigerung und gemeinsamer nativer Entwurf geprüft.
- [x] Umgekehrte Sammlungsreihenfolge liefert denselben Entwurf; tatsächlichen ZIP-Index/Fingerprint gegen unabhängige Metadaten-/Sammlungspins prüfen und Archivbytes nach Offline-Neustart unverändert. Zehn native Offline-Gates; keine JARs, Aktivierung oder Modausführung. Drei Evidence-Artefakte vorhanden. Keine eigene Infrastruktur und keine Downloadfreigabe in dieser Debugphase.
- [x] Lokal 203 Tests/UIbuild bestanden. [Spielmatrix 48730214213](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48730214213) acht Erfolge, nur bekannter MacIntel-GLFW/Vulkanfehler; öffentliche Windows-/Linux-Welt-/Offlineabläufe bestanden.
- [ ] Physische UI-/Modkompatibilitäts-/Versionsbereichsprüfung sowie vollständige Pack-Overrides/Updateverwaltung und Eigentümerabnahmen bleiben offen. Iris/Sodium nicht als ausgeführt oder allgemein kompatibel freigeben. Launcherpriorität unverändert.

### Launcher-Folgeinkrement: bewusste Zusatzmod-Versionsprüfung

Neue geprüfte Modrinth-CDN-Downloads erhalten unveränderliche lokale Herkunftsbelege. UI kann Herkunft offline einlesen und nach expliziter Auswahl/Zustimmung Versionen prüfen: lokale Hashes vor Netzwerk, ursprüngliche API-Dateiidentität bestätigen, spätere stabile Fabric-26.2-Veröffentlichungen anzeigen. Keine automatische Versionswahl, kein Download/Überschreiben/Aktivieren, kein eigener Backenddienst oder Hash-Upload. Legacydateien bleiben ohne Beleg unbekannt. Quellstand `0984c97`, native [48733075897](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48733075897): alle vier Jobs erfolgreich; Windows/Linux/macOS bestehen Rust-/Compiler-/Paketprüfungen und echten CDN-/Herkunfts-/expliziten API-Versionsprüfungsablauf mit unverändertem Offline-Neustart/elf Netzwerksperren. Lokal 206 Tests (52 Node + 49 Launcher-Python + 105 Client-Python), UI-Build/diff erfolgreich. Vollständige Update-/Pack-/Override-/Kompatibilitätsverwaltung weiterhin nicht als fertig markiert. Launcher bleibt vor Clientmodulen.

Separate Spielregression `48733075905`: acht Erfolge, nur bestehender macOS-Intel-Grafikfehler (GLFW/Vulkan-Pufferallokation). Windows-/Linux-Installation/Welt/Offline-Neustart und Linux-Launcher-Spielharness bestanden; keine neue Veröffentlichung oder vollständig fertige Launcher-/Clientbehauptung.

### Launcher-Folgeinkrement: gezielter lokaler Versionswechsel statt Vollauswahl-Ersetzen

Nach getrenntem Download neue lokale Version bewusst gegen eine aktive Zusatzmod prüfen/übernehmen, mit unverändertem Rest der Auswahl. Instanzlease, lokale Herkunft/Hashes, gleiche primäre Fabric-ID, vollständige neue Auswahlprüfung, gepinnte Vorher-/Nachhervorschau und explizite Bestätigung. Vorherige Auswahl unveränderlich sichern, keine JAR löschen/überschreiben; bewusster Rückwechsel möglich. Kein Netzwerk-/Semver-/Kompatibilitätsversprechen. Quellstand `b9c00c4`: [48787760336](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48787760336) mit allen vier Jobs erfolgreich. Sieben neue Rusttests und native Drei-Prozess-Fixture-Abnahme auf Windows/Linux/macOS bestanden, ebenso bestehende Paket-/Live-CDN-/API-/Sammlungsprüfungen. Lokal 214 Tests (57 Node + 52 Launcher-Python + 105 Client-Python), UI-Build/diff erfolgreich. Synthetischer Hin-/Rückwechsel ist keine echte Modausführungs-/Versionsbereichskompatibilitätsabnahme. Vollpack/Overrides/allgemeine Kompatibilität bleiben offen; keine neuen Clientmodule.

Separate Spielregression `48787759781`: acht Erfolge; nur bestehender macOS-Intel-Grafikfehler (GLFW/Vulkan-Pufferallokation). Windows-/Linux-Installation/Welt/Offline-Neustart und Linux-Launcher-Spielharness bestanden. Keine neue Veröffentlichung oder vollständig fertige Launcher-/Clientbehauptung.

### Launcher-Abnahme: zwei echte Modrinth-Versionen gezielt wechseln

Neue Drei-Prozess-/Drei-OS-Liveabnahme für produktive API-/Entwurfs-/CDN-/Herkunfts-/Einzelmodwechselkette angeschlossen. Zwei echte stabile Sodium-Fabric-26.2-Versionen vorher unabhängig gepinnt, keine Python-JAR-/Belegerstellung oder Versionsfallback. Getrennte explizite Aktivierung/Wechselvorschau/Übernahme, Sicherung, Offline-Neustart, Rückwechsel, weiterer Neustart. Nur unverändert zu erhaltender Resteintrag synthetisch; keine Modausführung, keine allgemeine Kompatibilitätsgarantie. Quellstand `5525700`: [48809849290](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48809849290), alle vier Jobs erfolgreich; echter Zwei-Versionen-Ablauf inklusive API-/CDN-/Herkunftsprüfung, Hin-/Rückwechsel und Offline-Neustarts auf Windows/Linux/macOS bestanden. Lokal 222 Tests (60 Node + 57 Launcher-Python + 105 Client-Python), UI-Build/diff erfolgreich. Launcherpriorität; keine Clientmodule/Releaseveröffentlichung.

Separate Spielregression `48809849121`: acht Erfolge, nur bestehender macOS-Intel-Grafikfehler (GLFW/Vulkan-Pufferallokation). Kein fertiger Vollpack-/Override-/allgemeiner Kompatibilitätsnachweis; keine neue Veröffentlichung.

### Launcher: Override-Inhalte prüfen und Daten isoliert vorbereiten

Neue getrennte Offline-Inhaltsvorschau und bestätigte unveränderliche Ablage unter pack-preparations (keine aktive Spielkonfiguration). CRC-/Header-/Dateityp-/Größenlimits im ZIP-Unterbau; portable Daten-Whitelist, Client-Vorrang, Kollisionsprüfung und vollständiger Inhaltspin im Core. Wiederholung prüft exakten Baum/Hashes, niemals überschreiben; nur Abschlussmanifest zuletzt. Quellstand `7dc60fb`, [48855390949](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48855390949): alle vier Jobs erfolgreich; neue Rust-/native Drei-Prozess-/Paketprüfungen auf Windows/Linux/macOS bestanden, ebenso bisherige Live-Modrinth-Prüfungen. Lokal 228 Tests (63 Node + 60 Launcher-Python + 105 Client-Python), UI-Build/diff erfolgreich. Serverdaten auslassen/ausweisen, unzulässige Clientdaten blockieren den gesamten Schritt. Vollständige isolierte Packinstallation/Startpfad bleiben offen, bisherige Pack-Download-/Aktivierungssperren unverändert. Keine Clientmodule/Releaseveröffentlichung.

Separate Spielregression zu `7dc60fb`: [48855390956](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48855390956), **8 Jobs erfolgreich, 1 fehlgeschlagen**. Windows-/Linux-Spieltest, Launcher-Spielstart, Distribution und Offline-Tests bestanden. `published-client-game-smoke (macos-15-intel)` scheitert erneut mit `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED` und `Failed to allocate VkBuffer` (Check `150233815042`). Kein erfolgreicher Mac-Intel-Spielnachweis; native macOS-Abnahme ist davon getrennt.

### Launcher zuerst: isolierte Packinstanzen, Drei-OS-/Linux-Spielabnahme bestanden

Lokale Installation erforderlicher indexgeprüfter Clientmods plus zulässiger Override-Seeds in eine eigene Instanz implementiert. Separate explizite persistente Auswahl; echter Start-/Dateiprüfpfad löst diese Auswahl auf, unveränderte Standardinstanz als ausdrücklich wählbarer Standard. Keine implizite Auswahl, kein Überschreiben, keine Downloads, keine optionalen/serverseitigen Mods. Quellstand `8ab409c`: [native Matrix 48866976834](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48866976834) alle vier Jobs erfolgreich; Rust-/Desktop-/Debugpaketprüfungen auf Windows/Linux/macOS bestanden. Echter isolierter Linux-Spielweltstart und Wiederherstellung nach Neustart im loopback-only Namespace in [48866976854](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48866976854) erfolgreich. Spielmatrix insgesamt 8/9, erneut Mac-Intel-GLFW/Vulkan-Fehler. Kein isolierter Windows/macOS-Spielwelt- oder universeller Packnachweis. Kein neuer Client-Modulschritt. Grenzen/Mutabilität siehe `launcher/VALIDATION.md`.

Spielweltabnahme erweitert und für Linux bestätigt (Quellstand `8ab409c`, siehe Ergebnis unten): Der Fixture-Launcher-Welttest installiert/wählt nun über echte IPC eine isolierte Packinstanz, verwendet einen zulässigen Text-Override als initialen Phasen-Seed, speichert eine echte Welt dort und öffnet sie nach Launcher-/Spielneustart offline erneut. Der öffentliche Preview-Test bleibt separat ein Standardinstanztest. Rust/Python verlangen den ausgewählten Pfad, erhaltene Modkopie/Seeds/Planidentität und unveränderte Standardinstanz. Ausschließlich Testharness-Änderung im Java-Testquellbaum, keine Client-Module geändert. Lokale Prüfsuite: 65 Node + 62 Launcher-Python + 105 Client-Python = 232 Tests erfolgreich, UI-Build/diff erfolgreich; neue Rust-/native Ergebnisse inzwischen wie unten belegt bestätigt.

### Launcher zuerst: fehlende JARs bei Override-Packs, native Drei-OS-Abnahme bestanden

Vollständige Inhalts-/Quellenprüfung trotz fehlender Pflichtmods und separater zugestimmter Downloadpfad implementiert. Kompletter ZIP-Inhaltspin bindet auch überschattete/Serverdaten; Index-/Namenspin genügt nicht. Gemeinsamer begrenzter CDN-Transferkern mit SHA-512/Fabric-/No-clobber-/Herkunftsprüfung, keine Instanzanlage/Seedkopie/Installation/Auswahl beim Download. Legacy-Override-Download-/JAR-only-Übernahmesperren bleiben erhalten. Live-CDN-/Neustart-/Negativbelege erweitert; alle Offline-Gate-Suiten prüfen zwölf Onlinebefehle. Lokal 236 Tests/UI-Build/diff erfolgreich. Quellstand `8939d70`, [48873977479](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48873977479): alle vier Jobs erfolgreich, neue Rust-/native Drei-OS-/Debugpaket-/echte Override-CDN-/Neustartprüfungen bestanden. [Spielregression 48873977478](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48873977478) 8/9: isolierter Linux-Packweltstart/Offline-Neustart und öffentliche Windows-/Linux-Spieltests bestanden, erneut Mac-Intel-GLFW/Vulkan-Fehler. Keine Ausführung des live heruntergeladenen Sodium-Mods oder Mac-Spielabnahme behauptet. Keine Clientmodule oder Veröffentlichung; optionaler Modumfang/Abhängigkeiten weiter offen. Details `launcher/VALIDATION.md`.

### Launcher zuerst: optionale Clientmods, Drei-OS-/Linux-Spielabnahme bestanden

Optionale Mods in isolierten Packinstanzen standardmäßig abgewählt, nur ausdrücklich ausgewählte Client-Indexnamen ergänzen den zwingenden Pflichtumfang. Installation bindet vollständigen Archivinhalt UND exakten Plan-SHA-256 samt neuer Bestätigung; keine still geänderte Auswahl. Bestehende Schemas/required-only Instanzidentitäten und No-clobber-/Metadaten-/Hashschutz bleiben erhalten. Bewusst gewählte fehlende optionale Mods separat mit bestehendem Vollinhalt-CDN-Pfad beziehbar. Quellstand `82de7b3`, [48877416656](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48877416656): alle vier Jobs erfolgreich, neue native Drei-OS-/Debugpaket-/Neustartprüfungen bestanden. [Spielmatrix 48877416612](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48877416612) 8/9: Linux-Spielwelttest mit ausdrücklich optionalem Harness und echtem Offline-Neustart erfolgreich, öffentliche Windows-/Linux-Spieltests bestanden, erneut Mac-Intel-GLFW/Vulkan-Fehler. Kein beliebiger Mod-/Mac-Spielnachweis. Lokal 241 Tests/UI-Build/diff erfolgreich. Keine Clientmodule oder Veröffentlichung. Allgemeine Abhängigkeits-/Konfliktauflösung, weiterer Packumfang und Eigentümer-/Signierungs-/physische Abnahmen bleiben offen. Details `launcher/VALIDATION.md`.

### Launcher: reine Modlisten als isolierte Packinstanzen (Drei-OS-/Linux-Spielabnahme bestanden)

Auch `.mrpack` ohne Client-Override-Dateien können jetzt separat installiert und ausgewählt werden, einschließlich passender erzeugter Modrinth-Entwürfe. Vollständiger Archivinhaltspin und exakter Planpin, explizite optionale Auswahl, getrennte Downloadzustimmung und unveränderliche Modkopien bleiben Pflicht. Leeres eigenes Spielverzeichnis wird explizit angelegt; kein Auto-Start/Auto-Auswählen und keine Änderung alter Instanzidentitäten. Datenquarantäne verlangt weiterhin echte Clientdaten. Lokal 246 Tests (74 Node, 67 Launcher-Python, 105 Client-Python), UI-Build/diff bestanden. Quellstand `fa95b8f`: native Drei-OS-/Debugpaket-/Neustartabnahme [48880693983](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48880693983) **alle vier Jobs erfolgreich**. Spielmatrix [48880694040](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48880694040) **8/9**: echter seedloser Linux-Packweltstart und Wiederöffnung derselben Welt nach netzwerklosem Neustart sowie öffentliche Windows-/Linux-Spieltests erfolgreich. Nur macOS-Intel-Job `150323324697` fehlgeschlagen, erneut bestätigte `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED` und `Failed to allocate VkBuffer`. Kein Mac-Spielerfolg oder allgemeine Modkompatibilität behauptet. Keine Clientmodule/Release geändert; allgemeiner Solver, weiterer Packumfang und offene Konto-/Signier-/physische Abnahmen bleiben offen.

### Launcher: beschädigte Packkataloge diagnostizieren (Drei-OS-Abnahme bestanden)

Unvollständige/veränderte Instanzen blockieren nicht mehr die komplette Instanzliste. Begrenzte nur lesende Diagnose zeigt gesunde Instanzen separat; ungültige/fehlende Auswahl bleibt ausdrücklich gesperrt, kein Standard-Fallback. Gesunde Instanz oder Standard bewusst wählen, Katalog erneut prüfen; keine automatische Reparatur/Löschung. Verknüpfte Auswahl bleibt auch beim Rücksetzen gesperrt. Native Drei-Prozess-/Debugpaketfixture enthält beschädigte JSON-Auswahl, fehlende/unvollständige Zielinstanz und unverändert erhaltenen defekten Baum neben drei gesunden Packs. Lokal 252 Tests/UI-Build/diff bestanden; Quellstand `4e3f2df`: [49015313377](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49015313377) **alle vier Jobs erfolgreich**, einschließlich neuer Rust-/nativer Drei-OS-/installierter Debugpaket-/Diagnose-/Auswahl-/Neustartprüfungen. Spielregression [49015313356](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49015313356) **8/9**: Linux-Packweltstart mit netzwerklosem Neustart und öffentliche Windows-/Linux-Spieltests erfolgreich; nur macOS-Intel-Job `150765237636` erneut mit bestätigten `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED` und `Failed to allocate VkBuffer` fehlgeschlagen. Kein Mac-Spielerfolg oder allgemeine Modkompatibilität behauptet. Keine Module oder Release geändert; Launcher bleibt Priorität.

### Launcher: reversible Packinstanz-Archivierung (Abnahme läuft)

Gesunde, nicht ausgewählte Packinstanzen nach ausdrücklicher Bestätigung mitsamt Welten/Konfigurationen per Verzeichnisverschiebung archivieren und später separat wiederherstellen. Keine Löschung, Komprimierung, Platzfreigabe oder Backupgarantie; kein automatischer Auswahlwechsel, kein Überschreiben vorhandener/unvollständiger Ziele. Daten-/Spiellease gemeinsam mit Start/Installation. Je 16 aktive/archivierte Einträge, beschädigte Archive separat diagnostizieren. Lokal 259 Tests (82 Node + 72 Launcher-Python + 105 Client-Python), UI-Build/diff bestanden. Neue native Drei-OS-/Paket-/Weltabnahme noch ausstehend. Keine Module/Release geändert.
