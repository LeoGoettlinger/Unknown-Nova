> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Drei Werkzeuge der vorhandenen Beobachtungsliste

Eigener Nova-Code in `ObservationRules.Watch`, `ObservationScreen` und der
bereits gemeinsamen `ValueReviewScreen`. Weiter **19 kanonische Module /
32 explizite RAM-Einträge /64 Profilereignisse /31 bekannte additive Profilfelder**.
Keine neuen Modul-IDs, Settings, Profilkeys, Dateien, Netzwerk-/Identitätsabfragen,
Renderer oder Mixins. Kein weiterer Donor-Code oder Asset übernommen.

## 1. Eingaben suchen und Profilzustände getrennt ansehen

`-` → **Staff Detector** → **Beobachtungen** → **Beobachtungsliste**.
Alternativ die vorhandene Beobachtungsansicht über `/nova observe` öffnen.

Unter dem bisherigen Hinzufügen-Feld steht **Beobachtungsliste suchen**. Die Suche
prüft explizite Eingabe, momentan gespeicherten Namen und bereits gebundene UUID.
Groß-/Kleinschreibung wird ignoriert, mehrere durch Leerraum getrennte Suchwörter
müssen alle passen. Maximal64 Zeichen, keine Steuerzeichen; keine Profildateien,
Konten, Weltpositionen oder unbeteiligten Spielerlisten werden indiziert.

Der Button wechselt **Profile: alle → Empfangen → Nicht empfangen → Ungeprüft**:

- **Empfangen:** bereits gesampelt und im zuletzt erhaltenen PlayerInfo-Bestand
  vorhanden, einschließlich als Spectator gemeldeter Profile.
- **Nicht empfangen:** bereits gesampelt, aber im zuletzt empfangenen Bestand
  nicht enthalten. **Kein Beweis für offline, vanished, Staff oder Abwesenheit.**
- **Ungeprüft:** seit Hinzufügen oder dem letzten Sample-Reset noch nicht
  gesampelt. Das ist ausdrücklich nicht derselbe Zustand wie Nicht empfangen.
- **Alle:** auch noch ungeprüfte Einträge zeigen.

Suche und Filter gelten gemeinsam, erhalten die ursprüngliche Definitions-
reihenfolge und werden beim Rückweg aus der Prüfung beibehalten. Pagination wird
nach Änderungen geklammert. Bei320×240 ist eine vollständige Watch-Zeile sichtbar;
Hinzufügen, Suche, Filter, Transfer, Verlauf und Navigation überlappen nicht.
Die bisherige Block-Fundsuche mit sieben Kindfiltern bleibt davon getrennt.

Ansichten aktivieren weder Staff Detector noch Blockscanner. Es wird nur der
vorhandene, in seinem bisherigen Intervall empfangene Bestand gelesen. Auch bei
abgeschaltetem Modul kann die RAM-Definitionsliste vorhanden sein; gespeicherte
Bindungsnamen/UUIDs nach Sample-Reset sind keine aktuellen Präsenzbehauptungen.

## 2. Genau einen erfassten Eintrag bestätigt entfernen

In einer Watch-Zeile **Entfernen** wählen. Die separate Prüfung zeigt die
**ursprüngliche Eingabe**, gespeicherten Namen, gegebenenfalls gebundene UUID und
Anzahl der zugehörigen gespeicherten Ereignisse. Erst **Eintrag entfernen** löscht.
Alle Texte werden in der gemeinsamen Prüfung vollständig umgebrochen/paginiert.

Entfernt werden genau diese Definition und ihre anhand der gebundenen UUID
zugeordneten Profilereignisse. **Andere Definitionen und deren Verlauf bleiben
in unveränderter Reihenfolge erhalten.** Ein ungeklärter Name ohne gebundene UUID
hat keine ihm sicher zuordenbaren Ereignisse; keine heuristische Namenslöschung.
Auch alte Ereignisnamen derselben gebundenen UUID werden zugeordnet.

Das korrigiert auch die frühere unmittelbare Core-Entfernung, die den gesamten
Profilverlauf löschte: Sie verwendet jetzt denselben gezielten Modellpfad. Ein
fehlender Eingabestring ist ein echter No-op und leert keinen fremden Verlauf.
Die UI ruft diese unmittelbare String-Entfernung nicht mehr direkt auf.

Die Vorschau ist unveränderlich, an Modellbesitzer, Clientthread und drei
beobachtete Revisionen gebunden: Definitionen, Samples und Verlauf. Änderungen
anderer Watch-Einträge verwerfen sie konservativ ebenfalls. Tatsächliche
Presence-/Spectator-/Namensänderungen, Definition-Ändern-und-zurück-Ändern oder
Verlaufsänderungen machen alte Freigaben ungültig. Identisches periodisches
Sampling ohne beobachtete Änderung verwirft die Prüfung dagegen nicht.

Die UI erfasst zusätzlich konkrete Zeilen-/Ansichtsgeneration, Welt und PLAY-
Verbindung. Alte Buttons nach Filterwechsel, Resize, Entfernen oder Rückkehr
können keine neue Definition unter derselben Listenposition erwischen.
Die separate Prüfung verwirft bei Fokusverlust, Welt-/Verbindungswechsel,
Resize, Back oder Entfernen. Nach Stornierung muss ausdrücklich neu geprüft
werden; kein Undo oder automatisches Backup.

## 3. Profilverlauf separat bestätigt leeren

Der vorhandene Button **Verlauf leeren** öffnet jetzt eine Prüfung des
**Profilereignisverlaufs**, unabhängig davon, welcher der drei Beobachtungs-Tabs
gerade offen ist. Kein Leeren von Block-Funden, Sounds oder Timerereignissen.
Bei leerem Verlauf ist die Aktion inaktiv.

Die Prüfung enthält sämtliche erfassten Ereignisse mit Namen, UUID und genauem
empfangen/nicht-mehr-empfangen/Spectator-Zustand. Erst **Profilverlauf leeren**
löscht sie aus dem RAM. Definitionen, momentane Samples, Scannerzustand und
Modulaktivierung bleiben unverändert. Neue Ereignisse einschließlich Überlauf
an der bisherigen64er-Grenze machen die Freigabe ungültig. Eine ausdrückliche
anderweitige Leerung invalidiert ebenfalls. Eine neue Definition ohne Ereignis
ändert hingegen den erfassten Verlauf nicht und darf daneben bestehen bleiben.

Die unabhängige Verlaufrevision verändert weder Definitionsexport noch die
bisherigen Importregeln. Definierte Namen/UUIDs bleiben die einzigen Exportdaten;
kein automatischer Export von aufgelösten Identitäten, Präsenz oder Ereignissen.
Die bestehende Semantik bleibt: Modul-Deaktivierung entfernt Samples/Verlauf,
behält die explizite RAM-Liste; tatsächlicher Weltwechsel einschließlich
Disconnect leert die ganze Watch-Liste und den Verlauf und deaktiviert den Sampler.

## Verifikation

Implementierung: `8e5fca4b8f0d44a283df7f21a362609ec6f69c8d`.
Gemeinsamer CI-Lauf [**51405739601 · SUCCESS**](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51405739601):
alle **neun ausgewählten Jobs** bestanden, beide26.2-/26.3-Builds und JAR-Grenzen,
je **44 native Screens ×30 Frames /971 Weltassertions**, beide echten
Linux-Launcher-Produktionsweltpfade samt isolierten Offline-Neustarts erfolgreich.

| Nachweis | 26.2 / Job | 26.3 / Job |
|---|---:|---:|
| Build und unabhängige JAR-Grenze | 158837524534 | 158837524407 |
| Native UI und integrierte Welt | 158838203722 | 158838203728 |
| Launcher: Produktionswelt und Offline-Neustart | 158838203696 | 158838203812 |

Corejob **158836832459**: **374.626 EnvironmentContracts /673 ProfileContracts**
bestanden. Diese zwei betroffenen ausführbaren Suiten wurden ausgewählt und alle
Testquellen kompiliert; andere acht Suiten nicht erneut ausgeführt.
Impact **158836547529**, Quelltests **158836737116** bestanden. Unbetroffene
Distribution **158838206401** übersprungen, nicht neu gezählt. Langsame26.2-
Launcher-Voraussetzungsinstallation anschließend erfolgreich beendet; kein
Rerun, keine Sicherheitsprüfung oder Fixture gelockert.
Maschinenlesbare Details: [watch-management.json](../provenance/watch-management.json).
Lokal bestanden **127 Quellverträge**, **42 CI-Auswahl-/Workflowtests**,
**6 Launcher-Release-Quelltests** und `git diff --check`. Java25/Minecraft sind
lokal nicht installiert; ausführbare Nachweise kommen aus CI.

Neue Core-Verträge prüfen jede Entfernungsposition aller Listengrößen1–32,
256 generierte Kombinationen aus ungeprüft/nicht-empfangen/empfangen/Spectator,
Mehrwort-/UUID-Suche, unveränderliche Ergebnisse, fremde Besitzer/Threadgrenzen,
Revision-ABA, stabile identische Samples, Einmaligkeit und Erhalt fremder Events.
127 Quelltests sind keine127 Spielszenarien. Die zwei älteren Quellverträge auf
unmittelbare String-Entfernung wurden auf erfasste `prepareRemoval`-/Review-
Navigation aktualisiert; eine neue Prüfung verbietet unmittelbare UI-Löschung.

Neue native Fixtures prüfen Such-/Zustandskomposition,320×240-Nichtüberlappung,
No-world-Einstiegssperre sowie gemeinsame Resize-/Einmaligkeits-/Verlaufstrans-
aktionen anhand ausdrücklich synthetischer Profile. Die Welt-Fixture verwendet
tatsächlich empfangenes lokales PlayerInfo und echte Server-Game-Mode-Änderungen,
prüft stale Removal/History-Bestätigungen, eine Definition-ABA vor Tick,
Fremdverlaufserhalt beim Entfernen eines nicht empfangenen Eintrags, unveränderte
Profilbytes/Zwischenablage/Modulzustände und tatsächliche Dimensionsinvalidierung.
Ein bestätigtes Entfernen mit mehreren verschiedenen empfangenen Identitäten
ist nur in synthetischen Core-/nativen Fixtures geprüft, nicht mit mehreren
realen Spielern.

Die neuen Marker `UNKNOWN_NOVA_WATCH_MANAGEMENT_SCREEN_PASS` und
`UNKNOWN_NOVA_WATCH_MANAGEMENT_WORLD_PASS` sowie die vollständigen Foundation-/
World-Erfolgsmarker sind in beiden Runtimejob-Annotationen direkt bestätigt.
Zusätzliche Watch-Unteransichten wurden synchron in der bisherigen44-Screen-
Fixture geprüft und werden nicht als weitere30-Frame-Screens gezählt.

Keine neuen Netzwerkabfragen und keine erzwungenen Registry-Ticks als Ersatz für
Sampling. Native Eingaben sind synthetisch; kein physischer Tastatur-/Maus-/
Fokus-/DPI-/GPU-/Pixelbeleg. Keine Rang-, Offline-, Vanish-, externe Server-,
Windows/macOS-, Account-, Signatur- oder Releaseabnahme. Gesamtclient und Launcher
bleiben unvollständig; ältere Belege sind historisch.
