# Prüfprotokoll – 2026-12-05

## Neuer Medien-/Offline-Teilstand – Prüfung läuft

- Implementierung: `50dc537aa54711c9c041bb30d5e830c52d4d7f2e`.
- [CI-Lauf 47526962162](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47526962162) gestartet; Ergebnis bei Erstellung dieses Abschnitts **noch nicht bekannt**.
- Lokal: **44 Python-Tests bestanden**, Inventar aktualisiert und `git diff --check` bestanden. Kein lokaler Java-Compiler/Grafiklauf verfügbar.
- Neu: ausdrückliche Browserfreigabe, Schutz gegen veraltete asynchrone Rückmeldungen, `mediaChecks`, Prüfung eingebetteter MCEF-Metadaten und separater netzisolierter Minecraft-Entwicklungs-Smoke-Test. [Umfang und Grenzen](OFFLINE.md#browser-abgrenzung-und-automatischer-smoke-test-neuer-teilstand).
- Die Einrichtung eines Tests ist noch kein bestandener Lauf. Die nachfolgenden Ergebnisse beziehen sich auf ältere, exakt genannte Commits.

## Verifizierter UI-Teilstand

- Build-Commit: `67a1315dda2ee3dd94f9c866b24398d640ebf7f7` auf demselben Arbeitsbranch.
- [Erfolgreicher CI-Lauf 47524184860](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47524184860).
- `source-checks`: **BESTANDEN** – 40 Python-Tests sowie Modulreferenz-/Inventarprüfung.
- `build`: **BESTANDEN** – vollständiger Java-25-Build, bestehende `movementChecks`, neue `workspaceChecks`, Paketprüfung mit zusätzlichem Donut-Lizenztext und Upload des Entwicklungsartefakts.
- `workspaceChecks` prüft Metadatensuche, fixierte Auswahl, Layoutgrenzen für viele Auflösungen/Skalierungen und das lokale UI-Dateisystemverhalten. Es initialisiert weder Minecraft noch ImGui und benötigt keinen Server.
- Lokal ebenfalls 40 Python-Tests, Inventar-Aktualitätsprüfung und `git diff --check` bestanden.
- UI-Anleitung, konkrete Änderungen und offene manuelle Fälle: [UI.md](UI.md).

**Keine visuelle oder In-Game-Freigabe.** Die unten aufgeführten Laufzeit-/Offline-/Plattformprüfungen sind weiterhin nicht ausgeführt. Dokumentationsänderungen nach diesem Build-Commit ändern nicht den oben identifizierten gebauten Quellstand.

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

- Minecraft/Fabric-Grafikstart, UI-Bedienung und tatsächliche Mixin-Anwendung im Spiel.
- Bewegung, Inventar, Combat, Netzwerk und konkurrierende Module in einer laufenden Welt.
- Vollständig netzgetrennter Start und Kontrolle möglicher MCEF-/Bibliotheks-Startdownloads.
- Migration mit realen Benutzerkonten oder wichtigen Spielständen; Tests nutzten ausschließlich synthetische Dateien.
- Windows-/macOS-Ausführung; der Windows-Lock-Fehler ist durch einen Handle-Lebenszyklustest abgedeckt, nicht durch einen echten Windows-Testlauf.
- Launcher-Installation, Microsoft-Login, Updates und Offline-Abnahme einer Nova-Instanz.
- Vollständiger Sicherheits-, Drittanbieter- und Lizenz-Audit.

Ein erfolgreicher Build bestätigt insbesondere **nicht**, dass alle fremden Module integriert sind, der Donut-UI-Port fertig ist oder die Mod offline fehlerfrei funktioniert. Dafür gelten weiter [Plan.md](../../Plan.md) und die [Offline-Abnahme](OFFLINE.md).
