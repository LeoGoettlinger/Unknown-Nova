# Unknown Nova · erste Donut-Funktionsübernahme

Aktuelle Version `0.2.0-port.1`: eigenes Framework mit dem ersten isolierten **Progress-Timers**-Port. Drei monotone Countdown-Uhren mit Start/Pause/Reset, HH:MM:SS-Dauer, eigenem nativen Einstellungsbildschirm und HUD. `/nova` → Details oder `/nova timers`. Standardmäßig deaktiviert/pausiert; keine automatische Profilübernahme oder Speicherung. Abschalten und Weltwechsel pausieren. Noch kein gesamter Donut-Client, keine Milestone-Balken/Profile und keine Original-Workspace-UI portiert.

Der erneut hochgeladene ZIP-Stand enthält ausdrücklich abgeleitete Komponenten; einzelne solche Donor-Bestandteile sind laut neuester Nutzerpräzisierung zulässig, aber **nicht als Basis**. Kein blindes Importieren des Archivs oder gesamter Renderer/Mixins. Für die ersten Timer werden nur MIT-Logik und deren eigene Nova-Adaptionen benutzt; `LICENSE_donut` bleibt erhalten. Herkunft: [Portprotokoll](../provenance/donut-ports.json). Aktueller Nachweisstand: [STATUS.md](STATUS.md).

**Neue Port-CI noch ausstehend; historische erfolgreiche Basisnachweise sind keine Freigabe des neuen Ports.**

# Architektur und bisherige Foundation

Neuer eigenständiger Code. Der bisherige Client samt Quellcode, Assets, Tests und Erweiterungen wurde auf Nutzerwunsch aus dem aktiven Checkout entfernt. Keine Übernahme seiner Basis, keine automatische Konfigurationsmigration und **ein begonnener isolierter Funktionsport: Progress Timers**.

## Aufbau

- `core`: Java-25-Bibliothek ohne Minecraft-/Fabric-/Renderer-Abhängigkeit. Stabile Modul-IDs, explizite Lifecycle-Zustände, typisierte Settings, LIFO-Ressourcenabbau auch nach fehlgeschlagenem Enable, begrenzter Fehlerverlauf ohne Exceptionnachrichten, exakte typisierte Events und Metadatensuche.
- `fabric`: dünner gemeinsamer Adapter, je Ziel eigene Artefakte. `/nova` öffnet die selbst implementierte native Oberfläche mit Sidebar, Suche, Kategorien und Seitennavigation. Keine fremden UI-Widgets, Fonts oder Grafiken. Noch keine Donor-Features/Settingseditoren/Profilpersistenz/Right-Shift-Bindung.
- Module starten ausnahmslos deaktiviert. IDs werden nicht doppelt registriert; ein später zusammengeführtes Modul bekommt eine kanonische Identität, nicht drei konkurrierende Keybinds/Controller.
- Lifecycle, Events und Ressourcen sind Client-thread-gebunden. Reentrante Registry-Mutationen aus Modulcallbacks werden abgewiesen; defekte Module werden deaktiviert und bereinigt. Das ist keine Sandbox für bösartigen Code und keine Zusage, fatale JVM-Fehler abzufangen.
- Suche nur über Namen, IDs, Kategorien, Beschreibungen und Setting-Metadaten. Keine Settingwerte/Kontodaten/Weltdaten indexiert.

## Bauen

JDK **25**, Gradle **9.8.0** (26.3-Loom benötigt mindestens diese Version). Der lokale Agent besitzt derzeit keine Java-/Gradle-Toolchain; beide Zielkompilierungen und 42 Core-Vertragsprüfungen wurden in CI erfolgreich ausgeführt; auch beide frischen Runtime-Smokes sind inzwischen erfolgreich (`8fdf050`, Lauf `49645377736`), begrenzt auf Linux-Softwaregrafik ohne Welt.

```sh
cd unknown-nova
gradle --no-daemon -PcoreOnly=true :core:check
gradle --no-daemon -PnovaTarget=26.2 :fabric:build
python3 tools/verify-foundation.py --target 26.2
gradle --no-daemon -PnovaTarget=26.3 :fabric:build
python3 tools/verify-foundation.py --target 26.3
python3 -m unittest discover -s tools/tests -v
```

`fabric/build/{26.2,26.3}/libs/`. Exakte Zielmetadaten; ein JAR wird nicht für beide Versionen ausgegeben. Loader/API: 26.2 → 0.19.3 / 0.155.2+26.2; 26.3 → 0.20.1 / 0.169.0+26.3. **Kompilierung, JAR-Prüfung und Core-Verträge sind keine erfolgreiche Spiel-/UI-/Hardwareabnahme.** Aktueller Nachweisstand: `STATUS.md`.

## Donut und spätere Kombination

Die mitgelieferte Donut-Referenz enthielt selbst abgeleiteten Altcode, einschließlich visueller Komponenten. Daher wurde auch der gemischte Donor-Baum inklusive Archiv entfernt. Nur Pfade/Hashes und ungeprüfter Status stehen in `../provenance/donut-audit.json`; sie sind kein Code und keine Importfreigabe. Ein fehlender Herkunftsname im Quelltext beweist keine Unabhängigkeit.

Vor jedem Port: Datei- und Abhängigkeitsherkunft prüfen, Lizenz bewahren, beide APIs separat kompilieren, Default-aus/Reset/Worldwechsel/Fehlerfälle testen und erst dann Registry/UI anbinden. UI-Bedienidee darf ähnlich sein; fremde Assets/Widgets werden nicht ungeprüft kopiert. Noch sind weder Donut noch alle drei Donor-Clients portiert. Keine Bypass-/Serverregel- oder Anti-Cheat-Garantie.

Keine eigene Backend-/Servermod. Offline/lokale Nutzung und regulärer Einzelspieler bleiben Ziele; keine Tokens/Anmeldung im neuen Core. GPL-3.0-only für eigenen Code, siehe LICENSE.

## Separater echter Start-/UI-Smoke

CI führt beide Ziele unter einem wegwerfbaren virtuellen Linux-Display mit expliziter Mesa-Softwaregrafik aus; beide Start-/UI-Smokes sind im Lauf [49645377736](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49645377736) erfolgreich. Manuell mit vorbereiteter Grafik und Toolchain:

```sh
gradle --no-daemon -PnovaTarget=26.2 -PfoundationSmoke=true :fabric:runClient
```

Nur dieser opt-in-Build enthält `FoundationSmoke`; eigener Build-/Runpfad, eigener NOT-A-RELEASE-JAR-Name und markierte Testmetadaten. Prüft echten Clientstart, 30 UI-Extraktionsframes und programmatischen Suchwert-Roundtrip mit leerer Registry. Kein Welt-/Tastatur-/Screenshot-/Hardware-/Signierungsnachweis. Der Test beendet die wegwerfbare Spielinstanz selbst. Nicht als Spielmod verteilen.
