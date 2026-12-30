> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Aktuelle Ergänzung: bestätigte neue Koordinatenkopien

Zusätzlich zu den unten historisch dokumentierten Verwaltungswerkzeugen gibt es
jetzt **Kopieren /Versetzen /nominale Overworld-Nether-Umrechnung** mit separat
bestätigtem neuem Punkt. Original und Zielwahl bleiben unverändert; keine
Portal-/Sicherheitsvorhersage. Weiter64 RAM-Punkte/19 Module, aktuell34 additive
Profilfelder; diese Werkzeuge fügen keine hinzu.
[Neue Bedienung und genaue Grenzen](WAYPOINT-TOOLS.md).
Frühere Feldzahlen/CI-Läufe unten beschreiben den damaligen Stand.

---

# Drei Erweiterungen der vorhandenen Wegpunktverwaltung

Eigene Nova-Erweiterungen derselben **64-Punkte-RAM-Liste**, derselben fünf
Eingabefelder und derselben paginierten Transfervorschau. Weiter **19 Module**,
keine neuen Profileinstellungen, keine zusätzlichen Karten/Renderer/Mixins.
Die explizite Profilergänzung bleibt bei **31 bekannten Feldern**.

Kein Teleport, kein Chunkladen, keine Serverabfrage, kein Chat-/Befehlsversand,
keine automatische Datei- oder Clipboardausgabe. Weltkoordinaten bleiben bewusst
sichtbar. Ein PLAY-Disconnect leert die Liste weiterhin vollständig; ein normaler
Dimensionswechsel behält die Sitzungspunkte, verwirft aber alte Bearbeitungs- und
Transferkontexte.

## 1. Sortieren ohne die Punktliste umzubauen

`-` → **Wegpunkte** → **Sort: Erstellung**. Der Button wechselt zwischen:

- **Erstellung**: bisherige Einfügereihenfolge, weiterhin Standard beim Öffnen
  einer neuen Wegpunktansicht.
- **Name**: ohne UI-sprachabhängige Kollation case-insensitive nach Namen;
  gleiche Namen werden nach stabiler Punkt-ID sortiert.
- **Entfernung**: direkte XYZ-Entfernung vom eigenen Standort zu X/Z-Blockmitte
  und Fuß-Y des Wegpunkts, **nur innerhalb derselben Dimension**. Fremde
  Dimensionen stehen zuletzt und werden nach Name/ID geordnet. Keine Nether-
  Umrechnung oder erfundene Entfernung über Dimensionsgrenzen.

Suche, Dimensionsfilter, Pagination und stabile Ziel-ID bleiben erhalten.
Sortieren ändert weder Listenreihenfolge im Modell noch Revision oder Zielwahl.
Bei gleichen Entfernungen entscheiden Name und ID. Kein neues Profilfeld:
Sortierung und Suchtext sind nur Zustand dieser geöffneten Ansicht.

**Stabil während eines Klicks:** die Entfernungsreihenfolge wird beim Aufbau der
Liste ermittelt, nicht laufend mit jeder Spielerbewegung neu gemischt. Such-,
Sortier-, Seiten-, Dimensions- oder Listenaktionen bauen die Ansicht neu auf.
Derselbe Sortierbutton kann zum bewussten Neubewerten durchgeschaltet werden.
Ohne gültigen lokalen Standort fällt die Entfernungsansicht auf Namenssortierung
zurück. Das ist keine Live-Rangliste oder Entfernungsgarantie.

## 2. Vorhandenen Wegpunkt ausdrücklich bearbeiten

Ziel auswählen → **Ziel bearbeiten**.

Die bestehende Koordinatenmaske wird mit dem gewählten Namen, der Dimension und
X/Y/Z vorbelegt. Die bisherige ID und die bisherigen Daten stehen zusätzlich in
einer gekürzten Zusammenfassung. Erlaubt sind dieselben absoluten Ganzzahlen in
**±30.000.000**, dieselben Namen (1–32 Zeichen) und Dimension-IDs wie beim Anlegen.
Keine relativen `~`-/`^`-Koordinaten, keine Welt-/Blockvalidierung oder Skalierung.

1. Felder bearbeiten.
2. **Prüfen**: unveränderliche Ersatzvorschau erfassen; der Punkt bleibt vorerst
   unverändert. Der bisherige Fall-insensitive Namensschutz pro Dimension gilt
   auch beim Ändern der Dimension. Der eigene Name darf selbstverständlich
   erhalten bleiben.
3. **Bestätigen**: genau diesen geprüften Stand einmal übernehmen.

**ID, Listenplatz und Auswahl bleiben erhalten.** Ist der Punkt das aktuelle Ziel,
nutzt World Info danach seine neuen Daten; ein Wechsel der Punktdimension kann
daher wie bisher den Hinweis „Andere Dimension“ statt einer Route ergeben.
Die Listenlänge und der nächste ID-Zähler werden nicht geändert. Bearbeitung
funktioniert auch bei einer vollen 64-Punkte-Liste. Eine bestätigte identische
Eingabe verbraucht die Vorschau ebenfalls einmalig.

Änderungen an Eingabefeldern oder Resize verwerfen die ausstehende Bestätigung.
Jede zwischenzeitliche Buchrevision – auch geändert und zurückgeändert oder eine
andere Zielwahl – macht den erfassten Editor ungültig. Das gilt ebenso für einen
Welt-/PLAY-Wechsel und für das Schließen/Wiederöffnen derselben alten Maske.
Nach einer erfolgreichen Änderung oder einem solchen Konflikt den Editor über
die aktuelle Liste neu öffnen. Keine automatische Wiederholung oder Teiländerung.
Die bisherige direkte **Umbenennen**-Funktion bleibt erhalten.

## 3. Aktuelle Dimension mit Löschvorschau aufräumen

**Wegpunkte → Transfer → Dimension leeren**.

Dies ist eine **destruktive RAM-Aktion**, nicht ein weiterer Importmodus:

1. Erfasst alle momentan vorhandenen Punkte der **aktuellen Spieler-Dimension**,
   unabhängig von Suche, Seite oder Dimensionsfilter der Elternliste.
2. Zeigt Anzahl, Dimension, Namen und Koordinaten in derselben paginierten
   Vorschau. Die Überschrift wechselt auf **DIMENSION LÖSCHEN**. Der geprüfte
   Umfang ist fest; später hinzugefügte Punkte werden nicht still mitgelöscht.
3. Erst **Löschen bestätigen** entfernt genau die erfassten IDs einmalig.

Fremde Dimensionen und ihre IDs bleiben unverändert. Die Zielwahl wird nur
aufgehoben, wenn der ausgewählte Punkt tatsächlich unter den gelöschten IDs ist.
Eine fremde Zielwahl bleibt bestehen. Frei gewordene IDs werden nie neu vergeben.
**Kein Undo**: Vorher bei Bedarf den bereits vorhandenen bewussten Nova-Export
verwenden. Es gibt keinen automatischen Export oder Papierkorb.

Bei leerer Dimension ist der Button deaktiviert. Fremde Buchbesitzer, veraltete
Revisionen, Welt-/Sitzungswechsel, Fokusverlust, Resize, Back und Entfernen der
Ansicht verwerfen die Vorschau. Import, Export oder erneute Löschprüfung ersetzen
jeweils die alte ausstehende Aufgabe, ohne sie auszuführen. Alte Bestätigungs-
Callbacks dürfen danach nichts löschen. Die bestehende Transfervorschau bindet
nun auch Import/Export ausdrücklich an die erfasste Welt derselben PLAY-Sitzung.

## Verifikation

**Gemeinsam SUCCESS:** [50832189268](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50832189268),
Implementierung/Tests `519eea0`. Alle **9 ausgewählten Jobs** bestanden; kein
Fixture-Folgelauf nötig. Die unbetroffene Distribution wurde übersprungen und
wird nicht als neuer Pass gezählt.

| Prüfung | 26.2 | 26.3 |
| --- | --- | --- |
| Produktionsbuild | 156882739788, SUCCESS | 156882739818, SUCCESS |
| Native Screens und Welt | 156883559994, SUCCESS | 156883559867, SUCCESS |
| Native Screens | 44 × 30 Frames | 44 × 30 Frames |
| Welt-Assertions | 902 | 902 |
| Linux-Launcher → Produktionswelt | 156883559706, SUCCESS | 156883559702, SUCCESS |
| Isolierter Offline-Neustart → Welt | derselbe Launcherjob, SUCCESS | derselbe Launcherjob, SUCCESS |

Beide Runtimejobs bestätigen `UNKNOWN_NOVA_WAYPOINT_MANAGEMENT_SCREEN_PASS` und
`UNKNOWN_NOVA_WAYPOINT_MANAGEMENT_WORLD_PASS` neben den unveränderten
Screen-/Welt-Abschlussmarkern. Die einzige betroffene ausgeführte Core-Suite:
**ViewContracts 45.583**, Job `156882237837`, SUCCESS. Alle Java-Testquellen wurden
kompiliert; die anderen neun Core-Suiten wurden hier nicht erneut ausgeführt.
Kein Profilformat- oder Modulregistrierungswechsel.

Maschinenlesbarer Nachweis mit Grenzen und Job-IDs:
[`waypoint-management.json`](../provenance/waypoint-management.json).

Lokal: **111 Quellverträge und 42 CI-Auswahl-/Workflowverträge**. Die frühere
Quellprüfung auf den direkten `book.filter`-Aufruf wurde auf `book.view` umgestellt;
dieser verwendet intern weiterhin denselben Filter vor der Sortierung.

Zusätzliche Java-Verträge erzeugen Listen jeder Größe 1–64 und prüfen Sortierung,
Unveränderlichkeit, Fremddimensionen, volle Liste, stabile IDs/Positionen/Auswahl,
Einmaligkeit einschließlich No-op, Besitzer-/Revision-/ABA-/Clear-/Threadgrenzen
und atomare dimensionsbegrenzte Entfernung. Das sind generierte Modellprüfungen,
keine einzelnen Spielszenarien.

Die Welt-Fixture bedient die vorhandenen nativen Buttons/Felder, besucht bei
Bedarf alle tatsächlichen Listenseiten und kontrolliert echte RAM-Buch-/Profil-/
Clipboard-/Spieler-Snapshots. Eigene Testpunkte und vorübergehend geänderte
Metadaten vorhandener Testpunkte werden am Ende bereinigt/wiederhergestellt;
deren stabile IDs bleiben erhalten. Ein tatsächlicher Netherwechsel prüft die
Ungültigkeit eines in der alten Welt erfassten Editors/Kontexts bei erhaltener
PLAY-Punktliste. Keine erzwungenen Modulticks und keine Ersatz-Serverbestätigungen.

Java 25/Minecraft stehen lokal nicht bereit; ausführbare Core-/Build-/Laufzeit-
prüfungen erfolgen in CI. Keine physische Tastatur-/Maus-/Fokus-/GPU-/Pixelabnahme,
kein Windows/macOS-/Account-/Signatur-/Release-Nachweis. Gesamtclient und Launcher
bleiben unvollständig. Ältere Wegpunkt-/Diagnosebelege bleiben historische Belege.
