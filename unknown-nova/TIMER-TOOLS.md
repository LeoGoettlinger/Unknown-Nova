> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Drei Ergänzungen der vorhandenen Countdown-Timer

Eigener Nova-Code in `CountdownTimers` und der bestehenden nativen `TimerScreen`.
Weiter **drei Timer / 19 Module / 31 bekannte additive Profilfelder**. Keine neuen
Profilfelder, Modul-IDs, Dateien, Mixins, Netzwerkbefehle oder Renderer. Die bisher
übernommenen Countdown-/Dauerteile behalten ihre Donut-MIT-Herkunftshinweise;
diese drei Erweiterungen übernehmen keine weiteren Donor-Dateien oder Assets.

## 1. Nur die Restzeit korrigieren

`-` → **Progress Timers** → **Werkzeuge**. Mit **Timer wählen** den gewünschten
Timer auswählen, dann **−60 s Restzeit** oder **+60 s Restzeit**.

- Die konfigurierte Dauer bleibt unverändert, ebenso die anderen beiden Timer.
- Restzeit wird auf **0 bis konfigurierte Dauer** begrenzt. Der Core akzeptiert
  ganzzahlige Korrekturen bis ±359.999 Sekunden; die UI bietet bewusst ±60 s.
- Ein pausierter Timer bleibt pausiert, auch bei Erhöhung aus null. Ein laufender
  Timer läuft weiter, solange seine korrigierte Restzeit positiv ist. Manuelles
  Heruntersetzen auf null pausiert ihn und zählt **nicht** als Ablaufereignis.
- Kein Einschalten des Moduls, Start oder automatisches Fortsetzen. Start aus
  null bleibt die bisherige ausdrückliche Startaktion, die die volle Dauer lädt.
- Vor der Korrektur wird die tatsächlich verstrichene Zeit beobachtet. Ist der
  Timer bereits durch Zeitablauf auf null, kann dieses echte Ablaufereignis noch
  protokolliert werden; eine anschließende positive Korrektur startet ihn nicht.

## 2. Eine Vorgabe auf die zwei anderen Timer kopieren

Unter **Werkzeuge** die Quelle wählen → **Vorgabe auf andere prüfen**.
Die Vorschau zeigt für beide erfassten Ziele alte und neue konfigurierte Dauer
und weist ausdrücklich auf das Zurücksetzen der Ziel-Restzeit hin. Erst
**Kopie bestätigen** wendet genau diese Vorschau an.

Beide Ziele müssen bereits pausiert sein. Ein laufendes Ziel wird **nicht**
automatisch angehalten; die Vorschau wird abgelehnt. Die Quelle darf laufen:
ihre Restzeit und ihr Laufstatus werden von der Kopie nicht zurückgesetzt.
Beide Ziele erhalten die konfigurierte Quelldauer und volle Restzeit; sie bleiben
pausiert. Das ist keine Kopie des momentanen Quellfortschritts.

Der Core-Auftrag ist unveränderlich, an Besitzer und Timerrevision gebunden und
auch bei identischen Vorgaben nur einmal verwendbar. Änderung-und-zurück-Änderung
verwirft alte Aufträge. Die Bestätigung beobachtet zuvor die Uhren erneut; ein
zwischenzeitlicher Ablauf verwirft ebenfalls die Vorschau. Normales Verstreichen
positiver Quellrestzeit allein ist kein Konfigurationswechsel.

Die UI bindet Bestätigungen zusätzlich an genaues Screen-/Widget-Exemplar,
Ansichtsgeneration, Welt, PLAY-Verbindung, Modulrevision und aktives Fenster.
Timerwahl, Korrektur, Seitenwechsel, Resize, Back und Entfernen der Ansicht
verwerfen ausstehende Vorschauen; Tick/Render prüfen Fokus und Kontext erneut.
Ein alter Callback darf keine später frisch erfasste Kopie bestätigen.

Wie vorhandenes explizites Setzen ändern kopierte Vorgaben die normalen drei
Timerdauerwerte, die bei einem späteren ausdrücklichen Profilspeichern ohnehin
enthalten sind. **Keine automatische Speicherung und keine neuen Profilkeys.**

## 3. Lokal beobachteten Ablaufverlauf anzeigen und bestätigt leeren

**Verlauf** zeigt neueste Einträge zuerst, mit lokalen monotonen Eintrags-IDs,
Timer-Nummer und der beim Ablauf konfigurierten Dauer. Maximal **16 Einträge im
RAM**; der älteste wird bei Überlauf entfernt. Die Ansicht ist paginiert und
bei 320×240 passen vier Zeilen auf eine Seite. Keine Namen, Positionen, Server-
identitäten, Zeitstempel, Benachrichtigungen oder Genauigkeitsbehauptungen.

Ein Eintrag entsteht genau beim ersten Beobachten eines laufenden Countdowns,
der durch die monotone Uhr null erreicht. Weitere Reads/Ticks duplizieren ihn
nicht. Reset, Daueränderung, manuelle Korrektur auf null und verstrichene Zeit bei
pausiertem Timer erzeugen keinen synthetischen Abschluss. Ein deaktiviertes Modul
pausiert weiterhin über seinen bestehenden Lifecycle, statt offline weiterzulaufen.

**Verlauf leeren** erfasst die aktuelle Verlaufrevision; erst **Leeren bestätigen**
löscht sie. Neue Ablaufereignisse oder explizites Leeren zwischen Erfassung und
Bestätigung machen die Freigabe ungültig. Timerdauer, Restzeit und Laufstatus
werden durch Leeren nicht verändert. Kein Undo oder automatisches Backup.

Bei tatsächlichem `ClientLevel`-Wechsel einschließlich Disconnect werden zuerst
alle Timer pausiert und anschließend die Historie geleert. Dauer bleibt erhalten;
kein weltübergreifender Verlauf oder automatischer Neustart. Modul-Deaktivierung
allein löscht den Verlauf nicht. Die Eintragsnummern werden beim Leeren nicht
wiederverwendet. Bei Erschöpfung des positiven `long`-ID-Raums wird kein neuer
Eintrag mehr erzeugt; dies ist keine unbegrenzte Archivfunktion.

## Verifikation und Grenzen

Implementierung: `af547feb5a446b1cf2c6ea4393a722f8bccf8180`.
Gemeinsamer CI-Lauf [**51362408896 · SUCCESS**](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51362408896):
alle **neun ausgewählten Jobs** bestanden. Beide26.2-/26.3-Builds und JAR-Grenzen,
je **44 native Screens ×30 Frames /950 Weltassertions** und beide echten
Linux-Launcher-Weltpfade samt isoliertem Offline-Neustart erfolgreich.

| Nachweis | 26.2 / Job | 26.3 / Job |
|---|---:|---:|
| Build und unabhängige JAR-Grenze | 158686670634 | 158686670319 |
| Native UI und integrierte Welt | 158687386766 | 158687386855 |
| Launcher: Produktionsclient + Offline-Neustart | 158687388140 | 158687386806 |

Corejob **158686089441**: **794 TimerContracts /33.211 MilestoneContracts /
673 ProfileContracts** bestanden. Nur diese drei betroffenen ausführbaren Suiten
wurden ausgewählt; alle Testquellen kompiliert, andere sieben Suiten nicht erneut
ausgeführt. Impact **158685856138**, Quelltests **158685967752** bestanden.
Unbetroffene Distribution **158687390687** übersprungen, nicht neu als Erfolg gezählt.
Maschinenlesbare Details: [timer-tools.json](../provenance/timer-tools.json).
Lokal bestanden **119 Quellverträge**, **42 CI-Auswahl-/Workflowtests** und
**6 Launcher-Release-Quelltests** sowie `git diff --check`.
Java25/Minecraft sind lokal nicht installiert.

Neue ausführbare Core-Verträge verwenden eine unabhängige Fake-Uhr: Grenzen,
Teilsekunden, Rückwärtsuhr, laufend/pausiert/null, Zielauswahl für alle drei Quellen,
Besitzer-/Thread-/Revisions-/ABA-/Einmaligkeitsgrenzen, unveränderliche Kopie und
Historie, 40 Ablaufzyklen mit Überlauf, keine doppelten/manuellen Ereignisse.
Native Fixtures bedienen echte Buttons einschließlich alter direkter Callbacks,
320×240-Resize und Pagination. Die Welt-Fixture korrigiert einen tatsächlich
laufenden Timer, bestätigt die Kopie, wartet auf 18 reale monotone Abläufe,
prüft 16er-Grenze und bestätigtes Leeren sowie tatsächlichen Dimensionswechsel.
Die neuen Marker `UNKNOWN_NOVA_TIMER_TOOLS_SCREEN_PASS` und
`UNKNOWN_NOVA_TIMER_TOOLS_WORLD_PASS` sowie die vollständigen Foundation-/World-
Marker sind in beiden Runtimejob-Annotationen bestätigt. Die Timer-Unterseiten
wurden zusätzlich synchron innerhalb der bestehenden44-Screen-Fixture geprüft;
sie werden nicht als drei weitere30-Frame-Screens ausgegeben.

Keine erzwungenen Registry-Ticks als Ersatz für echten Lifecycle. Synthetische
native Bedienung unter Linux-Softwaregrafik ist keine physische Eingabe-/Fokus-/
DPI-/GPU-/Pixelabnahme. Kein externer Server, keine Serverzeit-Synchronisierung,
keine Windows/macOS-/Account-/Signatur-/Releasefreigabe. Gesamtclient und Launcher
bleiben unvollständig. Historische Sound-/Wegpunktbelege gelten nicht automatisch
für diese Änderungen.
