> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Drei Ergänzungen der vorhandenen Sound-Regeln

Eigener Nova-Code in derselben **16-Regeln-RAM-Liste** und derselben Sound-Regel-
Ansicht. Weiter **19 Module**, keine neuen Profileinstellungen, unveränderter
Nova-Profilheader und weiterhin **31 bekannte additive Felder**. Keine neue
Soundquelle, kein weiterer Listener, kein Renderer oder Netzwerk-/Dateibackend.

## 1. Eine Sound-ID ohne Wiedergabe prüfen

`-` → **Sound Detector** → vorhandener Verlauf → **Sound-Regeln**.
Eine **exakte Sound-ID** in das bestehende Feld **Sound-Regelmuster** eintragen,
beispielsweise `minecraft:block.chest.open`, dann **Sound prüfen** drücken.

Angezeigt werden die erste passende Regel mit ihrer aktuellen Priorität und
stabilen ID, ihre konfigurierte Route und ihr konfigurierter Regelabstand. Ohne
passende Regel gilt wie bisher **HUD + Verlauf**. Dies ist auch ohne Welt oder
aktiviertes Sound-Modul möglich; es wird dadurch weder eine Regel angelegt noch
ein Modul aktiviert. Maximal 160 Zeichen; Wildcards sind bei diesem **Test einer
konkreten ID** nicht zulässig. Das Anlegen von Regeln erlaubt weiterhin dieselben
exakten IDs oder genau ein abschließendes Präfix-`*`.

**Wichtig: Definitionsprüfung, kein Live-Zustand.**

- Kein Sound wird abgespielt, angefordert, blockiert oder verändert.
- Kein Verlauf/HUD-Eintrag, kein Cooldownverbrauch und kein Zurücksetzen eines
  Abstands. Die Prüfung liest oder aktualisiert nicht einmal die monotone Uhr.
- Dieselbe Ersttreffersuche wie beim Live-Routing, kein zweiter Matcher. Nur das
  Live-Routing konsultiert oder verändert die bestehenden Cooldowns.
- Eine konfigurierte Route `Nur HUD` bleibt im Tester `Nur HUD`, auch wenn ein
  aktueller Live-Cooldown den nächsten echten Treffer unterdrücken würde. Das
  Ergebnis behauptet deshalb **nicht**, dass ein Ereignis gerade angenommen wird.
- Die vorgeschalteten vorhandenen Bereichs-/Kategorie-/Listener-/Weltfilter
  bleiben maßgeblich. Keine Prüfung, ob eine eingegebene ID im Spiel existiert,
  gerade hörbar ist oder von einem bestimmten Spieler/Objekt stammt.

Das Ergebnis ist ein unveränderlicher Definitionssnapshot. Feldänderung, Resize,
Back/Entfernen der Ansicht, Regelrevision oder Weltwechsel löschen die Anzeige.
Normale Audiowiedergabe/Cooldownfortschritt ändert keine Regeldefinition und
macht diesen Snapshot daher nicht automatisch ungültig.

## 2. Vollständig überdeckte Regeln erkennen

Die bestehende Liste zeigt die Anzahl vollständig überdeckter Regeln und markiert
betroffene Zeilen mit **`[überdeckt #ID]`**. Die genannte ID ist die erste frühere
Regel, deren **einzelnes Muster** das gesamte spätere Muster abdeckt.

Beispiel:

```text
1. minecraft:block.chest.*      Nur HUD
2. minecraft:block.chest.open   Nur Verlauf    [überdeckt durch Regel 1]
```

Regel 2 kann in dieser Reihenfolge keinen Live-Treffer übernehmen: Regel 1 gewinnt
bereits. Das gilt auch, wenn Regel 1 `Ignorieren` wählt oder ihr Cooldown noch
läuft – ein unterdrückter Ersttreffer fällt weiterhin **nicht** auf spätere Regeln
zurück. Route und Abstände werden durch die Diagnose nicht umgeschrieben.

Ein früheres exaktes Muster deckt nicht ein späteres Präfix ab. Teilüberschneidung,
Zusammenfassungen mehrerer früherer Muster und tatsächliche Soundhäufigkeiten
werden nicht als vollständige Überdeckung ausgegeben. Keine automatische
Umordnung, Entfernung oder „Reparatur“. Mit dem vorhandenen Editor lässt sich
bei Bedarf bewusst die Priorität ändern.

Begrenzt auf dieselben 16 Regeln, höchstens **120 Musterpaare** pro vollständiger
Analyse. Unveränderliches Ergebnis; kein Audio-/Welt-/Registryzugriff, keine Uhr
und kein Cooldownzugriff. Die Liste baut die Hinweise und Zeilen-Callbacks anhand der **Revision** neu auf,
auch wenn eine zwischenzeitlich geänderte Regel wieder dieselben Werte hat.
Veraltete Aufträge bleiben abgelehnt; ein frischer Zeilenklick kann danach aber
wieder eine neue gültige Vorschau erfassen. Lange Zeilen werden wie bisher gekürzt; eine Markierung ist keine
vollständige Detailansicht aller Musterzeichen.

## 3. Regel erst nach separater Bestätigung entfernen

Der bisherige Zeilenbutton **Entfernen** löscht nicht mehr sofort.

1. **Entfernen** erfasst die genaue Regel mit stabiler ID und Listenrevision.
2. Das vollständige Muster wird in das vorhandene horizontal verschiebbare
   Eingabefeld übernommen. Dort können auch lange Muster vollständig inspiziert
   werden; jede tatsächliche Textänderung verwirft die Löschfreigabe. Kopf/Zeile
   markieren die ID und die anstehende Entfernung. Route und Abstand werden
   ebenfalls angezeigt; gekürzte Zeilen allein sind nicht die Musterquelle.
3. Erst **Entfernen bestätigen** entfernt genau diese erfasste Regel einmalig.

Andere IDs, Reihenfolge und laufende Cooldowns bleiben unverändert. Nur der
Cooldown der tatsächlich entfernten Regel wird wie bisher verworfen. Frei
gewordene IDs werden nicht wiederverwendet. Danach kann eine zuvor überdeckte
Regel bei echten Ereignissen wirksam werden; entsprechende Hinweise verschwinden.

**Kein Undo oder automatisches Backup.** Bei Bedarf vorher den vorhandenen
bewussten Definitionsexport über **Transfer** verwenden. Keine automatische
Clipboardausgabe oder Änderung von Profilen/Audiooptionen.

Regeländerung – einschließlich geändert und zurückgeändert –, Entfernen der
Regel, Weltwechsel, Fokusverlust, Resize, Back und Entfernen der Ansicht verwerfen
die ausstehende Löschung. Auch der Bestätigungs-Callback prüft das vor der Aktion,
nicht nur der nächste UI-Tick. Feldänderung und **Sound prüfen** verwerfen ebenfalls
die Löschfreigabe. Eine Prüfung verändert keine andere Regel und kein eventuelles
späteres Ersatzobjekt mit einer anderen ID. Im Core ist die Löschvorschau zusätzlich
an ihren konkreten Regellistenbesitzer und dessen Clientthread gebunden.

## Verifikation

**Gemeinsam SUCCESS:** [50997052745](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50997052745),
Implementierung `f8d3747` mit UI-Korrektur `7d53a9e`. **8 ausgewählte Jobs**
bestanden. Unveränderte Core-Suite und unbetroffene Distribution im korrigierten
Lauf übersprungen, nicht als neue Passes gezählt.

| Prüfung | 26.2 | 26.3 |
| --- | --- | --- |
| Produktionsbuild | 157441118823, SUCCESS | 157441118963, SUCCESS |
| Native Screens und Welt | 157441740280, SUCCESS | 157441740004, SUCCESS |
| Native Screens | 44 × 30 Frames | 44 × 30 Frames |
| Welt-Assertions | 934 | 934 |
| Linux-Launcher → Produktionswelt | 157441739871, SUCCESS | 157441739896, SUCCESS |
| Isolierter Offline-Neustart → Welt | derselbe Launcherjob, SUCCESS | derselbe Launcherjob, SUCCESS |

Beide Runtimejobs bestätigen `UNKNOWN_NOVA_SOUND_DIAGNOSTICS_SCREEN_PASS` und
`UNKNOWN_NOVA_SOUND_DIAGNOSTICS_WORLD_PASS` sowie die nativen/Welt-Abschlussmarker.

**Core-Nachweis im Erstlauf:** Job `157436768902` in
[50995685697](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50995685697):
**228.232 SoundContracts**, SUCCESS. Nur diese betroffene Suite wurde ausgewählt;
alle Java-Testquellen wurden kompiliert, die anderen neun Suiten hier nicht
wieder ausgeführt. Kein Profilformat-/Registrierungswechsel.

**Erstlauf insgesamt FAILURE:** beide Builds, Core und native Screen-Smokes
bestanden; alle vier Welt-/Launcher-Verbraucher scheiterten an der Assertion
`confirmed sound deletion consumes once and preserves later stable rule ID`
(Runtime 578 Checks, Launcher 550 Checks an der Fehlerstelle). Nach der getesteten
Änderung-und-zurück-Änderung lehnten die alten Zeilen-Callbacks ihre veraltete
Revision korrekt ab. Die Ansicht verglich jedoch nur identische Regelwerte und
baute deshalb keine frischen Callbacks für die neue Vorschau auf.

Die Korrektur ist **Produktcode**, nicht bloß eine Fixtureanpassung: Tick und
Render aktualisieren die Liste jetzt anhand ihrer Revision. Eine zusätzliche
Weltassertion verlangt, dass nach ABA wieder eine neue gültige Löschfreigabe
vorbereitet werden kann. Alte Freigaben bleiben ungültig; keine Sicherheits-
prüfung, Match-/Cooldownlogik oder Kapazitätsgrenze wurde gelockert. Die getrennten
Fehler-/Erfolgsbelege verhindern, dass der Erstlauf als gemeinsamer Erfolg zählt.

Maschinenlesbarer Nachweis:
[`sound-diagnostics.json`](../provenance/sound-diagnostics.json).

Lokal **115 Quellverträge**, **42 CI-Auswahl-/Workflowverträge**, `git diff --check`.
Die bestehende Quellprüfung auf unmittelbares `remove(id)` in der UI wurde auf
den bestätigten `remove(captured)`-Pfad aktualisiert; direkte unbestätigte UI-
Entfernung ist nun ausdrücklich verboten.

Zusätzliche Java-Verträge: Fake-Uhr mit Zugriffszähler, wiederholte Diagnose ohne
Zeit-/Emissions-/Revisionsänderung, Definition trotz laufendem Cooldown, Präfix-
Überdeckung über alle vier Routen, keine falsche Vollüberdeckung durch exakte
Regel, unveränderliche Ergebnisse, Löschung an jeder Stelle jeder Listengröße
1–16, Besitzer-/Revision-/ABA-/Clear-/Threadgrenzen, keine ID-Wiederverwendung
und Erhalt fremder Cooldowns. Generierte Modellprüfungen, keine einzelnen
Spielszenarien.

Die Welt-Fixture bedient native Buttons/Felder, prüft 320×240-Widgetgrenzen,
Feld-/Resize-/ABA-/Entfernen-/Einmaligkeitsgrenzen und empfängt echte vom
Testserver abgespielte Chest-Sounds. Ein unabhängiger Vanilla-Playback-Listener
muss auch unterdrückte Nova-Wiederholungen hören. Die erste echte Wiedergabe
nach wiederholter Diagnose muss weiterhin angenommen werden; nach bestätigter
Präfixentfernung muss die zuvor überdeckte Verlaufregel wirksam werden. Ein
wirklicher Dimensionswechsel prüft zusätzlich die Ungültigkeit einer vorher
erfassten Löschvorschau nach dem bestehenden Regelreset.

Kein direkter Aufruf des Nova-Soundlisteners als Ersatz für Wiedergabe und keine
erzwungenen Modulticks. Java25/Minecraft sind lokal nicht installiert; ausführbare
Core-/Build-/Mod-Laufzeitprüfungen laufen in CI. Keine physische Audio-/Eingabe-/
Fokus-/GPU-/Pixelabnahme, kein Windows/macOS-/Account-/Signatur-/Releasebeleg.
Gesamtclient und Launcher bleiben unvollständig; ältere Belege sind historisch.
