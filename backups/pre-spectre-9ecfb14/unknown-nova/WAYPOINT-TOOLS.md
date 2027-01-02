> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Drei Koordinatenwerkzeuge für Sitzungs-Wegpunkte

Eigener Nova-Code auf derselben **64-Punkte-RAM-Liste** und der bestehenden
vollständig umgebrochenen/paginierten Werteprüfung. Weiter **19 Module /34
bekannte additive Profilfelder**. Keine neue Profiloption oder Datei, kein
Donor-Code/Asset, Renderer, Mixin, Paket, Portal- oder Chunkzugriff.

## Bedienung und gemeinsame Prüfung

`-` → **Wegpunkte** → einen Punkt wählen → **Werkzeuge**.
Die gewählte Quelle wird beim Öffnen mit ihrer stabilen ID und dem damaligen
Listen-/Weltkontext erfasst. Ein anderer Punkt wird nicht nachträglich still
als Quelle eingesetzt. **Name der neuen Kopie** ist ausdrücklich einzugeben;
keine automatische Umbenennung oder überschreibende Dublettenbehandlung.

Der Button **Aktion: Kopieren** wechselt zwischen drei Modi. **Ergebnis prüfen**
öffnet eine separate, vollständige Prüfung: Original-ID/-Name/-Dimension/XYZ,
neuer Name/Dimension/XYZ und die Grenzen der gewählten Rechnung. Vorher wird
nichts angehängt. Erst **Punkt anhängen** erzeugt genau einen neuen Punkt mit
frischer ID. Der ursprüngliche Punkt und das bisherige Navigationsziel bleiben
unverändert – selbst wenn die Kopie in einer anderen Dimension liegt.

Nach erfolgreichem Anhängen ist die Prüfung verbraucht. Für eine weitere
Ableitung aus der inzwischen geänderten Liste die Werkzeuge neu öffnen.
Zurück/Escape schreibt nichts. Keine automatische Clipboardausgabe, kein Chat,
Teleport, Speichern, Backup oder Undo.

## 1. Eine Koordinatenkopie erstellen

**Aktion: Kopieren** übernimmt Dimension und alle drei Blockkoordinaten exakt.
Nur der ausdrücklich neue Name und die neue ID unterscheiden die Kopie vom
Original. Die drei Versatzfelder sind in diesem Modus deaktiviert und werden
nicht gelesen. Ein bereits in derselben Dimension vergebener Name wird ohne
Änderung der Liste abgelehnt; auch eine nur anders geschriebene Groß-/
Kleinschreibung ist keine neue Identität.

## 2. Eine versetzte Kopie erstellen

**Aktion: Versetzen** aktiviert die drei ganzzahligen Felder **Versatz X/Y/Z**.
Die Rechnung ist `neue Koordinate = Quellkoordinate + Versatz`; die Dimension
bleibt unverändert. Sowohl Eingaben als auch Ergebnis müssen innerhalb
±30.000.000 liegen. Die Rechnung prüft mit breiteren Ganzzahlen, bevor sie
zurückkonvertiert; kein Integer-Wraparound oder stilles Klammern.

Beispiel: `-17 /70 /25` plus `-8 /2 /7` ergibt `-25 /72 /32`.
Auch Nullversatz ist mit einem neuen Namen eine ausdrückliche neue Kopie, kein
Verschieben des alten Punktes. Keine relativen Spieler-/Blickrichtungskoordinaten.

## 3. Nominale Overworld-/Nether-Koordinaten ableiten

**Aktion: Dimension** verwendet ausschließlich die im Punkt gespeicherte
exakte Vanilla-Dimension, nicht den momentanen Spielerstandort:

- `minecraft:overworld` → `minecraft:the_nether`: X/Z durch8 teilen und jeweils
  gegen minus unendlich abrunden. `-17 /70 /25` wird zu `-3 /70 /3`.
- `minecraft:the_nether` → `minecraft:overworld`: X/Z mit8 multiplizieren.
  Das vorige Beispiel wird zu `-24 /70 /24`, **nicht** zum exakten Original.
- **Y bleibt unverändert**. Das ist keine Empfehlung für eine sichere Höhe.
- End-/eigene oder nur ähnlich benannte Dimensionen werden abgelehnt. Es werden
  keine benutzerdefinierten Dimensionsskalen geraten. Überlaufende Ergebnisse
  werden abgelehnt, nicht an der Weltgrenze abgeschnitten.

**Nur nominale 8:1-Arithmetik auf ganzzahligen Blockkoordinaten.** Keine Suche
nach vorhandenen Portalen, Vorhersage einer Portalverknüpfung, Teleportaktion,
Weltgrenzen-/Bauhöhen-/Geländeprüfung oder Garantie einer sicheren Ankunft.
Die bestehende World-Info-Navigation skaliert fremde Zielpunkte weiterhin nicht
automatisch. Erst diese bewusst bestätigte neue Kopie hat die andere Dimension;
auch sie wird nicht automatisch als Navigationsziel ausgewählt.

## Grenzen und veraltete Prüfungen

- Namen/Dimensionen/Koordinaten und die64er-Kapazität werden vor dem Erfassen
  durch den bisherigen strengen Appendpfad geprüft. Bei voller Liste keine
  Verdrängung, Quelllöschung oder Teiländerung.
- Die erfasste Listenrevision schützt Quelle, Zielwahl, Namen und Kapazität.
  Änderungen einschließlich ändern-und-zurück verwerfen die Freigabe.
- Besitzer-/Client-thread-Bindung und einmalige Anwendung werden im vorhandenen
  Buch-/Importplanpfad beibehalten. Kein frei übertragbarer Apply-gegen-anderes-
  Buch-Parameter.
- Native Form-Callbacks sind an Ansicht, Fokus und Widgetgeneration gebunden.
  Alte Buttons nach Resize können nicht den neuen Modus umschalten oder eine
  neue Prüfung öffnen. Quellenänderungen machen die alte Form dauerhaft ungültig.
- Die gemeinsame Prüfung verwirft ihre Bestätigung nach Fokusverlust,
  Größenänderung, Zurück/Entfernen, Listenänderung oder Welt-/Verbindungswechsel.
  Das beweist keine unbemerkten physischen OS-Ereignisse.
- Ein Dimensionswechsel erhält weiterhin die PLAY-Sitzungsliste, invalidiert
  aber alte Form-/Prüfungskontexte. Disconnect leert die Liste wie bisher.
- Profile, Zwischenablage, Timer-/Modulzustände und tatsächliche Spielerposition
  werden durch die Werkzeuge nicht verändert. Koordinaten bleiben bewusst sichtbar.

## Nachweise

Lokal gemeinsam bestanden: **137 Quellverträge, 44 CI-Auswahl-/Workflowverträge,
6 Launcher-Release-Quelltests** und `git diff --check`. Java25/Minecraft sind lokal
nicht verfügbar.

Ausführbare gemeinsame26.2/26.3-Verifikation **SUCCESS**:
[51424322274](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51424322274),
Implementierung `f09f99a2122b648129b169f299bdf8aa2ade7779`.
Alle **neun ausgewählten Jobs** bestanden; die unbetroffene Distribution wurde
übersprungen und nicht als neue Abnahme gezählt.

| Nachweis | 26.2 | 26.3 |
| --- | --- | --- |
| Standalone-Build | 158901371194: SUCCESS | 158901371222: SUCCESS |
| Native Screens und integrierte Welt | 158902262266: SUCCESS | 158902262129: SUCCESS |
| Tatsächlich extrahiert | 46 Screens ×30 Frames;1.024 Weltassertions | 46 Screens ×30 Frames;1.024 Weltassertions |
| Linux-Launcher: Produktionswelt und isolierter Offline-Neustart | 158902262147: beide Schritte SUCCESS | 158902262175: beide Schritte SUCCESS |

Betroffene Core-Suite in Job158900929488: **50.547 View-Verträge**, bestanden.
Andere neun Suiten wurden nicht erneut ausgeführt oder neu gezählt. Die
Waypoint-Tools-/Foundation-/World-Marker wurden aus beiden Runtime-Annotationen
gelesen. Der Text des26.3-Tools-Weltmarkers ist im Annotationstail abgeschnitten;
seine ID und der separate vollständige1.024er-Gesamtmarker sind sichtbar.
Launcherbelege sind die beiden erfolgreichen benannten GitHub-Schritte, keine
hier zusätzlich gezählten Launcherassertions oder dortige Markerinspektion.
[Maschinenlesbare genaue Provenienz](../provenance/waypoint-tools.json).

Die Java-Verträge prüfen negative Rundung, beide Richtungen, Grenzwerte,
Überläufe, eigene Dimensionen, Kapazitäten1–64, Quell-/Zielrevisions-ABA,
Client-thread-Bindung, frische IDs, einmaliges Anwenden und unveränderte Quellen.
Native Fixtures prüfen den schreibgeschützten Ohne-Welt-Pfad; das Weltfixture
benutzt die tatsächlichen Form-/Review-/Bestätigungsbuttons einschließlich
Resize/ABA/Entfernen und echte Dimensionswechsel.

Keine physische Eingabe-, Fokus-, DPI-, Pixel-/GPU-, externe Server-, Windows-/
macOS-, Account-, Signierungs- oder Releaseabnahme. Gesamtclient und Launcher
bleiben unvollständig.
