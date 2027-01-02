> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Drei Darstellungsoptionen für das vorhandene Progress-HUD

Eigene Nova-Erweiterungen von `ProgressMilestones`, `TimerHud` und beiden
vorhandenen Layoutansichten. **Weiter 19 kanonische Module und dieselben drei
Countdowns.** Kein neuer Donor-Code, Shader, Asset, Mixin oder Timerprozess.

## Bedienung

`-` → **Progress Timers** → **Fortschritt** → **Darstellung**.
Alternativ **Werkzeuge** → **Darstellung** auf der Timerseite.
Die Ansicht funktioniert auch bei abgeschaltetem Modul und ohne Welt.

1. **HUD-Größe: 50–200 %** als ganze Zahl eingeben und **Setzen** wählen.
   Der komplette Inhalt einschließlich Schrift, Abständen und Balken skaliert.
   Die Grundgröße ist 216×124 logische GUI-Pixel; die Außenmaße werden nach dem
   Skalieren auf ganze Pixel aufgerundet. Kein Bezug zu physischen Monitorpixeln.
2. **Palette: Nova → Ozean → Abend** wechselt drei fest begrenzte Akzentpaare.
   Nur abgeschlossene Stufen und gefüllte Timerbalken erhalten diese Farben.
   Textfarben, unvollständige Stufen und ungefüllte Balken bleiben unverändert.
3. **Paneldeckkraft: 0–100 %** als ganze Zahl eingeben und **Setzen** wählen.
   Das ist der Anteil der bisherigen Hintergrunddeckkraft (Alpha 242/255),
   nicht die Transparenz der gesamten Karte. Bei 0 verschwindet nur der
   Panelhintergrund; Schrift, Stufen und Balken behalten ihr eigenes Alpha.

**Standards bleiben 100 % / Nova / 100 %**, mit bisherigen Abmessungen und
Farben. Ungültige Eingaben verändern die bisherigen Einstellungen nicht.
Keine freien Farben, Animationen, automatische Kontrastmessung oder Zusage,
dass jede Palette über jedem Weltbild für jede Person gut lesbar ist.

**Vorschau** öffnet den bisherigen verschiebbaren Progress-Editor, Escape kehrt
zur Darstellung zurück. Auch `-` → **HUD Layout** verwendet dieselbe Größe,
Palette und Hintergrunddeckkraft mit ausdrücklich repräsentativen Musterwerten.
Der Live-HUD- und beide Vorschaurenderer verwenden dieselbe Zeichenroutine.

## Geometrie, Eingaben und Timerzustand

- Nur die vorhandenen normalisierten X/Y-Einstellungen werden für Positionen
  benutzt. Hitbox, Ränder, Pfeilschritte, Snapping und Drag-Größe folgen der
  skalierten Karte. Keine zweite Position oder automatisch veränderte Prozente.
- Kleine Ansichten begrenzen die Karte auf den verfügbaren Viewport. Inhalt
  wird am Kartenrechteck abgeschnitten, nicht automatisch kleiner skaliert.
  An einer Achse ohne Bewegungsraum bleibt der gespeicherte Prozentwert erhalten.
- Unfertiges Ziehen schreibt keine Position. Eine zwischenzeitliche Größen-
  änderung verwirft die Geste in beiden Editoren – auch ändern und auf den
  ursprünglichen Wert zurückstellen. Bei Kartensnapping gilt das auch für
  Größenrevisionen anderer Ankerkarten. Reine Farb-/Deckkraftänderungen
  invalidieren keine unveränderte Geometrie.
- Bestehende Resize-/Back-/Entfernen-/Fokusverlustgrenzen bleiben erhalten.
  Das ist keine Zusage über unbemerkte physische OS-Ereignisse.
- Darstellung startet, pausiert oder setzt keinen Countdown zurück, ändert
  keine Vorgabedauer, keinen manuellen Fortschritt/Zähler und keine Aktivierung.
  Live-HUD behält vorhandene Modul-/Welt-/F1-/Nova-Privacy-Gates.

## Lokale Profile: drei ausdrücklich neue Schlüssel

| Schlüssel | Eingebauter Standard | Bereich |
| --- | --- | --- |
| `setting.progress-timers.hud-scale` | `i:100` | 50–200 |
| `setting.progress-timers.hud-palette` | `i:0` | 0–2 |
| `setting.progress-timers.hud-opacity` | `i:100` | 0–100 |

Damit gibt es **34 bekannte additive Kompatibilitätsfelder statt bisher 31**.
Die normale strenge Prüfung bleibt unverändert: ein altes Profil ohne diese
Felder wird nicht direkt geladen/importiert oder stillschweigend migriert.
In der bestehenden Profiltransferansicht **Nova ergänzen** bewusst einschalten,
Import/Kopie prüfen, die erfassten Ergänzungen separat ansehen und **Neu
speichern** bestätigen. Es werden die obigen eingebauten Standards ergänzt,
**nicht** aktuelle Größen/Farben/Deckkraft. Das erzeugt nur ein neues Profil;
Quelldatei, laufende Sitzung und Timer bleiben unverändert. Laden ist weiterhin
ein eigener, separat geprüfter Schritt mit allen bisherigen Sperren.

Darstellungsänderungen sind zunächst Sitzungswerte. Ein Profil wird erst durch
bewusstes Speichern aktualisiert. Profilheader und bestehende Schlüssel behalten
ihre Bedeutung; kein automatisches Speichern, keine Donor-Migration.

## Nachweise und Grenzen

Lokal gemeinsam bestanden: **132 Quellverträge, 43 CI-Auswahl-/Workflowverträge
und 6 Launcher-Release-Quelltests**, außerdem `git diff --check`.
Java 25 und Minecraft sind lokal nicht verfügbar. Der ausführbare gemeinsame
26.2/26.3-Lauf ist **SUCCESS**:
[51420499372](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51420499372)
auf Implementierung `e8f1dd0c8d2845c6db936460f443683d4608106d`.
Alle **neun ausgewählten Jobs** bestanden; die unbetroffene Distribution wurde
übersprungen und nicht als neue Abnahme gezählt.

| Nachweis | 26.2 | 26.3 |
| --- | --- | --- |
| Standalone-Build | 158888359517: SUCCESS | 158888359581: SUCCESS |
| Native Screens und integrierte Welt | 158889122399: SUCCESS | 158889122096: SUCCESS |
| Tatsächlich extrahiert | 45 Screens ×30 Frames;987 Weltassertions | 45 Screens ×30 Frames;987 Weltassertions |
| Linux-Launcher: Produktionswelt und isolierter Offline-Neustart | 158889121860: beide Schritte SUCCESS | 158889122166: beide Schritte SUCCESS |

Betroffene Core-Suiten in Job158887782653: **794 Timer-/274.248 Milestone-/775
Profilverträge**, alle bestanden. Andere sieben Suiten wurden nicht erneut
ausgeführt. Die neuen Appearance-/Profile-Upgrade-/Foundation-/World-Marker
wurden in beiden Runtime-Check-Annotationen gelesen. Launcherbelege sind die
GitHub-Schrittergebnisse; ihre Annotationen enthalten nur Buildtails und volle
signierte Logdownloads scheiterten lokal mit EOF. Deshalb keine behauptete
Launcher-Marker-/Screenshotinspektion oder zusätzliche Assertionzahl pro Launcher.
[Maschinenlesbare genaue Provenienz](../provenance/progress-appearance.json).

Die Java-Verträge generieren alle 151 erlaubten Größen mit sämtlichen
Paletten-/Deckkraftkombinationen, verschiedene begrenzte/geclippte Viewports,
Hitbox-/Klickpräzision, Größen-ABA, Paint-only-Änderungen und Fake-Clock-
Timerisolation. Profiltests prüfen jede nichtleere Kombination fehlender
Darstellungsfelder, falsche Typen/Bereiche, explizite eingebaute Ergänzungen
statt Live-Werten und einen gespeicherten strengen Rundlauf.

Native und Weltfixtures prüfen echte Screen-Handler und Software-Extraktion,
nicht physische Maus/Tastatur, DPI, Fokuswechsel, visuelle Pixelgleichheit,
Hardware-GPU, Windows/macOS, externe Server, Accounts, Signierung oder Releases.
Gesamtclient und Launcher bleiben unvollständig.
