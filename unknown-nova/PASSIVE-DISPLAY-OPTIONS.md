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

**Ausführung für diesen Batch noch ausstehend.** Quelltests sind kein Java- oder
Spielnachweis; frühere grüne Läufe gelten nur für ihre unveränderten historischen
Stände. Exakte neue Ausführungsbelege werden in
[`provenance/passive-display-options.json`](../provenance/passive-display-options.json)
getrennt aufgeführt. Keine lokale Java25-/Minecraft-Installation, physische
Eingabe-/GPU-/Pixel-/Cross-OS-/Releaseabnahme oder vollständige Projektfertigstellung.
