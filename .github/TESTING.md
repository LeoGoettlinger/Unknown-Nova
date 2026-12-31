> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](../migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Gezielt testen statt jeden Lauf zu wiederholen

Bei normalen Pushes/PRs bestimmt `.github/scripts/ci_impact.py` aus dem tatsächlichen
Git-Diff die betroffenen Tests und direkten/transitiven Abhängigkeiten. Die
Auswahl steht im **Selected CI scope** des jeweiligen Runs. Ausgelassene Jobs
sind **keine neuen grünen Nachweise**; die vorhandenen Nachweise behalten ihren
konkreten Quellstand und begrenzten Umfang.

| Änderung | Automatische Prüfung |
| --- | --- |
| Nur Markdown-Dokumentation | Nur Änderungserkennung, keine Produkt-Suites |
| CI-Auswahl/Workflow-Verkabelung | Auswahl-/Workflowgraph-Tests, kein Spiel/Installer |
| Launcher-Oberfläche ohne Dependencyänderung | Frontend-Tests + UI-Build, keine Rust-/Installer-/Live-CDN-Matrix |
| UI-Dependency-Manifeste/Lockfiles | Native Drei-OS-Matrix inklusive Audit/Tests/Build/Packaging; keine unbetroffenen Clientwelten |
| Einzelner Core-Vertragstest | Nur dessen Gradle-Vertrag; kein Spielstart |
| Bekannte Core-Feature-Regel | Zugehörige Verträge, Client-Quellgrenzen, betroffene Client-Builds/Runtime |
| Gemeinsame Registry/Settings/Lifecycle | Alle Core-Verbraucher und Client-Builds/Runtime |
| Fortschrittsposition/Vorschau ohne Änderung am HUD-Layer | Timer-/Milestone-/Profilverträge, beide Builds und native No-World-UI; keine Inventar-/Server-Welttests |
| Nur ein versionsspezifischer Adapter | Build/Runtime nur dieser Minecraft-Zielversion |
| Unveränderte Clientlogik bei Installer-/Minecraft-Startkernänderung | Installer-/native Matrix und echter Launcher→Welt-Pfad; keine separate Wiederholung der Client-Featuresuite |
| Release-Builder / `temurin_catalog.py` | Beide Standardartefakte, echte Distributions-/Launcher-Weltpfade und gekoppelte native Matrix; keine Wiederholung unveränderter Client-Core-/Standalone-Runtime |
| JAR-Grenzprüfer | Neue Artefakte und ihre Distributionsprüfung |
| Gemeinsam genutzter Welt-Smoke | Standalone- und echter Launcher-Weltpfad |

Die neuen passiven Beobachtungsregeln laufen im vorhandenen
`EnvironmentContracts`-Task, ergänzt um die Profilverträge für ihre neuen
Setting-/Favoritenschlüssel. Der gemeinsam erweiterte Welt-Smoke betrifft auch
seinen Launcher-Testbegleiter. Neue Client-Metadaten/Notices werden durch beide
JAR-Grenzen und Distributionstests geprüft. Die reine Python-Releasefixture
`launcher/tools/tests/test_release.py` läuft zusammen mit den Client-Quellprüfungen;
sie startet nicht die unbetroffene native Drei-OS-Launcher-/CDN-Matrix.

## Ausgelassene transitive Abhängigkeiten dürfen keine ausgewählten Welttests verschlucken

Bei reinen Adapter-/Weltteständerungen wird der unveränderte Core-Job bewusst
übersprungen. GitHub Actions kann diese Skip-Markierung bis zu Enkeljobs
weitertragen, selbst wenn der dazwischenliegende Fabric-Build erfolgreich lief.
Deshalb verwenden die ausgewählten Runtime-/Distributions-/Launcher-Weltjobs eine
explizite `always() && !cancelled()`-Bedingung **und** verlangen erfolgreiche
unmittelbare Impact-/Fabric-Jobs. Fehlgeschlagene/abgebrochene Builds bleiben
blockierend. Der Workflowgraph-Test prüft diese Bedingungen auch für die
nachgelagerten Verbraucher, nicht nur für Core/Fabric.
Ein grüner Lauf mit übersprungenen Weltjobs ist weiterhin **kein** Weltnachweis;
Jobzustände und neue funktionsspezifische PASS-Marker werden separat geprüft.

## Grenzen und vollständige Abnahme

- Core-Verträge laufen **einmal über Gradle**, nicht zusätzlich noch direkt mit
  `javac`/`java`. `:core:check` ohne Auswahl bleibt unverändert vollständig.
- Timer-/Milestone-Änderungen schließen ihre Profil-Verbraucher ein.
- Vorhandene Runtime- und native Launcher-Suites sind teilweise noch gekoppelt.
  Die Auswahl arbeitet dort auf Suite-/Jobebene, nicht auf einer erfundenen
  Einzelmodul-Isolation. Eine solche Suite kann deshalb weitere Regressionen
  enthalten; sie wird aber nicht bei fachfremden Änderungen gestartet.
- Neue/unbekannte Pfade, ein fehlender/nicht lesbarer Diff oder Änderungen an
  gemeinsamen Build-/Abhängigkeitsdateien werden konservativ breiter geprüft.
  Fehlende Git-Historie bedeutet niemals „keine Änderungen“.
- **Manueller `workflow_dispatch` führt weiterhin die ganze jeweilige Matrix aus.**
  Wiederverwendbare Client-Workflowaufrufe prüfen standardmäßig vollständig;
  nur ein ausdrückliches `full: false` erlaubt dort die Änderungsauswahl.
- Vor einer Veröffentlichung braucht es weiterhin eine vollständige Abnahme.
  Diese Auswahl ist keine Lockerung der eingefrorenen Veröffentlichung oder der
  offenen Konto-/Hardware-/Signierungs- und Windows-/macOS-Spielabnahmen.
- Beim nächsten Featureblock die Zuordnung und ihre Tests um neue Abhängigkeiten
  ergänzen, statt neue Dateien still von der Prüfung auszunehmen.

## Lokale gezielte Prüfungen

```sh
# Nur CI-Auswahl/Workflowgraph; PyYAML 6.0.3 in einer separaten Testumgebung installieren.
python3 -m unittest discover -s .github/scripts/tests -v

# Beispiel: ausschließlich die Umgebung-/Lichtraster-Verträge (Java 25 + Gradle erforderlich).
cd unknown-nova
NOVA_CI_CONTRACTS='["EnvironmentContracts"]' python3 tools/run-core-contracts.py

# Ohne NOVA_CI_CONTRACTS: normales vollständiges :core:check.
```
