> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Drei zusammenhängende Sitzungswerkzeuge

Diese Erweiterung nutzt die **bestehenden** Sound- und Staff-Beobachtungsmodelle.
Weiter 19 kanonische Teileinträge und 22 bekannte optionale Profilergänzungen;
**keine neuen Modul-IDs oder Profileinstellungen**. Alle drei Features wurden
als gemeinsamer Implementierungsblock gebaut und werden zusammen geprüft.

## 1. Sound-Regeln bearbeiten und priorisieren

`-` → Sound Detector → Details → Sound-Verlauf → Sound-Regeln → **Bearbeiten**.

- Exakte Sound-ID oder ein abschließendes Präfix-`*`, maximal 160 Zeichen.
  Keine Regex, kein freies Wildcardmuster und keine doppelten Muster.
- Route **HUD + Verlauf / Nur Verlauf / Nur HUD / Ignorieren** und ein frei
  eingegebener ganzzahliger Abstand **0–30000 ms**. Der Abstand gilt wie bisher
  gemeinsam für alle Treffer einer Regel, nicht pro Sound-ID/Position.
- **Priorität 1 zuerst**; direkt eingeben oder **Höher / Tiefer** verwenden.
  Die **erste passende Regel gewinnt**. Ein durch deren Abstand unterdrücktes
  Ereignis fällt nicht zur nächsten Regel durch. Ohne passende Regel bleiben
  beide Nova-Ausgabepfade aktiv, sofern die vorhandenen Kategorie-/Bereichs- und
  Wiedergabeguards das Ereignis überhaupt annehmen.
- Entwurf → **Prüfen → Bestätigen**. Vor Bestätigung ändert sich die Live-Regel
  nicht. Die stabile Regel-ID bleibt erhalten; andere Regeln werden nicht ersetzt.
  Reines Verschieben erhält alle laufenden Abstände. Änderung an Muster, Route
  oder Abstand setzt **nur den Abstand dieser Regel** zurück.
- Änderungen am Entwurf, Resize, Zurück/Esc, Fokusverlust sowie geänderte Liste,
  entfernte Regel oder verlassene Welt verwerfen die Bestätigung. Nach erfolgter
  Änderung die Liste für eine weitere Bearbeitung erneut öffnen.

**Keine Audiosteuerung:** Regeln ändern nur Nova-HUD/Verlauf. Vanilla spielt den
Sound weiter ab. Es gibt keine nachträgliche Löschung vorhandener Ereignisse,
keine Geräuschquelle-/Spieler-/Basiszuordnung und keinen neuen Listener.

## 2. Sound-Regeln ausdrücklich übertragen

Sound-Regeln → **Transfer** → **Import prüfen / Export prüfen → Bestätigen**.

Eigenes Format, **nicht Donut/Meteor/LiquidBounce-Config**. ASCII, nur LF-Zeilen,
exakte Version 1, abschließender Zeilenumbruch und maximal **8 KiB / 16 Regeln**.
Beispiel (zwischen den Feldern stehen echte Tabulatoren):

```text
unknown-nova-sound-rules	1
minecraft:block.chest.*	HISTORY	1000
minecraft:entity.cat.*	HUD	0
```

Routen auf dem Wire: `BOTH`, `HISTORY`, `HUD`, `IGNORE`. Keine IDs, Zeitstempel,
Cooldown-Zustände oder Ereigniskoordinaten. Reihenfolge bleibt erhalten.

Import hängt die **ganze geprüfte Liste am Ende** an. Vorhandene Regeln behalten
Vorrang; vorhandene oder innerhalb des Imports doppelte Muster und Platzmangel
lehnen **alles** ab. Kein Ersetzen, kein Mischen nach Ähnlichkeit. Zum bewussten
Ersetzen einer Regel den Editor verwenden oder die alte Regel selbst entfernen.

Export schreibt erst nach Bestätigung ins Clipboard; Import liest es nur beim
Prüfen. Späterer Clipboardinhalt ändert die erfasste Vorschau nicht. Änderungen
an der Regelliste, Welt-/Verbindungswechsel, Fokusverlust, Resize und Verlassen
der Ansicht verwerfen die Vorschau. Lange Muster werden nach tatsächlicher
Schriftbreite **vollständig umgebrochen**, nicht mit unsichtbarem Suffix
abgeschnitten; Vorschauzeilen sind paginiert. Bestätigen ist eine einmalige
UI-Aktion. Es wird nichts automatisch gespeichert/geladen.

## 3. Staff-Beobachtungsliste ausdrücklich übertragen

Staff Detector → Details → Beobachtungen → **Beobachtungsliste → Liste
transferieren**. Alternativ `/nova observe`, dann dieselbe Listenansicht.

Eigenes getrenntes ASCII/LF-v1-Format mit maximal **8 KiB / 32 Eingaben**:

```text
unknown-nova-watch	1
ExamplePlayer
12345678-abcd-4567-89ab-123456789abc
```

Nur ausdrücklich eingetragene Minecraft-Namen (1–16 ASCII-Buchstaben/Ziffern/`_`)
oder vollständige UUIDs mit Bindestrichen; UUIDs im Wire kanonisch kleingeschrieben.
Keine Leerzeilen, Rand-Leerzeichen, Fremdformate oder Zusatzfelder. Namen werden
bei Duplikaten ohne Beachtung der Groß-/Kleinschreibung verglichen.

- Export enthält **nur ursprüngliche Benutzereingaben**, nie automatisch gebundene
  UUIDs, aktuelle Profilnamen, Anwesenheits-/Spectatorstatus oder Profilverlauf.
- Import hängt ausschließlich neue Definitionen an, ohne das Modul einzuschalten.
  Neue Einträge sind **unbeobachtet**; importierte Texte können keine empfangenen
  Profile oder Staff-/Onlinebeweise erzeugen. Erst normales späteres Sampling des
  aktivierten Moduls betrachtet tatsächlich empfangene PlayerInfo-Daten.
- Duplikate, bereits bekannte Identitäts-Aliase und Platzmangel lehnen den gesamten
  Import ab. Neue Namens-/UUID-Bindungen können auch zwischen Vorschau und Klick
  bekannt werden: vor dem Anhängen wird **die ganze Liste erneut geprüft**, damit
  keine teilweise Übernahme entsteht. Noch unbekannte Namens-/UUID-Aliase lassen
  sich nicht erraten; vorhandenes Sampling führt sie nach tatsächlicher Auflösung
  wie bisher zusammen.
- Dieselben eingefrorenen Vorschau-/Bestätigungs-/Abbruchregeln wie beim
  Soundtransfer. Normales Sampling ohne Definitionsänderung verwirft einen
  Export nicht; er enthält ohnehin nur Eingaben, keine Beobachtungen.

**Keine Staff-/Vanish-Erkennung:** Abwesenheit bedeutet nur, dass kein passendes
Profil im empfangenen Bestand lag. Keine Netzwerk-/UUID-Abfrage, keine Rang-
Heuristik, keine Chatbefehle und keine persistente serverbezogene Personaldatei.
**Namen/UUIDs sind auf diesen Screens und in ausdrücklich kopierten Texten sichtbar.**
HUD Privacy ist dafür kein Vertraulichkeitsschutz.

## Lebensdauer, Kompatibilität und Nachweise

Regeln und Beobachtungsdefinitionen bleiben beim manuellen Modul-Aus im RAM;
Beobachtungen/Abstände werden nach den bestehenden Regeln verworfen. Welt-/
Dimensionswechsel, Disconnect und Clientende leeren die Sitzungslisten.
Clipboardkopien liegen außerhalb dieser RAM-Lebensdauer: wer sie ausdrücklich
kopiert, muss sie selbst verwalten/löschen. Kein automatisches File-IO und keine
Profiländerung; bestehende Profile brauchen **für diesen Block kein Upgrade**.

**Gemeinsam verifiziert:** [CI 50461700741](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50461700741),
alle 8 ausgewählten Jobs grün, beide Builds, je **38 native Screens × 30 Frames /
785 Welt-Assertions** für 26.2 und 26.3 sowie beide Linux-Launcher→Welt- und
netzwerkisolierten Offline-Neustartpfade. Lokal 95 Quell-/42 CI-Auswahltests.
Reine generierte Core-Verträge in separat verlinkten Läufen: 222595 Sound,
368104 Environment und 316 Profile. Unveränderte Suiten im letzten Fixturelauf
und unbetroffene Distribution nicht erneut gestartet. Die Nachweise trennen
reale Wiedergabe-/PlayerInfo-/UI-Ereignisse von synthetischen Grenzwertfällen;
keine physische OS-/Hardware-/Kontoabnahme.

Prüfstatus und genaue CI-Nachweise: [session-tools.json](../provenance/session-tools.json).
Lokale Quelltests sind keine Spielwelt-/Hardwarebeweise. Das Gesamtprodukt und der
Launcher sind weiter unvollständig; keine Windows-/macOS-/Konto-/Signing-/Release-
oder pauschale Anti-Cheat-Freigabe.
