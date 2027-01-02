> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Drei optionale Erweiterungen vorhandener Spielfunktionen

Kein neuer Modul-/Render-/HUD-Unterbau: weiterhin **19 kanonische Teileinträge**.
Zoom benutzt den vorhandenen FOV-Hook; Rüstungs-/Nebenhandwerte dieselbe Status-
Karte; TNT dieselbe begrenzte Abfrage und Karte. Keine Pakete, Inventaraktionen,
Trankeffekte oder gespeicherten Kamera-/Mausoptionen werden dafür verändert.

## 1. Weiches Hineinzoomen

`-` → **Zoom** → **Details** → **Hineinzoomen in ms (0 = sofort)**.

- **Standard 0**, zulässig **0–1000 ms**. 0 erhält den bisherigen unmittelbaren
  Zoom. Der bestehende Faktor bleibt 1–16 und die vorhandene C-Haltebelegung
  beziehungsweise deren Vanilla-Remapping unverändert.
- Bei einer positiven Dauer interpoliert eine monotone Echtzeituhr den
  **Zoom-Faktor** mit Smoothstep vom Faktor 1 zum ausgewählten Faktor. Es wird
  nicht linear in FOV-Grad interpoliert. Jeder Renderabruf verwendet diese Zeit;
  mehrere Abrufe zum selben Zeitpunkt beschleunigen die Bewegung nicht.
- Ein live geänderter Faktor oder eine geänderte Dauer startet vom aktuell
  erreichten Faktor zur neuen Vorgabe. Dauer 0 übernimmt das Ziel sofort.
- **Kein weiches Nachlaufen beim Loslassen:** nicht mehr gehaltener Zoom-Key,
  geöffneter Screen, inaktives Fenster, Pause, fehlender Spieler/Welt oder
  deaktiviertes Modul geben sofort Vanilla zurück und verwerfen den Verlauf.
  Erneute Zulässigkeit beginnt frisch. Disable/Weltwechsel setzen ebenfalls
  zurück. Ohne erforderliche Haltefunktion gilt wie bisher das aktivierte Modul.
- Keine Sensitivitätskorrektur, Scrollradsteuerung, Optionsänderung oder neue
  Taste. Die Umschalttaste des Moduls und seine C-Haltetaste bleiben getrennt.

## 2. Eigene Rüstungs-/Nebenhand-Haltbarkeit

`-` → **Status HUD** → **Details** (gegebenenfalls weiterblättern):

- **Rüstung/Nebenhand-Haltbarkeit**, Standard **false**.
- **Haltbarkeitswarnung bis % (0 = aus)**, Standard **10**, Bereich **0–100**.

Angezeigt werden nur vorhandene beschädigbare Stacks des eigenen empfangenen
Spielers: **Kopf, Brust, Beine, Füße, Nebenhand**, in dieser festen Reihenfolge.
Die vorhandene Haupthandzeile bleibt separat; leere und nicht beschädigbare
Slots erzeugen keine zusätzliche Zeile. Es werden keine benutzerdefinierten
Itemnamen, fremden Spielerinventare oder Reparatur-/Schadensaktionen benutzt.

Format etwa `! Kopf: 8 % (30/363)`. Prozentwerte werden wie bisher nach unten
abgerundet. Das **Warnzeichen steht vorn**, damit es im schmalen Kartenbereich
nicht hinter langen Zählern verschwindet. Entscheidend für die Warnung ist der
**exakte Restbruch** `Rest × 100 ≤ Maximum × Schwelle`, nicht die gerundete
Prozentanzeige. 0 schaltet nur die Warnmarkierung aus, nicht die Ausrüstungszeilen.

Die Karte verwendet unverändert Layout, Clipping, F1 und den selektiven
Nova-HUD-Privacy-Gate. Mit sehr vielen Effekt-/Ausrüstungszeilen kann sie am
kleinen Viewportrand abgeschnitten werden; dies ist keine neue skalierbare oder
scrollbare Inventaranzeige und keine Haltbarkeitsprognose.

## 3. TNT nach lokaler Restzündzeit priorisieren

`-` → **TNT Timer** → **Details**:

- **Kurze Restzündzeit zuerst**, Standard **false**.
- **Zündwarnung bis Ticks (0 = aus)**, Standard **0**, Bereich **0–2000**.

Ohne Prioritätswahl bleibt die bisherige Reihenfolge nach Entfernung und fester
Entity-ID erhalten. Mit Priorität sortiert dieselbe Stichprobe nach **lokalen
Restticks**, danach Entfernung und Entity-ID. Erst anschließend werden die
vorhandenen 1–8 Anzeigeplätze ausgewählt. Damit kann ein entfernteres, bald
ablaufendes TNT ein näheres mit längerer Restzeit aus der kurzen Liste verdrängen.

Bei positiver Warnschwelle beginnt eine betroffene Zeile mit `! BALD ·`.
Warnschwelle 0 erhält die bisherige Zeilenform und deaktiviert die Markierung,
unabhängig von der gewählten Sortierung. Angezeigt bleiben lokale Ticks und
**nominale** Sekunden (`Ticks / 20`), keine echte Wallclock-/Server-/Lag-Prognose.

Unverändert: **höchstens 256 besuchte Entities pro Tick**, bestehende Reichweite
1–128 Blöcke, ausschließlich lebende geladene/empfangene gezündete TNTs, höchstens
8 Einträge. Bei erreichtem Stichprobenlimit wird die Liste als unvollständig
markiert. „Kurze Zündzeit zuerst“ bedeutet deshalb **nur innerhalb der gelesenen
Stichprobe**, nicht alle TNTs der Welt oder garantierte früheste Explosion.
Keine Explosion wird ausgelöst, unterdrückt oder umgetaktet.

## Profile bewusst ergänzen

Fünf zusätzliche **Settings**, aber keine neuen Modul-/Favoriten-IDs und kein
neuer Formatheader:

| Schlüssel | Eingebauter Standard |
| --- | --- |
| `setting.zoom.transition-millis` | `i:0` |
| `setting.status-hud.equipment-durability` | `b:false` |
| `setting.status-hud.equipment-warning-percent` | `i:10` |
| `setting.tnt-timer.fuse-first` | `b:false` |
| `setting.tnt-timer.warning-ticks` | `i:0` |

Die explizite Allowlist umfasst jetzt **27** bekannte additive Settings statt
22. Striktes gewöhnliches Laden/Importieren/Vergleichen bleibt strikt; ältere
Dateien werden **nicht automatisch** passend gemacht. Vorhandener Weg:
**Profile → Transfer / Kopie → Nova ergänzen: AN → Kopie prüfen → Neu speichern**
unter einem neuen Namen. Die Ergänzung nimmt die oben genannten eingebauten
Defaults, nicht gerade aktive Sitzungswerte. Alle 31 nichtleeren Kombinationen
der fünf neuen fehlenden Felder werden in Core-Verträgen geprüft.

Quelle und laufende Sitzung bleiben unverändert. Das neue Profil aktiviert kein
Modul, kopiert keine Vanilla-Hotkeys und startet oder pausiert keinen Timer.
Aktivierung und Speichern bleiben ausdrücklich getrennte Aktionen.

## Nachweisgrenzen

Die gemeinsame Testserie umfasst Fake-Clock-Zoomverläufe, Grenzwerte/exakte
Warnbrüche, TNT-Ordnungsrelationen und Profilkompatibilität; native paginierte
Einstellungscallbacks; sowie empfangene beschädigte Ausrüstung und serverseitig
vorbereitete nahe/lange bzw. entfernte/kurze TNT-Zündzeiten in einer Wegwerfwelt.
Die Testfixture darf Ausrüstung/TNT vorbereiten; der Produktcode liest nur.

Keine physische Tastatur-/OS-Fokus-/GPU-/DPI-/Accessibility-Freigabe, keine
Server-/Explosionstermin-/Schadensschutzgarantie und keine Windows/macOS-/Konto-/
Signierungs-/Releaseabnahme. Gesamtzusammenführung und Launcher bleiben
unvollständig.


## Gemeinsam verifiziert

- Lokal **103 Quelltests / 42 CI-Auswahl-/Workflowtests** grün.
- Alle zehn ausführbaren Java-25-Core-Suiten in
  [50609004256](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50609004256)
  bestanden, darunter **38.803 View- und 580 Profilverträge**. Dieser gesamte
  Erstlauf war dennoch rot: die neue feste Y-Box fand nicht beide früher
  erzeugten, frei fallenden TNT-Testentities. Keine individuellen Höhen-
  verlaufsdaten protokolliert. Neue isolierte spielerrelative Fixture mit
  genau zwei TNTs; im zweiten Lauf zusätzlich einen nicht vorhandenen
  Test-Tag-Accessor durch feste Distanz-/ID-Zuordnung ersetzt. Produkt unverändert.
- [Final 50610084990](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50610084990):
  **8 ausgewählte Jobs grün**, beide Produktionsbuilds/JAR-Grenzen, je **44 native
  Screens × 30 Frames / 838 beobachtete Welt-Assertions**. Beide Linux-Launcher→
  Produktionsclient-Weltpfade und netzwerkisolierte Offline-Neustarts erfolgreich.
  Neue native Options-, Ausrüstungs-/TNT- und Smooth-Zoom-Weltmarker für beide Ziele
  bestätigt. Core unverändert und Distribution unbetroffen übersprungen, nicht
  als neue Passes gezählt.

Exakte Commit-/Run-/Jobzuordnung, beide fehlgeschlagenen Fixtureläufe und Grenzen:
[`provenance/gameplay-displays.json`](../provenance/gameplay-displays.json).
