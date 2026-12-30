> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Ergänzung: einzelne Settings suchen und separat zurücksetzen

Der neue [Einstellungsbrowser](SETTINGS-BROWSER.md) sucht nur IDs/Titel und
filtert auf Wunsch Abweichungen vom eingebauten Standard. Einzeltreffer öffnen
den bisherigen Editor oder einen gezielten, separat bestätigten Standardreset.
Andere Settingänderungen bleiben erhalten; Gesamtmodul-Reset erfasst weiter alle
Werte. Ausgeschaltet/fehlerfrei, Target-Revision/ABA, Registry-Lifecycle und
native Kontextgrenzen bleiben Pflicht. Kein Profilvergleich, automatisches
Laden/Speichern oder neue Schlüssel; aktueller Profilstand weiterhin34 Felder.

---

# Aktueller Profilstand: 34 bekannte additive Felder

Die Progress-HUD-Darstellung ergänzt ausdrücklich `setting.progress-timers.hud-scale`
(`i:100`), `.hud-palette` (`i:0`) und `.hud-opacity` (`i:100`). Normales Laden,
Import und Vergleich bleiben streng; ältere Profile zuerst mit **Nova ergänzen**
separat prüfen und als neues Profil bestätigen. Eingebaute Standards statt aktueller
Live-Werte, kein Anwenden oder Überschreiben der Quelle. Alle bisherigen Werte-
und Lifecycle-Sperren bleiben erhalten. [Darstellung und genaue Bereiche](PROGRESS-APPEARANCE.md).
Die folgenden Abschnitte dokumentieren den früheren Wertewerkzeuge-Stand; frühere
Feldzahlen und CI-Ergebnisse sind historische Nachweise, keine aktuellen Summen.

---

# Drei erfasste Wertewerkzeuge

Eigenständige Erweiterung der vorhandenen Nova-Einstellungen und lokalen Profile.
Weiter **19 kanonische Teileinträge**, **22 bekannte additive Profilfelder**;
keine neuen Profilfelder, automatische Aktivierung oder zweite Persistenzschicht.

## 1. Moduleinstellungen bewusst auf Standardwerte zurücksetzen

`-` → Modul → **Details** → **Standards prüfen** → **Standards übernehmen**.
Die gemeinsame Einstellungsseite zeigt zusätzlich zum bestehenden Fehlerreset
eine separate, paginierte Vorschau der abweichenden Einstellungen dieses Moduls:
Titel/ID und aktueller → eingebauter Standardwert. Die Vorschau ändert nichts.

- Nur die registrierten typisierten Settings **dieses** Moduls. Keine globalen
  Defaults aus einer Profildatei und keine Werte eines gerade aktiven Profils.
- Das Modul muss **DISABLED** sein. Aktive oder fehlerhafte Module werden nicht
  automatisch deaktiviert/zurückgesetzt. Nach eigenem Ausschalten/Fehlerreset
  eine neue Vorschau öffnen. Andere Module werden nicht umgeschaltet.
- Alle Standardwerte werden vor der ersten Änderung erneut validiert. Eine
  ungültige Standardvorgabe lehnt die gesamte Anwendung ab. Die produktiven
  Nova-Validatoren sind reine Typ-/Bereichsprüfungen; dies ist keine Isolation
  beliebiger fremder Callbacks mit eigenen Seiteneffekten.
- Änderungen an einem betroffenen Setting oder an der Modul-Lifecycle-Revision
  verwerfen die Bestätigung – auch „ändern und zurückändern“. Anwendung ist
  einmalig und client-thread-gebunden. Unveränderte Werte erzeugen keinen neuen
  Setting-Änderungsstand.
- Timerdauern/-Restzeiten, Favoriten, Vanilla-Tasten, Sound-Regeln, Watch- und
  Wegpunktlisten werden nicht verändert. Der bestehende spezielle Timer-/
  Fortschrittseditor bleibt ein eigener Bedienpfad; dies ersetzt ihn nicht.
- Veränderte Einstellungen sind zunächst normale Live-Einstellungen. Eine
  Profildatei ändert sich erst durch ausdrückliches Speichern.

## 2. Zwei gespeicherte Profile vergleichen – ohne Laden

`-` → **Profile** → **Vergleichen** → linkes/rechtes gespeichertes Profil
angeben → **Vergleich erfassen**.

Beide Dateien werden unabhängig als begrenzte Snapshots erfasst, streng auf das
aktuell installierte Nova-Format validiert und nach Schlüsseln verglichen.
Die Vorschau zeigt nur abweichende Werte, **links → rechts**, einschließlich
Favoriten und Timerdauern. Gleiche Profilnamen ergeben denselben Snapshot.

Die Ansicht ist vollständig **schreibgeschützt**: nur Vor/Zurück-Seiten und
Zurück, **kein Anwenden-, Lade-, Kopier- oder Speicherbutton**. Spätere Änderungen
an Dateien oder Live-Einstellungen verändern den erfassten Vergleich nicht.
Ein neuer Vergleich muss ausdrücklich neu erfasst werden. Die beiden Aufnahmen
sind keine dateiübergreifende gleichzeitige Transaktion.

Fehlende, beschädigte, fremde oder nur über den bekannten Upgrade-Weg ergänzbare
Dateien werden abgewiesen. Keine automatische Migration/Ergänzung, kein Import
von Donor-Profilen. Live-Settings, aktivierte Module und laufende Timer bleiben
unverändert. Die Vorschau liest keine Konten, Weltdaten oder Clipboardtexte.

## 3. Speichern und Löschen mit erfasster Dateiaufgabe

`Profile` → Name → **Speichern / Löschen** öffnet nun einen eigenen Review-
Screen statt der alten zweiten Betätigung desselben Aktionsbuttons.
**Speichern bestätigen / Löschen bestätigen** führt die erfasste Aufgabe aus.

- Dateiname, Neu-/Ersetzen-/Löschen-Aufgabe und erfasste Bytes vorher/nachher sind
  sichtbar. Bei zwei streng kompatiblen Profilen zeigt Speichern zusätzlich die
  alten → neuen Werte. Neue, gleiche oder nicht aktuell validierbare alte Dateien
  haben gegebenenfalls keine darstellbaren Wertunterschiede; die explizit
  beschriebene Dateiaufgabe gilt trotzdem. Löschen hat keinen Papierkorb.
- Speichern benutzt die **erfassten Sitzungsbytes**, nicht später neu gelesene
  Settings. Löschen/Ersetzen bindet sich an den vorher erfassten Dateistand:
  File-Key, Änderungszeit, Größe **und exakte Bytes**. Ein zwischenzeitlich
  erstelltes neues Ziel verhindert eine ursprüngliche Neu-Speicheraufgabe.
- Der Vergleich erfolgt unter der vorhandenen **advisory Nova-Schreibsperre**,
  relativ zu geöffneten sicheren Directory-Handles. Schreiben bleibt gestaged
  und per gleichverzeichnisigem Move atomar; Kapazitätsgrenze 32, maximal 64 KiB,
  strikte Namen und NOFOLLOW bleiben erhalten. Symlinks/ungeeignete Provider
  werden abgewiesen; keine unsichere Windows-Dateisystem-Ausweichlösung.
- Das ist **kein OS-weiter atomarer Compare-and-Swap** gegen absichtlich nicht
  kooperierende Prozesse. Eine externe Änderung, die denselben File-Key, Zeit,
  Größe und Bytes vollständig wiederherstellt, ist damit nicht historisch
  beweisbar. Die Sperre koordiniert Nova-Schreiber, nicht beliebige Fremdsoftware.
- Bounded beschädigte/alte `.nova-profile`-Dateien dürfen ausdrücklich gelöscht
  oder vollständig durch aktuelle Sitzungswerte ersetzt werden, ohne sie zu
  laden. Überlange, verlinkte oder nicht reguläre Dateien werden nicht bearbeitet.
- Live-Settings-/Favoriten-/Timer-/Lifecycle-Änderungen invalidieren den Auftrag
  wie bei der Ladeprüfung. Vanilla-Hotkeys gehören weiterhin nicht zu Profilen.
  Fokusverlust, Resize, Verlassen/Entfernen und Welt-/Verbindungswechsel verwerfen
  die Screen-Bestätigung. Der Callback prüft erneut, auch bei alten Widgets.
- Ein Bestätigungsversuch ist einmalig, **auch bei IO-/Sperrfehlern**. Neu prüfen,
  statt verdeckt wiederholen. Erfolgreiches Speichern/Löschen ändert keine
  Aktivierung, Dauer/Restzeit, Sessionliste oder laufende Uhr. Ein während der
  Vorschau natürlich ablaufender Timer wird nicht künstlich angehalten.

## Gemeinsame Darstellung und Nachweisgrenzen

Alle drei Reviews verwenden dieselbe Nova-Oberfläche mit vollständigem
fontbreitenabhängigem Umbruch und Pagination, auch bei 320 × 240 logischen
GUI-Pixeln. Vorgemerkte Bestätigungen verfallen bei Resize, der schreibgeschützte
Profilvergleich darf ohne Schreibmöglichkeit neu umbrechen.

Core-Verträge prüfen Defaults/Typen, Vorvalidierung ohne Teiländerung,
ownerfremde/veraltete/wiederverwendete Aufträge, Threadgrenzen, eingefrorene
Vergleiche, echte temporäre Linux-Dateien, Dateiaustausch/mtime, Symlinks,
Schreibsperre und Kapazität. Native Screens und eine Wegwerf-Singleplayerwelt
prüfen tatsächliche UI-Navigation/-Callbacks, stale Widgets und die unveränderte
Sitzung. Keine physische Tastatur-/Fokus-/GPU-, Betriebssystem-/Account-/Release-
Abnahme. Die gesamte Kombination und der Launcher bleiben unvollständig.

## Gemeinsame Ergebnisse

- Lokal **100 Quelltests und 42 CI-Auswahl-/Workflowtests** bestanden.
- Java 25 / [Erstlauf 50537845907](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50537845907):
  alle zehn Core-Suiten grün, darunter **10.282 Framework- und 387 Profilverträge**;
  beide Produktionsbuilds/JAR-Grenzen erfolgreich. Der gesamte Lauf war trotzdem
  **fehlgeschlagen**: im neuen Welttest-Helfer fehlte die Weitergabe der geprüften
  IO-Ausnahme, deshalb kompilierte der gemeinsame Welt-/Launcher-Testbegleiter
  nicht. Korrektur nur der Testmethodendeklaration, keine gelockerte Produktprüfung.
- [Final 50538258659](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50538258659):
  **8 ausgewählte Jobs grün**, beide Builds, je **44 native Screens × 30 Frames /
  822 beobachtete Welt-Assertions**, beide Linux-Launcher→Produktionsclient-Welt-
  pfade und netzwerkisolierte Offline-Neustarts. Beide neuen Screen-/Weltmarker
  sowie stale Reset-/Datei-/Resize-Callbacks bestätigt. Core unverändert
  übersprungen, nicht neu als bestanden gezählt; Distribution unbetroffen übersprungen.

Exakte Commit-/Run-/Jobzuordnung, Semantik und Grenzen:
[`provenance/value-tools.json`](../provenance/value-tools.json).
