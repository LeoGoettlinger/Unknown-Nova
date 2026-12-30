> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Published beta: 0.2.0-beta.1

## Arbeitsstand: echter LiquidLauncher-UI-Fork

Die alte Nova-App-Oberfläche ist entfernt. Der ZIP-basierte `App → Window → MainScreen`-Pfad ist aktiv; ursprüngliche Start-/Instanz-/Login-/Settings-/Log-Komponenten wurden auf Nova verdrahtet. Kein eingebettetes NovaWorkspace, kein LiquidBounce-Client-/Premium-/Avatar-/Logdienst. Bestehende Mod-/Pack-Sicherheitslogik lebt ausschließlich als Client-Einstellung weiter. [Fork-Nachweis](LIQUIDLAUNCHER-FORK.md) · [Windows-Signierung: vorbereitet, nicht abgenommen](WINDOWS-SIGNING.md).

Lokal:145 Node-Tests einschließlich40 client-kompilierter DOM-Abläufe bestanden; UI-Produktionsbuild und npm-Audit bestanden. Native Drei-OS-Abnahme dieses neuen Stands steht aus. Historische Beta unverändert; kein neuer Release.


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

## Unreleased launcher follow-up: Inject removed

The development launcher no longer includes the Inject tab, process-selection
view or local process scanner. Its `nova_minecraft_processes` IPC command and
core classifier are removed, along with the launcher's unused direct `sysinfo`
dependency. Minecraft's memory/architecture dependency stays intact. Regular
install/play/stop, accounts and offline profiles remain separate and unchanged.
Native smoke checks now require the removed command to fail as unknown; this is
not merely a hidden button or an offline-only rejection. UI regression checks
cover the six remaining pages and the regular launch action.

This change is **not included in the published 0.2.0-beta.1 assets**. No release
is overwritten or requested by this change. Historical Inject references below
describe older snapshots, not the current development feature set. Local results and hosted-validation limits for this follow-up are recorded in
[VALIDATION.md](VALIDATION.md).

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
Commits/Scopes dokumentiert. Frühe Fehl-/Abbruch-/Skip-Läufe bleiben solche. [Bedienung/Grenzen](JAVA-CATALOG.md) ·
[Exakte Teilbelege](../provenance/launcher-java-catalog.json). Gesamt-/Konto-/physische-/Signierungs-/Releaseabnahme
bleibt offen.

---

# Unknown Nova Launcher – aktueller Abschlussstand

**Der Launcher ist noch nicht vollständig abgeschlossen.** Die neueste Nutzerentscheidung verlangt parallel ein unabhängiges Clientgrundgerüst; der frühere Modulstopp ist damit für diesen Neubau aufgehoben. Diese Übersicht trennt Implementierung, automatisierte Nachweise und offene Eigentümerabnahmen; die langen Abschnitte in `VALIDATION.md` sind historische Einzelstände.

## Vorrangiger Stand: unabhängiger Client nach dem Reset

- Launcher/LiquidLauncher bleibt erhalten. Neue Clientdistributionen benötigen **Schema 2**; Schema 1 wird beim Katalog-/Installations-/Startpfad abgewiesen, nicht still migriert. Bestehende Benutzerdateien bleiben erhalten. Öffentliche Altpreviews und bereits installierte alte Launcher werden dadurch nicht nachträglich verändert.
- Eigene Nova-Basis inzwischen bei **0.2.0-port.9 mit 13 kanonischen, überwiegend begrenzten Feature-Implementierungen**, nicht bei einem vollständigen Donut-/Meteor-/LiquidBounce-Port. [Client-CI 49837657019](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49837657019), Quellstand `c6f2852efa52a42bb3d01ea2b09c8a4011794759`: beide getrennten 26.2-/26.3-Builds/JAR-Grenzen, 16 native Screens und je 215 Welt-Assertions grün. **Dieser abgeschlossene Clientlauf ist kein Nachweis der Installation/des Updates/Starts dieser neuen Clientartefakte über den Launcher**; der nachfolgend implementierte Launcherpfad braucht seine eigenen Nachweise. [Aktueller Clientstatus](../unknown-nova/STATUS.md), [offene Module](../provenance/module-worklist.json). Alte Launcher-/Spieltests bleiben getrennt.
- Client-/Preview-/Launcher-Publikationsworkflows während des Neustarts ausdrücklich fail-closed. Keine alten Releaseartefakte automatisch als neue Basis verteilen.
- Aktuelle lokale Resetprüfungen: 144 Node + 124 Launcher-Python + 8 neue Foundation-Python erfolgreich, UI-Build erfolgreich, npm audit 0. Neue Rust-Schema-Sperre und unveränderter aktiver Launcher zusätzlich in echter 3-OS-CI erfolgreich: [Lauf 49633856458](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49633856458), Quellstand `1c682cddd636f0866f40002bebba8345a5599140`, Linux `152862310272`, Windows `152862310646`, macOS `152862310372`, Zielverfügbarkeit `152862309616` jeweils erfolgreich. Enthält Core-/Compiler-/native UI-/Debugpaketprüfungen; keine Produktionssignierung, Kontofreigabe oder neue Client-/Weltfreigabe.

## Aktuelle Umsetzung: getrennte Distributionsziele (noch keine Gesamtfreigabe)

Quellinkrement `23c78c4` bis `78d7625`: explizites Startargument
`--minecraft-target=26.2` (Standard) beziehungsweise `--minecraft-target=26.3`.
26.2 verwendet das bisherige Nova-Verzeichnis; 26.3 ausschließlich dessen
`targets/26.3`-Unterverzeichnis, einschließlich Installation, Laufzeitcache,
Einstellungen, Profilauswahl und Welten. Auch die OS-Kontospeicherdienste sind
getrennt; kein stiller Kontoimport oder versionsübergreifendes Abmelden.

- Exakt 26.2 / Loader 0.19.3 beziehungsweise 26.3 / Loader 0.20.1, beide Java 25.
  Katalogauswahl nach Ziel **vor** Sequenzauswahl; keine gemeinsame Updatekette.
  Zielwechsel im gleichen Installationsverzeichnis wird vor Downloads abgewiesen.
- Start prüft nach Dateihashes auch Fabric-ID, Minecraft-Vererbung, genau eine
  passende Loaderbibliothek sowie Minecraft-ID/Einstiegspunkt/Java-Major.
- 26.3 zunächst nur verwalteter Nova-Client und Fabric API. Alle 37
  Modpack-/Zusatzmod-/Modrinth-Kommandos serverseitig gesperrt; Oberfläche fragt
  dort keinen 26.2-Packkatalog ab. Nicht leere Zusatzmodverzeichnisse oder vorhandene
  Packauswahlen werden beim Start **nicht** still ignoriert oder gelöscht.
- Releasevorbereitung nimmt `--target`; prüft das tatsächlich übergebene aktuelle
  Client-JAR einschließlich der 13 kanonischen IDs und Lizenz-/Paketgrenzen.
- Neue CI-Proben implementiert: auf allen drei Launcherplattformen echter nativer
  26.3-UI/IPC-Neustart mit lokalen Profilen/Einstellungen und Erhalt eines
  26.2-Weltsentinels; zusätzlich beide frisch gebauten echten Clientartefakte durch
  den Core-Installer installieren, in einem neuen Prozess offline prüfen,
  Update/Downgradeabwehr/Manipulation/Reparatur prüfen. Letzteres ist bewusst
  **kein tatsächlicher Launcher→JVM→Welt-Start** und veröffentlicht nichts.
- Lokal: **145 Node-, 129 Launcher-Python- und 34 Client-Python-Tests bestanden**,
  UI-Produktionsbuild erfolgreich. Nachfolgend neue CI am exakten Quellstand bestätigt; historische Läufe
  wurden nicht als Ersatz verwendet.

### Bestätigte neue CI: Quellstand `f8086def94979e13771e5945f6e0776fa6188eae`

- [Launcher 49845699707](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49845699707):
  **4/4 Jobs erfolgreich**. Windows `153591080707`, macOS `153591080763`,
  Linux `153591080764`; jeweils neuer echter nativer 26.3-UI/IPC-Neustarttest
  erfolgreich, zusätzlich Core-/native Helper-/bestehende 26.2-Smokes,
  Debuginstaller und bestehende Modrinth-Prüfungen. Zielverfügbarkeit
  `153591079819` ebenfalls erfolgreich; bloße Verfügbarkeit ist kein Spielbeweis.
- [Client/Distribution 49845699671](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49845699671):
  **8/8 Jobs erfolgreich**, beide Client-Builds, beide Client-Welt-Smokes und neue
  Real-JAR-Installerproben 26.3 `153592963977` / 26.2 `153592964204`.
  Installieren, semantische Profilprüfung, tatsächlicher separater Probeprozess
  mit Offline-Hashprüfung, Update, Downgradeabwehr, Manipulationsabwehr,
  Reparatur und Erhalt des fremden Weltsentinels wurden ausgeführt.
- Ergebnisse/Schrittstatus über GitHub abgefragt. Artefakte gelistet, aber der
  zusätzliche lokale Archivdownload scheiterte am Blob-Host (EOF); keine lokale
  Archivinspektion behauptet. Client-Welt-Smokes und Installerprobe bleiben zwei
  getrennte Pfade, **kein zusammenhängender neuer Launcher→Spiel-Nachweis**.

Offen bleiben insbesondere neue Launcher→Spiel-Starts unter Windows/macOS,
26.3-Packport, Microsoft-Eigentümerabnahme, Hardware und signierte Veröffentlichung.
Der vollständige Donut-/Meteor-/LiquidBounce-Port bleibt ebenfalls offen.

## Bestätigte Fortsetzung: echter Launcher→Welt-Pfad unter Linux

Ein neuer `launcher-world`-CI-Pfad für beide Ziele ist implementiert und
**mit tatsächlichen Spiel-/Weltläufen bestätigt**. Er verwendet das unveränderte normale
Client-JAR aus demselben Build, die echte native `nova_install`-/`nova_play`-IPC,
verwaltetes Java 25 und eine separat gebaute, gehashte Testbegleitmod. Diese prüft
Codequelle/Clienthash, tatsächliche Minecraft-/Loaderversion und JVM und führt die
bestehenden integrierten Einzelspieler-Weltprüfungen aus. Der normale Client
enthält diese Begleitmod nicht; sein Paketprüfer weist deren Klassen zurück.

Nach dem ersten Spielstart wird über die native Installations-IPC ein explizites
unveröffentlichtes Testupdate (höhere Sequenz, identische reale Clientbytes)
aktiviert. Ein zweiter Launcherprozess hat dieses Update offline erneut bis in
die Welt gestartet, auf Linux in einem Namespace ohne externe Netzwerkschnittstelle.
Fremde Weltsentinels und das jeweils andere Versionsverzeichnis bleiben erhalten.
Die Testwelten beider Durchläufe sind neu erzeugte, wegwerfbare Welten; das ist
**kein Laden derselben gespeicherten Welt** und kein Migrationsnachweis.

Die einzige Ersetzung ist der Transport der noch unveröffentlichten Distribution:
lokale CI-Bundles statt GitHub-Release-Download. Der zusätzliche Transport und die
Begleitmod-Einspeisung sind ausschließlich in Debug-Testpfaden mit eigener
Besitzmarkierung erreichbar. Keine Veröffentlichung, kein Produktions-Importweg,
keine Aufweichung der normalen 26.3-Modpacksperren. Windows-/macOS-Spielstart,
physische Hardware und Microsoft-Konten sind damit nicht abgenommen.

Lokale Vorprüfungen dieses Inkrements: **153 Node-, 134 Launcher-Python- und
34 Client-Python-Tests erfolgreich**, UI-Build erfolgreich. Neue Skripttests und
Dateisystem-Fixtures sind keine echten JVM-/Weltresultate. Davon getrennt:

- [Neue Client-/Distributions-/Launcher-Weltmatrix 49869170470](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49869170470),
  Quellstand `cbbbb0ab4068352c8dbad22edb3ae35cf3ce81cc`: **10/10 Jobs erfolgreich**.
  Echte native Launcher→Welt-Prüfungen 26.2 `153676361158` und 26.3 `153676361238`;
  beide Schritte (frische Installation/erster Spielstart/Update und neuer
  Offline-Launcherprozess/aktualisierter Spielstart) jeweils erfolgreich.
  Beide normalen Builds/JAR-Grenzen, Core, Installerproben und bestehende
  Client-Weltpfade ebenfalls erfolgreich. Letztere melden je 254 Assertions,
  einschließlich jetzt viewportunabhängig besuchter Einstellungsseiten.
- [Native Launcher-Matrix 49866798150](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49866798150),
  unveränderter nativer Quellstand `541233fa74a99ff795e26f24c810bcb7dff53183`:
  **4/4 Jobs erfolgreich**, Windows `153666314616`, macOS `153666314629`,
  Linux `153666314878`, Zielverfügbarkeit `153666313996`. Kompilierung,
  Core-/Helper-/UI-/26.3-Isolations-/bestehende native/Debugpaketprüfungen;
  weiterhin keine neuen Windows-/macOS-Spiel- oder Releaseabnahmen.
- Zwei Testkorrekturen vor dem grünen Lauf: Fabric-Test-APIs sind dev-only und
  fehlen im normalen API-Aggregat; exakt diese beiden Module sind jetzt nur als
  verschachtelte JARs im Testbegleiter enthalten. Eine alte Seitenannahme des
  Welttests war nur am Loom-Viewport gültig; jetzt werden alle höchstens fünf
  Seiten am tatsächlichen Launcher-Viewport besucht, beide numerischen Controls
  und die Bounds aller Widgets geprüft, statt eine feste Seite vorauszusetzen.
- GitHub-Ergebnisse/Schrittstatus und bestehende Welt-PASS-Annotationen geprüft;
  keine lokale Screenshot-/Artefaktarchivinspektion behauptet. Keine physische
  Tastatur-/GPU-/Lautsprecher- oder externe Server-/Anti-Cheat-Abnahme.

## Historischer Arbeitsstand vor dem Reset (nicht neue Clientabnahme)

- Aktiver Quell-/Nachweisstand: `0588a778395c1f864a67b34ec879c008d5b4fad9` – `.mrpack`-Index-ZIPs direkt in resourcepacks/ und shaderpacks/ einschließlich erforderlicher und bewusst optionaler Auswahl. Inaktiver SHA-512-Cache, festes CDN ohne Redirects, 128 MiB/Datei, 512 MiB/Gruppe bzw. ausgewähltem Instanzinhalt, 1 GiB/256 Cachedateien. Isolierte Kopie erst mit gebundenem Plan/Bestätigung; keine automatische Auswahl/Spielaktivierung, Standardinstanzänderung, Überschreibung oder stille Zielkollision. Nur Hash-/ZIP-Headerprüfung, **keine vollständige Archiv-/Sicherheits-/Shaderkompatibilitätsprüfung**.
- Lokal: **375 Tests** (144 Node, davon 40 clientkompilierte Svelte; 126 Launcher-Python; 105 Client-Python), Build/Audit (0)/diff erfolgreich. Zehn neue Rust-Tests unter Unix/neun portable unter Windows inzwischen in CI bestanden; keine lokale Rust-Toolchain. HTTP-/synthetische ZIP-Fixtures sind ausdrücklich **kein echter neuer ZIP-CDN- oder Spielrenderer-/Shadernachweis**. Drei neue Python-Tests und zwei gezielte Svelte-Tests bleiben Quell-/Dateisystem-/IPC-Double-Nachweise.
- [Native Launcher-Matrix 49627542892](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49627542892): **alle vier Jobs erfolgreich**, Linux `152839389098`, Windows `152839389498`, macOS `152839389326`, Zielprüfung `152839388717`. Neue Core-Transfer-/Instanztests und erweiterte echte native Drei-Prozess-/Debugpaketfixture mit erforderlicher Ressourcen-ZIP, optionaler Shader-ZIP, unabhängiger Python-Prüfung von Index/Typed-Plan/Cache/Kopien sowie Archiv-/Neustarterhalt bestanden. Bestehende Original-Fabric-Differentialtests mit 23.154 Paaren erhalten.
- [Spielmatrix 49627542886](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49627542886): **9/10**. Öffentliche Windows-/Linux-Spieltests, isolierte Linux-Packwelt `152847233191` mit loopback-only Namespace und Windows-Packwelt `152847233345` mit nativen Offline-Gates samt Archiv-/Welt-/Launcher-Neustart bestanden. Diese Spieltests bleiben getrennte bisherige Weltharnesspfade, kein Aktivierungs-/Rendererbeweis der neuen Ressourcen-/Shader-ZIPs. Windows bleibt ohne OS-Netzwerkisolationsbehauptung.
- Nur Mac-Intel `152843200180` fehlgeschlagen: aktuelle Annotationen auf `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED`, `Failed to allocate VkBuffer` sowie nativen Grafikhinweis mit ursprünglichem Exitstatus 255 geprüft. **Kein Grafikfix und kein erfolgreicher Mac-Spieltest**. Checkresultate/Annotationen per aktuellem GraphQL geprüft; keine Artefaktarchivinspektion behauptet. Clientmodule und öffentlicher Preview-Release unverändert.

## Bereits vorhanden, mit begrenztem und dokumentiertem Umfang

- LiquidLauncher-Minecraft-/Java-/Authentifizierungskern aktiv übernommen; Nova-Oberfläche, eigener GitHub-Kanal, keine LiquidBounce-Premium- oder Nova-Backend-Abhängigkeit.
- Minecraft **26.2**, Java **25**, Fabric Loader **0.19.3**. Geschützte Nova-/Fabric-Komponenten, Hashprüfung, Installer-/Runtimecache, Abbruch-/Instanzsperren und getrennte Datenpfade.
- Microsoft-Device-Code-Pfad und OS-Kontospeicher implementiert; lokale Offline-Profile samt ehrlicher Beschränkung gegenüber authentifizierten Servern. Echte Microsoft-Eigentümerabnahme weiterhin offen.
- Zusatz-JAR-Auswahl, aktive Zusammenstellung, lokale Auswahlbibliothek, Export/Import, Offline-Prüfung und getrennte Reparatur der installierten Clientversion.
- Begrenzter `.mrpack`-Pfad: Vorschau, ausdrücklich gewählte/hashgeprüfte Downloads, optionale Clientmods/Index-ZIPs, isolierte Instanzen, begrenzte Overrides, Startauswahl, beschädigungsfeste Diagnose und reversible Archivierung/Wiederherstellung. Keine allgemeine Archivextraktion oder Löschung von Welten.
- Bewusste Modrinth-Suche und Versions-/Lizenzanzeige, lokale optionale Projektvorschläge, exakte Metadatenpins, gemeinsame Entwürfe mit begrenzter Abhängigkeits-/Konfliktprüfung, lokale Herkunftsbelege und gezielter Einzelversionswechsel.
- Getrennte explizite Offline-Abhängigkeitsdiagnose der gespeicherten Standard-Zusatzmods und der ausgewählten Spielinstanz samt isolierter optionaler Kopien: hashgebundene oberste Fabric-Metadaten, begrenzter semantischer Vergleich einschließlich Fabric-Caret/Tilde/Endwildcards und Vorab-/Buildkennungen und klare Ungeklärt-/Konflikthinweise. Keine automatische Auflösung, Downloads, Startblockade oder Gesamtfreigabe; verschachtelte Anbieter und nicht unterstützte Versionssyntax bleiben ungeklärt.
- Benannte Offline-Pinsammlungen und portables JSON mit nativer Vorschau/Bestätigung. Pins sind keine aktuellen API-/Lizenz-/Kompatibilitätsnachweise; Laden, erneute Onlineprüfung, Downloads und Aktivierung bleiben getrennt.
- Read-only-**Inject**-Ansicht für lokale Prozesse. Kein vorgetäuschtes Live-Injection-Ergebnis; ein Neustart ist kein Inject.

## Noch offen – keine Fertigmeldung aus Einzeltests ableiten

### Produkt-/Kompatibilitätsumfang

- Allgemeine Fabric-Versionsbereichs-/Abhängigkeitsauflösung, vollständige Konfliktbehandlung und breitere Update-/Packabdeckung. Die exakte Sammlungsprüfung und die neue konservative Offline-Deklarationsdiagnose sind kein allgemeiner Solver.
- Weiterer `.mrpack`-Umfang jenseits der nun unterstützten Index-ZIPs in resourcepacks/shaderpacks (z. B. andere Nicht-JAR-Indexdateien). Kein beliebiges fremdes Pack und keine Ressource/Shader als kompatibel freigegeben. Reale neue ZIP-CDN-Übertragung bleibt getrennt von den lokalen HTTP-/Dateikopierfixtures nachzuweisen.
- **Launcherpfad für Minecraft 26.3** und End-to-End-Auslieferung des neuen Schema-2-Clients für beide Ziele: nicht freigegeben. Der neue Mod besteht zwar getrennte 26.2-/26.3-CI-Builds und Welt-Smokes; das ersetzt keinen Launcher-Installations-/Update-/Offline-Neustart-Nachweis mit diesen Artefakten.
- Weitere Upstream-Marktplatz-/Addonfunktionen nur nach tatsächlicher Prüfung; keine fremden Premiumdienste oder ungeprüften Erweiterungen anschließen.
- Live-Injection bleibt technisch nicht freigegeben; keine Funktion behaupten, die der frühe Fabric-/Mixin-Startpfad nicht zuverlässig leisten kann.

### Eigentümer-/Hardware-/Releaseabnahme

- Echtes berechtigtes Microsoft-Konto: Anmelden, Abbrechen/Ablaufen, OS-Speicherfehler, Wiederherstellung, Online-Erneuerung, Offline-Neustart und Abmelden auf den Zielsystemen.
- macOS-Spiel auf echter unterstützter Intel-/Apple-Silicon-Grafik; isolierte macOS-Packweltabnahme weiterhin offen. Isolierter Windows-Packweltablauf jetzt automatisiert bestätigt, keine physische Windows-Grafik-/Bedienungsfreigabe daraus ableiten.
- Physische Tastatur-/Screenreader-/DPI-/Kontrastabnahme; automatisierte DOM-Fokusereignisse ersetzen keine Eingabegeräte oder Assistenzsoftware.
- Produktionspaket-/Recovery-/Proxy-/Dateisystemfehlerfälle im dokumentierten Umfang; Debugpakettests nicht als Produktionsfreigabe ausgeben.
- Eigene Updater-/Authenticode-/Apple-Signierketten und Notarisierung über Eigentümergerät/Repository-Secrets. Keine Schlüssel im Chat oder Agent-Workspace erzeugen oder ablegen.

Die öffentliche unsignierte Preview bleibt unverändert; dieser Arbeitsstand ist kein neuer Release.

## Nachweise und Bedienung

- [Bedienung und Sicherheitsgrenzen](README.md)
- [Automatisierte Einzelabnahmen mit Commits/Läufen](VALIDATION.md)
- [Noch tatsächlich auszuführende interaktive Abnahme](ACCEPTANCE.md)
- [Quellgenauer LiquidLauncher-Abgleich](UPSTREAM-REUSE.md)
