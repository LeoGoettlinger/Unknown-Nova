> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Published beta: 0.2.0-beta.1

**Three public prereleases are available:** exact Minecraft26.2 and26.3 clients,
plus production launchers for Windows/Linux x86_64 and macOS Intel/ARM64.
[Downloads, installation and limits](../BETA-RELEASE.md).
[Release CI52803497820: SUCCESS](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52803497820).
Immutable release source: `a8e2e30a3300fbe493f9bfacdf60959e1a0e920b`; later docs commits
are not replacement binaries. Both client build/distribution/runtime/world paths,
core/source checks, native launcher acceptance on Linux/Windows/Intel macOS, all
four production package targets and verified publication passed on that source.
The separate launcher UI-only job was skipped; native launcher jobs ran their
UI tests/builds. No skipped job is presented as fresh success.

Client scope remains54 canonical IDs/36HUD cards/372additive keys/35required
mixins/cap378, not54 completed donor ports. Targets:26.2/Loader0.19.3/API0.155.2+26.2
and26.3/Loader0.20.1/API0.169.0+26.3, Java25 for both. ARM64 production is cross-built
on Intel and final-DMG verified, not fresh native Apple Silicon runtime acceptance.
Unsigned/unnotarized; no self-update, physical/GPU/account/remote-multiplayer or
all-module-parity certification. Stable publishing remains blocked. Source,
notices and checksums accompany every release. Historical records below do not
override this verified release result or its limits.

## Historical implementation/evidence records

# Aktueller Sechserblock: verlässlicher Java25-Katalog für den Launcher

Der Release-Builder verwendet den offiziellen GitHub-Releasekatalog desselben
bereits erzwungenen Temurin25-Repositories statt des mit HTTP403 blockierten
Adoptium-API-Endpunkts. Sechs zusammen implementierte Funktionen: ein stabiler
Release-Snapshot/optionaler Tag, exakte fünf JRE-Plattformen, validierte
Digest-/offizielle Sidecar-Pins, expliziter replaybarer Java-Lock plus Bytebericht,
begrenzter HTTPS-/Retry-Pfad und stagingbasierte No-Clobber-Bundle-Erstellung.
Schema2/vier verwaltete Dateien, Runtime-Prüfungen,25 Clientmodule/65 additive
Profilfelder bleiben unverändert. Keine Veröffentlichung oder Fremddatenlöschung.

**Java-Metadatenblocker in echten Pfaden behoben:**
[51760024041](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51760024041)
auf `b06e73cf380eb596d9f909f38888f3df95d2a999` **SUCCESS, alle acht ausgewählten
Jobs**: beide26.2/26.3-Standardbuilds/JAR-Grenzen, beide echten Distributions-
Installer-/Offline-Probes sowie beide Linux-Launcher→Produktionswelt-/netzwerk-
isolierten Offline-Neustartpfade PASS. Vier neue Katalogmarker gelesen:
ein offizieller Release und identischer Lockhash. Core/separate Standalone-
Runtime absichtlich SKIP, keine neuen60-Screen-/1.273-Welt-Zahlen daraus.

Lokale **155 Launcher-Python (davon27 Builder),170 Client-Quell-/53 CI-Auswahl-
und153 Node-Tests**, UI-Build und Audit mit0 Findings PASS. CI deckte einen
Python-Recursion-Unterschied auf: jetzt explizite64er-Nestinggrenze vor Parsing.
Zusätzliche Auditkorrektur: Dev-jsdom27.0.1/parse58.1.1, Gate nicht abgesenkt.
**Separate Drei-OS-Matrix ebenfalls SUCCESS:**
[51760798007](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51760798007)
auf `5d01849cdc938a2c99bd732f1ed54b4d15c0a187`: alle vier ausgewählten Jobs,
inklusive Windows/macOS/Linux-Audit-/Test-/Native-/Debug-Paketpfaden PASS.
Builder-/Client-/Weltfixture-Quellbytes gegenüber dem Weltlauf unverändert; getrennte
Commits/Scopes dokumentiert. Frühe Fehl-/Abbruch-/Skip-Läufe bleiben solche. [Bedienung/Grenzen](../launcher/JAVA-CATALOG.md) ·
[Exakte Teilbelege](launcher-java-catalog.json). Gesamt-/Konto-/physische-/Signierungs-/Releaseabnahme
bleibt offen.

---

# Aktueller Sechserblock: passive In-World-Anzeigeoptionen

Zusammen implementiert: eigene Lebens-Prozentwarnung, Effektklassenfilter,
lokale Angriffsladung, TNT-Abstandswarnung, optionale Blickblockdetails beim
Vanilla-Abbau und Chunk-/Abschnitts-/Chunk-intern-Koordinaten. Bestehende Defaults
bleiben erhalten: neue Werte0/false, weiter25 Module und12 Layoutkarten, jetzt
**65 explizit additive Profilfelder**. Keine Aktion, kein zusätzlicher Scan,
Mixin, automatisches Laden/Speichern oder Aktivieren. Blickziel ist ausdrücklich
kein bestätigtes Abbauziel; Nähe keine Explosions-/Schadensprognose.

**Standalone bestanden, Gesamtlauf nicht grün:**
[51681422859](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51681422859)
auf `924a8d7541977b5fd6a4bb578af39153b8a508ca`: beide26.2/26.3-Builds und
je **60 native Screens ×30 Softwareframes /1.273 Weltassertions** PASS,
einschließlich ausgeführtem neuen Sechs-Optionen-/Profilkopie-Marker beider Targets.
Sechs ausgewählte Jobs PASS, beide Launcher-Jobs FAIL: **Adoptium-Java-Metadaten
HTTP403** beim Descriptorbau, vor Installation/Spiel/Offline-Neustart. Kein neuer
Launcher-/Offline-/Distributionnachweis, keine Download-/Prüfschutzabsenkung.
Core im finalen Fixturelauf SKIP; identischer Core-Teilbaum im ersten Lauf
51680012714 / Job159753076186: **219.677 View-/274.248 Milestone-/2.048
Profilchecks** PASS, nicht sieben weitere Suiten. Lokal **170 Quell-/50
CI-Auswahl-/6 Release-Quelltests** PASS. Keine physische/GPU-/Pixel-/Cross-OS-
oder Releaseabnahme. Historische Belege unten gelten nur für ihre alten Stände.
[Bedienung und Grenzen](../unknown-nova/PASSIVE-DISPLAY-OPTIONS.md) · [Exakte Teilbelege/Blocker](passive-display-options.json).
Gesamtprojekt weiterhin unvollständig.

---

# Neuer Sechserblock: HUD-Layout-Workflow

`-` → **HUD Layout** → **Werkzeuge** ergänzt sechs zusammen implementierte Tools:

1. **Karte suchen:** normalisierte ID-/Titel-Mehrwortsuche mit direkter Auswahl,
   Paging und Schutz vor alten Such-/Seiten-/Screen-Callbacks.
2. **Fokusansicht:** nur ausgewählte Musterkarte zeichnen/treffen/snappen;
   keine Live-HUD-Sichtbarkeit oder Aktivierung, Standard bleibt alle12 Muster.
3. **X/Y bearbeiten:** vorhandenen begrenzten numerischen Editor direkt auf dem
   passenden Positionsfeld öffnen, keine zusätzlichen Positionswerte.
4. **Positionskopie prüfen:** andere Karte als Quelle, X/Y/XY-Prozente einfrieren,
   vor/nach separat prüfen und einmalig übernehmen, keine Zwischenablage.
5. **Positionsstandard prüfen:** nur eingebaute X/Y-Standards der Auswahl, keine
   anderen Optionen, Timer, Modulzustände, Tasten oder Profile zurücksetzen.
6. **Revisionsgebundenes Undo/Redo:** maximal64 eigene Positionsänderungen,
   Drags/Pfeile/Zentrieren/geprüfte Kopie/Reset verkettet rückgängig/wiederholen.
   Externe Positionsänderung inklusive ABA verwirft nur die Historie dieser Karte;
   neue echte Änderung verwirft Redo, gleicher Wert nicht. Kein externes Überschreiben.

Weiter **25 Module /12 Layoutkarten /59 explizit additive Profilfelder**, keine
neuen Keys oder automatisches Speichern/Aktivieren. Ansicht/Journal nur am
Layout-Screen-Objekt, kein Profilinhalt. Prozentkopie ist keine Pixelangleichung;
Muster sind keine Live-Kartengrößen/Kollisionsvermeidung. Prüfungen sind eingefroren,
thread-/owner-/quell-/zielrevisionsgebunden und einmalig; gemeinsame UI-Prüfung
verwirft Lifecycle/Fokus/Welt/Resize/Back. Beide Koordinaten vor erstem Write validiert.
Numerische Fremdedits werden nicht nachträglich ins Journal aufgenommen.

**Gemeinsam SUCCESS:** [51613536852](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51613536852),
exakt `2917cc4a499b343c59d24349baa30c45e85f51ee`, alle **acht ausgewählten Jobs**:
beide26.2/26.3-Builds, je **60 native Screens ×30 Softwareframes /1.265
Weltassertions**, beide Linux-Launcher-Produktionswelt-/Offline-Neustartpfade.
Gelesene neue Native-/Weltmarker und Gesamtsummen beider Targets vollständig;
keine zusätzliche Volltext-/Screenshot-Pixelinspektion.

Core auf identischem Teilbaum bereits im ersten Core-Job159521368096 /
Lauf51610459969 bestanden: **88.740 View-/274.248 Milestone-/1.555 Profilchecks**.
Dortiger Gesamtlauf scheiterte am alten256-Eintragsbudget; bewusst endliche320
inklusive exakter319/320/321-/Duplikat-/Pflichtklassenchecks, weiter16MiB/exakte
Namespaces/Pfade/Metadaten/Mixins/kein Default-Testcode. Separater grüner
Lauf51611139835: beide echte Distribution-Installer-/Offline-Probes (kein Spiel).
Core und Distribution im finalen Fixturelauf nicht erneut gezählt, sieben andere
Core-Suiten nicht neu ausgeführt. Native Testkorrekturen: konsumierten Callback
direkt statt active-only Helper aufrufen;60-Screen-Budget120→180s, weiterhin30
Frames je Screen. Fehl-/Teilläufe ausdrücklich in Provenance, nicht als grün gezählt.
Lokal **166 Quell-/49 CI-Auswahl-/6 Release-Quelltests** bestanden.
Kein lokales Java25/Minecraft, keine physische/GPU-/Cross-OS-/Releaseabnahme;
Gesamtprojekt bleibt unvollständig. [Bedienung](../unknown-nova/HUD-WORKFLOW.md) ·
[Exakte Belege](hud-workflow-tools.json).

---

# Neuer Sechserblock: alle sechs Utility-Karten im HUD-Layout

Die bestehende gemeinsame Layoutansicht umfasst jetzt **12 statt6 Karten**:

1. **Inventory Summary:** Drag/Nudge/Snap/Undo mit optionalen Hotbar-/Hauptteil-
   Musterzeilen, aus denselben existierenden Positionssettings.
2. **Keystrokes:** platzierbare Musterkarte mit optionalem getrenntem lokalen
   Bewegungszustand; keine Tasten-/Spielerdaten für die Vorschau.
3. **Session Timer:** platzierbare Musterzeit mit Menü-/Fokusregel-Kennzeichnung,
   keine Abfrage oder Veränderung der laufenden lokalen Zeiterfassung.
4. **World Clock:** optionale nominale Zyklus-/Phasenmuster im gemeinsamen Editor,
   keine zusätzliche Weltuhr-/Dimensionserfassung.
5. **FPS HUD:** optionale Statistik-Musterzeilen, keine FPS-Messung/Report-Sammlung
   durch die Vorschau.
6. **Connection HUD:** Musterlatenz150ms mit inklusiver Anzeige der konfigurierten
   Warnschwelle; ausdrücklich kein echter Ping oder Netzwerkzugriff.

`-` → **HUD Layout**, **Anzeige:** durchschalten. Alle sechs nutzen vorhandene
X/Y-Felder, gemeinsamen geklippten Renderer und vorhandene Maus-/Pfeil-/Raster-/
Karten-Snap-/Undo-Funktionen. **MUSTER** bleibt sichtbar; variable Livekartengrößen
sind nicht identisch mit repräsentativen Mustergrößen, kein Kollisionsversprechen.
Weiter **25 Module /59 explizit additive Profilfelder**, keine neuen Keys,
Aktivierung oder automatische Profilspeicherung. Alle sechs vor gemeinsamen Tests.

Ausstehende Drags verwerfen ausgewählte Darstellungsänderungen und Änderungen
an X/Y jetzt auch bei zwischenzeitlichem Zurücksetzen (**ABA**). Karten-Snapping
friert Positions-/Darstellungsrevisionen aller12 Karten ein; auch geänderte und
zurückgesetzte Ziele verwerfen die Bewegung. Bestehendes Undo behält seinen
Wertkonfliktschutz; **kein** neuer revisionsgebundener Undo-Anspruch. Back/Resize/
Fokusverlust/Auswahl-/Moduswechsel brechen weiterhin ausstehende Bewegungen ab.

**Gemeinsam SUCCESS:** [51594187753](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51594187753),
exakt `9a61dbad91475bcfa3fbd3e6b17fcf78d8e4ecab`, alle **acht ausgewählten Jobs**:
beide26.2/26.3-Builds, je **57 native Screens ×30 Softwareframes /1.251
Weltassertions**, beide Linux-Launcher-Produktionswelt-/Offline-Neustartpfade.
Core unverändert im finalen Fixturelauf übersprungen: erster Lauf51592821392,
Core-Job159462429405 bestand **60.553 View-/274.248 Milestone-/1.555 Profilchecks**
auf identischem Core-Teilbaum. Andere sieben Core-Suiten und separate Distribution
nicht neu ausgeführt. Erster Lauf scheiterte insgesamt an einer26.3-Inventar-
Fixture: aktuelle empfangene Slots wurden mit dem vorherigen HUD-Tick verglichen;
jetzt gleicher Callback nach exakt passender Beobachtung und gegebenen Stacks,
unveränderte36-Lesegrenze/Runtime. Keine Behauptung, der erste Lauf sei grün.
Beide neuen Layout-Native-/Weltmarker und Gesamtsummen beider Targets vollständig
in Check-Annotationen gelesen, keine Volltext-/Screenshot-Pixelinspektion.
Lokal **161 Quell-/48 CI-Auswahl-/6 Launcher-Release-Quelltests** bestanden.
Kein lokales Java25/Minecraft; keine physische/GPU-/Cross-OS-/Releaseabnahme.
Gesamtprojekt bleibt unvollständig. [Bedienung](../unknown-nova/UTILITY-MODULES.md) ·
[Exakte Belege](utility-layout.json).

---

# Neuer Sechserblock: Utility-Module gezielt erweitert

Weiter **25 Module**, alle neuen Utility-Module standardmäßig aus / Hotkey unbelegt.
Dieser Block ergänzt **sechs Verhaltensfunktionen**, keine sechs weiteren IDs:

1. **Inventory Summary:** optionale getrennte Hotbar-/Hauptteil-Summen aus
   denselben36 eigenen Slotbeobachtungen, keine zusätzlichen Inventarzugriffe.
2. **Keystrokes:** optionaler echter lokaler Sprint-/Duck-/Bodenzustand getrennt
   von aktuellen Vanilla-Tastenmappings; keine Eingabesynthese/-aufzeichnung.
3. **Session Timer:** unpausierte Menüs optional ausschließen und/oder Fokus
   verlangen; bisherige Zählregeln bleiben Standard, keine Aktivitätsüberwachung.
4. **World Clock:** optionaler nullbasierter nominaler Zyklus/Tick/Tag-Nachtphase;
   feste Dimensionen verweigern die Phase, keine Licht-/Schlafprognose.
5. **FPS HUD:** optionale Min/Mittel/Max-Auswertung der letzten maximal60
   Client-Tickreports; keine60-Frame-/Sekunden-/Frametime- oder1%-Low-Messung.
   Ungültige Reports altern alte Werte aus; Option/Revision/Disable/Weltgrenze
   löscht den Ring, einschließlich Aus/Ein-ABA.
6. **Connection HUD:** optionale inklusive Latenzschwelle0–5000ms,0=aus;
   unbekannt/negativ bleibt unbekannt, nur eigener empfangener Wert, kein Ping.

**Sieben neue Settings**, alle bisherigen Defaults erhalten. Explizit additive
Profilfelder **52→59**; alte25-Modul-Profile nur bewusst über geprüfte neue Kopie
um sieben eingebaute Defaults ergänzen (alte19-Modul-Profile:25 Felder), keine
Auto-Migration/Aktivierung. Gemeinsame Tests erst nach allen sechs Funktionen.
Disconnect-Assertions wurden aus einer zu frühen Wegpunktprüfung hinter das
wirkliche Schließen der Welt verschoben und prüfen nun befüllte Split-/FPS-Caches;
die frühere Utility-Disconnect-Behauptung ist dadurch für diesen Block präzisiert,
nicht rückwirkend neu bewiesen. Kein neuer Mixin/Donorimport oder Gameplaypfad.

**Gemeinsam SUCCESS:** [51583535652](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51583535652),
exakt `e729e47b4777bbe145d38530a600d175064be4de`, alle **neun ausgewählten Jobs**.
Beide26.2/26.3-Builds, **56.908 Combined-/1.555 Profil-Core-Checks**, je **57 native
Screens ×30 Softwareframes /1.195 Weltassertions**, beide Linux-Launcher-
Produktionswelt-/Offline-Neustartpfade. Andere acht Core-Suiten und separate
Distribution-Probes nicht neu ausgeführt. Beide neuen nativen/Weltmarker und
Gesamtsummen beider Targets vollständig in Check-Annotationen gelesen; keine
Volltextlog-/Screenshot-Pixelinspektion. Lokal **157 Quell-/47 CI-Auswahl-/6
Launcher-Release-Quelltests** bestanden. Kein lokales Java25/Minecraft,
keine physische/GPU-/Cross-OS-/Releaseabnahme; Gesamtprojekt bleibt unvollständig.
[Bedienung](../unknown-nova/UTILITY-MODULES.md) · [Exakte Belege](utility-extensions.json).

---

# Aktuell: sechs eigenständige Utility-Module

Auf ausdrücklichen Nutzerwunsch jetzt **echte separat registrierte Module**, nicht
weitere Historienwerkzeuge. Alle starten **ausgeschaltet / Hotkey unbelegt**:

1. **Inventory Summary:** eigene36 Hauptinventar-/Hotbar-Slots, belegt/frei und
   Itemsumme; keine Container-/Shulker-/Rüstungsinhalte oder Itemaktionen.
2. **Keystrokes:** sieben aktuelle Vanilla-Bewegungstasten; auch automatisierte
   Holds, keine physischen Tasten-/Maus-/Textaufzeichnungen oder Eingabesynthese.
3. **Session Timer:** monotone lokale Aktivzeit dieser Modulperiode in geladener,
   nicht pausierter Welt; Disable/Weltwechsel setzt zurück, keine Persistenz.
4. **World Clock:** empfangene Weltuhr als Minecraft-HH:MM; getrennt vom visuellen
   Time Changer, feste Dimensionen ausdrücklich gekennzeichnet.
5. **FPS HUD:** Vanilla-Client-FPS, kein GPU-Benchmark oder Server-TPS.
6. **Connection HUD:** nur eigene empfangene PlayerInfo-Latenz; unbekannt bleibt
   unbekannt, keine Pings, Adressen, Serverliste oder TPS-Schätzung.

Jetzt **25 kanonische Module** statt19; zwei vorhandene numerische HUD-Positions-
Settings je neuem Modul. **52 ausdrücklich additive Profilfelder** statt34:
12 neue Positionswerte +6 Favoriten. Alte Profile nur über bewusste geprüfte neue
Kopie ergänzen, Defaults/Favorit=false statt aktueller Werte, keine Auto-Migration/
Aktivierung. Neuer Code eigenständig, kein zusätzlicher Mixin/Donorimport.
Die sechs Karten nutzen F1/Nova-Privacy/Clipping, sind aber noch **nicht** im alten
Sechs-Karten-Drag-Editor; kleine Viewports können manuelle Positionierung erfordern.

**Gemeinsam SUCCESS:** [51579173677](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51579173677),
alle **elf ausgewählten Jobs**: beide Builds, **7.338 Combined-/840 Profil-Core-
Assertions**, je **57 native Screens ×30 Frames /1.182 Weltassertions**, beide
Linux-Launcher-Produktionswelt-/Offline-Neustartpfade und beide Distribution-
Installer-/Offline-Probes. Andere acht Core-Suiten nicht neu ausgeführt. Neue
Native-/Weltmarker und Gesamtsummen beider Targets gelesen;26.3-Weltmarkerzeile
im Annotationstail abgeschnitten, keine zusätzliche Volltext-/Pixelinspektion.
Lokal **154 Quell-/47 CI-Auswahl-/6 Launcher-Release-Quelltests** bestanden.
Java25/Minecraft lokal nicht vorhanden. Keine physische/OS-/Releaseabnahme;
Gesamtclient/Launcher bleiben unvollständig.
[Bedienung und Profilhinweise](../unknown-nova/UTILITY-MODULES.md), [exakte Belege](utility-modules.json).

---

# Vorheriger Stand: lokale Respawn-Versuche sicher verwalten

1. **Mehrwortsuche:** normalisierte Suche in ID, gespeichertem Namen, Dimension,
   Blockkoordinaten und Todpunkt-Ergebnis; maximal64 Zeichen, neueste zuerst.
2. **Ergebnisansichten:** alle / Todpunkt aus / angelegt / nicht angelegt /
   Position fehlt; mit Suche kombinierbar, **keine Respawn-Erfolgsklassifikation**.
3. **Volle Details:** eingefrorene ID, Todpunkt-Ergebnis, Name, Dimension und
   Blockposition oder ausdrücklich unbekannt; lesbar auch nach Historienlöschung.
4. **Gefilterter Export:** gesamte Trefferliste separat prüfen und einmalig
   kopieren; ausdrücklicher Kein-Server-Acknowledgement-Header, kein Importformat.
5. **Ein Versuch entfernen:** exakte erfasste Identität separat bestätigen;
   unabhängig gespeicherte Tod-/Wegpunkte und Zielwahl bleiben bestehen.
6. **Verlauf leeren:** vollständige Prüfung auch filterverdeckter Versuche,
   separates Bestätigen; keine Punktlöschung, neue Anfrage oder Modulumschaltung.

Weiter **19 Module /34 additive Profilfelder**, maximal16 RAM-Einträge/8KiB Export.
Keine neuen Settings, Listener, Dateien, Uhren, Scans oder automatischen Anfragen.
Owner-/Client-thread-/Identitäts-/Revisions-/Einmaligkeitsgrenzen sowie native
Fokus-/Welt-/Verbindungs-/Resize-/Back-Grenzen schützen Bestätigungen. Fehlende
Positionen bleiben unbekannt, nicht0/0/0. „Todpunkt angelegt“ bezeichnet den
aufgezeichneten Append, nicht den heutigen Bestand oder eine Serverbestätigung.

**Gemeinsam SUCCESS:** [51572810990](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51572810990),
alle **neun ausgewählten Jobs**: betroffene Core-Suite **6.853 generierte Combined-
Assertions**, beide Builds, je **51 native Screens ×30 Frames /1.124 Weltassertions**,
beide Linux-Launcher-Produktionswelt- und isolierten Offline-Neustartpfade.
Andere neun Core-Suiten nicht neu ausgeführt; Distribution unbetroffen übersprungen.
Neue Tools-/Gesamtmarker direkt aus beiden Runtime-Annotationen gelesen; keine
zusätzliche Volltext-/Screenshot-/Pixelabnahme behauptet. Native Records isoliert
synthetisch; Weltwerkzeuge nutzen drei vorhandene echte gegatete Versuche ohne
neue Testtode/erfundene Beobachtungen. Todpunkte/Book-Revision/Zielwahl, Profilbytes,
Anfragezähler und Modulstatus unverändert. Lokal **150 Quell-/46 CI-Auswahl-/6
Launcher-Release-Quelltests** bestanden. Java25/Minecraft lokal nicht vorhanden.
Keine physische/OS-/Releaseabnahme; Gesamtclient/Launcher bleiben unvollständig.
[Bedienung](../unknown-nova/RESPAWN-HISTORY-TOOLS.md), [exakte Belege](respawn-history-tools.json).

---

# Vorheriger Stand: Sechs lokale Sound-Historienwerkzeuge

1. **Mehrwortsuche:** normalisierte ID-/Blockkoordinaten-Suche, negative Werte
   korrekt abrunden, maximal64 Zeichen.
2. **Sortierung:** neueste / ID / Distanz zu einem ausdrücklich erfassten eigenen
   Standort; `Standort neu` erneuert ihn, kein stilles Mitwandern oder Teleport.
3. **Ereignisdetails:** vollständige eingefrorene ID, Dimension, exakte/Block-
   Position, Gruppenzahl und Alter beim Öffnen; volle Leseansicht mit Seiten.
4. **Ansicht exportieren:** komplette gefilterte Reihenfolge separat prüfen und
   einmalig bestätigen; kein automatisches Kopieren oder Importversprechen.
5. **Eintrag entfernen:** genau die erfasste Historienidentität separat bestätigen.
6. **Historie leeren:** auch filterverdeckte Einträge prüfen; separates Bestätigen
   leert nur die Historie, **nicht HUD-Beobachtungen oder Regeln**.

Weiter **19 Module /34 additive Profilfelder**, maximal32 RAM-Gruppen/8KiB Export,
keine zusätzlichen Listener/Settings/Dateien/Scans oder Akteurs-/Basiserkennung.
Neue/gruppierte/abgelaufene Ereignisse, Lebensdauer-ABA, Fokus-/Weltwechsel,
Resize und Entfernen verwerfen ausstehende Schreib-/Löschfreigaben.

**Gemeinsam SUCCESS:** [51459914782](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51459914782),
alle **acht ausgewählten Jobs**: beide Builds, je **49 native Screens ×30 Frames /
1.089 Weltassertions**, beide Linux-Launcher-Produktionswelt- und isolierten
Offline-Neustartpfade. Neue Sound- und Gesamtmarker aus beiden Runtime-
Annotationen gelesen. **233.399 generierte Sound-Core-Assertions** im vorherigen
Core-Job erfolgreich; dessen Gesamtlauf scheiterte am alten Sofortlöschen-Test.
Nur dieser Weltfixture-Pfad wurde auf die neue separate Bestätigung korrigiert;
Core/Produktionscode unverändert, Core im grünen Folgelauf korrekt übersprungen,
Distribution ebenfalls unbetroffen. Keine zusätzliche Volltext-/Pixelinspektion.
Lokal **146 Quell-/45 CI-Auswahl-/6 Launcher-Release-Quelltests** bestanden.
Java25/Minecraft lokal nicht vorhanden; keine physische/OS-/Releaseabnahme.
Gesamtclient/Launcher bleiben unvollständig. Workflow ab jetzt: **sechs vollwertige
Funktionen implementieren, dann gemeinsam prüfen**, statt Dreierblöcken.
[Bedienung](../unknown-nova/SOUND-HISTORY-TOOLS.md), [exakte Belege](sound-history-tools.json).

---

# Vorheriger Stand: Drei gemeinsame Einstellungswerkzeuge

[settings-browser.json](settings-browser.json): begrenzte normalisierte
Setting-ID-/Titelsuche, kombinierte geänderte Ansicht gegen eingebaute Defaults,
separat bestätigter Einzelreset mit Peer-Erhalt. Bestehender Editor/Resetplan/
volle Werteprüfung statt zweiter Eingabelogik. Weiter19 Module/34 additive
Profilfelder, keine neuen Einstellungen/Dateien/Hooks/Donorübernahmen.
[Bedienung](../unknown-nova/SETTINGS-BROWSER.md).

Gemeinsam **SUCCESS**: [51437661547](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51437661547),
neun ausgewählte Jobs, alle zehn Core-Suiten, beide Builds, je47 native Screens
×30 Frames /1.048 Weltassertions, beide Linux-Launcher-Produktionswelt-/Offline-
Neustartpfade. Native und Gesamt-Weltmarker aus beiden Annotationen gelesen;
separater früher Browser-Weltmarker nicht im Tail, kein zusätzlicher Volltext-/
Screenshotnachweis behauptet. Unbetroffene Distribution übersprungen.
Lokal142 Quell-/44 CI-Auswahl-/6 Launcher-Release-Quelltests bestanden.
Keine physische/OS-/Releaseabnahme; Gesamtclient/Launcher unvollständig.

---

# Vorheriger Stand: Drei explizite Wegpunkt-Koordinatenwerkzeuge

Eigener Nova-Code auf vorhandener64-Punkte-Liste und voller Werteprüfung:
exakte Koordinatenkopie, begrenzter ganzzahliger X/Y/Z-Versatz, explizite nominale
Overworld-/Nether-8:1-X/Z-Kopie mit negativer Abrundung und unverändertem Y.
Neue IDs/Namen, keine Quelländerung/Zielwahl oder Portal-/Geländevorhersage;
Besitzer-/Client-thread-/Revisions-/ABA-/Widget-/Weltkontextgrenzen. Weiter19 Module/
34 additive Profilfelder, keine neuen Settings, Donorübernahmen, Dateien oder Hooks.
[Bedienung und Grenzen](../unknown-nova/WAYPOINT-TOOLS.md).
[waypoint-tools.json](waypoint-tools.json): gemeinsame ausführbare26.2/26.3-Prüfung
[51424322274](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51424322274)
**SUCCESS**, alle neun ausgewählten Jobs. Beide Builds, je46 native Screens ×30
Frames /1.024 Weltassertions und beide Linux-Launcher-Produktionswelt-/Offline-
Neustartpfade bestanden. Betroffene Core-Suite50.547 View-Verträge; andere neun
nicht neu ausgeführt, unbetroffene Distribution übersprungen.
Runtime-Marker aus Annotationen gelesen; genauer26.3-Tools-Text im Tail
abgeschnitten, vollständiger Gesamtmarker sichtbar. Launcherbelege sind benannte
GitHub-Schritte, keine zusätzliche Marker-/Screenshotinspektion.
Lokal137 Quell-/44 CI-Auswahl-/6 Launcher-Release-Quelltests bestanden.
Keine physische/OS-/Releaseabnahme; Gesamtclient/Launcher unvollständig.

---

# Vorheriger Stand: Drei Progress-HUD-Darstellungsoptionen

Eigener Nova-Code: begrenzte50–200-%-Skalierung, drei feste Akzentpaare und
0–100 % relative Panel-Hintergrunddeckkraft. Derselbe Renderer und skalierte
Geometrie in Live-HUD/Progress-Vorschau/gemeinsamem HUD-Editor; Größenrevisionen
und ABA verwerfen Gesten. Weiter19 Module/drei Timer, drei neue explizite
Profilkeys erhöhen die bekannte additive Liste31→34. Keine Donor-Neuübernahme,
stille Migration, Aktivierungs- oder Timeränderung.
[Bedienung und Grenzen](../unknown-nova/PROGRESS-APPEARANCE.md).
[progress-appearance.json](progress-appearance.json): gemeinsame26.2/26.3-Verifikation
[51420499372](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51420499372)
**SUCCESS**, alle neun ausgewählten Jobs. Beide Builds, je45 native Screens ×30
Frames /987 Weltassertions, beide Linux-Launcher-Produktionswelt-/Offline-Neustart-
pfade bestanden. Betroffene Core-Suiten:794 Timer/274.248 Milestone/775 Profile;
andere sieben nicht neu ausgeführt, unbetroffene Distribution übersprungen.
Marker aus beiden Runtime-Annotationen gelesen; Launcherbelege sind erfolgreiche
GitHub-Schritte, keine Inspektion dortiger nicht abrufbarer voller Logdateien.
Lokal132 Quell-/43 CI-Auswahl-/6 Launcher-Release-Quelltests bestanden.
Keine physische/OS-/Releaseabnahme; Gesamtclient/Launcher unvollständig.

---

# Vorheriger Stand: Drei Werkzeuge der vorhandenen Beobachtungsliste

[watch-management.json](watch-management.json): gemeinsame Such-/Presence-Ansichten,
separat bestätigte Entfernung einer erfassten Definition und ihrer UUID-Ereignisse
mit Erhalt fremder Historie sowie erfasste bestätigte Profilverlaufsleerung.
Weiter19 Module/32 RAM-Einträge/64 Ereignisse/31 additive Profilfelder, keine neuen
Abfragen, Dateien, Settings, Renderer oder Module. Nicht empfangen ist kein
Offline-/Vanish-/Staff-Beweis. [Bedienung und Grenzen](../unknown-nova/WATCH-MANAGEMENT.md).
Gemeinsam grün: [51405739601](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51405739601),
neun ausgewählte Jobs, beide Builds, je44 native Screens ×30 Frames /971 Welt-
assertions, beide Linux-Launcher-Produktionswelt-/Offline-Neustartpfade und
betroffene Core-Suiten374.626 Environment/673 Profile bestanden. Andere acht Suiten
nicht erneut ausgeführt; unbetroffene Distribution übersprungen, nicht neu gezählt.
Lokal127 Quell-/42 CI-Auswahl-/6 Launcher-Release-Quelltests.
Keine physische/OS-/Releaseabnahme; Gesamtclient/Launcher unvollständig.

---

# Aktuell: Drei Werkzeuge der vorhandenen Modul-Tasten

[binding-tools.json](binding-tools.json): exakte typisierte Konfliktpartner-
Metadaten mit vollständig umgebrochener Leseansicht, kombinierte Such-/Status-
ansichten und separat bestätigtes Lösen genau einer erfassten Nova-Modultaste.
Vanilla-Optionen statt neuer Dateien/Profilkeys; weiter19 Module/31 additive Felder.
Revisionsgrenzen schützen beobachtete Änderungen, kein fremdes Ereignishistorien-
Versprechen. [Bedienung und Grenzen](../unknown-nova/BINDING-TOOLS.md).
Gemeinsam grün: [51366629172](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51366629172),
neun ausgewählte Jobs, alle zehn Core-Suiten, beide Builds, je44 native Screens
×30 Frames /959 Weltassertions und beide Linux-Launcher-Welt-/Offline-Neustartpfade.
Unbetroffene Distribution übersprungen, nicht neu gezählt. Früher Binding-Weltmarker
nicht im24-KiB-Annotationstail, aber vollständige959er-Weltläufe nach unbedingtem
Fixtureaufruf bestanden; genaue Sichtbarkeitsgrenze im Nachweis.
Lokal123 Quell-/42 CI-Auswahl-/6 Launcher-Release-Quelltests grün.
Keine physische/OS-/Releaseabnahme; Gesamtclient/Launcher unvollständig.

---

# Aktuell: Drei Werkzeuge der vorhandenen Countdown-Timer

[timer-tools.json](timer-tools.json): begrenzte Restzeitkorrektur, separat
bestätigte Besitzer-/Revisionskopie der Vorgabe auf beide pausierten Ziele und
unveränderlicher16-Einträge-RAM-Verlauf echter lokal beobachteter Abläufe mit
bestätigtem Leeren. Keine neuen Module/Profilfelder/Renderer/Persistenz.
Weiter19 Module/drei Timer/31 bekannte additive Profilfelder.
[Bedienung und Grenzen](../unknown-nova/TIMER-TOOLS.md).
Gemeinsam grün: [51362408896](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51362408896),
neun ausgewählte Jobs, beide Builds, je44 native Screens ×30 Frames /950 Welt-
assertions und beide Linux-Launcher-Welt-/Offline-Neustartpfade. Drei betroffene
Core-Suiten bestanden (794 Timer,33.211 Fortschritt,673 Profil); andere sieben
nicht erneut ausgeführt. Unbetroffene Distribution übersprungen, nicht neu gezählt.
Lokal119 Quell-/42 CI-Auswahl-/6 Launcher-Release-Quelltests bestanden.
Keine physische/OS-/Releaseabnahme; Gesamtclient/Launcher unvollständig.

---

# Aktuell: Drei Diagnose-/Sicherheitsfunktionen der vorhandenen Sound-Regeln

[sound-diagnostics.json](sound-diagnostics.json): konkrete-ID-Definitionsprüfung
mit gemeinsamer Ersttreffersuche ohne Zeit-/Cooldownmutation, vollständige
Einzelmuster-Überdeckung und separat bestätigte Besitzer-/Revision-/Welt-gebundene
Ein-Regel-Entfernung. Keine neuen Module/Settings/Listener; weiter19 Module,
16 RAM-Regeln/31 bekannte additive Profilfelder. Kein Audio-/Registry-/Dateizugriff.
[Bedienung und Grenzen](../unknown-nova/SOUND-DIAGNOSTICS.md).
Gemeinsam grün: [50997052745](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50997052745),
8 ausgewählte Jobs, beide Builds, je44 native Screens ×30 Frames /934 Welt-
Assertions, beide Linux-Launcher-Welt- und isolierten Offline-Neustartpfade.
228.232 Sound-Verträge im Erstlauf bestanden; dessen späterer ABA-Zeilen-Fehler
und tatsächliche Produkt-UI-Korrektur sind getrennt dokumentiert. Unveränderte
Core-Suite/unbetroffene Distribution im finalen Lauf übersprungen, nicht neu gezählt.
Lokal115 Quell-/42 CI-Auswahltests grün. Keine physische/OS-/Releaseabnahme;
Gesamtclient/Launcher weiterhin unvollständig.

---

# Aktuell: Drei Erweiterungen der vorhandenen Wegpunktverwaltung

[waypoint-management.json](waypoint-management.json): immutable Listenansichten
nach Erstellung/Name/gleichdimensionaler Entfernung, Besitzer-/Revision-/Welt-
gebundene stabile-ID-Bearbeitung und separat bestätigte erfasste Dimensions-
Löschlisten in denselben bestehenden Screens. Unverändert19 Module/64 RAM-Punkte/
31 bekannte additive Profilfelder. Keine neue Persistence oder automatische Ausgabe.
[Bedienung und destruktiver Umfang](../unknown-nova/WAYPOINT-MANAGEMENT.md).
Gemeinsam grün: [50832189268](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50832189268),
9 ausgewählte Jobs, beide Builds, je44 native Screens ×30 Frames /902 Welt-
Assertions, beide Linux-Launcher-Welt- und isolierten Offline-Neustartpfade.
45.583 ausführbare View-Verträge; andere neun Core-Suiten nicht erneut ausgeführt,
unbetroffene Distribution übersprungen. Lokal111 Quell-/42 CI-Auswahltests grün.
Keine physische/OS-/Releaseabnahme; Gesamtzusammenführung bleibt unvollständig.

---

# Aktuell: Drei optionale Diagnoseanzeigen

[diagnostic-displays.json](diagnostic-displays.json): World Info mit geladenem
Vanilla-Zielblock, Status HUD mit eigenen Luft-/lokalen Feuerticks und Hunger-
warnung, Lichtraster mit deterministischen gemessenen Blocklicht-Extrempositionen.
Keine zusätzlichen Module/Renderer; unverändertes 27-Positionen/Tick-Lesebudget.
Vier default-off Einstellungen, nun31 bekannte explizite Profilergänzungen.
[Bedienung/Grenzen](../unknown-nova/DIAGNOSTIC-DISPLAYS.md).
Gemeinsam grün: [50662666436](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50662666436),
beide Builds, je44 native Screens ×30 Frames /884 Welt-Assertions und beide
Linux-Launcher-Welt-/isolierten Offline-Neustartpfade. Betroffene vier Core-Suiten
im Erstlauf bestanden; anschließender Lichtvergleich-Fixturefehler und reine
Reihenfolgekorrektur separat dokumentiert. Keine physische/OS-/Releasefreigabe;
Gesamtzusammenführung weiterhin unvollständig.

---

# Aktuell: Drei-Feature-Sitzungsblock

[session-tools.json](session-tools.json) dokumentiert gemeinsam implementierte
Sound-Regelbearbeitung/Prioritäten, Sound-Regeltransfer und Definitionstransfer
der Staff-Beobachtungsliste. Original Nova, keine neuen Donorarchive/Frameworks,
Modul-IDs oder Profileinstellungen. Bounded captured previews, atomic append,
keine importierten Beobachtungs-/Staffbehauptungen, kein Audio-/Netzwerkeingriff.
95 lokale Quell-/42 CI-Auswahltests grün.
[CI 50461700741](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50461700741)
alle 8 ausgewählten Jobs grün: beide Builds, je 38 native Screens ×30 Frames /
785 Welt-Assertions, beide Linux-Launcher→Produktionswelt-/Offline-Neustartpfade.
Reine Core-Verträge separat belegt (222595 Sound, 368104 Environment, 316 Profil),
zuletzt unverändert übersprungen; unbetroffene Distribution nicht erneut gestartet.
Frühere 26.3-Callback-Fixturefehler sowie der spätere alte Amethyst-Fixturetimeout
und deren Korrekturen bleiben ausdrücklich dokumentiert. [Bedienung](../unknown-nova/SESSION-TOOLS.md).

---

# Aktuelle Respawn-Erweiterung: lokaler Verlauf und optionaler Tod-Wegpunkt

[respawn-history.json](respawn-history.json) beschreibt die eigene Erweiterung
des bestehenden Auto Respawn: maximal 16 RAM-Versuche, unveränderter Gate-Pfad,
default-off vor Anforderung angehängter Todpunkt, keine Zielwahl/Überschreibung,
native explizite Verlauf-/Clipboard-/bestätigte Wegpunktaktionen und 22 bekannte
optionale Profilergänzungen. Kein Servererfolgs-/Todesursachen-/Killernachweis;
Koordinaten-Screens nicht durch HUD Privacy verdeckt. Lokale 91 Quell-/41
CI-Auswahltests grün. [CI 50396525086](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50396525086)
alle 9 ausgewählten Jobs grün: 3405 Combined-/316 Profilverträge, beide Builds,
je 35 native Screens × 30 Frames / 746 Welt-Assertions, beide Linux-Launcher→Welt-
und netzwerkisolierten Offline-Neustartpfade; unbetroffene Distribution übersprungen.
Historische
Donorquellen/-Hashes in combined-features.json bleiben erhalten; keine neuen
Donorarchive oder Frameworks. Gesamtes Produkt/Launcher weiter unvollständig.

---

# Aktuelle Inventar-Erweiterung: zwei optionale Replenish-Modi

[replenish-modes.json](replenish-modes.json) dokumentiert die eigene Erweiterung
desselben SWAP-Koordinators: vorhandene Offhand-Stapel und beobachtete leere
Hotbar-Slots aus maximal neun flüchtigen exakten Vorlagen, beide standardmäßig
aus, keine unbekannte Slottyp-Inferenz oder Itemdatenpersistenz. Gemeinsame
Drop-/Handtausch-Sperre, aktive Slot-Sperre und Totem-Priorität bleiben klar.
[Lauf 50385767962](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50385767962)
bei `c08f8d5`: alle 8 ausgewählten Jobs erfolgreich, beide Builds, je 34 native
Screens/731 Weltassertionen und beide Launcher-Welt-/Offline-Neustartpfade.
Unveränderter Core aus Lauf 50384525542 bei `5ab0730`: 22.556 Inventar-Regel- und
312 Profilverträge. 88 Quellprüfungen. Explizite Profilergänzung jetzt 21 bekannte
optionale Felder, eingebautes false für neue Modi, keine automatische Anwendung.
Die kontrollierte serverseitige Slot-Leerung ist Fixture, kein Nachweis natürlicher
Verbrauchs-/Totem-Pop-/physischer Eingabe-/externer Server-/Releasefreigabe.

Die folgenden Abschnitte dokumentieren historische Stände und deren Nachweise.

---

# Aktuelle Scanner-Erweiterung: Block ESP / Amethyst

Die eigene Zusammenführung in den vorhandenen `amethyst-scanner`-Eintrag ist in
[block-esp.json](block-esp.json) dokumentiert: drei Default-off-Familien für Lager,
ausgewählte Erze und Spawner, 14 Fundarten, ein gemeinsames Lesebudget/nearest32/
Renderer, sieben Listenfilter und explizite enge Profilkompatibilität. Kein neuer
Donorcode, Renderer, Hook oder Server/Backend. [Lauf 50361510914](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50361510914)
für `3d7eb20`: alle 9 ausgewählten Jobs erfolgreich, 295 Profil-/367.822 generierte
Umwelt-/Scannerassertionen, beide Builds, je 34 native Screens/616 Weltassertionen,
beide Launcher-Welt-/Offline-Neustartpfade. Tiefentest ist keine Durch-Wand-,
Hidden-Serverdaten- oder physische Pixelabnahme; keine Gesamt-/Releasefreigabe.

Die folgenden Abschnitte und ihre Modul-/Prüfzahlen sind historische Nachweise.

---

# Darstellung 0.2.0-port.9 · dreizehn kanonische Einträge

- **Time Changer:** `-` → „Time Changer“ → Details → visuelle Phase **0–23999**, Standard 6000; standardmäßig aus. Separate aus den vorhandenen Welt-Layern gebaute Umgebung, nur zehn freigegebene Kameraattribute (Sonne/Mond/Sterne/Himmel/Nebel/Wolken/Lichtfarben). Kein Überschreiben von Client-/Serverzeit, Gameplay-Umgebung, Rohlicht, Wetter oder Optionen; keine Paketunterdrückung. Feste Zeit/Nicht-Overworld-Himmel unverändert. Cache bei Phasen-/Tickänderung aktualisieren, bei Abschalten/Weltwechsel/Clientende freigeben.
- Donuts eng begrenzte MIT-Kameralösung adaptiert, Clock-API auf **getrennte eigene 26.2-/26.3-Adapter** portiert. Meteor-/LiquidBounce-Zeitvarianten auf einen Eintrag konsolidiert; deren globale Clock-/Paket-/Wettereingriffe nicht übernommen. Drei zusätzliche Pflicht-Hooks (insgesamt sechs exakt allowlist-geprüfte Mixins), kein weiterer Framework-Unterbau. Originalhinweise/Quellhashes/Vergleichsentscheidungen: [environment-features.json](environment-features.json).
- **Lichtdiagnosen bewusst in World Info zusammengeführt**, kein zweites Licht-HUD-Modul: Details → „Lichtraster“ einschalten. Radius **1–4**, Y ±1, **27–243 Positionen**, maximal **27 Positionen/Tick**. Nur Bauhöhen-/geladenen Chunk-Guard passierende Positionen lesen; keine Chunk-Anfragen/Worker. Unveränderliche abgeschlossene Block-/Himmelslicht-Histogramme, HUD zeigt Blocklicht bis inklusive wählbarem Schwellwert 0–15 und nicht verfügbare Positionen. Nach 20 Warteticks neue Messung; bei Spielerblock-/Radiuswechsel neu beginnen, bei Aus/Weltwechsel leeren.
- **Kein Lichtquellen-/Spawn-/Basisnachweis**, keine Donor-Geometrie, Denoise oder großräumiger Chunk-Scanner. Mehrtick-Messung statt atomarem Weltsnapshot; schnelle Bewegung kann Abschlüsse verhindern. Rohlicht/HUD werden durch Time Changer nicht verändert. Koordinaten/Diagnosen können in Aufnahmen sichtbar bleiben.
- **Gemeinsame native Einstellungsseiten** statt überlappender langer Listen: `<` / `>` blättert; gesetzte Werte bleiben erhalten, numerische Eingaben erst mit **Setzen** übernehmen. Nicht gesetzter Eingabetext kann beim Blättern verworfen werden. Native Widget-Bounds/Überlappungen im normalen CI-Viewport und zweite World-Info-Seite geprüft, keine vollständige Kleinstfenster-/DPI-/Narrationsabnahme.
- **[CI 49837657019](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49837657019), Quellstand `c6f2852efa52a42bb3d01ea2b09c8a4011794759`: 6/6 Jobs erfolgreich**, beide 26.2-/26.3-Builds/JAR-Grenzen, dreizehn Suchen, sechzehn native Screens je mindestens 30 Frames und je **215 Welt-Assertions** einschließlich bisheriger Regressionen. Beide PASS-Marker separat aus den Check-Annotationen gelesen. Kameraattribute bei Mittag/Mitternacht/live Setting, Client-/Serveruhren und weiterlaufende Simulation, Serverzeit-Update, Disable/Re-enable und echte Nether-/Rückkehr-/Disconnect-Übergänge geprüft. Vektorfarben als unveränderliche Testwerte erfassen; Nether-Vergleich im gleichen Clienttask, nicht über natürlich veränderliche Vanilla-Biom-/Nebelticks hinweg.
- Lichtraster im echten geladenen Einzelspieler unabhängig nachgerechnet, Radiuswechsel/243er-Grenze/27er-Tickbudget, Toggle-/Disconnect-Cleanup und native Seitenaktion geprüft. **32.365 neue reine Core-Clock-/Lichtraster-Assertions**, überwiegend generierte synthetische Positionen/Lichtkombinationen, keine 32.365 Gameplay-Szenarien. Direkt und verpflichtend über Gradle check. Lokal **34 Client-Python + 124 Launcher-Python** grün; Java-/Spieltests unter CI-JDK25, kein lokales Java. Diagnose-Screenshots nicht bildlich geprüft; kein Pixel-/GPU-/physischer Eingabenachweis.
- **Profilkompatibilität:** Neue Time-/Lichtraster-Settings erweitern das exakte Layout. Profile aus port.8 und früher werden ohne Teilanwendung abgelehnt, nicht migriert. Vorhandene Dateien beim fehlgeschlagenen Laden unverändert; neues Profil unter neuem Namen speichern. Neue Einstellungen/Favoriten werden Teil des bestehenden Settings-/Timerdauer-Snapshots; keine aktiven Module, Welt-/Visualclock-Caches oder Messdaten speichern.
- **Lizenzkonsistenz korrigiert:** Die bestehende Root-/Mod-`LICENSE` ist AGPLv3 und bleibt unverändert. Neue eigene Hinweise/Metadaten und zuvor falsche Gesamtpaket-GPL-Aussage daran angeglichen; MIT-/GPL-Donorhinweise und Lizenztexte bleiben erhalten, kein pauschales Umlizenzieren von Donorcode. Enthaltene Lizenzen auch an der JAR-Grenze prüfen.
- Weiter offen: erweiterter Donut-Light-Debug-Scanner/Appearance-/Keybind-Modi und übrige Module; kundenspezifische Dimensionen/Datapacks/Fremdmods, alle GUI-Skalierungen, physische Eingabe/Bild/Hardware, externe Server/Anti-Cheat, Plattform-/Gesamt-/Releaseabnahme. **Kein vollständiger Donorport oder Produktionsrelease.**

Alle nachfolgenden Abschnitte sind historische Nachweise ihres jeweiligen Quellstandes.

---

# Sound Detector 0.2.0-port.8 · zwölf kanonische Einträge

- **`-` → Suche „Sound Detector“ → Details → Sound-Verlauf**. Standardmäßig aus. Eigener Vanilla-Soundlistener, kein neuer Mixin/Packet-Hook oder Donorframework. Blockgeräusche und optional Entitykategorien, Reichweite 1–128 (Standard 64), zusätzlich durch Vanilla-Melderadius begrenzt.
- Eigene Nova-HUD-Karte mit maximal vier Zeilen; nativer paginierter Verlauf, maximal 32 RAM-Einträge. Gleiches Sound-ID/Blockfeld innerhalb 250 ms gruppieren (Zähler maximal 999), Ablauf 1–30 Sekunden (Standard 8). Verlauf leeren ohne Playback abzubrechen. F1 blendet HUD aus; Deaktivieren/Weltwechsel entfernt Listener und leert Beobachtungen.
- **Lokale räumliche Soundmeldungen sind kein Spieler-/Basisnachweis.** Eigene Geräusche möglich. Keine Actor-Identität, Weltabfrage, Regeln/Zonen/Evidence-Engine, Marker, Chime, Soundblockierung oder persistierter Verlauf. Kein vollständiger Donut-Sound-Detector. Stumme/unterdrückte logische Ereignisse werden nicht garantiert erfasst; kein Nachweis physisch hörbarer Lautsprecherausgabe.
- **[CI 49831778642](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49831778642), Quellstand `58c1f839386007ee7e221c70abde3de304fbb7b1`: 6/6 Jobs erfolgreich**, beide Builds/JAR-Prüfungen und Laufzeittests für 26.2/26.3. Zwölf Modulsuchen, fünfzehn native Screens je mindestens 30 Frames, je **182 Welt-Assertions** einschließlich bestehender Regressionen. Beide Foundation-/World-PASS-Marker aus Check-Annotationen separat gelesen.
- Neue reale `/playsound`-Tests im entbehrlichen Einzelspieler: unabhängiger zweiter Vanilla-Listener bestätigt auch verworfene Ereignisse; aktiviert/deaktiviert, Position, Reichweite, Kategorie, Verlauf-UI/leeren, tatsächlicher monotoner Ablauf, HUD/F1, erneute Registrierung ohne Duplikat und Disconnect. Keine manuell ausgelösten Modulcallbacks als Playback-Nachweis.
- **215.655 neue reine Core-Assertions**, vorwiegend generierte Distanzkombinationen, außerdem Gruppierung/Cap/Expiry/Clock-/Thread-/Snapshot-Grenzen; direkt und verpflichtend über Gradle check. Keine 215.655 Gameplay-Szenarien. Lokal **30 Client-Python + 124 Launcher-Python** grün. Java-/Spieltests unter CI-JDK25, kein lokales Java. Screenshots als Diagnosen, hier nicht bildlich geprüft.
- **Profilkompatibilität:** Das exakte Settings-/Favoritenlayout ist um Sound ergänzt. Alte port.7-Profile werden sicher abgelehnt, nicht teilweise geladen oder automatisch migriert. Alte Dateien bleiben beim fehlgeschlagenen Laden unverändert; für diesen Stand ein neues Profil unter neuem Namen speichern. Formatnummer 1 allein garantiert keine Layoutkompatibilität. Sound-Settings/Favorit sind speicherbar, Beobachtungen niemals.
- Herkunft/Quellhashes/Teilumfang: [sound-detector.json](sound-detector.json). Physische Eingabe/Audio-/GPU-/Bild-/Fremdmod-/externer Server-/Anti-Cheat-/Plattform-/Releaseabnahme weiterhin offen; übrige Donor-Funktionen nicht als erledigt erklärt.

Die folgenden Abschnitte dokumentieren ältere Quellstände; ihre Modulzahlen und Testergebnisse sind historisch.

---

# Lokale Profile 0.2.0-port.7 · weiterhin elf Module

- Ein gemeinsamer eigener Nova-Profilweg statt paralleler Donut-/Meteor-/LiquidBounce-Konfigurationen: **`-` → Profile** oder `/nova profiles`. Verglichene Quellen/Hashes/Lizenzen und genaue Grenzen: `provenance/local-profiles.json`. Keine Donor-Serializer oder Remote-Konfigdienste übernommen.
- Bewusstes Speichern/Laden/Löschen und **Alle aus** jeweils mit zweiter Bestätigung. Snapshot enthält aktuelle Boolean-/Ganzzahl-/Dezimal-Settings, Favoriten und drei konfigurierte Timerdauern, damit optional auch manuelle Fortschrittswerte/HUD-Position. **Keine Aktivierungen, Rest-/Laufzeiten, Keybinds oder Kontodaten.** Kein automatisches Laden beim Start oder Speichern beim Beenden.
- Laden nur mit allen Modulen **DISABLED/fehlerfrei** und pausierten Timern. Gesamten Schlüssel-/Typ-/Werteumfang vor Änderungen prüfen; Fehler werden nicht automatisch zurückgesetzt, aktive Module nicht heimlich deaktiviert. Erfolgreiches Laden setzt Timer auf ihre volle gespeicherte Dauer zurück und lässt alles aus/pausiert.
- Eigener Formatstand 1 in `config/unknown-nova/profiles/*.nova-profile`: maximal 32 Profile, 64 KiB je Datei, einfache ASCII-Namen bis 32 Zeichen. Directory-relative NOFOLLOW-Zugriffe, Prüfung regulärer Dateien/Verzeichnisidentität, kooperierende Schreibsperre, gestagte atomare Umbenennung. **Nur Dateisysteme mit SecureDirectoryStream unterstützt**; andernfalls sichere Fehlermeldung statt unsicherem Fallback. Keine Windows-/macOS-/Power-Loss-/Same-User-Angreifer-Gesamtfreigabe oder Verschlüsselung.
- **[CI 49827400171](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49827400171), Quellstand `8e27428b6f5d728ad29acfd28bd9d9e21b7f209d`: alle sechs Jobs erfolgreich**, 26.2/26.3 Builds/JAR-Grenzen, elf Suchen, dreizehn native Screens je 30 Frames und je **167 Welt-Assertions**. Profil-UI-Roundtrip mit echten Dateien, Bestätigungen, exakter Settings-/Favoriten-/Dauerwiederherstellung und Ablehnung bei aktiven Modulen; bisherige Inventar-/Zoom-/HUD-Regressionen grün.
- **81 neue Core-Profil-/Dateisystem-Assertions**, direkt und über Gradle check; reale temporäre Linux-Dateien einschließlich Größen-/Typ-/Namens-/Symlink-/Lock-Grenzen, frische Fixture-Instanz und Fehlerzustandswahrung. Kein tatsächlicher Betriebssystem-/Spielprozess-Neustart daraus abgeleitet. Lokal **28 Client-Python + 124 Launcher-Python** grün. Diagnose-Screenshots nicht bildlich geprüft.
- Noch offen: native Dateisystem-/Plattform-/physische Eingabe-/vollständige UI-/Bildabnahme und übrige Donor-Funktionen. Profilmetadaten, Keybind-Snapshots, Fremdformat-/Pfadimport/-export, Remote-Konfigurationen, Autosave und Schema-Migration nicht implementiert. **Kein vollständiger Client-Port oder Produktionsrelease.**

Die folgenden älteren Session-only-/Profil-offen-Aussagen gehören zu ihren damaligen Quellständen; die neue explizite Profilfunktion ersetzt kein automatisches Speichern.

---

# Progress-Erweiterung 0.2.0-port.6 · weiterhin elf kanonische Einträge

- Bestehenden **Progress-Timers-Eintrag** um Donuts manuelle Stufen 0–3, Fundzähler 0–999999 und normalisierte HUD-Position ergänzt. **Kein doppeltes Modul**, dieselben drei Countdown-Instanzen. Quellen/Hash-/MIT-/Abhängigkeitsentscheidung: `provenance/progress-milestones.json`.
- Eigener nativer Nova-Editor: `/nova timers` → **Fortschritt**, Stufentasten/Fundzahl/X-/Y-Prozent, Positionsreset und **Vorschau auch bei ausgeschaltetem Modul**. Eigene dunkle/violette Karte mit Stufen, drei Timern und Zähler. Keine Donor-Shader/-Texturen/-Widgets; Position über Prozentwerte, kein Drag-/Scale-Editor.
- Fortschritt/Funde sind **manuell, nur diese Sitzung**; keine automatische Basiserkennung/Dimensionsprogression oder Profildatei. Werte-/Positionsänderungen aktivieren das Modul nicht und starten/resetten keine Timer. Positionsreset erhält Stufen/Zähler. Modul-Aus und Weltobjektwechsel pausieren Countdowns wie zuvor; manuelle Werte bleiben für die Sitzung erhalten. HUD übernimmt F1-Bedingung.
- **[CI 49818290460](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49818290460), geprüfter Quellstand `7daa1553424b91a81a7b7361af6ab0bd0820e187`: alle sechs Jobs erfolgreich**, 26.2/26.3-Builds/JAR-Grenzen, elf Suchen, zwölf native Screens je mindestens 30 Frames und je **146 Welt-Assertions**. Editor-Schaltflächen/programmatische Eingabefeldwerte, Invalid-Rejection, deaktivierte Vorschau, Positionsreset, echte HUD-Frames/Bounds/F1 und Disconnect geprüft. Vorherige Inventar-/Zoom-/World-Info-Regressionen ebenfalls grün.
- **32.720 neue Core-Assertions** direkt und verpflichtend über Gradle check: vorwiegend generierte HUD-Bounds für Viewport-/Prozentkombinationen, nicht einzelne Gameplay-Szenarien und kein nativer Editor-/DPI-Nachweis aller Größen. Zusätzlich Validierung, Timerunabhängigkeit, getrennte Sessioninstanzen und Threadgrenze. Lokal **26 Client-Python + 124 Launcher-Python** grün.
- Weiter offen: automatisches Erkennen (nicht implementiert), Profile/Persistenz, Donor-Grafik-/Drag-/Scale-Modi sowie physische Eingabe, vollständige visuelle/GUI-Skalierungs-/Fremdmod-/Hardwareabnahme. Diagnose-Screenshots kein Bildvergleich; hier nicht visuell geprüft. Kein vollständiger Donut-/Meteor-/LiquidBounce-Port, keine Gesamt-/Releasefreigabe.

Die folgenden älteren Angaben sind historische Nachweise ihres jeweiligen Standes.

---

# Neuer Ansichtsblock 0.2.0-port.5 · elf kanonische Einträge

- **Zoom:** Meteor-/LiquidBounce-Zoom zu einem Kamera-FOV-Teilmodul konsolidiert. Modul bewusst aktivieren und standardmäßig **C halten** (in Vanilla-Steuerung änderbar). Faktor 1–16, Standard 4; optional dauerhaft bei aktivem Modul statt Halten. Kein gespeichertes FOV-/Maus-/HUD-Setting ändern, keine Scroll-Unterdrückung, kein Cinematic-/Glättungsmodus. Bei GUI, fehlendem Fokus/Pause oder ohne Welt unverändert delegieren.
- **World Info:** eigenes Nova-HUD mit abgerundeter dunkler Karte, Blockkoordinaten, optionaler Overworld-/Nether-XZ-Umrechnung und lokalen Block-/Himmelslichtwerten. Negative Koordinaten korrekt abrunden. Nur bereits geladene Chunks lesen, keine Welt-/Licht-/Positionsänderung. Kein Donut-Light-Debug-Scanner oder Spawn-Sicherheitsversprechen. **Koordinaten bleiben in Aufnahmen sichtbar; HUD Privacy blendet dieses separate Element nicht aus.** Warnung in Details.
- Beide starten aus und werden bei Weltobjektwechsel deaktiviert; HUD-Snapshot beim Abschalten/Disconnect leeren. Eigene Nova-Basis, keine weiteren Donorframeworks. Genau ein neuer Pflicht-Kamerahook, insgesamt drei allowlist-geprüfte Mixins. Herkunft/Hashes/Lizenzen/Teilumfang: `provenance/view-features.json`.
- **[CI 49799811838](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49799811838), Quellstand `6da0cc7b61b7dd9329d16836d9e1930b1fbb7f3c`: alle sechs Jobs erfolgreich.** Beide Zielversionen 26.2/26.3 bauen und bestehen JAR-Grenzprüfung, elf Modulsuchen, zehn native Screens je mindestens 30 Frames und je **136 Assertions** in einer frischen Einzelspielerwelt. Bestehende Inventar-/Server-/Itemerhalt-Regressionen bleiben grün.
- Spieltest: tatsächlicher Kamera-Hook bei synthetisch gehaltenem C, FOV-/Mausoptionen unverändert, GUI-/Loslassen-Gates; HUD-Frames, tatsächliche Koordinaten/Lichtwerte, optionale Zeilen sowie synthetisches F1 aus/an und echtes Disconnect-Cleanup. **8.873 neue reine View-Assertions** (generierte Kombinationen, keine einzelnen Spielszenarien) direkt und über Gradle check. Lokal **24 Client-Python + 124 Launcher-Python** erfolgreich.
- Erstes Welt-Testkompilieren scheiterte am entfernten `Options.hideGui`-Feld; auf echten synthetischen F1-Eingabeweg umgestellt, frischer Gesamtlauf oben grün. Diagnose-Screenshots liegen als CI-Artefakte vor, wurden hier wegen gesperrtem Storage-Download nicht bildlich geprüft. Keine Pixel-/physische Tastatur-/GPU-/Fremdmodabnahme, keine Releasefreigabe. Übrige Donut-/Meteor-/LiquidBounce-Module und Modi bleiben offen.

Alle folgenden Abschnitte sind historische Nachweise ihres jeweiligen Quellstandes.

---

# Neuer Nachweis: entbehrliche Einzelspieler-Testwelt (weiter 0.2.0-port.4)

**[CI 49743898567](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49743898567), Quellstand `977c6471e3291d730809bc27e950407b687c30eb`: alle sechs Jobs erfolgreich.** Beide Zielversionen **26.2 und 26.3** bestehen zusätzlich zum bisherigen No-World-Smoke jeweils **116 Welt-Assertions**. Beide PASS-Marker je Runtime-Job wurden in den Check-Annotationen nachgelesen. Keine neuen Module in diesem Prüfschritt.

- Tatsächliche Vanilla-SWAPs aus normalen Nova-Clientticks, mit separaten Prüfungen des autoritativen integrierten Servers: Totem aus Hauptinventar/Hotbar, belegte Offhand standardmäßig erhalten bzw. Schild bei Opt-in zurücktauschen, ausgewähltes Haupt-Hand-Totem erhalten.
- Echte verbindungsgebundene ItemStacks: Mengen-/Komponentenvergleich, benannte Reserve ablehnen, Replenish 4/64 tauschen und benannten 64er-Stapel erhalten; Gesamtmenge **132** serverseitig unverändert.
- Tatsächliches Nova-Fenster und synthetisch gehaltenes Benutzen blockieren Aktionen; Tick-Beobachter bestätigt höchstens einen Versuch/Tick, Totem-Priorität und anschließendes Replenish ohne Verhungern.
- Synthetisches Minus-Eingabeereignis öffnet Nova im Titel und in der Welt. Screenshots als CI-Diagnose gespeichert, **kein Bildvergleich oder physischer Tastaturnachweis**. Tatsächlicher Disconnect deaktiviert beide Inventarmodule und Fullbright, pausiert einen nachweislich laufenden Timer; keine Modulfehler.
- Test nur mit `-PworldSmoke=true`, eigener Build-/Run-Pfad und NOT-A-RELEASE-Archiv; Testklassen im Default-JAR verboten. Ausschließlich frische entbehrliche Einzelspielerwelt, kein eigener Backend-/dedizierter Server-/Servermod-Release. Fabric 26.2 bietet keine neueren Paket-Barrieren: echte Ticks abwarten und Serverzustand separat prüfen, keine Bestätigung vortäuschen.
- Weiter offen: Totem-Pop/Schaden/Kampf, externe Server/Lag/Abweisungen, geöffnete Container/nichtleerer Cursor/Fokusverlust/Dimension/zweite Welt, übrige Module im Spiel sowie HUD-/Lightmap-Bildabnahme, Hardware/Windows/macOS und Release. **Kein Schutzversprechen vor Tod/Itemverlust und keine Gesamtfreigabe.**

Lokal **22 Client-Python- und 124 Launcher-Tests** erfolgreich; Java-/Spieltests unter CI-JDK 25. Quellen und präzise Abgrenzung: `provenance/inventory-features.json` → `disposable_world_evidence`. Die folgenden älteren Abschnitte bleiben historische Nachweise ihres jeweiligen Standes.

---

# Aktuelle Fortsetzung: Inventarblock 0.2.0-port.4

**Auto Totem** (Donut/Meteor/LiquidBounce) und **Auto Replenish** (Meteor/LiquidBounce) sind als konservative Teilumfänge auf einer eigenen gemeinsamen Vanilla-SWAP-Koordination implementiert; neun kanonische Einträge insgesamt. Keine fremden Inventarframeworks, eigenen Paketmodi, Blickwinkel-/Slotspoofing-, Pickup-/Throw-Klickfolgen, Schadensprognosen oder neuen Mixins. Herkunft/Hash-/Lizenz-/Funktionsentscheidungen: [inventory-features.json](inventory-features.json). Nicht volle Gleichwertigkeit mit den Donor-Modulen behaupten.

Frische [CI 49740535806](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49740535806), Quellstand `7af452bb6864265ffa8a031c6d827c290d76e0ff`: alle sechs Jobs erfolgreich, beide Builds/JAR-Grenzen, neun Module, acht Screens und 9.878 neue generierte Planer-/Guard-/Budget-Assertions (keine einzelnen Gameplay-Szenarien). Ältere Nachweise unten bleiben historisch. Geprüfte Planer/Budgets, Leerstapel-Guards und ein No-World-Start beweisen keine tatsächlichen Inventartransaktionen oder Serverannahme und verhindern nicht garantiert Itemverlust/Tod. Normale ItemStack-Komponenten sind verbindungsgebunden; nichtleere Runtime-Vergleiche bleiben ausdrücklich einem echten Welt-Test vorbehalten, keine Registry-Bindung vorgetäuscht.

---

# Vorherige Fortsetzung: visueller Block 0.2.0-port.3

Zwei weitere kanonische Teilmodule: **Fullbright** (Gamma-only) und **HUD Privacy** (ausgewählte ganze HUD-Layer ausblenden). Jetzt sieben Einträge und genau zwei freigegebene Render-Mixins: PlayerOutlineMixin sowie LightmapGammaMixin. Keine gespeicherten Gamma-Optionen, Trankeffekte, Inventar-/Scoreboard-Daten oder Weltzeit geändert. Privacy ist **kein umfassender Name-/Anonymitätsschutz**: Chat/Hände/Inventar bleiben sichtbar. Quellen, Hashes, Lizenz- und Funktionsgrenzen stehen in [visual-features.json](visual-features.json). Kein fremder Blur, Namenssanitizer, Shader oder Clientframework importiert.

Die Nachweise des Fünf-Modul-Blocks unten sind historisch; für die Fortsetzung werden eigene Nachweise geführt. [CI 49736044719](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49736044719), Quellstand `3ef0e16a6940b495b717aaec9467cd0fdf9745e9`: alle sechs Jobs erfolgreich. Erweiterte Prüfabdeckung: sieben Einträge/default-off, sechs native Screens je 30 Frames, Lightmap-Mixin-Laden, Gamma-Bridge/Settings ohne Optionsänderung sowie selektive HUD-Delegation und simuliertes Cleanup. Das ersetzt keinen tatsächlichen Welt-/GPU-/F1-/Anonymitätsnachweis.

---

# Vorheriger kombinierter Modulblock 0.2.0-port.2

Die frühere Null-Port-Grenze unten ist **historisch**. Aktuell sind fünf kanonische Teilmodule registriert: Timer sowie Sprint, Auto Tool, Auto Respawn und Player ESP. Quellen/Hashes, Funktionsgrenzen und GPL-Herkunft der vier neuen Zusammenführungen: [combined-features.json](combined-features.json). Noch offene Donut-/Meteor-/LiquidBounce-Funktionen: [module-worklist.json](module-worklist.json). Kein vollständiger Clientimport, keine automatisierte Namensgleichheits-Fusion und keine fremden Laufzeitframeworks.

Die Oberfläche ist eigene native Zeichen-/Widgetlogik im Donut-inspirierten Stil, ohne fremde Assets. Neu ist genau ein allowlist-geprüfter lokaler Player-Outline-Mixin. Die Paketprüfung lässt nur eigene Klassen, konkrete Metadaten/Sprachdateien und erhaltene Lizenzhinweise zu. Das beweist weder vollständige Donor-Gleichwertigkeit noch In-World-Funktion. Frische CI-Nachweise werden getrennt von den älteren Timer-Nachweisen geführt.

---

# Aktuelle Einzelport-Entscheidungen

Der Nutzer hat denselben Donut-Stand erneut als ZIP auf `main` hochgeladen und die Vorgabe präzisiert: begrenzte abgeleitete Bestandteile sind akzeptabel, aber nicht als Clientbasis. Der Upload bleibt als **Referenzarchiv**; keine Gradle-Abhängigkeit und kein vollständiger Donor-Quellbaum. Das alte Audit unten ist ein historischer Ausschlussstand, nicht automatisch die heutige Einzel-Freigabeliste.

Aktuelle Datei-/Hash-/Lizenz-/Abhängigkeitsentscheidungen: **[donut-ports.json](donut-ports.json)**. Erster ausgewählter Teil: MIT-Countdown-Parsing und monotones Timerverhalten. Gemeinsame Donor-Konfiguration, gesamter Workspace, Renderer, Builder und Scanner nicht importiert. Eigene UI-/HUD-Integration; MIT-Lizenz als `unknown-nova/LICENSE_donut`. Ein Scannerfund oder fehlender Name ist weiterhin kein Herkunftsbeweis.

---

# Historischer Foundation-Ausgangsstand (vor den dokumentierten Ports)

## Was gelöscht wurde

Die vorherige Clientimplementierung einschließlich Basis, Erweiterungen, Mixins, Renderer/UI, Ressourcen und zugehöriger Tests ist nicht mehr Bestandteil des aktiven Projekts. Auch ihr Archiv ist entfernt. Die damals mitgelieferte Donut-Referenz enthielt ihrerseits ausdrücklich abgeleitete Workspace-/Widget-/HUD-/Builder-/Scannerbestandteile; deshalb wurden auch dieser gemischte Baum und sein Archiv entfernt. Nicht lediglich Namespace/Branding geändert.

Die Git-Historie und öffentliche Alt-Releases wurden nicht umgeschrieben. Alte veröffentlichte Binärdateien sind keine unabhängige Foundation. Der aktuelle Launcher weist ihre Schema-1-Distributionen zurück; bereits veröffentlichte alte Launcher werden dadurch selbstverständlich nicht nachträglich verändert.

## Audit statt Import

`donut-audit.json` enthält Identität des entfernten Ausgangsstands, Dateipfade, Größen, SHA-256 und explizite Alt-Herkunftsmarker. **Jede Datei steht auf `import_approved: false`.** Der Datensatz enthält keinen importierten Donor-Quellcode. Ein Flag ohne Fundstelle ist keine Freigabe und kein Beweis eigenständiger Herkunft. Transitive Abhängigkeiten, Entstehungsgeschichte und Lizenzen müssen vor einem späteren Port einzeln geprüft werden.

## Neue Implementierung

`unknown-nova/core` und `unknown-nova/fabric` wurden unabhängig neu geschrieben. Default-JAR: nur eigener Java-Namespace, Fabric-Metadaten und eigene GPL-Lizenz; keine übernommenen Renderer, Schriften, Bilder oder UI-Widgets. Native Minecraft-Widgets werden über die Ziel-API benutzt. Referenzbäume sind keine Gradle-Abhängigkeiten. Keine Donor-Module registriert und keine automatische Migration alter Einstellungen.

Die CI prüft explizit Paket-/Ressourcengrenzen und null deklarierte Ports. Das erkennt versehentliche Vermischung; es kann keine versteckte Kopie unter neuem Namen juristisch oder semantisch ausschließen. Allgemeine APIs, Buildwerkzeuge und Plattformabhängigkeiten sind von der eigenständigen Clientimplementierung zu unterscheiden.

## Verbleibende Referenzen

Meteor, LiquidBounce und LiquidLauncher bleiben als Referenzen beziehungsweise tatsächliche Launcherbasis vorhanden. Ein zusätzlicher Namens-/Textscan der drei verbliebenen Archive fand keine expliziten Alt-Herkunftsmarker in Pfaden und geprüften Textdateien; **kein vollständiges Herkunftsaudit und keine Modul-Importfreigabe**. Deren eigene Lizenzen bleiben unverändert. Der Launcher wird nicht mit dem entfernten Client verwechselt oder gelöscht.

## Vor einem Port erforderlich

1. Originaldatei plus transitive Abhängigkeiten und Ursprung nachvollziehen.
2. Abgeleitete Altkomponenten ausschließen; nötige Funktionen gegebenenfalls neu implementieren.
3. Lizenz und Hinweise des tatsächlich übernommenen Codes erhalten.
4. Pro Funktion kanonische Nova-Identität bestimmen; unterschiedliche Implementierungen nicht allein nach Namen vereinigen.
5. Beide Zielversionen kompilieren sowie Lifecycle, Fehlerbereinigung und tatsächliches Spielverhalten prüfen.
6. Erst danach eine dokumentierte Einzel-Freigabe und Integration. Keine pauschale Donut-/Meteor-/LiquidBounce-Freigabe aus der Buildmatrix ableiten.

- [Gameplay-Displays](gameplay-displays.json): optionale Erweiterungen von Zoom, Status HUD und TNT Timer; fünf explizite Profilergänzungen, genaue gemeinsame CI-/Fixturehistorie.
