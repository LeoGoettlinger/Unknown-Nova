> **New scoped production runtime PASS:** [Published Linux DEB: real offline-profile/settings UI, normal close and new-process restart for26.2/26.3](PRODUCTION-RUNTIME.md), [run53193172676](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53193172676). Four actual release processes,20screenshot checkpoints, unchanged installed payload and preserved world fixtures. No game/real-provider/Windows/macOS-runtime/physical/signature/stable acceptance; release assets unchanged.

> **Current published testing releases:** [Launcher0.3.0-beta.1and exact Minecraft26.2/26.3distributions — downloads, sources and limits](../TESTING-PRERELEASE.md). **All63public assets independently re-downloaded/SHA256-verified PASS** ([read-only CI53179217083](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/53179217083)). Windows x86_64NSIS, Linux x86_64DEB, macOS Apple Silicon DMG; AppImage withheld. All prerelease/not-Latest, unsigned/unnotarized, **not stable1.0acceptance**. Earlier no-release/0.2-only/current-development sections below are historical; provider/installed-production-runtime/physical-hardware/signing/full-parity gates remain open.

> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](../migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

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

# Unknown Nova Launcher

> **Vorrangige Änderung: unabhängiger Clientneustart.** Historische Client-/Spielbelege und Downloadanleitungen unten gelten nicht für die neue Basis. Der neue Client steht inzwischen bei 13 kanonischen, überwiegend begrenzten Feature-Implementierungen (0.2.0-port.9), nicht bei einem vollständigen Drei-Client-Port. Ein durchgehender Linux-Launcher→Welt-Test für beide Ziele samt explizitem Testupdate und netzwerkisoliertem Offline-Neustart ist inzwischen grün (CI 49869170470); unveröffentlichte lokale Distribution und separate Testbegleitmod, keine Gesamt-/Windows-/macOS-Spiel-/Releaseabnahme. Alte Schema-1-Distributionen werden durch den aktuellen Launcher abgewiesen. Veröffentlichung eingefroren, öffentliche Altpreviews unverändert und keine empfohlene neue Installation. Der LiquidLauncher-basierte Launcher bleibt erhalten, ist aber nicht vollständig abgenommen. Aktueller Stand: [STATUS.md](STATUS.md) und [Clientstatus](../unknown-nova/STATUS.md).

[Aktueller Launcher-Abschlussstand](STATUS.md) – kompakte Übersicht über vorhandenen Umfang, belastbare Nachweise und verbleibende Blocker. Historische Einzelstände weiter unten sind keine aktuelle Gesamtfreigabe.

**In aktiver Umsetzung, noch nicht als fertiger Launcher abgenommen.** Native Tauri-Oberfläche und Minecraft-Startkern basieren auf LiquidLauncher (CCBlueX, GPL-3.0). Der aktive Nova-Einstieg ist `crates/launcher/src/nova.rs`; die alten LiquidBounce-Kommandos/UI-Teile bleiben vorerst nur als nicht eingebundene Referenz im Quellbaum.

- Eigene App-ID `net.unknownnova.launcher`, getrennte Daten unter `UnknownNovaLauncher`.
- Eigener GitHub-Releasekanal `LeoGoettlinger/Unknown-Nova`, keine LiquidBounce-Build-/Premium-/Marketplace-/Update-API im aktiven Pfad.
- Verwaltete, gehashte Nova-/Fabric-Dateien getrennt von der Standardinstanz `instances/default` und isolierten Packinstanzen unter `pack-instances`; fremde Mods und Saves werden nicht gelöscht.
- Microsoft-Gerätecode-Anmeldung; optionale Tokens nur im OS-Kontospeicher, kein Klartext-Fallback.
- Clientupdates vor dem Start, expliziter Offline-Start für vorbereitete Instanzen, Prozessprotokoll und Stop-Aktion.
- Launcher-Selbstupdate nur bei eingebautem eigenem `NOVA_UPDATER_PUBLIC_KEY`, niemals mit dem LiquidLauncher-Schlüssel. Öffentliche Releases/Signierung/Live-Anmeldung/Plattformabnahmen noch offen.

**Neuer Entwicklungsnachweis:** Der zustimmungspflichtige Modrinth-CDN-Download wurde mit einer echten öffentlichen, vorab gepinnten JAR über native IPC und anschließendem deaktiviertem Offline-Neustart auf Windows, Linux und macOS geprüft ([CI 48369521972](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48369521972)). Keine Modausführung oder allgemeine Pack-/Proxy-/Bedienungsfreigabe daraus ableiten. Öffentliche Previewinstaller bleiben unverändert.

## Minecraft-Ziel beim Start wählen

```text
unknown-nova-launcher --minecraft-target=26.2
unknown-nova-launcher --minecraft-target=26.3
```

Ohne Argument bleibt 26.2 aktiv. Zielauswahl gilt für den gesamten Prozess, nicht
als Live-Umschalter. 26.3 verwendet `UnknownNovaLauncher/targets/26.3` mit eigener
Installation, eigenen Profilen/Einstellungen/Welten und eigenem OS-Kontospeicherdienst.
Keine automatische Übernahme von 26.2-Welten oder Modpacks. Der neue 26.3-Pfad ist
**experimentell** und startet ausschließlich verwaltete Nova-/Fabric-API-Dateien;
Zusatzmods und Packwerkzeuge bleiben dort ausdrücklich gesperrt. Das Vorhandensein
dieses Quellpfads oder seiner CI-Proben bedeutet keinen veröffentlichten oder
vollständig abgenommenen Release. Siehe [aktuellen Nachweisstand](STATUS.md).

## LiquidLauncher-Funktionsübernahme: Mods, Modpacks und Reparatur

**Ja: LiquidLauncher ist die vorhandene Basis.** Zusätzlich zum schon aktiven Minecraft-/Java-/Authentifizierungskern sind jetzt die Konzepte für eigene Mods und optionale Modzustände in den Nova-Pfad adaptiert. [Quellgenauer Abgleich, Bedienung, Sicherheitsgrenzen und noch offene Upstream-Funktionen](UPSTREAM-REUSE.md).

- **Modrinth `.mrpack` offline prüfen:** Absoluten lokalen Archivpfad angeben, 26.2/Fabric-0.19.3-Index und lokale JARs über Größe/SHA-512 zuordnen, optionale Mods bewusst wählen und anschließend als normale Nova-Auswahl übernehmen. Vorschau ohne Netzwerk/Extraktion; fehlende Pflichtdateien oder Client-Overrides sperren die Übernahme. Fehlende JARs können separat nach Einzeldateiauswahl und einmaliger Netzwerkzustimmung direkt vom Modrinth-CDN geladen werden: Hash-/Größen-/Fabric-Prüfung, keine Weiterleitungen, kein Überschreiben und keine Aktivierung. Kein vollständiger Standardpackinstaller.
- **Isolierte Override-Packinstanzen:** Vollständige Inhaltsprüfung, separat zugestimmter CDN-Transfer fehlender gewählter JARs, eigene Modkopien/Seedkonfigurationen/Welten, bewusste optionale Clientmodauswahl (Standard: keine). Archivinhaltspin und exakter Installationsplanpin binden die Bestätigung; Installation und Startauswahl bleiben getrennt. Minecraft 26.2/Fabric 0.19.3 und enge Datei-Whitelist; kein allgemeiner Abhängigkeitsresolver. Neue Funktionen nur im Entwicklungsstand, nicht in den unveränderten Previewinstallern.
- **Lokale Modpack-Bibliothek:** Bis zu 64 gespeicherte Auswahlen behalten, nach erneuter JAR-/Fabric-Prüfung wechseln, als Manifest exportieren und nach Bestätigung nur den Bibliothekseintrag entfernen. Keine JAR-Kopien; aktive Auswahl und Welten bleiben beim Entfernen unverändert. Gleiche gespeicherte Auswahl wird nicht doppelt abgelegt. Die Bibliothek verwaltet nur Auswahlmanifeste; isolierte Packinstanzen werden separat verwaltet.
- Neuer Tab **Mods & Modpacks**: lokale Fabric-JARs bewusst auswählen, Zusammenstellungen benennen und als portable Nova-JSON-Manifeste importieren/exportieren. Neue Dateien werden nie automatisch aktiviert; ausgewählte Dateien werden vor jedem Start anhand von Größe/SHA-256 und Basismetadaten geprüft. Keine Account-/Tokenübernahme und kein Löschen fremder Mods oder Welten.
- **Nova-/Zusatzmod-Dateien prüfen** ohne Netzwerk. **Installierte Version reparieren** getrennt vom Update; nutzt das installierte Manifest, nicht ungefragt einen neueren Katalogeintrag.
- Deutsche Fortschrittstexte aus dem behaltenen Upstream und dessen Downloadgeschwindigkeits-Sampler in der aktiven Nova-Oberfläche weiterverwendet.
- Kein ungeprüftes kuratiertes Sodium-/Iris-/Baritone-Gesamtpaket, kein universeller `.mrpack`-/CurseForge-Importer oder vollständiger Modrinth-/Mehrinstanzenmanager behauptet. Diese offenen Funktionsbereiche bleiben im Abgleich sichtbar; fremde Premiumendpunkte, Updaterschlüssel und `clear_mods` werden nicht wieder aktiviert.

Dies ist Entwicklungsstand nach der veröffentlichten Preview; deren bestehende Installer wurden nicht still ersetzt. [Prüfergebnisse](VALIDATION.md#liquidlauncher-wiederverwendung-lokale-modpacks-und-reparatur).

## Downloads: 0.1.0-preview.1

- **[Launcher herunterladen](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/launcher-v0.1.0-preview.1):** Windows x86_64 (NSIS), Linux x86_64 (Debian/AppImage), macOS Apple Silicon und Intel (jeweils DMG).
- **[Standalone-Mod für Minecraft 26.2](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/client-v0.1.0-preview.1):** `unknown-nova.jar` zusammen mit `fabric-api.jar`; Java 25 / Fabric Loader 0.19.3. Keine Nova-Servermod.
- Native Releasebuilds, aber **unsigniert/nicht notarisiert**, kein automatisches Launcher-Selbstupdate. Preview-Kanal ausdrücklich sichtbar; kein 26.3-Support, keine echte Live-Injection. Vorabversion nur mit gesicherten Welten verwenden. [Installationsanleitung und bekannte Grenzen](releases/PREVIEW-INSTALLATION-DE.md).

## Entwicklung

Node 22.12+, Rust 1.98+, Tauri-2-Systemabhängigkeiten. `cd ui && npm ci && npm run launcher -- dev`. UI separat: `npm run dev -- --host 0.0.0.0`; Browseransicht ist ausdrücklich nur Vorschau, keine simulierte Installation/Anmeldung.

Aktive UI: Svelte 5 / Vite 8; npm-, Bun- und Yarn-Lockdateien erneuert. Nicht verwendete Abhängigkeiten der alten GUI sind nicht mehr Bestandteil des aktiven Frontend-Builds. `npm audit` meldet für diesen Lockstand keine bekannten Advisories; dies ersetzt keine Sicherheitsprüfung.

Prüfungen: `cargo test --locked -p unknown-nova-core -p liquidlauncher-minecraft --features liquidlauncher-minecraft/auth`, `cargo check --locked -p unknown-nova-launcher`, `npm test --prefix ui`, `npm run build --prefix ui`, `python3 -m unittest discover -s tools/tests -v`.

**Codecommit `cdfcc76`: alle drei nativen Plattformjobs einschließlich installierter Debugpakete erfolgreich.** NSIS (Windows), DMG (macOS) und Debian (Linux) haben echte Fenster-/IPC-Phasen, lokale Profile, Einstellungen, Offline-Gates und Datenbewahrung bestanden. Dies sind keine signierten Produktionspakete und keine Microsoft-Kontoabnahmen. Kein Release publiziert. [Genaue Nachweise und Grenzen](VALIDATION.md), [Freigabeweg und Eigentümerschritte](RELEASING.md).

### Erweiterte native Prüfungen

Auf `cdfcc76` sind Windows-NSIS-, Linux-Debian- und macOS-DMG-Debugzyklen einschließlich dreier echter Prozessstarts vor/nach der Installation, Einstellungsvalidierung/-wiederherstellung, lokaler Profile, nativer Offline-Gates und erhaltener Testwelt nach Deinstallation erfolgreich. [Aktuelle Ergebnisse und Einschränkungen](VALIDATION.md).

Das Testwerkzeug `python3 tools/native-smoke.py --binary /absoluter/pfad/zum/debug-launcher --data /neues/testverzeichnis` benutzt ausschließlich neue Testdaten, meldet sich nicht an und braucht eine native Desktop-/WebView-Sitzung (Linux in CI: Xvfb). Es führt drei Prozesse aus; Tests mit einem bestehenden Datenverzeichnis werden verweigert. Nicht gegen normale Benutzerdaten richten. In Releasebuilds ist der Debughook nicht enthalten. Windows-/macOS-Paketprüfung: `tools/package-smoke.py`, ausschließlich neue direkte Unterpfade von `RUNNER_TEMP`.

## License

This project is subject to the [GNU General Public License v3.0](LICENSE). This does only apply for source code located directly in this clean repository. During the development and compilation process, additional source code may be used to which we have obtained no rights. Such code is not covered by the GPL license.

For those who are unfamiliar with the license, here is a summary of its main points. This is by no means legal advice nor legally binding.

You are allowed to

- use
- share
- modify

this project entirely or partially for free and even commercially. However, please consider the following:

- **You must disclose the source code of your modified work and the source code you took from this project. This means you are not allowed to use code from this project (even partially) in a closed-source (or even obfuscated) application.**
- **Your modified application must also be licensed under the GPL**

Do the above and share your source code with everyone; just like we do.

## Icons

We use [Clarity Line Icons](https://www.svgrepo.com/collection/clarity-line-icons/) for this project.

## Compile it yourself!

Unknown Nova uses Tauri and Rust, based on LiquidLauncher. Install Rust and the platform's Tauri prerequisites; the active frontend uses Node.js/npm. See the development requirements above.

```sh
git clone https://github.com/LeoGoettlinger/Unknown-Nova.git
cd Unknown-Nova/launcher/ui
npm ci
npm run launcher -- dev    # native development app
npm run launcher -- build --config '{"bundle":{"createUpdaterArtifacts":false}}'  # unsigned local production build
```

## Contributing

Contributions to Unknown Nova belong in LeoGoettlinger/Unknown-Nova. Preserve the LiquidLauncher and other upstream copyright and license notices.

## Commits

`type(scope): subject`, lowercase, no trailing period.

`feat` `fix` `refactor` `chore` `docs`

Add a short body when the subject alone leaves the next reader guessing.

## Echte Launcher-zu-Welt-Prüfung (Linux erfolgreich)

Der zusätzliche Job `launcher-game-smoke` geht über den Fenster-/IPC-Test hinaus: Er legt das lokale Profil über `nova_offline_profile` an, ruft den echten nativen `nova_play` auf, lässt den normalen Installer das gepinnte Temurin Java 25 und Minecraft-Bibliotheken/Assets herunterladen, erstellt eine Einwegwelt und startet danach den Launcher als neuen Prozess mit `--offline` in einem Netzwerk-Namespace ohne externe Schnittstellen neu. Ein separater Testmod öffnet **dieselbe** Welt und prüft einen zuvor serverseitig gesetzten Goldblock sowie die stabile UUID des wiederhergestellten lokalen Profils. Die fremde Sentinel-Welt und die verwalteten Clientdateien müssen unverändert bleiben.

Die Inputs stammen reproduzierbar aus dem normalen, vorher geprüften Client-/Distributionslauf. Ein **nur in Debugbuilds vorhandener Hook** aktiviert diese geprüften vier Distributionsdateien im isolierten Testverzeichnis; er ersetzt nicht den Spielstarter. Der inzwischen veröffentlichte GitHub-Kanal bleibt davon getrennt: dessen Download und Microsoft-Login werden mit diesem Test nicht abgenommen. Der Testmod wird nicht in den normalen Client gepackt.

Der aktuelle Test setzt keinen eigenen Java-Pfad und startet ohne Minecraft-/Java-Cache oder vorbereitete Profildatei. `JAVA_HOME` zeigt absichtlich ins Leere. Die laufende JVM selbst meldet Prozess-Programmpfad, Java-Home und Version. Diese müssen zum manifestgepinnten Temurin-25-Cache gehören; nach dem Offline-Neustart müssen Programmdatei, SHA-256 und Runtime-Version identisch sein. Ein vorhandener Cacheordner allein zählt nicht als Nachweis.

`tools/launch-smoke.py` ist kein Benutzer-Startskript. Die Create-Phase verweigert bestehende Datenverzeichnisse; Restore verlangt eigene Create-Nachweise und prüft den echten loopback-only Netzwerknamespace. Niemals gegen normale Spieldaten richten. [CI 47895826014 / Code 0163712](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47895826014) hat beide tatsächlichen Spielstarts inklusive automatischer Java-Installation, Profilanlage/-wiederherstellung und alle übrigen fünf Client-/Distributionsjobs bestanden. Der veröffentlichte Preview-Release `0.1.0-preview.1` bleibt unverändert bei seinem ursprünglichen Codecommit. Lokale Python-/Node-Vertragstests zählen dafür ausdrücklich nicht. Dieser neue Spielablauf ist nur für Linux automatisiert nachgewiesen; echte Microsoft-Konten und Windows/macOS-Spielstarts bleiben offen.


## Ergänzter öffentlicher Installations- und Windows-Nachweis

Die oben beschriebene Linux-Fixture-Prüfung bleibt bestehen. Zusätzlich lädt `published-client-game-smoke` den Client jetzt wirklich über `nova_install` aus dem öffentlichen GitHub-Previewkanal in eine leere Testinstallation. **Linux und Windows x64 bestehen** automatische Java-25-Installation, Profilanlage, ersten Spielstart und Wiederöffnung derselben gespeicherten Welt nach Launcher-Neustart. [Nachweis und genaue Grenzen](VALIDATION.md#öffentlicher-clientkanal-und-windows-spielnachweis).

Nur Linux hat dabei tatsächliche OS-Netzwerkisolation. Windows prüft den Offline-Modus und vier native Netzwerksperren, aber keinen externen Netzwerkentzug. **macOS Intel besteht den Spieltest auf der gehosteten VM weiterhin nicht**: Der native Metal-Abbruch ist mit einer CI-only MoltenVK-Option vermieden, aber OpenGL-Fenstererstellung und anschließend Vulkan-Pufferallokation scheitern auf der virtuellen GPU; Desktop-/Pakettests sind davon getrennt erfolgreich. Keine vollständige Spielmatrix oder stabile Freigabe. Die öffentliche Preview wurde nicht ersetzt.

[Offene interaktive Abnahme und Signierung](ACCEPTANCE.md): echte Microsoft-Kontositzung, physische UI-/Screenreaderprüfung und eigene Signieridentitäten bleiben notwendig. Keine Zugangsdaten oder privaten Schlüssel an den Agenten senden.

### Modrinth-Suche (neuer Quellstand)

Unter **Mods & Modpacks**: Metadatenverbindung ausdrücklich erlauben, bewusst suchen, Projektversionen/Lizenz laden und eine stabile Fabric-26.2-Version auswählen. Abhängigkeiten separat prüfen; keine automatische Auflösung. „Entwurf vorbereiten“ lädt die ausgewählte Version nochmals und vergleicht den Metadatenpin, erzeugt aber nur ein lokales Ein-Mod-`.mrpack`. JAR-Download und aktive Auswahl darunter getrennt bestätigen. Offline sind alle API-Schritte gesperrt. Keine Vollpack-/Overrideinstallation oder automatische Updates. Native Validierung dieses neuen Inkrements siehe `VALIDATION.md`; nicht Bestandteil der unveränderten veröffentlichten Preview.

Der neue Such-/Versions-/Entwurfsablauf ist inzwischen mit echten API-Abfragen und unabhängigem ZIP-/Hashnachweis auf Windows, Linux und macOS bestanden: [48406969381](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48406969381), Quellstand `cd7fb40`. Kein Ersatz für physische UI-/Konten-/Modkompatibilitätsabnahmen.

### GitHub-Katalogfehler

Die Katalogabfrage verwendet eine eigene, nicht authentifizierte HTTPS-Verbindung ohne Redirects. Bei HTTP-Fehlern nennt sie Status und, sofern gültig vorhanden, GitHub-Request-ID, numerische Kontingent-/Reset- und Retry-After-Header. Ein unbekannter 403 wird nicht pauschal als Rate Limit ausgegeben. Vorübergehende Verbindungs-/Timeoutfehler und HTTP 502/503/504 werden höchstens dreimal versucht. 403/429 werden nur nach ausdrücklichem kurzem numerischem Retry-After erneut versucht; ausgeschöpftes Kontingent und längere Wartezeiten werden nicht mit sofortigen Wiederholungen belastet.

Ein ETag-Cache gilt nur im laufenden Prozess: alte Katalogbytes werden ausschließlich nach erfolgreicher HTTP-304-Bestätigung wiederverwendet, niemals bei Fehler/Offline. Manifest-Origin-/Digest-/Kanalprüfungen bleiben erhalten. Keine Tokens, kein eigener Server und kein automatischer Offline-Fallback. Dies ist noch kein Nachweis, dass GitHub künftig keinen 403 mehr liefert.

Für die öffentlichen CI-Spieltests wurde das erschöpfte anonyme GitHub-Kontingent inzwischen anhand der Antwortheader bestätigt. Nur diese Debug-Erstinstallationsabnahme nutzt deshalb das kurzlebige, nur lesende Jobtoken über stdin (nicht Child-Environment, Dateien oder Oberfläche). Assetdownloads bleiben öffentlich, Releasebuilds ohne diesen Testpfad. Das behebt keine allgemeine Kontingentgrenze für normale anonyme Launcherabfragen.

### Modrinth-Sitzungssammlung und deklarierte Abhängigkeiten

Eine gewählte Version kann bewusst in eine Sitzungssammlung aufgenommen werden. Erforderliche Projekt-/exakte Versionsverweise lassen sich per Schaltfläche abfragen; auch reine Versions-IDs und ältere Versionen außerhalb der normalen 20 Treffer werden direkt unterstützt (weiterhin nur stabile clientfähige Fabric-26.2-Versionen). Keine automatische Versionswahl oder rekursive Netzwerksuche. Sammlung bleibt beim Navigieren erhalten, wird aber nicht dauerhaft gespeichert.

„Sammlung nativ prüfen“ fragt die maximal 16 gewählten Versionen innerhalb 120 Sekunden erneut ab und vergleicht sämtliche Metadatenpins. Erforderliche Verweise müssen innerhalb der Sammlung erfüllt sein, Konflikte und explizit zusätzlich gewählte eingebettete Abhängigkeiten werden blockiert. Fabric API wird von Nova bereitgestellt: nur projektweite Anforderungen werden so berücksichtigt, exakte fremde Modrinth-Versionsvorgaben nicht behauptet; keine zweite API-JAR. Maximal 512 MiB deklarierte JAR-Größe, gemeinsamer unveränderlicher `.mrpack`-Entwurf, weiterhin gesonderter Download und Aktivierung.

Das ist eine deklarationsbasierte Auswahlprüfung, **kein vollständiger Versionsbereichs-/Modkompatibilitätsresolver**. Gegen fremde aktive Mods außerhalb der Sammlung erfolgt keine Metadaten-Konfliktauflösung; Aktivierung ersetzt wie bisher die aktive Zusatzmodauswahl. Tatsächliche Fabric-Identitäten/Hashes werden vor Aktivierung geprüft, Fabric-Versionsbereiche beim Start. Vollständige Packs/Overrides und Updateverwaltung bleiben offen.

Der zuvor offene Live-Nachweis der Sammlung ist bestanden: `6907ad7`, [48730214227](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48730214227), Windows/Linux/macOS. Tatsächliche Iris-/Sodium-Metadaten und gemeinsamer Entwurf unabhängig gepinnt/geprüft, negatives Zustimmungs-/Abhängigkeitsverhalten und unverändertes Archiv nach Offline-Neustart bestätigt. **Kein JAR-Download oder Start dieser Mods** und keine allgemeine Kompatibilitätsgarantie; physische UI-/Versionsbereichs-/Vollpack-/Override-/Updateabnahme bleibt offen.

### Bewusste Versionsprüfung lokaler Modrinth-Zusatzmods (neuer Quellstand)

Neue erfolgreich geprüfte CDN-Downloads erhalten einen unveränderlichen lokalen Herkunftsbeleg unter `modrinth-receipts/`. Er verknüpft lokalen Dateinamen, Größe/SHA-256 und CDN-Projekt/Version/URL/SHA-512. Bestehende/importierte JARs bleiben ohne Beleg unbekannt; kein Dateinamensraten oder Hash-Upload. Belege sind **keine Signatur**: vor jeder Onlineprüfung werden lokale Bytes und anschließend die exakten ursprünglichen API-Metadaten erneut geprüft.

Unter **Mods & Modpacks → Zusatzmod-Versionen prüfen** zunächst lokale Herkunft einlesen (auch offline), dann maximal 16 Dateien bewusst wählen und der Metadatenverbindung zustimmen. Eine Version pro Projekt. Gespeicherter/CLI-Offline-Modus sperrt die API, Abbruch und 120-Sekunden-Gesamtlimit sind vorhanden. Ergebnisse sind später veröffentlichte stabile clientfähige Fabric-26.2-Versionen aus der begrenzten Liste, **kein Semver-/Kompatibilitätsurteil**. Fehler werden ausdrücklich angezeigt, nicht als „aktuell“ ausgegeben. Details laden wählt noch keine neue Version; Sammlung/Abhängigkeiten, Entwurf, Download und Aktivierung bleiben getrennt. Alte Dateien und aktive Auswahl werden nicht geändert. Kein automatischer Updater, keine Vollpack-/Overrideinstallation. Native Abnahme dieses Inkrements siehe `VALIDATION.md`; veröffentlichte Preview unverändert.

Native Drei-OS-Abnahme des neuen Quellstands `0984c97` bestanden: [48733075897](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48733075897), inklusive echter CDN-Downloads, lokaler Herkunftsbelege, ausdrücklicher API-Versionsprüfung und unverändertem Offline-Neustart. Rust-/Pakettests grün; lokal zusätzlich 206 Node-/Pythontests. Kein Spielstart des heruntergeladenen Mods und kein Nachweis einer vollständigen Update-/Kompatibilitätsverwaltung.

### Bewusster lokaler Einzelmod-Versionswechsel (neuer Quellstand)

Neue Version über Suche/Sammlung/Entwurf separat herunterladen; **nicht** die gesamte Entwurfsauswahl aktivieren, wenn andere aktive Zusatzmods erhalten bleiben sollen. Danach „Lokale Downloadherkunft einlesen“ und unter „Lokaler Versionswechsel“ eine aktive Datei sowie eine bereits vorhandene deaktivierte andere Version desselben Projekts wählen. Vorschau und Übernahme sind getrennt, beide offline möglich. Ein bewusster Rückwechsel funktioniert ebenso; das ist kein automatisches Update-/Semver-Urteil.

Vor Vorschau und Übernahme werden beide lokalen Belege/Hashes, die exakte aktive Ausgangsreferenz und alle übrigen aktiven Dateien geprüft. Primäre Fabric-ID muss identisch sein; Aliasse allein genügen nicht. Die vollständige neue Auswahl wird auf geschützte Komponenten und doppelte IDs/Aliasse geprüft. Ein SHA-256-Pin bindet beide Belege und die gesamte vorherige/nachherige Auswahl. Jede Änderung seit Vorschau blockiert die Übernahme. Erst nach Bestätigung wird die vorherige Auswahl unveränderlich in der lokalen Bibliothek gesichert und genau ein aktiver Eintrag gewechselt. Modpackname, Reihenfolge, übrige Mods und beide JARs bleiben erhalten. Sicherungsfehler blockieren den Wechsel; keine Dateien werden gelöscht oder überschrieben. Gilt erst beim nächsten Spielstart.

Keine signierte Herkunftsbestätigung, keine allgemeine Versionsbereichs-/Abhängigkeitsauflösung. Fehlende Legacybelege und defekte aktive Dateien müssen zunächst bewusst geklärt werden. Rückwechsel oder Laden der Sicherung prüft alle benötigten Dateien erneut. Native Abnahme dieses Inkrements siehe `VALIDATION.md`; unveränderte veröffentlichte Preview enthält diesen neuen Quellstand nicht.

Für Quellstand `b9c00c4` ist die [native Drei-OS-Abnahme 48787760336](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48787760336) vollständig grün: neuer Hin-/Rückwechsel mit drei echten Prozessstarts und synthetischen Offline-Fixtures sowie bestehende Paket-/Live-API-/CDN-Prüfungen. Lokal 214 Tests und UI-Build bestanden. Keine Ausführung der synthetischen Mods; physische UI und allgemeine Abhängigkeitskompatibilität bleiben offen.

### Zusätzliche Live-Versionswechselabnahme

Der neue CI-Pfad `tools/live-replacement-smoke.py` ergänzt die synthetische Offline-Wechselprüfung um zwei echte, unabhängig gepinnte stabile Modrinth-/Sodium-Versionen: produktiver API-/Entwurfs-/CDN-Download, erneute Originaldateibestätigung, expliziter Wechsel, Offline-Neustart, Rückwechsel und weiterer Neustart. Dateien werden nicht ausgeführt. Eine separate synthetische Zusatzmod prüft ausschließlich den Erhalt anderer aktiver Einträge. Drei-OS-Live-Abnahme für `5525700` bestanden: [48809849290](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48809849290), alle vier Jobs erfolgreich; lokal 222 Tests/UI-Build. Siehe `VALIDATION.md`. Keine Modkompatibilitätsgarantie, keine neue Previewveröffentlichung.

### Override-Daten isoliert vorbereiten (neuer Quellstand, noch keine Packinstallation)

Unter **Mods & Modpacks** einen lokalen `.mrpack`-Pfad eingeben und **Override-Inhalte offline prüfen** wählen. Die neue, getrennte Inhaltsvorschau liest und hasht alle Archivnutzdaten, ohne etwas zu schreiben. Unterstützt werden portable Konfigurationsdateien unter `config/` (`json/json5/toml/cfg/properties/txt/yaml/yml/xml`) und ZIP-Dateien direkt unter `resourcepacks/` oder `shaderpacks/`. ZIPs werden nicht verschachtelt entpackt. Andere Client-Nutzdaten (insbesondere eingebettete Mods, Skripte, ausführbare Dateien und Welten) blockieren die gesamte Vorbereitung. Die bestehende Indexpolitik (exakt 26.2/Fabric 0.19.3, Client-Indexdateien nur als einfache Mod-JARs) bleibt unverändert.

Gemeinsame `overrides/` und `client-overrides/` werden zusammengeführt; bei **exakt gleichem** Ziel gewinnt die Clientdatei, sichtbar in der Vorschau. Groß-/Kleinschreibungsvarianten und Datei-/Verzeichniskollisionen werden abgelehnt. Server-Overrides werden validiert/gehasht und gezählt, nicht vorbereitet. Pfade sind strikt portabel begrenzt; Links/Spezialdateien, ZIP-Header-/CRC-/Größenabweichungen, doppelte Pfade und Nutzdatenbomben werden abgelehnt. Höchstens 4096 ZIP-Einträge/256 Dateien, 16 MiB pro Datei und 64 MiB Nutzdaten insgesamt, maximal 128 ausgewählte Client-Zieldateien und 16 lokale Vorbereitungen.

Nach gesonderter Bestätigung werden **nur** diese Daten unter `pack-preparations/<Inhaltspin>/files/` geschrieben, Abschlussmanifest `preparation.json` zuletzt. Quellinhalt wird erneut gelesen und gegen die Vorschau geprüft. Gleiche Vorbereitung ist idempotent und prüft den vollständigen gespeicherten Baum; veränderte/unvollständige Bestände werden niemals überschrieben/repariert. Ein unterbrochener Schreibvorgang kann eine unvollständige isolierte Vorbereitung hinterlassen, die dann ausdrücklich manuell geprüft werden muss. Keine adversarielle Dateisystem-Sandbox und keine Herkunftssignatur/Sicherheitsgarantie.

**Keine Downloads, keine aktive Konfigurationsübernahme, keine Instanz-/Welt-/Einstellungsänderung, keine Modausführung.** Die bisherigen Pack-Download-/Aktivierungssperren bei Client-Overrides bleiben erhalten. Vollständige isolierte Packinstallation samt Startpfad bleibt offen; dieser vorbereitete Datensatz ist nicht als spielbares Pack zu verstehen. Native neue Ergebnisse siehe `VALIDATION.md`; veröffentlichte Preview unverändert.

Quellstand `7dc60fb`: [native Abnahme 48855390949](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48855390949) vollständig grün auf Windows/Linux/macOS, einschließlich installierter Debugpakete, Override-Prüfung/Vorbereitung/Neustart/Negativfällen sowie bisheriger Live-Modrinth-Abläufe. Lokal 228 Tests/UI-Build bestanden. Das bestätigt die Datenvorbereitung, nicht einen vollständigen Packinstaller oder einen Spielstart mit diesen Konfigurationen.

Neue isolierte Packinstanzen: unterstützte Archive mit Client-Overrides und bereits vollständig lokalen erforderlichen Clientmods lassen sich separat prüfen/installieren und danach ausdrücklich als Spielinstanz auswählen. Eigene JAR-Kopien, Konfigurationen und Welten; Standardinstanz bleibt unberührt. Optionale/serverseitige Mods ausgelassen, kein Download, kein universeller Installer. Konfigurationen sind nach erstmaliger Kopie spiel-/benutzereigen. Quellstand `8ab409c`: [native Drei-OS-/Debugpaketmatrix 48866976834](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48866976834) vollständig erfolgreich. Echte isolierte Linux-Spielwelt samt Offline-Neustart in [48866976854](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48866976854) bestanden; Spielmatrix 8/9, bekannter Mac-Intel-GLFW/Vulkan-Fehler erneut. Lokal 232 Tests/UI-Build. Kein isolierter Windows/macOS-Spielweltnachweis; Details siehe `VALIDATION.md`.

Override-Pack mit fehlenden Pflichtmods: Im Instanzabschnitt zuerst **Packinhalt & fehlende JAR-Quellen offline prüfen**, Pflicht-JARs ausdrücklich wählen und der einzelnen Modrinth-Datenverbindung zustimmen. Der getrennte neue Transferpfad verlangt den vollständigen Inhaltspin, keine bloße Indexvorschau. Nur deaktivierte geprüfte JARs werden abgelegt, keine Packinstallation oder Auswahl. Danach erneut die Instanz prüfen, separat installieren und auswählen. Der alte JAR-only-Pfad bleibt für Overrides gesperrt. Optionale Mods werden weiterhin nicht installiert. Quellstand `8939d70`: [native Drei-OS-Abnahme 48873977479](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48873977479) vollständig grün einschließlich echter Override-CDN-Transfers/Offline-Neustarts und installierter Debugpakete. [Spielregression 48873977478](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48873977478) 8/9: isolierter Linux-Packweltstart/Neustart und öffentliche Windows-/Linux-Spieltests bestanden, bekannter Mac-Intel-Grafikfehler erneut. Keine Ausführung der live heruntergeladenen CDN-JAR behauptet. Lokal 236 Tests/UI-Build bestanden, siehe `VALIDATION.md`.

Optionale Clientmods im isolierten Packpfad: zuerst vollständige Packquellen prüfen, gewünschte optionale Mods bewusst markieren (Standard: keine), fehlende gewählte JARs separat herunterladen und anschließend den **exakten Installationsplan neu prüfen und bestätigen**. Jede Optionsänderung verwirft alte Plan-/Downloadzustimmungen. Inhaltspin plus Planpin binden die genaue Modmenge; bestehende Instanzen werden nicht verändert oder ersetzt. Required-only Altpfad bleibt kompatibel. Keine allgemeine Abhängigkeits-/Laufzeitgarantie. Quellstand `82de7b3`: [native Drei-OS-/Debugpaketabnahme 48877416656](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48877416656) vollständig grün. In [Spielmatrix 48877416612](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48877416612) Linux-Welt mit ausdrücklich optionalem Testharness gespeichert und nach Neustart offline wiedergeöffnet; insgesamt 8/9, erneut bekannter Mac-Intel-Grafikfehler. Keine allgemeine Mod-/Mac-Spielabnahme. Lokal 241 Tests/UI-Build; siehe `VALIDATION.md`.

### Isolierte Packs ohne Overrides

Reine Modlisten und passende Modrinth-Entwürfe benötigen keine künstliche Override-Datei mehr: Quellen prüfen, optionale Mods ausdrücklich wählen, fehlende JARs separat mit Netzwerkzustimmung beziehen, exakten Installationsplan bestätigen und anschließend die Spielinstanz separat auswählen. Eine eigene leere Spielumgebung und private Modkopien werden angelegt. Quarantäne für Override-Daten bleibt davon getrennt und lehnt leere Clientdaten weiterhin ab. Gleiche Grenzen (26.2/Fabric 0.19.3, JAR-Index, keine allgemeine Abhängigkeitsauflösung). Quellstand `fa95b8f`: native Drei-OS-/Debugpaket-/Neustartabnahme [48880693983](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48880693983) **alle vier Jobs erfolgreich**. Spielmatrix [48880694040](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48880694040) **8/9**: echter seedloser Linux-Packweltstart und Wiederöffnung derselben Welt nach netzwerklosem Neustart sowie öffentliche Windows-/Linux-Spieltests erfolgreich. Nur macOS-Intel-Job `150323324697` fehlgeschlagen, erneut bestätigte `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED` und `Failed to allocate VkBuffer`. Kein Mac-Spielerfolg oder allgemeine Modkompatibilität behauptet. Lokal 246 Tests/UI-Build bestanden.

### Instanzdiagnose und bewusster Auswahlwechsel

Die Instanzliste zeigt unvollständige, veränderte oder nicht sicher lesbare Packs als Diagnose und behält gesunde Einträge bei. Eine beschädigte oder fehlende gespeicherte Auswahl wird nicht als Standardinstanz ausgegeben: Spielen/Dateiprüfung bleiben bis zur ausdrücklichen Neuauswahl gesperrt. „Standardinstanz auswählen“, ein gesunder Packeintrag und „Instanzliste neu prüfen“ stehen separat zur Verfügung. Keine automatische Reparatur/Löschung und kein Überschreiben von Packdaten; eine neue Auswahl ersetzt ausschließlich die Auswahlzeigerdatei. Symlink-Zeiger werden nicht ersetzt und benötigen manuelle Prüfung. Mehr als 16 Verzeichniseinträge/unlesbare Verzeichnisse werden sichtbar gemeldet, keine unbegrenzte Suche. Quellstand `4e3f2df`: [49015313377](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49015313377) **alle vier Jobs erfolgreich**, einschließlich neuer Rust-/nativer Drei-OS-/installierter Debugpaket-/Diagnose-/Auswahl-/Neustartprüfungen. Spielregression [49015313356](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49015313356) **8/9**: Linux-Packweltstart mit netzwerklosem Neustart und öffentliche Windows-/Linux-Spieltests erfolgreich; nur macOS-Intel-Job `150765237636` erneut mit bestätigten `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED` und `Failed to allocate VkBuffer` fehlgeschlagen. Kein Mac-Spielerfolg oder allgemeine Modkompatibilität behauptet. Lokal 252 Tests/UI-Build bestanden.

### Packinstanzen archivieren und wiederherstellen

Im Instanzbereich zuerst zu einer anderen gesunden Instanz oder zur Standardinstanz wechseln, dann **Archivieren** wählen und das Verschieben ausdrücklich bestätigen. Der gesamte Packordner wird nach `archived-pack-instances/<Planpin>` verschoben; JARs, Abschlussmanifest, geänderte Konfigurationen und Welten bleiben im selben Baum. **Wiederherstellen** verschiebt ihn zurück, wählt ihn aber nicht automatisch aus. Abbrechen/fehlende Bestätigung verändert nichts. Bestehende oder unvollständige Ziele werden niemals überschrieben; kein automatischer Kopier-/Löschfallback bei Fehlern.

Das ist kein externes Backup und schafft keinen freien Speicher. Je höchstens 16 aktive und 16 archivierte Einträge; beschädigte Packs/Archive bleiben sichtbar zur manuellen Prüfung und werden nicht automatisch repariert. Standardinstanz kann nicht archiviert werden. Ausgewählte/gesperrte Instanzen zuerst bewusst abwählen; während laufendem Spiel schützt die gemeinsame Lease. Lokale 259 Tests/UI-Build bestanden; Quellstand `c0730f8`: native Drei-OS-/Rust-/Debugpaket-/Archivierungs-/Wiederherstellungs-/Neustartabnahme [49220850540](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49220850540) **alle vier Jobs erfolgreich**. Spielmatrix [49220850511](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49220850511) **8/9**: echter Linux-Weltstart und erneute Öffnung derselben gespeicherten Welt nach Archivierung/Wiederherstellung und netzwerklosem Neustart erfolgreich, ebenso öffentliche Windows-/Linux-Spieltests. Nur macOS-Intel-Job `151423144024` erneut mit bestätigten `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED` und `Failed to allocate VkBuffer` fehlgeschlagen. Keine Mac-Spiel-/allgemeine Modkompatibilitätsabnahme behauptet.

### Optionale Projektvorschläge

Unter **Mods & Modpacks → Modrinth · Mods entdecken** werden Sodium (Rendering-Optimierung) und Iris (Shader-Unterstützung) lokal als optionale Vorschläge angezeigt. Das lädt weder Bilder noch Metadaten und aktiviert nichts. Erst Netzwerkzustimmung und ein bewusster Projektklick fragen die native stabile Fabric-26.2-/Lizenzliste ab; keine Version ist vorausgewählt. Fehlt eine unterstützte Version, wird das angezeigt statt eine fremde Zielversion zu verwenden. Lizenz, erforderliche Abhängigkeiten und Konflikte separat prüfen; Vorschlag ist kein Sicherheits-/Kompatibilitätsnachweis. Entwurf, JAR-Download und Aktivierung bleiben getrennte Aktionen. Ohne Zustimmung/im Offline-Modus bleiben Abfrageknöpfe gesperrt. Keine Übernahme fremder Upstream-Standardaktivierung und kein fest kuratiertes Gesamtpaket. Lokal 270 Tests/UI-Build bestanden; Quellstand `2791ebf` (Vorschläge `85d725f` plus UI-Sperrkorrektur): [49223588944](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49223588944) **alle vier Jobs erfolgreich**; neue echte gerenderte Drei-OS-Navigation/Zustimmung/Projektklicks, Lizenz-/nicht vorausgewählte Versionsanzeige, Offline-Neustart und bestehende Rust-/Debugpaket-/Live-API-/CDN-/Sammlungsprüfungen bestanden. Spielmatrix [49223588984](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49223588984) **8/9**: öffentlicher Windows-/Linux-Spielstart und Linux-Packwelt samt Archivierung/Wiederherstellung/netzwerklosem Neustart erfolgreich; nur macOS-Intel-Job `151432150821` erneut mit bestätigten `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED` und `Failed to allocate VkBuffer` fehlgeschlagen. Keine Modausführung der vorgeschlagenen Projekte oder Mac-Spiel-/physische UI-Abnahme behauptet.

### Modrinth-Sammlung lokal sichern

Unter **Mods & Modpacks → Modrinth · Gespeicherte Sammlungen** die aktuelle bewusst gewählte Sammlung benennen und **Aktuelle Pins lokal speichern** wählen. Gespeichert werden nur Projekt-/Versionskennungen und bisherige Metadaten-SHA-256-Pins, keine JARs, API-Antworten, aktuelle Lizenzen/Abhängigkeiten oder Netzwerkzustimmung. Bis zu 64 unveränderliche Einträge mit je 1–16 Projekten. Gleicher Name und gleiche Pins ergeben auch bei umgekehrter Reihenfolge denselben Eintrag; abweichende/beschädigte vorhandene Inhalte werden nicht überschrieben.

**Gespeicherte Sammlungen offline einlesen** funktioniert ohne API. **In Sitzung laden** ersetzt die momentane Sitzungssammlung erst nach Bestätigung; Abbrechen behält sie. Geladene Einträge zeigen ausdrücklich, dass Lizenz/Abhängigkeiten nicht erneut geprüft sind. Exakte Version bewusst ansehen oder vor Entwurf mit neuer Zustimmung erneut nativ prüfen; veränderte API-Metadaten blockieren den alten Pin, kein stilles Aktualisieren. **Entfernen** löscht nach Bestätigung ausschließlich einen gespeicherten Metadateneintrag, nicht Sitzungsauswahl, Entwürfe, JARs oder Welten. Lokale 275 Tests/UI-Build bestanden; Quellstand `0e90012`: [49227280775](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49227280775) **alle vier Jobs erfolgreich**, einschließlich neuer Rust-/nativer Drei-OS-Pin-Speicher-/Lese-/Entfernungs-/Offline-Neustart-/Live-API-Wiederprüfungen und bestehender UI-/Debugpaket-/CDN-/Sammlungsabnahmen. Spielmatrix [49227280767](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49227280767) **8/9**: öffentliche Windows-/Linux-Spieltests und echte Linux-Packwelt samt Archivierung/Wiederherstellung/netzwerklosem Neustart bestanden. Nur macOS-Intel-Job `151444326388` erneut mit bestätigten `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED` und `Failed to allocate VkBuffer` fehlgeschlagen. Kein Mac-Spiel-/allgemeiner Modkompatibilitäts-/physischer UI-Nachweis behauptet.

Die gespeicherte Sammlungsbibliothek ist zusätzlich über ihre echte gerenderte Oberfläche auf Windows/Linux/macOS abgenommen: frische Bestätigung, Abbrechen ohne Sitzungsänderung, Ersetzen statt Zusammenführen, Metadatenentfernung ohne Mod-/Sitzungslöschung und identisches Wiederspeichern – auch nach Offline-Neustart. Metadaten bleiben sichtbar ungeprüft und Netzwerkzustimmung wird nicht wiederhergestellt. Lokal 279 Tests/UI-Build bestanden. Quellstand `15d47cd`: [native Abnahme 49289745440](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49289745440) **alle vier Jobs erfolgreich**, einschließlich gerendertem Sammlungsablauf auf Windows, Linux und macOS in beiden Prozessen. [Spielregression 49289745400](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49289745400) **8/9**: echter Linux-Packweltstart, Archivierung/Wiederherstellung und erneute Öffnung derselben Welt nach netzwerklosem Neustart sowie öffentliche Windows-/Linux-Spieltests bestanden. Nur macOS-Intel-Job `151655941869` erneut fehlgeschlagen mit bestätigten `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED` und `Failed to allocate VkBuffer`. Keine Mac-Spiel-/allgemeine Modkompatibilitätsabnahme behauptet.

### Sammlungs-Pins zwischen Installationen übertragen

Bei einem gesunden gespeicherten Eintrag **Pins als JSON exportieren** wählen und den sichtbaren Text bewusst kopieren/sichern. Auf der anderen Installation unter **Sammlung als JSON exportieren / importieren** einfügen und **Sammlungsimport offline prüfen** wählen. Vorschau von Name/Projekt-/Versions-/Metadatenpins prüfen; nur nach neuer ausdrücklicher Bestätigung **Geprüfte Pins nur in Bibliothek importieren**. Abbrechen schreibt nichts; Bearbeiten verlangt neue Vorschau/Bestätigung. Import lädt die Sammlung nicht in die Sitzung und aktiviert nichts. Beschädigte vorhandene Snapshots werden nicht überschrieben. Nur Schema-1-Pins (maximal 16 KiB), keine JARs, Lizenzen, Kontodaten oder Netzwerkzustimmung. Späteres Laden/erneute Online-Pin-/Abhängigkeitsprüfung und separat bestätigte Downloads bleiben erforderlich. Neue Drei-OS-Abnahme ausstehend; lokal 284 Tests/UI-Build bestanden.

Aktueller Abnahmestand des portablen Imports: lokale 284 Tests und UI-Build bestanden. Native Läufe `49294874206` / `49294874205` auf `522b951` gestartet; Abschluss wegen GitHub-API-Ratenlimit noch nicht feststellbar. Nicht als Drei-OS- oder Spielabnahme dieses neuen Features werten. Bisher bestätigte gespeicherte Bibliotheksbedienung bleibt separat dokumentiert.

### Lokale UI-Regressionen ausführen

`npm ci --prefix launcher/ui --ignore-scripts` und `npm test --prefix launcher/ui` führen auch acht Tests der echten clientkompilierten Svelte-Oberfläche in jsdom aus. Sie prüfen unter anderem asynchrone Exportanzeige, Imports mit Bestätigung/Abbruch/Eingabeänderung, Sitzungsbeibehaltung, Fehler-/Refreshverhalten und Browser-Vorschau ohne IPC. Native Befehle sind dort weiterhin Doubles; sie ersetzen keine Drei-OS-/physische Abnahme. Temporäre Browserbundles werden nur im ausgeschlossenen node_modules-Verzeichnis erstellt und entfernt, jsdom wird nicht Teil der Produktions-App. Aktuell 292 lokale Tests und UI-Build/Audit erfolgreich; native Endergebnisse des portablen Imports wegen Actions-API-Ratenlimit unverifiziert.

### Tastaturbedienung der Sammlungsbestätigungen

Importvorschau und Laden-/Entfernen-Abfrage setzen den Fokus zuerst auf die Erklärung, nicht auf die Zustimmung. Innerhalb der geöffneten Abfrage mit **Escape** abbrechen; während einer laufenden Aktion bleibt Abbruch dort gesperrt. Danach geht der Fokus zum Auslöser zurück, andernfalls zum Hauptinhalt. **Tab** bleibt normale Seitennavigation, keine modale Tastaturfalle. Beim Wechsel der Sammlungsaktion wird die Zustimmung erneut verlangt. Eingabeänderungen im JSON-Feld behalten den Fokus und verwerfen die Vorschau. Lokal 298 Tests/UI-Build/Audit bestanden; native/physische Tastatur-/Screenreader-/DPI-Abnahme bleibt separat offen, CI-Ergebnisse weiterhin wegen API-Ratenlimit unverifiziert.

### Aktueller Abnahmestand

Nachgeholter Nachweis per gebündelter `gh api graphql`-CheckRun-Abfrage: Quellstand `1f49e90`, [native Launcher-Matrix 49296418492](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49296418492) **alle vier Jobs erfolgreich** (Linux `151677119321`, Windows `151677119396`, macOS `151677119440`, Zielprüfung `151677118912`). Damit sind portabler Pinexport/-import samt nativem Vorschau-/Abbruch-/Bestätigungs-/Offline-Neustartablauf und acht clientkompilierte UI-Tests auf diesem Stand bestätigt. [Spielmatrix 49296418622](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49296418622) **8/9**: öffentliche Windows-/Linux-Spieltests, Distribution und Linux-Packwelt/Offline-Neustart bestanden. Nur Mac-Intel `151679820026` fehlgeschlagen; GraphQL-Annotationen bestätigen `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED`, `Failed to allocate VkBuffer`. Kein Mac-Spiel-/allgemeiner Modkompatibilitätsnachweis. Vorgängerlauf `49294874206` war auf Linux abgebrochen (nicht vollständig bestanden), Windows/macOS erfolgreich; der spätere vollständige Stand ist maßgeblich. Artefakte hier nicht heruntergeladen oder entpackt.

Die Kontextfokus-/Escape-/Rücksprungbedienung ist außerdem auf Archivierung/Wiederherstellung von Packinstanzen und das Entfernen lokaler Modpack-Bibliothekseinträge ausgeweitet. Diese neuesten Fokusänderungen warten noch auf eigene native Abnahme; physische Bedienungsfreigabe ist weiterhin separat. Lokal nun 304 Tests/UI-Build/Audit erfolgreich.

### Aktuelle Bestätigungsregression: Drei-OS-Matrix bestanden

Quellstand `feb498e92719d1971fa9bc696872af5a8ba17746`: [native Launcher-Matrix 49300480340](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49300480340) **alle vier Jobs erfolgreich** – Linux `151691470579`, Windows `151691469828`, macOS `151691470250`, Zielprüfung `151691470478`. Umfasst die nativen Rust-/App-/Debugpaket-/Modrinth-/portablen Import-/Offline-Neustartregressionen sowie die 20 clientkompilierten Bedienungstests. Die gezielten Fokus-/Escape-Ereignisse werden in jsdom mit IPC-Doubles geprüft; kein physischer Eingabe-/Screenreadernachweis daraus ableiten. [Spielmatrix 49300480320](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49300480320) **8/9**: öffentliche Windows-/Linux-Spieltests, Distribution und echte Linux-Packwelt-/Offline-Neustartregression bestanden. Nur Mac-Intel `151694789410` fehlgeschlagen; Annotationen bestätigen erneut `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED`, `Failed to allocate VkBuffer`. Ergebnisse/Annotationen per gebündelter GitHub-GraphQL-Abfrage verifiziert, nicht aus dem Exitcode des Beobachters gefolgert. Keine Artefakte heruntergeladen/entpackt.

Lokal weiterhin **304 Tests** (119 Node, 80 Launcher-Python, 105 Client-Python), UI-Build/Audit/diff bestanden. [Kompakter aktueller Abschlussstand](STATUS.md). Die dort genannten Produktumfangs-/Eigentümer-/Hardware-/Signiergrenzen bleiben offen; keine Module, Releaseartefakte oder öffentliche Preview geändert.

### Gespeicherte Zusatzmods offline auf Abhängigkeitshinweise prüfen

Unter **Mods & Modpacks → Gespeicherte Zusatzmods · Offline-Abhängigkeitshinweise** die Diagnose ausdrücklich anfordern. Standardaktion liest gespeicherte Standardauswahl; die separate Instanzaktion liest die ausgewählte isolierte Kopie. Keine Checkbox-Entwürfe. Quellen werden erneut auf Größe/Hash geprüft. Bericht zeigt deklarierte Abhängigkeiten, harte Konflikte, Konflikthinweise und optionale Hinweise samt Originalanforderung und sicher bestimmbarem Anbieter. „Nicht aufgeführt“ ist kein sicherer Fehlbefund; verschachtelte JARs und Fabric-API-Untermodule bleiben ungeklärt. Nur begrenzte stabile numerische Versionsregeln werden verglichen; die Zielwerte Java/Minecraft/Fabric sind keine Laufzeitmessung. Keine automatische Ergänzung/Installation, kein Eingriff in die aktive Auswahl oder Startentscheidung und keine Gesamtfreigabe. Bericht wird bei erneuter Aktion/Refresh verworfen. Lokal 311 Tests/UI-Build/Audit bestanden. Quellstand `64f49993089978f6aee4d296b0482985b0895050`: [native Launcher-Matrix 49306937442](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49306937442) **alle vier Jobs erfolgreich** – Linux `151713802834`, Windows `151713802614`, macOS `151713802759`, Zielprüfung `151713802142`. Neue Rust-Teilvergleichs-/Metadatenprüfungen und echte lokale Diagnose über native IPC in drei Prozessen sowie installierten Debugpaketen bestanden. Python prüft Auswahlpin, alle sieben Relationszeilen, Zielwerte/Kennzahlen und unveränderte JAR-/Welt-/Bibliotheksdateien unabhängig; die leere CLI-Auswahl ergibt leeren Bericht. Die vier gezielten UI-Tests bedienen die clientkompilierte Svelte-App mit IPC-Doubles und bleiben davon getrennt. [Spielmatrix 49306937285](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49306937285) **8/9**: öffentliche Windows-/Linux-Spieltests, Distribution und echte Linux-Packwelt-/Offline-Neustartregression bestanden. Nur Mac-Intel `151716598303` fehlgeschlagen; Annotationen bestätigen erneut `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED`, `Failed to allocate VkBuffer`. Ergebnisse/Annotationen per GitHub-GraphQL verifiziert; keine Artefakte heruntergeladen/entpackt. Kein Mac-Spiel-, vollständiger Solver- oder allgemeiner Kompatibilitätsnachweis.


### Offline-Diagnose der ausgewählten Spielinstanz

Im Mods-Bereich gibt es getrennte Aktionen für gespeicherte Standard-Zusatzmods und die ausgewählte Spielinstanz. Letztere liest bei isolierten Packs die installierten Modkopien einschließlich gewählter optionaler Mods. Eine ungültige oder zwischenzeitlich geänderte Auswahl ist ein Fehler, kein Wechsel zur Standardauswahl. Der Bericht zeigt Instanzidentität, Auswahlpin und eigenen Kontextpin. Beide Aktionen bleiben lokal und read-only; sie ändern weder Mods noch Auswahl und sind kein vollständiger Fabric-Solver oder Start-/Kompatibilitätsnachweis. Der Bericht wird bei Aktualisierung verworfen. Native Drei-OS-Abnahme auf `076e632` erfolgreich ([49376801178](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49376801178)); Spielregression 8/9 mit erneut bestätigtem Mac-Intel-Grafikfehler. Nachweise und verbleibende Grenzen siehe STATUS/VALIDATION.


### Unterstützte stabile Fabric-Bereiche

Zusätzlich zu numerischen Vergleichen, Leerzeichen-UND und Listen-ODER unterstützt die Offline-Diagnose die Fabric-0.19.3-Regeln für `^`, `~` und `a.x`/`a.b.x` (auch `X`/`*`, nur `=` oder ohne Operator). Wichtig: **nicht npm-SemVer** – `^0.18` umfasst `0.19.3`, `~1` dagegen nur die Linie `1.0`. Vorab-/Buildversionen, tiefere Wildcards wie `1.2.3.x`, unbekannte Anbieter und sonstige Syntax bleiben ungeklärt. Keine allgemeine Kompatibilitäts- oder Startfreigabe. Native Drei-OS-Abnahme auf `c41cb85` erfolgreich ([49486926262](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49486926262)); Spielregression 8/9 mit erneut bestätigtem Mac-Intel-Grafikfehler. Details und offene Grenzen in STATUS/VALIDATION.


### CI-Referenzprüfung der Fabric-Prädikate

`tools/fabric-predicate-oracle.py --output <neue-datei.json>` ist ein ausschließlich für die Entwicklung/CI gedachtes Online-Testwerkzeug, kein Launcher-Befehl. Es benötigt JDK 21 und holt nur feste hashgeprüfte Originalquellen von GitHub. Danach den expliziten Rust-Test `modpacks::dependencies::tests::upstream_fabric_predicate_conformance` mit `--ignored --exact --nocapture` und `NOVA_FABRIC_ORACLE_EVIDENCE=<datei>` ausführen. Alleiniger Java-Erfolg ist noch kein bestandener Rust-Vergleich. Normale Offline-Tests und die produktive Diagnose bleiben ohne dieses Werkzeug. Direkter Original-Java-/Rust-Differentialnachweis auf `6cd93c8` für Windows/Linux/macOS bestanden ([49580148968](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49580148968), jeweils 10.071 Paare). Spielregression 8/9 mit erneut bestätigten Mac-Intel-Grafikfehlern. Details und Grenzen siehe STATUS/VALIDATION.


### Vorab- und Buildversionen in der Offline-Diagnose

Zusätzlich zu stabilen Versionen werden begrenzte ASCII-Vorab-/Buildkennungen ausgewertet: `1.0-rc.2` liegt vor `1.0`; `1.0+build.7` und `1.0+other` sind für den Versionsvergleich gleich. Originalversionen bleiben im Bericht sichtbar. Maximal vier numerische Kernkomponenten, ganze Version 128 Bytes, je Suffix höchstens 16 Kennungsteile à 32 Bytes. Leere Suffixe, numerische Vorabteile mit führenden Nullen, Wildcard-Suffixkombinationen, tiefere Wildcards und sonstige nicht unterstützte Formen bleiben ungeklärt. Keine Anbieterversion für Aliasse erfinden, kein allgemeiner Solver oder Startblocker. Dieser Abschnitt erweitert die früher dokumentierte stabile Teilmenge. Native Drei-OS-Abnahme auf `57d7278` erfolgreich ([49590214378](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49590214378)), einschließlich Original-Java-/Rust-Vergleich mit je 23.154 Paaren. Spielregression 8/9 mit erneut bestätigten Mac-Intel-Grafikfehlern. Details und Grenzen siehe STATUS/VALIDATION.


### Isolierter Packwelttest unter Windows (CI-Abnahme bestätigt)

Der CI-Welttreiber erfasst jetzt einen unveränderlichen Create-Kontext und prüft die Wiederöffnung derselben isolierten Instanz samt Release-/Harness-/Java-Belegen. Linux behält seinen loopback-only OS-Namespace. Windows verwendet den bekannten hashgepinnten Mesa-Software-Renderer und prüft native Offline-Gates, nicht externe Netzwerksperren. Öffentlicher Preview-/Standardinstanzstart bleibt davon getrennt. Artefakte enthalten kleine `launcher-world-context.json`/`launcher-world-evidence.json`-Belege, keine veröffentlichten Welten oder neue Releases. Echter isolierter Windows-Packwelterfolg auf `812db91` bestätigt ([Job 152725941108](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49595127713/job/152725941108)); erweiterte Spielmatrix 9/10 mit erneut bestätigtem Mac-Intel-Grafikfehler. Native Drei-OS-Matrix vollständig erfolgreich. Grenzen und Nachweise siehe STATUS/VALIDATION.


### Hinweise bei fehlgeschlagenem Spielstart

Enthält die Ausgabe des gerade gestarteten Spiels bekannte Grafik-, Java-Heap-, Fabric-Lade-, Java-Klassenversion- oder Speicherplatzmeldungen, ergänzt der Launcher den Originalfehler um vorsichtige deutschsprachige Prüfhinweise. Das sind **keine gesicherten Ursachen und keine automatische Reparatur**: Mods, Welten, Java, RAM und Treiber werden nicht verändert. Originalfehler/Exitstatus bleiben sichtbar. Unbekannte Fehler bleiben unverändert; Erfolg oder bewusster Stop erhalten keine Fehlerhinweise. Erkennung nur im Arbeitsspeicher anhand fester Muster, ohne zusätzliche Protokollspeicherung oder Netzwerkanfrage. Bekannte Mac-Grafikprobleme sind damit nicht behoben. Implementierungs-/Abnahmestand: `STATUS.md`.


### Beschädigte lokale Startzustandsdateien

Einstellungen (`settings.json`, maximal 16.383 Bytes), lokale Profilwahl (`profile-selection.json`, maximal 4.096 Bytes) und Installationszeiger (`installed.json`, maximal 1 MiB) werden nur als reguläre, begrenzt gelesene Dateien akzeptiert. Bereits vorhandene Symlinks, Verzeichnisse und Spezialdateien werden abgewiesen. Vorhandene ungültige Dateien erzeugen einen Fehler statt stiller Standardwerte; sie werden nicht automatisch überschrieben oder gelöscht. Nur eine fehlende Datei erhält ihr bisheriges Standard-/Leer-Verhalten. Vor manuellen Änderungen Daten sichern und Fehlermeldung prüfen. Das ist keine adversariale Dateisystem-Sandbox und keine umfassende Produktions-Recovery-Freigabe. Prüfstand siehe `STATUS.md`.


### Ressourcen-/Shader-ZIPs aus dem Packindex

Für isolierte `.mrpack`-Instanzen sind zusätzlich Indexdateien direkt unter `resourcepacks/*.zip` und `shaderpacks/*.zip` unterstützt. **Packinhalt & fehlende Datei-Quellen offline prüfen** zeigt erforderliche und optionale Daten. Optionale Dateien bewusst wählen; fehlende Dateien separat markieren, Modrinth-Verbindung bestätigen und herunterladen. ZIPs bleiben zuerst im inaktiven `pack-data-cache`, JARs in der bisherigen Zusatzmodablage. Erst Installationsplan prüfen, Vertrauen in Code **und Daten** bestätigen und eine neue isolierte Instanz erzeugen. Diese wird nicht automatisch ausgewählt; Ressourcen/Shader werden nicht automatisch in den Spieloptionen aktiviert.

Nur direkte freigegebene Modrinth-CDN-Adressen ohne Redirects. Größe/SHA-512 und ZIP-Header werden geprüft; **keine vollständige ZIP-, Sicherheits- oder Kompatibilitätsprüfung** und keine Extraktion. 128 MiB pro Datei, 512 MiB pro Downloadgruppe/ausgewähltem Instanzinhalt, höchstens 512 MiB deklarierte ZIP-Indexdaten; Cache höchstens 1 GiB/256 Dateien. Vorhandene beschädigte Cacheeinträge nicht überschreiben, keine automatische Bereinigung; vor manueller Änderung Launcher/Spiel beenden und Daten sichern. Zielkollision mit Overrides ist ein Fehler. JAR-only-Übernahme bleibt bei Index-ZIPs gesperrt, statt Daten still zu verlieren. Andere Nicht-JAR-Indexdateien sind weiterhin nicht unterstützt. Nach dem Kopieren sind ZIPs veränderliche Instanzdaten wie Konfigurationen; Hashes des ursprünglichen Seeds sind keine Laufzeit-Unveränderlichkeitszusage. Nachweisstand siehe `STATUS.md`.
