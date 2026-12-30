> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Workspace-Dreierblock: Tasten, Ansichten und Profil-Ladeprüfung

Eigenständige Nova-Erweiterungen der bestehenden 19 kanonischen Teileinträge.
Keine zusätzlichen Module, keine Änderung des Nova-Profilformats und keine neuen
Profilfelder. Die drei Funktionen wurden zuerst zusammen implementiert und
anschließend gemeinsam geprüft.

## 1. Modul-Tasten über Vanilla

`-` → **Modul-Tasten** zeigt die Belegungen und Konflikte, paginiert auch bei
320 × 240 logischen GUI-Pixeln. **Vanilla-Steuerung** öffnet die gewöhnliche
Minecraft-Tastenbelegung. Alle 19 Modul-Umschalttasten beginnen **unbelegt**.
Vanilla übernimmt Zuordnung, Remapping und Speicherung in den normalen Optionen;
Nova führt keine zweite Tastendatei. Minus zum Workspace und C als bestehende
Zoom-Haltetaste bleiben getrennte Funktionen.

- Genau ein Umschalten pro frischem Tastendruck; gehaltene Tasten und mehrere
  gepufferte Wiederholungen werden nicht mehrfach ausgeführt. Ein vollständiger
  kurzer Druck zwischen zwei Ticks kann als einzelner Druck zählen.
- Nur mit lebendem, nicht zuschauendem Spieler, geladener Welt, ohne Screen,
  nicht pausiert und bei aktivem Fenster. Außerhalb dieses Kontexts werden
  Ereignisse verbraucht, nicht für später zurückgehalten. Weltwechsel setzt
  die Presseschranken zurück; neue/geänderte Belegung wird zunächst entprellt.
- Exakt gleiche Vanilla-Belegung wie irgendeine andere registrierte Aktion
  blockiert den Nova-Modul-Toggle konservativ, auch wenn die andere Aktion nur
  in einem anderen Kontext gebraucht würde. Vanilla-Aktionen selbst werden
  **nicht** blockiert oder umgebunden. Es handelt sich nicht um eine allgemeine
  Konfliktanalyse von Drittanbieter-Chords, nativen Hotkeys oder Makros.
- Nur DISABLED ↔ ENABLED. Fehler werden nicht automatisch zurückgesetzt und
  fehlgeschlagene Callbacks nicht automatisch wiederholt. Tastenstart eines
  HUD-Moduls startet keine Countdown-Uhr und lädt kein Profil.
- **Außerhalb der Nova-Profile:** Profilwechsel kopiert weder Belegungen noch
  aktivierte Module. Nach einem Vanilla-Optionswechsel gelten die dortigen Werte.

## 2. Kombinierbare Workspace-Ansichten

Unter der Suche stehen zwei unabhängige zyklische Schalter:

- **Status: alle / an / aus / Fehler** – ENABLED / DISABLED / FAULTED;
  Zwischenzustände erscheinen nur unter „alle“.
- **Sort: Liste / Name / ★ zuerst** – Registrierungsreihenfolge oder
  sprachunabhängig kleingeschriebener Titel, bei gleichem Titel feste Modul-ID;
  Favoriten zuerst verwendet dieselbe Titel-/ID-Reihenfolge innerhalb der Gruppen.

Metadatensuche (maximal 128 Zeichen, AND-Terme, ohne laufende Werte/Privatdaten),
Kategorie, Favoritenansicht und Statusfilter wirken gemeinsam. Ändern eines
Filters/Suchtexts setzt die Seite zurück; externe Zustands-/Favoritenänderungen
aktualisieren die Ansicht und begrenzen die Seite auf den noch gültigen Bereich.
**Alle Module** setzt Kategorie, Favoritenansicht und Status zurück, behält aber
Suche und Sortierung. Keine Ansicht schaltet etwas um oder setzt einen Fehler
zurück. Die Auswahl selbst bleibt RAM-/Screen-Zustand, nicht Profilinhalt.

## 3. Erfasste Profilwerte vor dem Laden prüfen

`-` → **Profile** → Namen wählen → **Laden** öffnet eine eigene, paginierte
**Profil-Ladeprüfung**, statt die Datei direkt zu laden. Zu sehen sind die
geänderten Schlüssel mit ihrem bisherigen und erfassten typisierten Wert.
Favoriten und Countdown-Dauern gehören wie bisher dazu; Modulaktivierung,
Restzeit, Sound-Regeln, Beobachtungslisten, Hotkeys und Sessiondaten nicht.
Auch bei null Wertänderungen wird auf den Timer-Reset hingewiesen.

- Strikte aktuelle Format-/Schlüssel-/Typ-/Grenzwertprüfung vor der Vorschau.
  Alte additive Dateien benötigen weiterhin den gesonderten expliziten Upgrade-
  Weg; diese Ansicht migriert nichts automatisch.
- **Erfasstes Profil laden** bestätigt ausschließlich die kopierten und bereits
  geprüften Bytes. Ein später verändertes/gelöschtes Quelldokument wird nicht
  neu eingelesen und nicht überraschend angewendet.
- Änderungen an Einstellungen, Modullebenszyklus, Timern und den produktiven
  getrackten Favoriten verwerfen die Prüfung; auch „ändern und zurückändern“
  wird anhand von Revisionen erkannt. Welt-/Verbindungswechsel invalidiert
  ausstehende Prüfungen ebenfalls. Für externe Aufrufer mit gewöhnlichem
  `Set` statt `RevisionSet` gilt bei Favoriten nur der Snapshotvergleich;
  die produktive GUI verwendet `RevisionSet`.
- Fokusverlust, Resize, Esc/Zurück und Entfernen des Screens verwerfen dessen
  Bestätigung. Der Callback prüft erneut, statt nur auf einen deaktivierten
  Button zu vertrauen. Jede Manager-Bestätigung ist ownergebunden und einmalig.
- Alle Module müssen ausdrücklich deaktiviert/fehlerfrei und alle Timer
  pausiert sein. Kein automatisches Ausschalten, Fehlerreset oder Pausieren.
  Erfolgreiches Laden übernimmt Werte/Favoriten/Dauern und setzt wie bisher
  Timer zurück; es aktiviert nichts und setzt keine Uhr fort.

## Nachweisgrenzen

Reine ausführbare Core-Verträge prüfen Pressesequenzen, Query-Kombinationen,
Unveränderlichkeit, revisionsgebundene/stale/ownerfremde Profilprüfungen,
eingefrorene Dateibytes und Busy-/Thread-Grenzen. Native Smoke-Tests üben die
wirklichen Screen-Callbacks und Widgetgrenzen aus. Der Weg durch eine Wegwerf-
Singleplayerwelt prüft den Gameplay-Kontext mit synthetischen Vanilla-Keyqueues
und Down-Flags sowie den separaten Ladeprüfungs-/Bestätigungspfad.

Keine dieser Prüfungen beweist physische Tastatur-/Mausereignisse, echte
Betriebssystem-Fokuswechsel, Drittanbieter-Key-Chords, GPU-/DPI-/Accessibility-
Abnahme, Serverakzeptanz oder Windows/macOS-Launcherbetrieb. Die gesamte
Donut/Meteor/LiquidBounce-Kombination und der Launcher sind weiterhin nicht
fertig oder zur Produktion freigegeben. Exakte CI-Ergebnisse stehen in
[`provenance/workspace-tools.json`](../provenance/workspace-tools.json).


## Gemeinsam verifiziert

- [50494838492](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50494838492):
  **9 ausgewählte Jobs erfolgreich**, beide Zielbuilds/JAR-Grenzen, je **40 native
  Screens × 30 Frames und 796 Welt-Assertions**, beide Linux-Launcher→Produktions-
  client-Weltpfade und isolierte Offline-Neustarts. Alle zehn Core-Suiten grün,
  darunter 10.258 Framework- und 339 Profilverträge. Distribution unbetroffen
  übersprungen, nicht als bestanden gezählt.
- [50495360794](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50495360794):
  **7 ausgewählte Jobs erfolgreich** nach reiner Testergänzung/-isolation:
  **10.264 Framework- und 344 Profilverträge**, beide Builds und je **40 × 30**
  native Frames. Kein neuer Produktcode. Unveränderte restliche Core-Suiten,
  Welt-/Launcherpfade und Distribution nicht erneut ausgeführt/gezählt.
- Lokal **97 Quelltests** und **42 CI-Auswahl-/Workflowtests**;
  Java-25-Verträge/Spielprüfungen liefen in GitHub CI, nicht im lokalen Sandbox-
  Java-Runtime (hier nicht vorhanden). Quelltests sind kein Spielnachweis.
