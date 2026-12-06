# Unknown Nova

Projektleitung: **SampleCraft**. Ziel ist ein Fabric-Client für **Minecraft 26.2**, mit Donut-Oberfläche und zusammengeführten Funktionen aus Spectre, Donut, Meteor und LiquidBounce. Urheber und Lizenzen der Ausgangsprojekte bleiben erhalten.

> **Entwicklungsstand, kein fertiger Gesamtclient.** Die vollständige Donut-UI, die meisten fremden Module sind noch nicht vollständig integriert; der native Unknown-Nova-Launcher ist jetzt in aktiver Umsetzung, noch nicht abgenommen. Der Java-25-Build, 101 Python-Tests sowie netzisolierte Entwicklungs- und Produktions-JAR-Starts mit begrenzten Bewegungs-/Auto-Respawn-/Progress-HUD-/Tageszeit-/Niederschlags-/Fullbright-/Zoom-Scroll-Spielchecks sind in GitHub Actions bestanden. Launcher-/Konto-, Bedienungs- und Plattformabnahmen bleiben offen. [Prüfprotokoll](unknown-nova/integration/VALIDATION.md). Siehe [Plan.md](Plan.md) und [Integrationsstatus](unknown-nova/integration/README.md).

**Neuer verifizierter Teilschritt:** optionale Meteor-inspirierte Scroll-Empfindlichkeit im bestehenden **Visuals → Zoom**: Legacy bleibt Standard, Scaled berücksichtigt Delta-Größe und Empfindlichkeit, 0 gibt Zooms Scrollbesitz frei. 101 Python-Tests, Java-25-Build/Paketprüfung und beide netzisolierten Spieljobs im [CI 47655331372 bestanden](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47655331372) (Code `1d59425`, 120 Module / 845 Controls). [Bedienung und Prüfgrenzen](unknown-nova/integration/ZOOM-SCROLL.md).

**Vorheriger verifizierter Teilschritt:** Donut-Lightmap-Gamma 1000 im bestehenden Fullbright; Custom bleibt Default mit altem Gammawert. Gespeicherte Minecraft-Helligkeit und Spielereffekte werden nicht überschrieben, Xray hat weiter Vorrang. 97 Python-Tests, Java-25-Build/Paketprüfung und beide netzisolierten Spieljobs im [CI 47653689745 bestanden](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47653689745) (Code `88d1d7b`, 120 Module / 843 Controls). [Bedienung und Grenzen](unknown-nova/integration/FULLBRIGHT.md).

**Verifizierter Teilschritt:** rein visuelle Niederschlagsspalten in Spectre Sky (Server/Clear/Rain/Snow, Stärke, No-Render-Vorrang), ohne Weltwetteränderung. 93 Python-Tests, Java-25-Build/Paketprüfung und beide netzisolierten Spieljobs im [CI 47651119462 bestanden](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47651119462) (Code `a68dc3f`, 120 Module / 842 Controls). [Umfang und Grenzen](unknown-nova/integration/PRECIPITATION.md).

## Launcher hat jetzt Vorrang

Aktiver Nova-Einstieg statt LiquidBounce-API: eigene native Oberfläche/Icons, getrennte Instanzen, verwalteter GitHub-Releasekanal, Microsoft-Gerätecode und optionaler OS-Kontospeicher, Start/Stop/Protokoll sowie vorbereiteter Offlinepfad. **Noch keine Fertigmeldung:** Native CI läuft; echte Installation/Anmeldung/Update-/Launcher-zu-Spiel-Abnahme fehlen. Öffentliche Releases und Eigentümersignierung noch nicht eingerichtet. [Launcher](launcher/README.md), [verbindliche Freigabeschritte](launcher/RELEASING.md). Weitere Modulports sind bis dahin pausiert.

## Ohne eigenen Server

Die Mod ist ausschließlich clientseitig (`environment: client`); ein eigener Unknown-Nova-Backend- oder dedizierter Minecraft-Server ist nicht vorgesehen. Im Einzelspieler verwendet Minecraft seinen lokalen integrierten Spielserver. Es ist keine serverseitige Installation dieser Mod vorgesehen.

**Ohne eigenen Server bedeutet nicht automatisch ohne Internet:** Minecraft/Fabric/Java müssen zuerst installiert werden; Microsoft-Anmeldung, Skins und optionale Medienfunktionen verwenden externe Dienste. Online-Lyrics sind jetzt standardmäßig **aus**, der eigene Browsercode startet Chromium erst nach Go/YouTube/SoundCloud – nicht schon beim Öffnen des Players. Vorbereitete Linux-Starts ohne externe Netzwerkverbindung sind sowohl im Entwicklungsmodus als auch mit unveränderter Produktions-JAR und separatem Testtreiber geprüft; Launcher-Installation und gültige Offline-Kontositzung noch nicht. Details und Abnahmetests: [OFFLINE.md](unknown-nova/integration/OFFLINE.md).

## Was derzeit im Code enthalten ist

- Spectre 0.9.1 als Basis; **120 registrierte Module** laut generierter Quellreferenz. Das ist keine Aussage über fehlerfreie Funktion im Spiel.
- Donut-Teilport **Progress HUD**: drei unabhängige lokale Echtzeit-Countdowns, explizite Start/Pause/Reset-Aktionen, manuelle Fortschritts-/Basiszähler, Position/Skalierung sowie expliziter Maus-/Pfeiltasten-Positionseditor mit Vorschau auch bei deaktiviertem Modul. Beobachteter Fokusverlust beendet Ziehen; kein Autostart und keine Discovery-/Serverfunktion. [Bedienung, Speichergrenzen und Tests](unknown-nova/integration/PROGRESS-HUD.md).
- Meteor-Teilportierungen: Auto Respawn (mit optionalem LiquidBounce-Delay), Air Jump, Parkour als „At Edge“ in Auto Jump, Anti Void (abgesicherter Jump-Modus, Flight fehlt), Fast Climb (Velocity und optionaler Client-Timer), Anti AFK (Jump/Swing und optionaler sichtbarer Client-Spin).
- LiquidBounces **Double Jump** als zusätzlicher Modus im vorhandenen **Air Jump**. „Free“ bleibt Standard; „Maintain Level“ gilt nur dort. Double Jump gewährt nach Bodenkontakt einen Zusatzsprung, nicht beim Einschalten in der Luft. GhostBlock ist nicht portiert. Isolierte Logik-/Grenzwerttests und zusätzliche Live-Client-Szenarien sind im CI bestanden: kontrollierte Eingabeereignisse und natürlicher Sprung-/Landebogen. Keine vollständige Geräte-/Server-/Survival-Abnahme. [Testumfang](unknown-nova/integration/MOVEMENT.md).
- LiquidBounce-Teilport **Time Changer**: sechs feste Tageszeit-Vorgaben und unveränderte Serverzeit im vorhandenen Modul; bisheriger Custom-Wert/Default bleiben erhalten. Nur lokale Uhrprojektion, keine Serverzeit-/Paketänderung; kein vollständiges CustomAmbience. [Bedienung und Prüfgrenzen](unknown-nova/integration/TIME-CHANGER.md).
- Eigene Fabric-ID **`unknown-nova`**, Entwicklungsartefakt **`unknown-nova-0.1.0-dev+mc26.2.jar`**, Konfiguration unter **`config/unknown-nova/`**, Baupläne unter **`unknown-nova/schematics/`**.
- Interne Java-Pakete, Ressourcen, Addon-API und Profilformat behalten vorerst Spectre-Namen. **Nicht parallel mit Spectre installieren**; Fabric blockiert diese Kombination ausdrücklich. Alte Addons sind damit nicht automatisch kompatibel.
- Statisches [Quelleninventar](unknown-nova/integration/INVENTORY.md) mit Einstellungsdeklarationen, Imports, Quellhashes, möglichen Äquivalenten, Portierungsstatus und Mixin-Zielausdrücken. Namensmatches sind keine Funktionsgleichheit; dynamische/geerbte Einstellungen und transitive Abhängigkeiten sind noch manuell zu prüfen.

**Anti-AFK-Erweiterung:** „Spin (client)“ ist standardmäßig **aus**; Geschwindigkeit und Drehrichtung sind einstellbar. Menü/Overlay, Pause/Fokusverlust, Angriff/Benutzung und konkurrierender Flug unterbrechen die Aktionen. Jump/Swing warten nach einer Unterbrechung das volle Intervall. Keine neuen Chat-/Hotbar-/Strafe-Aktionen und keine AFK-Bypass-Garantie. [Bedienung, Upstream-Unterschiede und Tests](unknown-nova/integration/ANTI-AFK.md).

**Neuer Workspace-Teilport:** Favoriten, kombinierbare Filter, Suche über Modul- und Einstellungsbezeichnungen, fixierte Editorauswahl und kompakte Einstellungsseite. Tab/Kategorie/Auswahl/Suchtext/Favoriten werden als reine UI-Daten lokal gespeichert; Wiederherstellen schaltet keine Module ein. Die Kategorie „Base Builder“ und das Builder-Werkzeug sind getrennt erreichbar. Details und noch offene Bedien-/Fenstergrößentests: [UI.md](unknown-nova/integration/UI.md).

Donuts Farbpalette und Interaktionen sind teilweise adaptiert, aber die Oberfläche ist **noch keine vollständige Donut-Portierung**. Die Bäume unter `upstream/` sind Referenzquellen, keine gleichzeitig geladenen Mods. `launcher/` enthält weiterhin LiquidLauncher und startet LiquidBounce – **nicht als Unknown-Nova-Launcher benutzen oder verteilen**.

## Bauen und prüfen

Zielumgebung:

| Komponente | Vorgabe |
|---|---|
| Minecraft | 26.2 |
| Java | JDK 25 |
| Gradle | 9.5.1 |
| Fabric Loader | mindestens 0.19.3 |
| Fabric API | 0.155.2+26.2; spätere Versionen nur nach Kompatibilitätsprüfung |

```sh
# Aus dem Repository-Hauptverzeichnis; Python 3.11+, nur Standardbibliothek:
python3 -m unittest discover -s unknown-nova/tools/tests -v
python3 unknown-nova/tools/generate-docs.py
python3 unknown-nova/tools/inventory.py --check

# Mit JDK 25 und Gradle 9.5.1; benötigt Zugriff auf Maven/Minecraft-Repositories:
cd unknown-nova
gradle :Spectre-26.2:build
# Optional: nur die isolierten Java-Bewegungschecks (Gradle muss dennoch konfiguriert werden)
gradle :Spectre-26.2:movementChecks
# Isolierte Suche-/Layout-/UI-Persistenzchecks ohne Spielfenster:
gradle :Spectre-26.2:workspaceChecks
# Isolierte Freigabe-/Callbackchecks ohne Browser oder Spielfenster:
gradle :Spectre-26.2:mediaChecks
```

Die JARs liegen unter `unknown-nova/Spectre-26.2/build/libs/`. Windows: alternativ `unknown-nova/build.ps1` mit JDK 25 verwenden; dortige Ausgabe unter `unknown-nova/dist/`. Die `-sources.jar` ist **nicht** die installierbare Mod. Installationsversuche nur mit einer separaten Testinstanz und Wegwerf-Welten durchführen, nicht mit wichtigen Spielständen.

Die GitHub Action prüft Python-Tests und generierte Dateien, baut mit JDK 25, führt isolierte Java-Bewegungs-/Workspace-/Medienchecks aus und prüft das Produktionspaket. Zwei separate Jobs starten vorbereitete Entwicklungs- und Produktions-JAR-Instanzen in extern netzgetrennten Linux-Umgebungen bis in die lokale Welt, den Workspace und das passive Player-Fenster. Beide Jobs verlangen zusätzlich die beschriebenen Air-Jump- und Anti-AFK-Szenarien. Der Produktionstest verwendet die unveränderte JAR aus dem Build-Job, ohne Entwicklungsmodus und mit externem Testtreiber. [Lauf 47550349142](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47550349142) ist erfolgreich; Umfang und Grenzen stehen im [Prüfprotokoll](unknown-nova/integration/VALIDATION.md). Build und begrenzter Smoke-Test sind keine vollständige Spielabnahme. Artefakte heißen ausdrücklich **development-client**.

## Vorhandene Spectre-Konfiguration übernehmen

Minecraft und alle Konfigurationseditoren schließen. **Vor dem ersten Nova-Start** ausführen, solange `config/unknown-nova/` noch nicht existiert. Vorher ein eigenes Backup erstellen.

```sh
# Nur prüfen/auflisten, keine Änderung:
python3 unknown-nova/tools/migrate-config.py --game-dir "/Pfad/zur/Testinstanz"
# Nach Prüfung ausdrücklich anwenden:
python3 unknown-nova/tools/migrate-config.py --game-dir "/Pfad/zur/Testinstanz" --apply
# Unveränderten Import prüfen, danach bei Bedarf verlustfrei zur Seite verschieben:
python3 unknown-nova/tools/migrate-config.py --game-dir "/Pfad/zur/Testinstanz" --rollback
python3 unknown-nova/tools/migrate-config.py --game-dir "/Pfad/zur/Testinstanz" --rollback --apply
```

Das Werkzeug kopiert nur ausgewählte JSON-Einstellungen und Profile, verändert das Original nicht und verweigert vorhandene Ziele, Links, unbekannte Modul-/Profilversionen oder beschädigte Eingaben. Importierte Module sind zunächst deaktiviert; Profil-Autoload und Online-Lyrics werden beim Import ausgeschaltet. **Keine Übernahme von `accounts.json`, `proxies.json`, Browserprofilen, Theme-Dateien, Caches, Builder-Jobs oder ausführbaren Dateien.** Baupläne nach Sichtprüfung manuell in den neuen Ordner kopieren. Nach einem Nova-Start können Dateien bereits verändert sein; dann verweigert der automatische Rollback die Änderung, statt neue Einstellungen zu verlieren. Weitere Grenzen stehen im [Integrationsstatus](unknown-nova/integration/README.md).

## Herkunft und Sicherheit

- Spectre: GPL-3.0-only, ursprünglicher Quellbaum und Hinweise unter `unknown-nova/`.
- Donut: MIT, Original unter `upstream/donut-client-main/`.
- Meteor: GPL-3.0, Original unter `upstream/meteor-client-master/`.
- LiquidBounce: GPL-3.0-or-later, Original im versionsgebundenen Verzeichnis unter `upstream/`.
- LiquidLauncher: GPL, Original unter `launcher/`.

Die Lizenztexte der adaptierten Donut-, Meteor- und LiquidBounce-Teile liegen auch in den Modressourcen. Eine vollständige Lizenz-/Abhängigkeitsprüfung vor Veröffentlichung steht aus. Der [historische Spectre-Sicherheitsbericht](unknown-nova/SECURITY-REPORT.md) ist **keine Zertifizierung von Unknown Nova**. Insbesondere speichert die übernommene Konten-/Proxyverwaltung Zugangsdaten unverschlüsselt; keine Konfigurationsordner öffentlich teilen.

### Neuester geprüfter Teilstand: Fast-Climb-Timer

Optionaler Timer-Modus mit gemeinsamer Speed-Zuständigkeit statt gestapelter Faktoren; Velocity bleibt Standard. **64 Python-Tests**, Java-25-Build/Helferchecks/Paketprüfung sowie netzisolierte Entwicklungs- und unveränderte Produktions-JAR-Spieltests bestanden: [CI 47552739750](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47552739750). Kontrollierte Leiter-/Timerprüfungen sind keine vollständige Modul- oder Multiplayerfreigabe. [Bedienung und Grenzen](unknown-nova/integration/FAST-CLIMB.md), [exakter Code-/Testnachweis](unknown-nova/integration/VALIDATION.md).

### Neuester geprüfter Teilstand: Anti-Void-Jump

Sprung nur beim tatsächlichen Abstieg im bisherigen Höhenfenster, neue Fokus-/Flug-/Spielerzustands-Guards. **68 Python-Tests**, Java-25-Build/Helferchecks/Paketprüfung und beide netzisolierten Spieljobs bestanden: [CI 47566786094](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47566786094). Kontrollierte Grenzwert-/Guardmatrix plus natürlicher Fall mit lokalem Sprungimpuls im Creative-Wegwerf-Schacht; keine Survival-/Rettungsgarantie. Flight-Modus noch offen. [Verhalten und genaue Grenzen](unknown-nova/integration/ANTI-VOID.md), [exakter Nachweis](unknown-nova/integration/VALIDATION.md).

### Neuester geprüfter Teilstand: Auto-Respawn-Verzögerung

LiquidBounces 0…20-Tick-Delay im bestehenden Auto Respawn, Default 0. An Spieler/Welt/Todesbildschirm gebundene Wartezeit statt Hintergrundaufgabe. **72 Python-Tests**, Java-25-Build/Helferchecks/Paketprüfung und beide netzisolierten Spieljobs bestanden: [CI 47568505647](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47568505647). Zwei echte Todes-/Serverrespawn-Zyklen, Screen-/Disable-Abbruch, 0/20-Tick-Grenzen und passiv gezählte Vanilla-Anfragen geprüft. Kein neuer Begleitdienst; Todeswegpunkt und vollständige Hardcore-/Survival-/Modulabnahme offen. [Bedienung und genaue Grenzen](unknown-nova/integration/AUTO-RESPAWN.md), [exakter Nachweis](unknown-nova/integration/VALIDATION.md).

### Neuester geprüfter Teilstand: Donut Progress HUD

Unter **Right Shift → Donut → Progress HUD**. Alle drei Timer starten pausiert; beim Ausschalten wird die Restzeit im Speicher gehalten. Nach einem Anwendungsneustart wird volle konfigurierte Dauer angezeigt, bis ein zuvor ausdrücklich gespeicherter Snapshot manuell pausiert wiederhergestellt wird. Keine automatische Wiederaufnahme. **76 Python-Tests**, Java-25-Build samt Clock-/Layoutchecks/Paketprüfung und beide netzisolierten Spieljobs bestanden: [CI 47570446608](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47570446608). ImGui-Geometrieprobe ist keine visuelle Donut-Abnahme. [Umfang/Grenzen](unknown-nova/integration/PROGRESS-HUD.md), [exakter Nachweis](unknown-nova/integration/VALIDATION.md).

### Neuester geprüfter Teilstand: Timer-Snapshots

Im Progress HUD gibt es jetzt **Save timer snapshot (local)** und **Restore timer snapshot (paused)**. Dauer/Restzeit werden nur auf ausdrücklichen Wunsch lokal gespeichert, Restore aktiviert/startet nichts. Beschädigte, unbekannte oder erkannt extern geänderte Dateien werden nicht still ersetzt. **80 Python-Tests**, Java-25-Datei-/Clock-/Layout-/Build-/Paketchecks und beide netzisolierten Spieljobs bestanden: [CI 47571864244](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47571864244). Getestet sind Datei-/Objektrundläufe und registrierte Aktionen, kein tatsächlicher Minecraft-Prozessneustart. [Bedienung und Dateisystemgrenzen](unknown-nova/integration/PROGRESS-SNAPSHOTS.md), [exakter Nachweis](unknown-nova/integration/VALIDATION.md).
