# Prüfprotokoll – 2026-12-05

## Verifizierter Medien-/Offline-Teilstand

- Build-/Smoke-Commit: **`94ab43e74c2cb8ff879238bcceda96a1bda29ca3`** auf Branch `arena/6cb35b11-unknown-nova`.
- [CI-Lauf 47528197303: BESTANDEN](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47528197303); alle drei Jobs `source-checks`, `build`, `offline-smoke` erfolgreich.
- **45 Python-Tests**, Modulreferenz-/Inventarprüfung, Java-25-Produktionsbuild, `movementChecks`, `workspaceChecks`, neue **`mediaChecks`** und Paketprüfung bestanden. Die Paketprüfung untersucht auch Version/Entrypoint der wirklich eingebetteten MCEF-JAR und protokolliert ihren SHA-256.
- **Tatsächlicher Minecraft-Entwicklungsstart unter Linux ausgeführt:** online vorbereitete Spieldateien/Abhängigkeiten, danach frisches Instanzverzeichnis; Xvfb/Software-Rendering; Gradle mit `--offline` und Spiel in einem eigenen Netzwerk-Namensraum mit ausschließlich Loopback und ohne Routen. Spiel und Gradle liefen als unprivilegierter Runner, nicht als root.
- Der Harness erreichte Titelmenü, gefüllte Modulregistry, eine neue lokale Creative-Welt, geöffneten Workspace sowie passiv geöffnetes und geschlossenes Player-Fenster. Er prüfte fortlaufend: keine Nova-Browseranfrage, keine MCEF-API-Initialisierung und kein Nova-Browserruntime-Verzeichnis. Der abschließende Marker wurde geschrieben und vom Workflow zwingend geprüft.
- Nachweisdateien im CI-Artefakt **`unknown-nova-offline-smoke-evidence`**: `offline-smoke.log`, `offline-smoke-pass.txt`, Instanz-`logs/latest.log`. Entwicklungs-JAR/Paketbericht separat als `unknown-nova-development-client`. Aufbewahrung gemäß GitHub-Artifact-Retention; keine realen Konten oder Benutzerspielstände verwendet.
- Lokal ebenfalls 45 Python-Tests, Inventarprüfung und `git diff --check` bestanden; Java/Grafik nur im genannten CI-Lauf geprüft. Dokumentationsänderungen nach diesem Commit ändern nicht dessen gebauten Code.

**Abgrenzung:** Dies ist ein vorbereiteter, unauthentifizierter **Entwicklungsstart**, kein Test einer installierten Produktions-JAR, einer gültigen Offline-Kontositzung oder des Launchers. Workspace/Player wurden geöffnet, aber nicht visuell gegen Donut abgenommen oder vollständig mit Maus/Tastatur bedient. Creative-Start ist kein Bewegungs-/Survival-/Combat-Test. Windows/macOS, expliziter Online-Browserstart/-Fehlerpfad und sämtliche übrigen manuellen Abnahmen bleiben offen. Ein Netzwerk-Namensraum blockiert externe Verbindungen, protokolliert jedoch nicht sämtliche Verbindungsversuche.

Die ersten Harness-Läufe schlugen korrekt fehl, zunächst bei der Namespace-Prüfung bzw. wegen nicht vorab geladener, erst beim JavaExec-Start aufgelöster Fabric-Entwicklungsbibliotheken. Die Vorbereitung löst deshalb jetzt `runtimeClasspath` explizit online auf; der eigentliche Spieltest bleibt netzisoliert. Ein sauberer Prozess-Exit ohne Passmarker wird ausdrücklich nicht als bestanden gewertet. [Details und Mediengrenzen](OFFLINE.md#browser-abgrenzung-und-automatischer-smoke-test-neuer-teilstand).

## Verifizierter UI-Teilstand

- Build-Commit: `67a1315dda2ee3dd94f9c866b24398d640ebf7f7` auf demselben Arbeitsbranch.
- [Erfolgreicher CI-Lauf 47524184860](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47524184860).
- `source-checks`: **BESTANDEN** – 40 Python-Tests sowie Modulreferenz-/Inventarprüfung.
- `build`: **BESTANDEN** – vollständiger Java-25-Build, bestehende `movementChecks`, neue `workspaceChecks`, Paketprüfung mit zusätzlichem Donut-Lizenztext und Upload des Entwicklungsartefakts.
- `workspaceChecks` prüft Metadatensuche, fixierte Auswahl, Layoutgrenzen für viele Auflösungen/Skalierungen und das lokale UI-Dateisystemverhalten. Es initialisiert weder Minecraft noch ImGui und benötigt keinen Server.
- Lokal ebenfalls 40 Python-Tests, Inventar-Aktualitätsprüfung und `git diff --check` bestanden.
- UI-Anleitung, konkrete Änderungen und offene manuelle Fälle: [UI.md](UI.md).

**Keine visuelle oder vollständige In-Game-Freigabe.** Der oben dokumentierte neue Entwicklungs-Smoke-Test ergänzt diesen älteren UI-Stand; die übrigen manuellen Laufzeit-/Plattformprüfungen bleiben offen. Dokumentationsänderungen nach diesem Build-Commit ändern nicht den oben identifizierten gebauten Quellstand.

## Geprüfter Grundlagenstand (vor dem UI-Teilport)

- Branch: `arena/6cb35b11-unknown-nova`
- Build-Commit: `72758e6f80826634e8057156130a392b233f7830`
- [GitHub Actions: erfolgreicher Lauf 47515979912](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47515979912)
- Workflow: `.github/workflows/build.yml`, Linux (`ubuntu-latest`), Temurin JDK 25, Gradle 9.5.1, Python 3.12.
- Nachfolgende Änderungen an diesem Protokoll und den Statushinweisen sind Dokumentation, nicht Teil des oben gebauten Commit-Hashes.

## Tatsächlich ausgeführt (Grundlagenstand)

| Prüfung | Ort | Ergebnis |
|---|---|---|
| 35 Python-Tests: Migration/Rollback, Dateischutz, Formate/Größenlimits, Link-Abweisung, Quellverträge, registrierte Module und Metadaten | Lokaler Sandbox-Lauf, zusätzlich CI-Job `source-checks` | BESTANDEN |
| Modulreferenz neu erzeugt und gegen eingecheckte Fassung verglichen | CI `source-checks` | BESTANDEN |
| Statisches Integrationsinventar auf Aktualität geprüft | Lokal und CI `source-checks` | BESTANDEN |
| `gradle --no-daemon :Spectre-26.2:build` mit JDK 25 | CI-Job `build` | BESTANDEN |
| `movementChecks`: Anti-Void-Grenzwerte und Air-Jump-Sprungbudget | Bestandteil von Gradles `check`/`build` | BESTANDEN |
| `verify-release.py`: Produktionsmetadaten, Entrypoint, vorhandene Lizenzen, keine Smoke-/Demo-Klassen, Modulreferenz, eingefrorenes Profilwörterbuch | CI-Schritt `Verify production packaging` | BESTANDEN |
| JARs und Paketprüfbericht als `unknown-nova-development-client` hochgeladen | CI-Schritt `actions/upload-artifact` | BESTANDEN |
| `git diff --check` vor dem Build-Commit | Lokal | BESTANDEN |

Das Entwicklungsartefakt kann im oben verlinkten Workflow-Lauf abgerufen werden, solange GitHub es aufbewahrt. Es ist **kein fertiger Gesamtclient und keine Releasefreigabe**. Der Launcher wurde weder geändert noch als Nova gebaut. Keine Veröffentlichung oder Zusammenführung nach `main` vorgenommen.

## Nicht ausgeführt / keine Aussage möglich

- Installierte Produktions-JAR in einer frischen Fabric-Instanz; vollständige UI-Bedienung und gezielte Abnahme jedes Mixins. Ein grundlegender Entwicklungs-Grafikstart ist inzwischen oben belegt.
- Bewegung, Inventar, Combat, Netzwerk und konkurrierende Module in einer laufenden Welt.
- Start einer installierten Produktionsinstanz mit gültiger lokaler Kontositzung und systematischer Verkehrsaufzeichnung; expliziter Browserdownload/-Fehlerpfad. Der oben belegte netzisolierte Entwicklungsstart deckt nur seinen genannten Umfang ab.
- Migration mit realen Benutzerkonten oder wichtigen Spielständen; Tests nutzten ausschließlich synthetische Dateien.
- Windows-/macOS-Ausführung; der Windows-Lock-Fehler ist durch einen Handle-Lebenszyklustest abgedeckt, nicht durch einen echten Windows-Testlauf.
- Launcher-Installation, Microsoft-Login, Updates und Offline-Abnahme einer Nova-Instanz.
- Vollständiger Sicherheits-, Drittanbieter- und Lizenz-Audit.

Ein erfolgreicher Build bestätigt insbesondere **nicht**, dass alle fremden Module integriert sind, der Donut-UI-Port fertig ist oder die Mod offline fehlerfrei funktioniert. Dafür gelten weiter [Plan.md](../../Plan.md) und die [Offline-Abnahme](OFFLINE.md).
