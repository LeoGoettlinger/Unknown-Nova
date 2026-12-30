> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Drei Werkzeuge für die vorhandenen Modul-Tasten

Eigener Nova-Code, weiterhin **19 kanonische Module / 31 bekannte additive
Profilfelder**. Keine weiteren Modul-IDs, Profilkeys, eigenen Tasten- oder
Persistenzdateien, Mixins, Eingabehooks oder automatischen Zuweisungen. Die
vorhandenen 19 Modul-Tasten sind weiterhin standardmäßig **unbelegt**. Zuweisen
und normale Belegungspersistenz bleiben in der **Vanilla-Steuerung**.

## 1. Exakte Konfliktpartner lesen

`-` → **Modul-Tasten** → Zeile **Konflikte …**.

Die schreibgeschützte Ansicht zeigt die gewählte Nova-Modul-Taste und **alle
anderen erfassten Belegungen mit demselben Plattform-Tastentoken**. Dazu gehören
Vanilla-Funktionen, der Workspace-Minus-Key, die normale gehaltene Zoom-Taste und
andere Nova-Modul-Umschalttasten, soweit sie im aktuellen Vanilla-Bestand stehen.
Angezeigt werden übersetzter Name, Bestandsplatz/Übersetzungs-ID und Tastentoken.
Vollständige Texte werden in der gemeinsamen ValueReviewScreen umgebrochen und
paginiert, nicht nur als abgeschnittene Einzeile angeboten.

- Unbelegt zählt nicht als Konflikt mit anderen unbelegten Tasten.
- Tastentyp gehört zum Token: gleicher Anzeigetext oder Zahlenwert bei anderer
  Tastatur-/Mausart bedeutet keinen exakten Konflikt.
- Die eigene Belegung erscheint nicht als Konfliktpartner. Reihenfolge ist die
  des erfassten Vanilla-Bestands; keine Namen-/Prioritätsheuristik.
- Es handelt sich um eine **erfasste Metadatenliste**, nicht um eine Liveansicht
  oder Aussage, welche Vanilla-Kontexte gemeinsam verwendbar sind. Erneutes
  Öffnen liest den aktuellen Stand.
- Die bestehende Aktivierungssperre prüft weiterhin echte Key-Gleichheit gegen
  **jede** andere Vanilla-Belegung. Konfliktdiagnose lockert diese Sperre nicht.
- Kein Zuweisen, Aktivieren, Lösen, Speichern, Clipboard oder automatisches
  Beheben durch Lesen dieser Ansicht.

## 2. Tastenliste suchen und filtern

Das Feld **Modul-Tasten suchen** durchsucht ausschließlich Modul-ID, Modultitel,
Tastenanzeige und Plattformtoken. Groß-/Kleinschreibung und diakritische Zeichen
werden normalisiert, `ß` zu `ss`; mehrere Suchwörter müssen alle passen.
Maximal128 Zeichen, keine Steuerzeichen. Keine Profilinhalte, Weltinformationen,
Konten oder sonstigen persönlichen Daten werden indiziert.

Der Filterbutton wechselt durch **Alle → Konflikte → Belegt → Unbelegt → Alle**.
Suche und Filter gelten gemeinsam und behalten die Bestandsreihenfolge bei.
Pagination, Trefferanzahl und Seitenklammer werden bei Änderungen neu berechnet;
bei 320×240 passen zwei Zeilen einschließlich ihrer beiden Aktionen. Search und
Filter bleiben beim Rückweg aus Diagnose, Prüfung oder Vanilla-Steuerung erhalten.
Es wird keine neue Einstellung in ein Profil aufgenommen.

Zeilenaktionen erfassen Snapshotrevision, Ansichts-/Zeilengeneration, Welt und
Verbindung. Ein alter Callback nach Filter-/Seitenwechsel, Resize, Entfernen oder
beobachteter Belegungsänderung darf keine neue Aktion auf einem anderen Treffer
auslösen. Ein gleicher Werte-Endzustand nach **beobachteter** Änderung erhält eine
andere Revision; die Ansicht baut frische gültige Zeilenaktionen auf.

## 3. Genau eine Nova-Modul-Taste bestätigt lösen

Bei einer belegten Zeile **Lösen …** wählen. Die separate Prüfung zeigt genau
Modul und bisherige Taste → **Unbelegt**. Erst **Belegung lösen** wendet dies an.

- Nur diese Modul-Umschalttaste wird auf `InputConstants.UNKNOWN` gesetzt. Keine
  konkurrierende oder Vanilla-Funktion wird umbelegt und kein Default zugewiesen.
- Der bisherige Modulstatus bleibt erhalten: ein eingeschaltetes Modul wird durch
  Lösen seiner Taste **nicht ausgeschaltet**. Einstellungen, Timer, Favoriten,
  Sessionlisten und Nova-Profilbytes bleiben unverändert.
- Der Down-Status der gelösten Taste wird freigegeben, die Vanilla-Mappingtabelle
  neu aufgebaut. Nova-Modul-Tasteneingabeschlangen und ToggleGate-Freigaben werden
  verworfen, damit eine gerade konfliktfrei gewordene gehaltene oder eingereihte
  Peer-Taste nicht nachträglich aktiviert wird. Sie braucht wieder eine frische
  zulässige Betätigung nach Freigabe, wie bisher.
- Der Core-Auftrag ist unveränderlich, thread-/besitzer-/revisionsgebunden und
  nur einmal autorisierbar. Direkt vor Anwendung wird der Plattformbestand erneut
  gelesen. Auch eine Änderung anderer erfasster Belegungen verwirft konservativ
  die alte Prüfung.
- Bestehende gemeinsame UI-Grenzen: aktives Fenster, genaues Level und Verbindung,
  gleiche Modulrevision sowie Back/Entfernen/Resize. Eine verworfene Prüfung wird
  nicht von selbst wieder gültig; ausdrücklich neu öffnen.
- **Nur die bestätigte Aktion ruft `options.save()` auf.** Das ist Vanillas
  Speicherung der aktuellen Optionen insgesamt, keine isolierte Nova-Datei-
  Transaktion. Auch andere bereits im RAM geänderte Vanilla-Optionen können damit
  gespeichert werden, wie in Vanilla-Steuerung. Kein eigener Dateischreiber,
  automatisches Backup, Undo oder garantierter OS-Durability-/Fehlerdialog.

Wichtige Revisionsgrenze: Vanilla bietet hier keine von Nova kontrollierte
Schreibrevision jeder fremden Belegung. Nova erkennt **beobachtete** Änderungen
und prüft den aktuellen vollen Metadatenbestand. Ein externes Umbelegen-und-zurück
vollständig zwischen zwei Beobachtungen ist nicht nachweisbar. Es gibt keinen
neuen Hook, Pollingthread oder Anspruch auf vollständige fremde Ereignishistorie.
Die aktuelle exakte Tastenzuweisung muss bei Anwendung dennoch dem Capture
entsprechen. Die Metadatenstruktur ist auf4096 Belegungen begrenzt; keine Abnahme
für beliebige große Drittanbieter-Modpacks.

## Verifikation

Implementierung: `50018016993a160cbf6ba1987a7e3571a22220b8`.
Gemeinsamer CI-Lauf [**51366629172 · SUCCESS**](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51366629172):
alle **neun ausgewählten Jobs** bestanden, beide26.2-/26.3-Builds/JAR-Grenzen,
je **44 native Screens ×30 Frames /959 Weltassertions**, beide echten
Linux-Launcher-Produktionsweltpfade und isolierte Offline-Neustarts erfolgreich.

| Nachweis | 26.2 / Job | 26.3 / Job |
|---|---:|---:|
| Build und unabhängige JAR-Grenze | 158701379707 | 158701379723 |
| Native UI und integrierte Welt | 158702146165 | 158702146023 |
| Launcher: Produktionswelt und Offline-Neustart | 158702145927 | 158702145880 |

**Alle zehn Core-Suiten** im Job **158700650632** bestanden: Core71.762,
Timer794, Combined3.405, Visual31, Inventory22.556, View45.583,
Milestone33.211, Profile673, Sound228.232, Environment369.134.
Generierte Modellprüfungen zählen nicht als einzelne Spielszenarien.
Impact **158700404454** und Quelltests **158700517189** bestanden.
Unbetroffene Distribution **158702150237** übersprungen, nicht neu gezählt.
Maschinenlesbare Details: [binding-tools.json](../provenance/binding-tools.json).
Lokal bestanden **123 Quellverträge**, **42 CI-Auswahl-/Workflowtests**,
**6 Launcher-Release-Quelltests** und `git diff --check`. Java25/Minecraft sind
lokal nicht installiert; ausführbare Nachweise kommen aus CI.

Neue Core-Verträge decken4096 generierte Kombinationen aus Typ, Taste und
Belegungsstatus, alle vier Filter, Normalisierung/Mehrwortsuche, Selbst-/Unbelegt-
Ausnahmen, unveränderliche Snapshots, Besitzer-/Thread-/Revision-/beobachtete-ABA-
und Einmaligkeitsgrenzen, atomare Metadatenvalidierung und4096er-Kapazität ab.
Native Fixtures bedienen echte Suchfelder/Buttons, prüfen schreibgeschützte
Diagnose und Resize-Stornierung, bestätigen eine Einzelauflösung und prüfen
Peers, Profilbytes und Modulstatus. Welt-Fixtures prüfen zusätzlich Vanilla-
Optionsdatei, beobachtete Rebind-ABA, Nicht-Wiedergabe von Peer-Eingaben und eine
wirkliche Nether-/Overworld-Rundreise mit vorbereiteter nativer Bestätigung.
In beiden Runtimejob-Annotationen sind der neue native Marker
`UNKNOWN_NOVA_BINDING_TOOLS_SCREEN_PASS` und die vollständigen Foundation-/World-
Erfolgsmarker bestätigt. Die frühen Binding-Weltmarker liegen außerhalb des
aufbewahrten24-KiB-Welt-Logtails; ihr Wortlaut wird deshalb nicht als direkt
beobachtet behauptet. Die vollständigen959er-Weltläufe schließen die unbedingt
vorangestellte neue Fixture und deren neun zusätzliche Assertions ein (vorher950).
Der vollständige `gh`-Logdownload lieferte EOF; keine vollständigen Rohlogs lokal.
Zusätzliche Tasten-Unteransichten wurden synchron in der bestehenden44-Screen-
Fixture geprüft, nicht als zusätzliche30-Frame-Screens gezählt.

Keine physische Tastatur-/Maus-/Fokus-/DPI-/GPU-/Pixelabnahme. Native Eingaben sind
synthetisch, Welten lokal/integrated und Linux-Softwaregrafik. Kein Windows/macOS-,
Account-, Signatur-, externer Server- oder Releasebeleg; der Gesamtclient und
Launcher bleiben unvollständig. Frühere Timer-/Soundbelege sind historisch und
werden für diesen Block nicht als neue Erfolge gezählt.
