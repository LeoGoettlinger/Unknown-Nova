# Unknown Nova – Integrationsstand und Entscheidungen

## Stand dieser Änderungen

Dies sind überprüfbare erste Umsetzungsschritte, **keine vollständige Umsetzung von Plan.md**. Java-25-Build, Bewegungs-/Workspace-/Medienchecks, Paketprüfung, 85 Python-Tests und netzisolierte Minecraft-Entwicklungs-/Produktions-JAR-Starts mit begrenzten Bewegungs-/Auto-Respawn-/Progress-HUD-Szenarien bis in eine lokale Creative-Welt sind im CI bestanden; siehe [Prüfprotokoll](VALIDATION.md). Die vollständigen Upstream-Clients werden nicht als zusätzliche JARs eingebettet: Ihre verschiedenen Minecraft-APIs, Registrierungen, Eventbusse und Mixins würden miteinander konkurrieren. Stattdessen bleibt eine Registry mit explizit adaptierten Funktionen das Ziel.

### Implementierte Grundlagen (Funktionsabnahme weiterhin offen)

1. **Eigene Installation:** Fabric-ID/Artefakt `unknown-nova`, Entwicklungsversionsnummer `0.1.0-dev+mc26.2`, zentrale Datenpfade über `NovaPaths`. Spectre-Installation ausdrücklich gesperrt. Java-Pakete, Mixin-/Ressourcennamen, Addon-Entrypoints und Profil-Kompressionswörterbuch bleiben erhalten; kein unsicherer globaler String-Ersatz.
2. **Explizite Migration:** lokales Python-Werkzeug mit Dry-run, engem Datei-Allowlisting, Formatprüfungen, Link-Abweisung, gesondertem Staging und unverändertem Spectre-Quellordner. Übernommen werden `modules.json`, `friends.json`, `hud.json`, `hud_theme.json`, `clickgui.json` und direkte `profiles/*.json`. Die importierten Module starten deaktiviert, Profile laden nicht automatisch beim Serverbeitritt, Online-Lyrics sind deaktiviert. Unbekannte Modul-Einträge bleiben als Daten erhalten, werden aber nicht dadurch registriert.
3. **Ein Air-Jump-Modul:** Meteors angepasste Free-/Height-Hold-Logik und LiquidBounces DoubleJump-Idee teilen Modul-ID, Eingabebehandlung und Sprungbudget. Keine neue Keybind-Vorbelegung. Zusätzliche Guards gegen Fly/Freecam, Reiten, Spectator, Vanilla-Flug, Elytra und Tod. Height Hold nur Free. Welt-/Spielerwechsel und Deaktivierung löschen das Budget. Anders als der Upstream gibt Einschalten in der Luft keinen Extrasprung. GhostBlock bleibt offen.
4. **Offline-freundlicher Default:** Online-Lyrics sowohl in der Einstellung als auch im Service standardmäßig aus. Kein neues Backend, keine Update-/Lizenzserver-Abfrage hinzugefügt. Dies ist keine Paketmitschnitt- oder Offline-Start-Zertifizierung.
5. **Statische Bestandsaufnahme und Prüfungen:** [INVENTORY.md](INVENTORY.md), maschinenlesbares `inventory.json`, Python-Tests und CI. Java-Sprungbudgetchecks laufen zusammen mit den bestehenden Anti-Void-Grenzwertchecks über `movementChecks`/`check`. Das Release-Prüfwerkzeug verwendet jetzt Nova-Dateinamen/-Metadaten und prüft auch die übernommenen Lizenztexte.

## Zweiter Umsetzungsschritt: UI-Anbindung

Donut-artige Favoriten-/Filterinteraktionen sind registry-basiert umgesetzt; Suche umfasst nun Modul-/Kategorie-/Einstellungsmetadaten ohne Werte. Auswahl bleibt beim Hover fixiert. Kleine Fenster bekommen eine separate Einstellungsseite; Kategorien sind scrollbar. Ein eigener UI-Store speichert nur Präsentationszustand, nicht die Modulaktivierung. Builder-Werkzeug und Builder-Modulkategorie sind getrennt erreichbar. Native Workspace-Buttons ergänzen grundlegende Tastaturnavigation; das ist keine vollständige Barrierefreiheitsfreigabe.

Die neuen Java-Helferchecks laufen ohne Minecraft-/ImGui-Initialisierung als `workspaceChecks` in `check`/`build`; 40 Python-Tests bestehen lokal und im CI; auch der Java-Build mit Workspace-/Bewegungschecks und Paketprüfung ist bestanden. Tatsächlicher Buildstatus: [Prüfprotokoll](VALIDATION.md). Bedienung, Einschränkungen und ausstehende manuelle Abnahme: [UI.md](UI.md).

## Dritter Umsetzungsschritt: optionale Browserlaufzeit / erster Spielstart

Das passive Media-Player-Fenster startet keinen Browser mehr. Erst Go/YouTube/SoundCloud nach URL-Prüfung erlaubt Chromium und einen möglichen Laufzeitdownload. Stop/Schließen/Shutdown invalidieren alte Initialisierungsrückmeldungen; isolierte `mediaChecks` prüfen den Gate. Ein bereits gestarteter Bibliotheksinstaller lässt sich damit nicht zuverlässig abbrechen.

Die tatsächliche eingebettete MCEF-Version/-Entrypoint-Metadaten sind jetzt Paketverträge. Im [CI-Lauf 47528197303](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47528197303) erreichte ein vorbereiteter Entwicklungsstart ohne externe Netzwerkverbindung Titelmenü, lokale Creative-Welt, Workspace und passives Player-Fenster; keine Browserinitialisierung angefragt. Das ersetzt keine Produktions-JAR-/Konto-/Plattform- oder vollständige Bedienabnahme. [Prüfprotokoll](VALIDATION.md), [Offline-Grenzen](OFFLINE.md).

## Vierter Umsetzungsschritt: Produktions-JAR-Ladepfad

Ein weiterer CI-Job lädt das unveränderte Build-Artefakt aus demselben Workflow, prüft die JAR-Prüfsummen und startet Fabric/KnotClient ohne Entwicklungsmodus mit einer separaten Test-Mod. Der Treiber prüft Nova-Ursprungspfad und SHA-256, bevor er Titelmenü, lokale Welt, Workspace und passives Player-Fenster durchläuft. Testcode und Entrypoint bleiben außerhalb der Nova-JAR. Auch dieser Start läuft erst nach Online-Vorbereitung ohne externe Netzwerkverbindung.

[CI 47543374125](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47543374125) ist mit 50 Python-Tests, Build/Helferchecks/Paketprüfung und beiden Spielstartjobs bestanden. Der produktionsnahe JAR-Ladepfad ist damit geprüft; Endnutzer-Launcher, `mods/`-Installation, echte Kontoanmeldung/-caches und vollständige UI-/Modulfunktion sind es nicht. [Exakter Nachweis](VALIDATION.md), [Aufbau/Grenzen](OFFLINE.md#zusätzlicher-test-der-unveränderten-produktions-jar).

## Fünfter Umsetzungsschritt: begrenzte Air-Jump-Spielchecks

Beide Spieljobs prüfen jetzt das registrierte Air-Jump-Modul in einer flachen Wegwerf-Welt: kontrollierte Eventbus-Eingaben am echten Spieler für Budget/Guards/Moduswechsel und separat einen über natürliche Clientticks laufenden Sprung-/Landebogen samt erneutem Zusatzsprung. Kein Testcode in der normalen Nova-JAR. Erst nach den Bewegungsprüfungen dürfen die beiden verpflichtenden Passmarker entstehen.

[CI 47548316493](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47548316493) ist mit 55 Python-Tests, Build/Helferchecks/Paketprüfung und beiden erweiterten Spieljobs bestanden. Dies prüft weder echte Geräte-/GLFW-Callbacks noch alle Bewegungszustände oder die unabhängige Serverphysik. [Konkrete Szenarien und offene Fälle](MOVEMENT.md), [exakter Build-Nachweis](VALIDATION.md).

## Sechster Umsetzungsschritt: Anti-AFK-Client-Spin

Der nächste Funktionsport ergänzt Meteors sichtbaren Client-Spin im vorhandenen Anti-AFK-Modul: Default aus, Rotation relativ zum aktuellen Yaw, einstellbare Richtung/Geschwindigkeit, keine Pitch-/Server-Rotationswarteschlange. Menü/Overlay, Pause/Fokusverlust, Angriff/Benutzung und besondere Spieler-/Flugzustände blockieren alle Aktionen und setzen das Jump/Swing-Intervall zurück. Änderungen am Intervall und Spieler-/Weltwechsel setzen ebenfalls zurück. Modulaktivierung bleibt nicht persistent; keine Chat-/Hotbar-/Strafe-Automatik hinzugefügt.

[CI 47550349142](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47550349142) besteht mit 60 Python-Tests, Java-Build/Helferchecks/Paketprüfung und beiden erweiterten Spieljobs. Eine kontrollierte Modulmatrix und ein echter PRE-Tick prüfen den begrenzten Clientpfad; ein zusätzlich zwingender Marker liegt in beiden Evidenzartefakten. Echte OS-Fokuswechsel, alle Konflikte und weitere Upstream-Aktionen bleiben offen. [Details/Defaults/Datengrenzen](ANTI-AFK.md), [exakter Nachweis](VALIDATION.md).

## Sicherheitsgrenzen der Migration

- Ausführen **nur bei geschlossenem Spiel**, vor dem ersten Nova-Start, auf einer gesicherten Testinstanz. Der Werkzeug-Lock schützt vor einer zweiten Werkzeug-Instanz, nicht vor Minecraft, fremden Editoren oder einem bösartigen lokalen Prozess.
- Vorhandene Ziele werden nie zusammengeführt oder überschrieben. Die Veröffentlichung des vollständig vorbereiteten Verzeichnisses erfolgt auf demselben Dateisystem durch Umbenennen. Ein Stromausfall kann einen versteckten Staging-/Lock-Ordner zurücklassen; der nächste Lauf verweigert im Zweifel die Änderung. Kein automatisches Löschen fremder Locks.
- Konten, Proxy-Passwörter, Browsercookies/-laufzeit, Themes/Hintergrundbilder, Lyrics-Caches, Characters, Protected-Chunk-Daten, Baupläne und Builder-Jobs werden nicht kopiert. Einstellungen/Profile können trotzdem private Namen, Chattexte oder Dateipfade enthalten und gehören nicht in öffentliche Testberichte.
- Das Modulformat bleibt Version 1–3; das Profilformat `spectreProfile: 1` bleibt kompatibel. Für Donut-/Meteor-/LiquidBounce-Konfigurationsdateien gibt es **keinen** Importer.
- Rücknahme verschiebt nur einen unveränderten Import nach `config/unknown-nova.rollback-<zufällige ID>/`. Nichts wird gelöscht. Bei neuen/veränderten Dateien wird abgebrochen; dann manuell sichern und umbenennen. Spectre-Konfigurationen bleiben unverändert, ein Rückwechsel zu Spectre erfordert außerdem das Entfernen der Nova-JAR aus der Testinstanz.
- Windows-Junctions werden mit Python 3.12+ erkannt; unter Python 3.11 ist diese zusätzliche Junction-Erkennung nicht verfügbar. Gewöhnliche Symlinks werden in beiden Versionen abgewiesen. Unter Windows verweigert das Werkzeug deshalb die Ausführung mit Python 3.11; **Python 3.12+** verwenden.

## Offene Arbeit / Freigabesperren

- **Kein vollständiger Donut-UI-Port.** Weitere UI-Komponenten/HUD, vollständige Tastatur-/Screenreader-Bedienung und echte Eingabe-/Skalierungs-/Persistenztests im Spiel fehlen. Die neuen Helferchecks ersetzen diese nicht.
- **Keine vollständige Modulfusion.** Das Inventar ist eine statische Startliste. Geerbte und dynamisch erzeugte Einstellungen, indirekte Abhängigkeiten, semantische Äquivalenz, Eventreihenfolge und Mixin-Kollisionen sind noch nicht vollständig analysiert. Hilfsdateien sind nicht nutzbare Module. Keine automatisch abgehakten Portierungen durch Namensgleichheit.
- **Launcher unverändert.** LiquidLauncher bleibt die vorgesehene Basis. Seine LiquidBounce-Build-API, Konten, Marketplace, Downloads und Datenpfade dürfen nicht als Nova ausgegeben werden. Noch keine vertrauenswürdig veröffentlichte Nova-Quelle, keine implementierte Nova-Installations-/Updatekette, keine MSA-/Java-/Instanz-/Offline-Abnahme.
- **Kein vollständiges Branding-/Addon-Upgrade.** Spectre-Ressourcen und interne Namen bleiben; parallele Installation gesperrt.
- **Vollständige Spiel-/Offline-Abnahme ausstehend.** Linux-Entwicklungs- und Produktions-JAR-Smoke-Tests sind jetzt bestanden, aber Endnutzer-Launcher-/`mods/`-Installation, echte Offline-Kontositzung, vollständige UI-/Modulbedienung, umfassende Bewegung/Combat und weitere Plattformen sind nicht abgenommen. Die begrenzten Air-Jump-Client-Szenarien oben sind davon ausdrücklich zu unterscheiden. Python- und Java-Helferchecks allein testen weiterhin keine Minecraft-Runtime.
- **Sicherheit/Lizenzen:** Konten-/Proxygeheimnisse noch unverschlüsselt; Browser-/Native-/transitive Abhängigkeiten nicht vollständig geprüft. Keine pauschale Sicherheits- oder Lizenzfreigabe.

## Reihenfolge der weiteren Umsetzung

1. Die bestandenen netzisolierten Entwicklungs-/Produktions-JAR-Starts als Ausgangspunkt nutzen und eine echte Endnutzer-Installation in einer frischen 26.2-Instanz mit gültiger lokaler Spielsitzung prüfen. Expliziten Browserstart/-Fehlerpfad und bereits vorhandene Konfigurationen separat testen.
2. Offline-/Einzelspieler-Abnahme gemäß [OFFLINE.md](OFFLINE.md) und die verbleibenden Fälle aus [MOVEMENT.md](MOVEMENT.md), danach die bestehenden Teilports mit weiteren konkurrierenden Modulen testen. Fehler korrigieren, nicht durch Entfernen von Tests verdecken.
3. Die partielle Donut-Workspace-Anbindung an die **eine** bestehende Registry im Spiel prüfen und vervollständigen; Erreichbarkeit aller 119 Basis-Module und sämtlicher registrierter Einstellungen manuell nachweisen. Erst danach jeweils kleine Moduleinheiten mitsamt Einstellungen/Abhängigkeiten portieren und testen.
4. Für jeden Inventareintrag semantischen Vergleich und separate Tests dokumentieren; möglichst Modi statt Duplikate. Serverabhängige Funktionen im Einzelspieler nachvollziehbar deaktivieren/kennzeichnen.
5. LiquidLauncher auf ein echtes Nova-Verteilungsformat umbauen. Signierte bzw. gegen eine vertrauenswürdige Quelle verifizierte GitHub-Release-Metadaten und lokale Caches können ohne selbst betriebenen Backend-Server auskommen; das ist aktuell ein Entwurf, kein implementierter Mechanismus. Keine erfundenen Download-URLs oder Artefakte.
6. Erst nach Zielplattformtests, Sicherheits-/Lizenzprüfung und reproduzierbar dokumentierter Abnahme eine Veröffentlichung vorbereiten.

## Fast-Climb-Timer: neuester begrenzt geprüfter Teilport

Geschwindigkeitsmodus bleibt Standard; optionaler Client-Timer (1.436, 1…5) ergänzt. Nur ein gemeinsamer Timer-Hook: zulässiges Fast Climb vor Speed, nie Multiplikation, aktuelle Guards statt gespeicherter Climb-Overrides. Der bisherige Speed-Timer wird bei Stopbedingungen freigegeben. 64 Python-Tests, Java-25-Build/Helferchecks/Paketprüfung und beide netzisolierten Entwicklungs-/Produktions-JAR-Spieljobs bestanden ([CI 47552739750](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47552739750)). Kontrollierte Leiter-/Zustandschecks und isolierter realer Timer-Probe, keine allgemeine Speed-/Fast-Climb-Freigabe. [Details](FAST-CLIMB.md), [exakter Nachweis](VALIDATION.md).

## Anti Void: begrenzt geprüfter Jump-Modus

Nur bei negativem Y-Tempo ohne Bodenkontakt im bestehenden inklusiven 15-Block-Fenster; keine wiederholten Impulse während Aufstieg/Stillstand. Zusätzliche Menü-/Overlay-/Pause-/Fokus-/Welt-/Flugzustands-Guards, weiterhin keine persistent aktivierte Bewegung und kein neuer Dienst. Reine Randwertchecks, kontrollierte Modultests und natürlicher Fall/Clientimpuls in einem serverseitig freigeräumten Creative-Schacht in beiden Spieljobs bestanden; 68 Python-Tests, Java-25-Build/Helferchecks/Paketprüfung grün ([CI 47566786094](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47566786094)). Kein Survival-/Serverrettungsnachweis; Flight bleibt offen. [Details](ANTI-VOID.md), [exakter Nachweis](VALIDATION.md).

## Auto Respawn: gemeinsamer optionaler LiquidBounce-Delay

Delay 0…20 Client-POST-Ticks im bestehenden Modul, Default 0. Spieler-/Welt-/Screenbindung statt wartender Hintergrundaufgabe, Reset bei Abbruch und Wiederholsperre pro totem Leben/kontinuierlicher Aktivierung. Reine Grenz-/Identitätschecks und beide netzisolierten Entwicklungs-/Produktions-JAR-Spieljobs bestanden: zwei echte Todes-/Respawn-Folgen, Screen-/Disable-Abbruch, exakte 0/20-Grenzen und passive Vanilla-Anfragenzählung; 72 Python-Tests, Java-25-Build/Helferchecks/Paketprüfung grün ([CI 47568505647](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47568505647)). Kein neuer Serverdienst; Todeswegpunkt und vollständige Lebenszyklus-/Survival-/Hardcore-/Konfliktprüfung bleiben offen. [Details](AUTO-RESPAWN.md), [exakter Nachweis](VALIDATION.md).

## Donut Progress HUD: neuer lokaler Utility-Teilport

Neues Modul in der gemeinsamen Donut-Kategorie: drei explizit gestartete Echtzeit-Countdowns, manuelle Meilenstein-/Basiszähler und viewportgebundene Position/Skalierung. Bestehende ActionSettings und HUD-Provider statt zusätzlicher Registry/Entrypoints, keine neue Taste oder Netzwerkfunktion. Disable pausiert; Aktivieren/Laden startet nichts. Laufzustand bleibt bewusst nur im Speicher; Restzeit/Dauer können inzwischen explizit lokal gesichert und nur pausiert wiederhergestellt werden. Reine Java-Clock-/Layoutchecks, registrierte Aktionen und gezielte tatsächliche ImGui-Geometrieprobe in beiden Spieljobs bestanden; 76 Python-Tests und Paketprüfung grün ([CI 47570446608](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47570446608)). Jetzt 120 registrierte Module / 836 modulbezogene Controls. Keine visuelle Donut-Parität oder vollständige Lebenszyklus-/Plattformfreigabe; explizite Snapshots und Positionseditor wurden nachfolgend ergänzt. [Bedienung/Unterschiede](PROGRESS-HUD.md), [exakter Nachweis](VALIDATION.md).

## Progress HUD: manuelle Restzeit-Snapshots

Zwei explizite Actions sichern drei Dauer-/Restzeitpaare in einer separaten lokalen Datei und stellen sie nach vollständiger Validierung immer pausiert wieder her. Kein Autoload, Auto-Start, Shutdown-/Profil-Autosave oder neuer Dienst. Begrenztes versioniertes Schema, Symlink-/Duplikat-/Typprüfung, Schutz gegen erkannte externe Änderungen und atomarer Rename. Reine Dateichecks und erweiterte registrierte Spielaktionen inklusive frischer unregistrierter Modulinstanz und Verweigerung bei externem Edit bestanden; 80 Python-Tests, Java-25-Build/Helfer-/Paketchecks und beide Spieljobs grün ([CI 47571864244](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47571864244)). 120 Module / 838 modulbezogene Controls. Kein echter Prozessneustart-/Profil-/vollständiger Dateisystem-Sicherheitstest. [Bedienung und genaue Grenzen](PROGRESS-SNAPSHOTS.md), [Prüfprotokoll](VALIDATION.md).

## Progress HUD: expliziter Positionseditor

**Edit HUD position** öffnet eine gemeinsame Live-Vorschau ohne Enable/Start/Reset der Timer: Mausziehen mit Greifversatz, Pfeile 1 Displaypixel, Shift+Pfeile 10, Reset nur auf X/Y, Done/Escape zurück zum vorherigen Screen. X/Y stufenlos statt 1%-Raster, IDs/Defaults erhalten; vorhandene Modulkonfiguration statt neuer Datei. Vanilla-Eingabe und eigener früher HUD-Renderzweig vermeiden ImGui-Key-Interception und doppelte normale Overlays. Reine Drag-/Koordinatenchecks, synthetische Screen-Eingaben, pausierte Timer-/Setting-/Parentchecks und echte Renderer-Geometrieprobe bestanden; **82 Python-Tests**, Java-25-Build/Helfer-/Paketchecks und beide Spieljobs grün ([CI 47574807967](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47574807967), exakter Code `2d4901186366ca632331ea00bcfd20bc4ebe72b8`). Aktuell **120 Module / 839 modulbezogene Controls**. Für diesen ursprünglichen Nachweis keine echte Geräte-/GLFW-, Screenshot-/Lesbarkeits-/vollständige Barrierefreiheits- oder Plattformabnahme. [Bedienung und Grenzen](PROGRESS-HUD.md), [Prüfprotokoll](VALIDATION.md).

## Editor: Fokus, registrierte Tastaturroute und native Fensteränderung

Beobachteter Fokusverlust beendet jetzt den Drag inklusive Vanilla-Dragzustand und Speichern der Position; inaktive Editor-Eingaben werden abgewiesen, Refokus braucht einen neuen Grab. Beide Spieljobs prüfen zusätzlich synthetische registrierte GLFW-Keycallbacks für Pfeile/Shift/Tab/Enter/Escape, Fokusverlust über einen echten Screen-Tick und native Fensteränderung 960×640 → 880×600 → 960×640 samt Screenmaßen/Grababbruch/Wiederherstellung. Der dabei aufgedeckte Renderabsturz durch fehlende Progress-HUD-Maskottchen-Art ist behoben; neue reine Java-Checks führen die 115 katalogisierten Maskottchenpfade mit endlicher Geometrieprüfung aus. **85 Python-Tests**, Java-25-Build/Helfer-/Paketchecks und beide Spieljobs grün ([CI 47631402832](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47631402832), Code `97633275ad4f4bc918d67a02d4dae25644ace455`). Keine physischen Eingabegeräte, vollständige DPI-/Vollbild-/OS-/visuelle Abnahme oder Behauptung eigener Props für alle 120 Module. Modulzahl/Controls bleiben 120/839. [Details](PROGRESS-HUD.md), [Fehlerhistorie und Nachweis](VALIDATION.md).
