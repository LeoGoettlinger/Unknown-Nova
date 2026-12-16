# Unknown Nova · kombinierter Modulblock

Version **0.2.0-port.2**, Minecraft **26.2** und **26.3** als getrennte Builds.

**Das eigene Nova-Framework bleibt die Basis.** Der vom Nutzer erneut auf `main` hochgeladene Donut-Quellstand ist Referenz, keine Gradle-Abhängigkeit und kein vollständig eingebundener Quellbaum. Begrenzte abgeleitete Donor-Bestandteile sind laut aktueller Nutzerpräzisierung erlaubt, nicht aber die alte Clientbasis als Unterbau. Herkunft/Lizenzen werden nicht durch Löschen anderer Kopien gegenstandslos.

## Minus-Taste, Oberfläche und kombinierte Module

**`-` öffnet das Modul-/HUD-Fenster**, solange im Spiel kein anderes Fenster offen ist; auch im Titelbildschirm vorgesehen. In der Vanilla-Steuerung unter „Verschiedenes“ änderbar. Separate GLFW-/SDL-Adapter für 26.2/26.3. Alternativ weiterhin `/nova` und `/nova timers`.

Eigene Donut-inspirierte dunkle/violette Panels und gerundete Karten, Kategorien/Metadatensuche, Session-Favoriten und gemeinsame Einstellungen. Keine fremden Fonts, Shader, Maskottchen oder Clientframeworks eingebettet. Einstellungen/Favoriten werden noch nicht auf Platte gespeichert.

| Kanonisches Modul | Implementierter Teilumfang |
| --- | --- |
| Sprint | Vorwärts-/optionale omnidirektionale Sprintsteuerung, kein KeepSprint-/Paketmodus |
| Auto Tool | Geeignetes schnelles Hotbar-Werkzeug, Haltbarkeitsgrenze, bedingtes Zurückwechseln; manuelle Auswahl hat Vorrang |
| Auto Respawn | Verzögerte einmalige Respawn-Anfrage je Todesscreen, Hardcore ausgeschlossen |
| Player ESP | Lokaler Vanilla-Player-Outline mit Reichweite/optional Unsichtbaren, keine Box-/Shader-/Farbmodi |
| Progress Timers | Drei Countdowns wie unten beschrieben |

Neue Module starten aus und werden beim Weltobjektwechsel deaktiviert. Der eine ausdrücklich freigegebene Outline-Mixin verändert lokale Renderabfragen, keine Entity-/Serverflags. Das ist **nicht der vollständige Port aller Donut-/Meteor-/LiquidBounce-Module oder Modi**. Quellen/Hashes/Grenzen: [combined-features.json](../provenance/combined-features.json); offener Rest: [module-worklist.json](../provenance/module-worklist.json). GPL-Lizenzen und Urheberhinweise werden mitgepackt.

**Frische Nachweise dieses Blocks:** [CI 49732211602](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49732211602), Quellstand `477d35064e06fd8f3856184e16ec72fab7bd5833`: **6/6 erfolgreich**. 42 Framework-, 45 Timer- und 57 kombinierte Modulregel-Prüfungen; beide Builds und strenge JAR-Prüfungen. Beide echten Minecraft-Starttests verwenden den tatsächlichen Nova-Bootstrap und prüfen fünf Registrierungen/default-off, synthetisches Minus-Keymapping-Öffnen, alle fünf Suchergebnisse und Workspace/Timer/Boolean-/Zahleneinstellungen über je 30 Extraktionsframes sowie Aktivieren/Ticken/Deaktivieren ohne Welt. Lokal zusätzlich 12 Client-Python- und 124 Launcher-Tests erfolgreich.

Zwei während der Prüfung gefundene Fehler wurden korrigiert: genaue Lokalisierungsverzeichnisse in der JAR-Allowlist und Verarbeitung von Keymapping-Klicks beim Vanilla-Titelbildschirm-Fallback ohne Welt. **Nicht nachgewiesen:** echte physische Minus-Taste/Titel-Keyboardevent, Welt-/Inventar-/Tod-/Hardcore-Verhalten, Outline/HUD/F1, reale GPU und vollständige visuelle/fokusbezogene Abnahme auf allen GUI-Skalierungen. Keine Releasefreigabe oder Bypass-Garantie. Vollständiger Testumfang: [combined-features.json](../provenance/combined-features.json).

## Progress Timers

- Drei unabhängige monotone Echtzeit-Countdowns, jeweils Start/Pause/Reset.
- Strikte Dauer `HH:MM:SS`, von `00:00:01` bis `99:59:59`; ungültige Eingaben verändern die Dauer nicht.
- Eigene native Timer-Detailansicht und eigenes HUD; kein Donor-Workspace, keine fremden Widgets/Fonts/Grafiken übernommen.
- Standardmäßig deaktiviert und pausiert. Aktivieren des Moduls startet keine Uhr. Deaktivieren und Wechsel des Weltobjekts pausieren alle Uhren; Wiederaktivieren setzt sie nicht automatisch fort.
- Keine Profile, automatische Migration, Datei-/Token-/Serverzugriffe oder Änderungen an der Serverzeit.
- Noch **kein vollständiger Donut-Progress-Bar-Port**: Milestones, gespeicherte Profile, Timer-Namen/Farben, importierte Konfigurationen und Original-Workspace-UI fehlen. Die übrigen offenen Donut-Module stehen in der Worklist.

### Bedienung

`/nova` → **Progress Timers** bewusst aktivieren → **Details**, alternativ `/nova timers` im Spiel. Im Timerfenster kann das Modul ebenfalls ein-/ausgeschaltet werden.

**Setzen** übernimmt eine gültige Dauer und pausiert/resettet nur diese Uhr. **Start/Pause** steuert die gewählte Uhr, **Reset** setzt sie zurück und pausiert sie. Schließen des Fensters pausiert laufende Uhren nicht; Ausschalten des Moduls schon. Kein automatisches Speichern über einen Neustart hinweg.

## Architektur

- `core`: Java 25 ohne Minecraft/Fabric. Lifecycle, stabile kanonische Modul-IDs, typisierte Settings, begrenzte Eventverteilung, client-thread-gebundene Ressourcen und Metadatensuche. `features/timers` enthält die isolierte Timer-Adaption.
- `fabric`: dünner Adapter, native Such-/Kategorieoberfläche, Timer-Controls und HUD über die Fabric-HUD-API. Der HUD-Layer erbt die Vanilla-Hidden-Bedingung (F1). Tatsächlicher In-World-Nachweis steht noch aus.
- Registry verhindert doppelte IDs; Fehler führen zu Deaktivierung/LIFO-Cleanup, nicht zu stillen Wiederholungen. Keine Sandbox für fremden bösartigen Code.
- Countdown-Parsing und monotones Timerverhalten aus Donut unter MIT adaptiert. Dessen globaler Konfigurationsbaum/WeakHashMap-Singleton und GUI/HUD nicht übernommen. Hinweise in **LICENSE_donut**, Paket GPL-3.0-only + MIT-Teile.
- Konkrete Datei-/Hash-/Lizenzentscheidungen: [donut-ports.json](../provenance/donut-ports.json). Das ursprüngliche `donut-audit.json` bleibt ein historischer Ausschlussstand, keine heutige globale Importfreigabe.

## Bauen und prüfen

JDK **25**, Gradle **9.8.0**. Kein lokaler Compiler im Agent-Workspace; tatsächliche Java-/Spielprüfungen liefen in CI.

```sh
cd unknown-nova
gradle --no-daemon -PcoreOnly=true :core:check
gradle --no-daemon -PnovaTarget=26.2 :fabric:build
python3 tools/verify-foundation.py --target 26.2
gradle --no-daemon -PnovaTarget=26.3 :fabric:build
python3 tools/verify-foundation.py --target 26.3
python3 -m unittest discover -s tools/tests -v
```

Ausgaben: `fabric/build/{26.2,26.3}/libs/unknown-nova-0.2.0-port.2+mc{target}.jar`. Kein Universal-JAR. Exakte Minecraft-/API-Metadaten; Loader/API für 26.2: 0.19.3 / 0.155.2+26.2, für 26.3: 0.20.1 / 0.169.0+26.3.

## Historische Timer-Nachweise und allgemeine Grenzen

[CI 49727816538](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49727816538), Quellstand `5a282daf9856bcffa63057a73c55e9d86cf53883`: **6/6 erfolgreich**, einschließlich 42 Framework- und 45 Timer-Vertragsprüfungen, beide Builds/JAR-Prüfungen und beide echten Start-/UI-Smokes. Je Ziel Modulsuche und Timer-Detailfenster über mindestens 30 Extraktionsframes sowie isoliertes Timer-Start/Pause/Deaktivieren geprüft.

Die Starttests verwenden Linux/Xvfb/Mesa-Softwaregrafik und eine isolierte Timer-Modulinstanz, keine Welt. Sie testen weder den tatsächlichen `/nova`-Chatbefehl noch In-World-HUD, F1, Welt-/Dimensions-/Disconnectwechsel, physische Tastatur/GPU, Windows/macOS-Spiel, Profile oder Signierung. **Keine Releasefreigabe/Bypass-Garantie**. Veröffentlichungsworkflows bleiben gesperrt. Weitere Details: [STATUS.md](STATUS.md).

Opt-in-Smoke, nur in einer wegwerfbaren Spielinstanz und mit geeigneter Grafik ausführen:

```sh
gradle --no-daemon -PnovaTarget=26.2 -PfoundationSmoke=true :fabric:runClient
```

Eigene Smoke-Quellen, Testmetadaten sowie getrennte Build-/Runpfade; nicht im Default-JAR enthalten. Der Test beendet seine Spielinstanz selbst. Nicht als regulären Client verteilen.
