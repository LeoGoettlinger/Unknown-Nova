> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Drei optionale Erweiterungen der vorhandenen Diagnosekarten

Weiter **19 kanonische Module**, keine zweite HUD-/Render-/Eventimplementierung.
Die Erweiterungen sind eigener Nova-Code. Keine neuen Donorquellen, Assets,
Mixins, Pakete, Inventaraktionen, Weltänderungen oder gespeicherten Vanilla-
Optionen im Produktcode. Alle vier neuen Einstellungen sind standardmäßig aus.

## 1. Anvisierter geladener Block

`-` → **World Info** → **Details** → **Anvisierten Block anzeigen**.
Gegebenenfalls mit `>` auf die nächste Einstellungsseite wechseln.

Bei aktiviertem World Info und eingeschalteter Option erscheinen zwei Zeilen:

```text
Zielblock: minecraft:gold_block
Block XYZ -1 / 64 / 3
```

- Verwendet ausschließlich das vorhandene **Vanilla-Blocktreffergebnis**. Keine
  eigene Strahlverfolgung, Suche, Chunkanforderung oder Serverabfrage.
- Nur bei geschlossenem Screen, aktivem Fenster, ohne Pause, mit lebendem
  eigenem Spieler außerhalb des Zuschauermodus. Die Trefferentfernung muss
  endlich, nicht negativ und innerhalb der eigenen Blockinteraktionsreichweite
  liegen. Kein gespeichertes letztes Ziel: ungeeigneter Treffer/Kontext entfernt
  die Zeilen beim nächsten Modultick.
- Vor dem Blockzustandszugriff werden Bauhöhe und bereits geladener Chunk
  geprüft. Luft erzeugt keine Zielzeile. Anzeige: Registry-ID und ganzzahlige
  Blockposition, **keine** Containerinhalte, Block-Entity-Daten, benutzerdefinierten
  Namen oder Abbautempo-/Werkzeugprognosen.
- Die ID darf lang sein; sie unterliegt dem vorhandenen Kartenclipping, ohne
  zusätzliche Scroll-/Detailansicht. Positionen sind in Screenshots sichtbar.

Das ist keine Reichweitenvergrößerung oder versteckte Blockerkennung. Die
Anzeige hängt vom clientseitig vorliegenden Vanilla-Treffer und Weltzustand ab.

## 2. Eigene Überlebenswerte im Status HUD

`-` → **Status HUD** → **Details**:

| Einstellung | Standard | Bereich |
| --- | --- | --- |
| **Luft-/Feuerticks anzeigen** | false | an/aus |
| **Hungerwarnung bis (0 = aus)** | 0 | 0–20 |

Die erste Option ergänzt **zwei Zeilen** aus dem eigenen Clientspieler:

```text
Luft: 300 / 300 Ticks
Feuer: 0 Ticks (lokal)
```

Luft wird für die Anzeige auf 0 bis Maximum begrenzt; bei nicht positivem
Maximum steht „nicht verfügbar“. Negative lokale Feuerticks werden als 0
angezeigt. Die Werte werden weder verändert noch in garantierte Sekunden,
verbleibenden Schaden oder Server-/Lagprognosen umgedeutet. Keine fremden
Spielerwerte; Feuerwiderstand, erneutes Entzünden, Luftregeneration und Server-
Korrekturen können sich unabhängig von diesen Momentaufnahmen ändern.

Eine positive Hungerschwelle setzt ein vorderes `!` an die bestehende Hungerzeile,
wenn der eigene gültige Wert **kleiner oder gleich** der Schwelle ist. **0**
schaltet die Warnung vollständig aus, auch bei 0 Nahrung. Kein Alarmton,
Chatversand, Auto-Essen oder zusätzliche Hungerzeile. Sättigung bleibt unverändert.

Alle Zeilen verwenden dieselbe Statuskarte, das bisherige Layout/Clipping und
F1 beziehungsweise die selektive Nova-HUD-Privacy. Auf kleinen Viewports können
viele Status-/Effekt-/Ausrüstungszeilen weiterhin am Kartenrand abgeschnitten
werden; keine neue adaptive oder scrollbare Karte.

## 3. Positionen des kleinsten/größten gemessenen Blocklichts

`-` → **World Info** → **Details** → **Lichtraster-Minimum/Maximum**.
Die vorhandene Option **Lichtraster (keine Spawnprognose)** muss ebenfalls an sein.

Beispiel:

```text
Minimum 0 bei -2 / 64 / 3
Maximum 14 bei 1 / 64 / 3
```

- **Blocklicht**, nicht Himmelslicht oder kombinierte Helligkeit. Gemessene
  Positionen im vorhandenen Raster, **keine Lichtquellenpositionen**.
- Gleicher Scan, gleiche geladene Stichprobe, kein zweiter Durchlauf und kein
  zusätzliches Lesebudget: Radius **1–4**, Höhe **Y ±1**, insgesamt **27–243**
  Positionen, **höchstens 27 Positionen pro Tick**. Nicht verfügbare Positionen
  bleiben ausgeschlossen und separat gezählt.
- Bei gleichen Blocklichtwerten gewinnt die kleinste quadratische Entfernung
  zum Rastermittelpunkt; danach deterministisch X, Y, Z aufsteigend. Ein komplett
  gleich helles geladenes Raster wählt daher seine Mitte für beide Zeilen.
- Nur abgeschlossene unveränderliche Ergebnisse werden angezeigt. Während eines
  neuen Scans keine alten Extremwerte; ohne verfügbare Messwerte steht für beide
  „keine verfügbaren Werte“. Der bestehende Neuaufbau nach Bewegung/Radiuswechsel,
  die 20-Tick-Aktualisierung und das Löschen bei Disable/Weltwechsel bleiben.
- Nur zwei Extrempositionen pro Ergebnis, keine Liste aller Messpositionen.
  Sky-Histogramm und bestehende Schwellenzählung bleiben erhalten. Ausschalten
  der Extremzeilen stoppt nicht das bewusst separat aktivierte Lichtraster;
  Ausschalten des Rasters entfernt auch die Extremzeilen.

Keine Spawn-, Quellen-, Basis- oder Sicherheitsprognose. Über mehrere Ticks
entstandene Stichprobe, kein atomarer gleichzeitiger Weltzustand.

## Ältere Nova-Profile ausdrücklich ergänzen

Vier neue Settings, keine neuen Modul-/Favoriten-IDs, unveränderter Formatheader:

| Schlüssel | Eingebauter Standard |
| --- | --- |
| `setting.world-info.target-block` | `b:false` |
| `setting.world-info.light-extrema` | `b:false` |
| `setting.status-hud.survival-status` | `b:false` |
| `setting.status-hud.low-food-warning` | `i:0` |

Die explizite Allowlist umfasst nun **31 bekannte additive Felder** statt 27.
Gewöhnliches Laden, Importieren und Vergleichen bleibt strikt. Kein automatisches
Upgrade und keine Aktivierung. Vorhandener Weg:
**Profile → Transfer / Kopie → Nova ergänzen: AN → Kopie prüfen → Neu speichern**
unter einem neuen Namen. Ergänzt werden eingebaute Defaults, nicht gerade aktive
Sitzungswerte. Quelle und laufende Sitzung bleiben unverändert.

Die Core-Verträge prüfen alle 15 nichtleeren Auslassungskombinationen dieser vier
Felder, die Einzelergänzung aller 31 bekannten Felder sowie die bisherigen
Kombinationen. Native UI- und Weltprüfungen erfassen ebenfalls Defaultwerte trotz
aktiv abweichender Sitzung und das separate create-only Speichern.

## Verifikation und Grenzen

**Gemeinsam grün:** [50662666436](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50662666436),
Commit `bb79d38` nach Implementierung `4aba94e`:

| Prüfung | 26.2 | 26.3 |
| --- | --- | --- |
| Produktionsbuild | 156328851266, SUCCESS | 156328851316, SUCCESS |
| Native Screens + Welt | 156329127366, SUCCESS | 156329127409, SUCCESS |
| Native Screens | 44 × 30 Frames | 44 × 30 Frames |
| Welt-Assertions | 884 | 884 |
| Linux-Launcher → Produktionswelt | 156329127375, SUCCESS | 156329127445, SUCCESS |
| Isolierter Offline-Neustart → Welt | derselbe Launcherjob, SUCCESS | derselbe Launcherjob, SUCCESS |

In beiden Laufzeitjobs bestätigt:
`UNKNOWN_NOVA_DIAGNOSTIC_DISPLAYS_WORLD_PASS`,
`UNKNOWN_NOVA_LIGHT_EXTREMA_WORLD_PASS` sowie
`UNKNOWN_NOVA_GAMEPLAY_OPTIONS_SCREEN_PASS` mit allen neun bisherigen/neuen
optionalen Displaykontrollen. Es wurden **8 ausgewählte Jobs** bestanden;
unveränderte Core-Suiten und die unbetroffene Distribution wurden im korrigierten
Lauf übersprungen, nicht als neue Erfolge gezählt.

**Core-Nachweis im Erstlauf:** Job `156326404973` in
[50661887356](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50661887356):
**39.856 View-, 33.211 Milestone-, 673 Profil- und 369.134 Environment-Verträge**
ausgeführt und bestanden. Andere sechs Core-Suiten wurden in diesem Block nicht
erneut ausgeführt; alle Java-Testquellen wurden kompiliert.

**Erstlauf insgesamt FAILURE:** beide Builds und die vier betroffenen Core-Suiten
waren erfolgreich, ebenso beide nativen Screen-Smokes. Die vier Welt-/Launcher-
Verbraucher scheiterten am weiterhin exakten Histogrammvergleich bei 264 Checks.
Die neue Zielblock-Fixture hatte unmittelbar zuvor einen Block gesetzt und
wiederhergestellt. Blockzustand und Lichtaktualisierung sind kein gemeinsamer
atomarer Snapshot; konkrete Zwischenwerte wurden dabei nicht protokolliert.
Die Fixture wurde deshalb hinter die unveränderten Histogramm-/Extremaprüfungen
verschoben. **Nur Testreihenfolge/Kommentar geändert** (`bb79d38`), keine
Produktlogik, Gleichheitsprüfung oder Budget-/Kontextgrenze gelockert. Der danach
vollständig erfolgreiche Lauf ist oben getrennt vom Erstlauf ausgewiesen.

Maschinenlesbare vollständige Job-/Grenzenbelege:
[`diagnostic-displays.json`](../provenance/diagnostic-displays.json).

Lokal: **107 Quellverträge**, **42 CI-Auswahl-/Workflowverträge**, `git diff --check`.
Dies sind keine Spiel-/Hardwareprüfungen. Java 25 und Minecraft-Laufzeit stehen
lokal nicht bereit; Builds/Core-Ausführung und echte Mod-Laufzeit laufen in CI.

Die Weltprüfung verwendet normale Clientticks und Vanilla-Raycast mit
synthetisch ausgerichteter Kamera, einen vom Testserver gesetzten empfangenen
Block und bestehende HUD-Snapshots; kein erzwungener Registrytick. Zusätzlich
Core-Prüfung der Kontext-/Reichweitenpolitik. Die Testwelt ist wegwerfbar;
Blocksetzen und Wiederherstellung gehören nur zur Fixture, nicht zum Produkt.

Keine physische Tastatur-/Maus-/Fokus-/GPU-Abnahme, kein Windows/macOS-Test,
keine Account-/Signatur-/Hardware-/Releasefreigabe. Gesamtclient und Launcher
bleiben unvollständig. Ältere Belege in `GAMEPLAY-DISPLAYS.md` beschreiben den
damaligen Stand und sind keine neuen Verifikationsläufe.
