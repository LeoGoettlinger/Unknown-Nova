# Prüfprotokoll – 2026-12-05

## Geprüfter Quellstand

- Branch: `arena/6cb35b11-unknown-nova`
- Build-Commit: `72758e6f80826634e8057156130a392b233f7830`
- [GitHub Actions: erfolgreicher Lauf 47515979912](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47515979912)
- Workflow: `.github/workflows/build.yml`, Linux (`ubuntu-latest`), Temurin JDK 25, Gradle 9.5.1, Python 3.12.
- Nachfolgende Änderungen an diesem Protokoll und den Statushinweisen sind Dokumentation, nicht Teil des oben gebauten Commit-Hashes.

## Tatsächlich ausgeführt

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
