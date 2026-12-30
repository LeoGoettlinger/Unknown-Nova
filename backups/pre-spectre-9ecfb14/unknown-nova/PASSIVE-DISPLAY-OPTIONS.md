> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Sechs passive In-World-Anzeigeoptionen

`-` → Modul → **Settings** / **Werte finden**. Die bestehenden Module bleiben
standardmäßig aus, ihre Toggle-Bindings unbelegt. Diese Erweiterung fügt keine
Module, Renderer oder Mixins hinzu: weiter25 Module und12 Layoutkarten.

| Modul / Setting-ID | Bereich / Standard | Verhalten und Grenze |
| --- | --- | --- |
| Status HUD / `health-warning-percent` |0–100 /0 aus | `! Leben` bei eigenem empfangenem Leben / Maximalleben ≤ Schwelle. Absorption bleibt separat und zählt nicht zum Prozentsatz. Keine Heilung, Sounds oder fremden Spielerwerte. |
| Status HUD / `effect-category` |0–3 /0 alle |0 alle,1 schädlich,2 nützlich,3 neutral. Kurztitel `Effekte: 0*/1-/2+/3=`. Kategorie vor bestehendem Ambientfilter, Dauer-Sortierung und1–8-Zeilenlimit. Nichtnull-Filter erhält eine eigene Beschriftung, auch bei keinem Treffer; `effects=false` blendet auch diese aus. Effekte werden nicht entfernt. |
| Status HUD / `attack-cooldown` |false | `Angriffsladung` als abgerundeter Prozentsatz des eigenen lokalen Vanilla-Angriffsstärkewerts am Tickanfang. Kein Angriff, Swing, Zielbezug, Schadenswert oder Versprechen serverseitiger Bereitschaft. |
| TNT Timer / `proximity-warning` |0–128 Blöcke /0 aus | `! NAH` bei tatsächlichem quadriertem lokalem Entity-Abstand ≤ Schwelle². Unabhängig von Fuse-Warnung und Sortierung; nur die ohnehin ausgewählten maximal8 Zeilen, kein zweiter Scan. Weiter maximal256 Entitybesuche/Tick. Keine Explosionsradius-/Schadens-/Sicherheitszone. |
| Break Progress / `target-details` |false | Bei laufender Vanilla-Abbaustufe optional Blickblock-ID und Blockkoordinaten aus dem vorhandenen Crosshair-Treffer. Nur geladener, nichtleerer Block in Bauhöhe/Reichweite, lebend/fokussiert/ungepaust/nicht Spectator/ohne GUI. Explizit **Blickziel, kein bestätigter Abbaublock**: Crosshair und tatsächlicher Abbau müssen nicht übereinstimmen. Kein zusätzliches Raycast/Chunkladen/Mining. |
| World Info / `chunk-details` |false | Eigene Blockposition → Chunk-X/Z, vertikaler16er-Abschnitt-Y und lokale XYZ0–15. Floor-Division/Modulo auch bei negativen Koordinaten/Höhen. Reine Arithmetik, keine Chunk-/Dateiabfrage oder Höhen-/Regionfile-Garantie. |

## Profile und Datenschutz

Sechs explizit additive Felder: insgesamt **65 statt59**. Keine neuen Favoriten,
Timerwerte oder Aktivierungszustände. Ein älteres Profil wird nicht still geladen
oder migriert: bestehendes **Nova ergänzen** → Prüfung → neue Kopie speichern
nutzen. Neue Felder werden aus eingebauten0/false-Standards ergänzt, niemals aus
gerade gesetzten Sessionwerten. Strict Load/Import und aktive-Modul-/Timer-Sperren
bleiben unverändert. Kein automatisches Speichern, Clipboard oder Datei-I/O aus
den Anzeigeadaptern.

Koordinaten und Status sind in Aufnahmen sichtbar. Bestehendes Vanilla-F1 und
**HUD Privacy → Nova-HUD** schützen die gemeinsamen Renderer; kein vollständiger
Aufnahmeschutz. Disable/Weltgrenzen leeren die vorhandenen Snapshots. HUD-Layout
zeigt weiterhin beschriftete Muster, nicht alle optionalen Livezeilen oder exakte
Livekartengrößen; zusätzliche Zeilen können manuelle Positionierung erfordern.

## Validierung

Alle sechs Optionen wurden vor dem ersten gemeinsamen Testlauf implementiert.
Neue ausführbare Java-Verträge decken Grenzwerte/ungültige Daten, Kategorien,
negative/extreme/randomisierte Chunkkoordinaten sowie alle63 nichtleeren
Teilmengen fehlender Profilfelder ab. Native-/Weltfixtures sind um Einstellungen,
echte empfangene Effekte/TNT/Blickblock und create-only Profilkopie ergänzt.

### Ausgeführt und sauber getrennt

- Lokal gemeinsam **170 Quell-/50 CI-Auswahl-/6 Release-Quelltests PASS**.
  Erster Quelllauf fand eine veraltete9-Controls-Erwartung; nach Erweiterung
  auf15 tatsächlich erreichte Controls korrigiert, nicht die Prüfung entfernt.
- Core-Job **159753076186** in Lauf **51680012714**, Implementation
  `d985d390371862e98454d01913d7a2eff7fc57c4`: **219.677 View-/274.248
  Milestone-/2.048 Profilchecks PASS**. Identischer Core-Teilbaum am finalen
  Fixturestand. Sieben andere Core-Suiten nicht neu ausgeführt.
- Finaler Fixture-/Diagnoselauf
  [**51681422859**](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51681422859)
  auf `924a8d7541977b5fd6a4bb578af39153b8a508ca`: **beide26.2/26.3-Builds
  und Runtimejobs PASS**, je **60 native Screens ×30 Softwareframes /1.273
  Weltassertions**. Native Kontrollen/Default-Upgrade-Preview, empfangenes Leben,
  eigene Angriffsladung, echte nützliche/schädliche/neutrale Effekte inklusive
  leerem Neutralfilter und Master-aus, near/far-TNT, Blickblock während manuellem
  Vanilla-Abbau und Release, eigene Chunkkoordinaten sowie echte create-only
  Profilkopie mit unveränderten Quellbytes/Session/Modulzuständen geprüft.
  Client-Thread-Coveragemaske127 muss alle sechs Optionen plus Profilkopie
  belegen; zusammenfassender neuer Weltmarker und drei andere neue/Gesamtmarker
  beider Targets vollständig in Check-Annotations gelesen.
- **Gesamtlauf FAILURE, nicht grün:** sechs ausgewählte Jobs PASS, zwei
  Launcher-Jobs FAIL. Beide stoppen bei **Prepare unpublished descriptor…**:
  `urllib.error.HTTPError: HTTP Error 403: Forbidden` von
  `api.adoptium.net/v3/assets/latest/25/hotspot`. Testcompanion-Builds vorher
  PASS; nativer Launcherbau/Installationswelt/Offline-Neustart danach **nicht
  ausgeführt**. Keine neuen Aussagen über diese Launcherpfade oder Release.
- Core und Distribution im finalen Lauf absichtlich SKIP. Erster Lauf hatte
  bereits beide Builds und beide Standalone-Runtimes PASS (je1.265 Weltchecks),
  aber ebenfalls Descriptor-Schrittfehler ohne brauchbaren Traceback. Neuer
  endlicher, escaped12000-Zeichen-Diagnosepfad macht HTTP403 im finalen Lauf
  explizit sichtbar und bewahrt Fehlerstatus/Produktions-JAR-Kardinalität.
  Keine Downloader-/TLS-/Hash-/Herkunfts-/Managed-Java-Schutzabsenkung und
  kein Umdeuten historischer grüner Launcherläufe in neue Belege.

Exakte Jobs, Marker, unveränderte Teilbaum-IDs und getrennte Fehl-/Teilbelege:
[`provenance/passive-display-options.json`](../provenance/passive-display-options.json).
Quelltests sind kein Java-/Spielnachweis. Keine lokale Java25-/Minecraft-
Installation, keine zusätzliche Volltext-/Screenshot-Pixelinspektion, keine
physische Eingabe-/Fokus-/GPU-/DPI-/Cross-OS-/Releaseabnahme oder vollständige
Projektfertigstellung.

### Separater Launcher-Folgenachweis

Der damalige HTTP403-Lauf bleibt FAILURE. Mit unveränderter Client-/Core-/
Weltfixture und neuem offiziellen Java-Katalog besteht Lauf
[51760024041](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51760024041)
auf `b06e73cf380eb596d9f909f38888f3df95d2a999`: beide echten Linux-Launcher-
Produktionswelt-/netzwerkisolierten Offline-Neustartpfade sowie beide
Distributionen PASS. Keine neue Standalone-Screensumme aus übersprungenen Jobs.
[Getrennte genaue Belege](../provenance/launcher-java-catalog.json).
