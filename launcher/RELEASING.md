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

## Historical implementation/evidence records

# Unknown Nova: Release- und Abnahmeweg

**Öffentlich veröffentlicht: `0.1.0-preview.1` – ausdrücklich Vorabversion, keine vollständige Launcher-/Client-Abnahme.**

- [Launcher: Windows/Linux x86_64, macOS Apple Silicon/Intel](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/launcher-v0.1.0-preview.1)
- [Standalone-Mod und Fabric API für Minecraft 26.2](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/client-v0.1.0-preview.1)
- Release-Codecommit: `2b2da44c94748779b84e22ec1f3e52fe34f7f521`. Native Produktionsbuilds, keine Debugpakete. Unsigniert/nicht notarisiert, kein Launcher-Selbstupdate. Minecraft 26.3 und Live-Injection nicht freigegeben.
- [Installationsanleitung](releases/PREVIEW-INSTALLATION-DE.md), [präzise Nachweise und Grenzen](VALIDATION.md). Beide Releases enthalten Prüfsummen und entsprechende Quellen. CI-/Browser-Vorschauen sind davon zu unterscheiden.

## Bewusst getrennter Preview-Kanal

`preview-release.yml` baut vier native Zielpakete, führt die komplette wiederverwendete Client-/Spiel-/Launcher-Welt-CI aus und veröffentlicht erst nach diesen Gates. Preview-Launcher werden ausdrücklich mit `NOVA_RELEASE_CHANNEL=preview` kompiliert und kennzeichnen den Kanal sichtbar. Nur sie nehmen auch veröffentlichte Client-Prereleases an; der Standardpfad `latest()` bleibt strikt stabil und lehnt Drafts/Prereleases ab. Es gibt keinen Laufzeit-Umgebungsvariablen-Schalter zum heimlichen Kanalwechsel.

Zuerst werden beide Releases als Entwürfe vollständig hochgeladen und auf Assets/GitHub-SHA-256 geprüft. GitHub vergibt dabei temporäre `untagged-*`-URLs: diese sind ausschließlich bei der Draftprüfung erlaubt; veröffentlichte URLs müssen exakt zum echten Release-Tag passen. Beim ersten Lauf hielt diese zu strenge Draft-URL-Prüfung die Publikation an. Nach der Korrektur wurden die beiden vollständigen Entwürfe erneut geprüft, bewusst veröffentlicht und die endgültigen öffentlichen Tags/URLs/Digests verifiziert. Die vier Installer- und sechs Verifikationsjobs bestanden; der ursprüngliche Publishjob bleibt als fehlgeschlagen sichtbar. Keine fehlgeschlagenen Tests übersprungen und keine Binärdateien nachträglich umgepackt.

Für den nächsten Preview Versionen in Cargo/Tauri/UI, Workflow und zugehörigen Releasehinweisen gemeinsam erhöhen. Vorhandene veröffentlichte Tags/Assets niemals still überschreiben. Die nachfolgenden Wege für stabile/signierte Kanäle sind weiterhin noch nicht vollständig freigegeben.

## Clientkanal (ohne Nova-Backend)

1. Workflow **Prepare verified Nova client release** auf dem gewünschten geprüften Commit starten; Version `x.y.z`. Die wiederverwendete Client-CI muss Source/Build und beide netzisolierten Spieljobs bestehen.
2. Der Builder prüft Nova-Metadaten und Upstream-Lizenzen. Er packt `unknown-nova.jar`, Fabric API, gepinnte Fabric-/Mojang-JSON-Profile, Manifest und entsprechendes Quellarchiv. Minecraft-Binaries/Assets werden nicht mitverteilt. Java-25-Pakete kommen aus Temurins offiziellem GitHub-Repository; Plattform/Hash werden gepinnt. Fabric-Libraries erhalten explizite Prüfsummen.
3. Der Workflow erzeugt nur einen **Entwurf** `client-vx.y.z`. Dateien, Lizenzen, Plattform-/Launcherkompatibilität prüfen und erst dann bewusst veröffentlichen. Keine automatisch als fertiger Client ausgegebenen Entwicklungsartefakte.
4. Der stabile Launcher liest nur veröffentlichte stabile `client-v*`-Releases im festgelegten Repository. GitHubs SHA-256 des Manifest-Assets ist Pflicht; anschließend werden Größe/SHA-256 aller vier verwalteten Dateien geprüft. Dies vertraut GitHub/TLS und den Releaseberechtigten, ist **keine unabhängige Signatur des Clientmanifests**.
5. Sequenzen steigen monoton (Workflow-Run-ID); automatische Downgrades und wiederverwendete Sequenzen mit verändertem Inhalt werden verweigert. Die jüngste Sequenz innerhalb der letzten 100 GitHub-Releases wird gewählt. Ein sehr großes gemischtes Releasearchiv benötigt vor Erreichen dieser Grenze einen paginierten Katalog.

Installationen werden in temporären eigenen Verzeichnissen vorbereitet. Erst nach vollständiger Prüfung wird der aktive Zeiger atomar ersetzt. Alte Releaseverzeichnisse bleiben bestehen; kein pauschales Leeren von `mods`, keine Saves-/Configmigration oder Vanilla-Verknüpfung. Bei Netzwerk-/Hashfehlern bleibt der vorherige aktive Zeiger erhalten. Bei beschädigten eigenen Releaseverzeichnissen lädt die Reparatur zunächst alle vier Dateien in ein neues Stagingverzeichnis. Erst nach Prüfsummenprüfung verschiebt sie das gesamte alte Verzeichnis (einschließlich unerwarteter Dateien) unter `recovery/` und aktiviert den Ersatz. Bei Downloadfehlern bleibt die alte Installation unverändert; bei fehlgeschlagenem Austausch wird sie zurückverschoben. Backups werden nicht automatisch gelöscht. Kein adversarialer Dateisystem-Lock/freier Speicher-/Power-Loss-Gesamtbeweis.

## Launcherpakete und Selbstupdates

- Workflow **Package Unknown Nova Launcher**, zunächst unsigniert, erzeugt native Entwicklungspakete als Artefakte. Diese müssen pro Zielplattform installiert und getestet werden. Ohne Signierung bleibt das Selbstupdate deaktiviert.
- Für signierte Pakete muss der Repository-Eigentümer einen **eigenen Nova-Updaterschlüssel** erzeugen und folgende Actions-Secrets über GitHub Settings → Secrets and variables → Actions hinterlegen:
  - `NOVA_UPDATER_PUBLIC_KEY` (öffentlicher Minisign/Tauri-Schlüssel)
  - `TAURI_SIGNING_PRIVATE_KEY` (privater Signierschlüssel)
  - optional `TAURI_SIGNING_PRIVATE_KEY_PASSWORD`
- Schlüssel ausschließlich auf einem vertrauenswürdigen Eigentümergerät erzeugen (Tauri `signer generate`), außerhalb des Repositorys sichern. Niemals private Schlüssel, Passwörter oder GitHub-Tokens in Chat, Quellcode oder Release-Assets kopieren. Den Upstream-Schlüssel nicht übernehmen. Die aktuelle Agent-GitHub-Verbindung hat für Secretverwaltung **HTTP 403** geliefert; daher wurde hier kein ungesicherter Ersatzschlüssel erzeugt.
- Signierten Paketworkflow starten. `tools/build-updater.py --version x.y.z --platform target=/path/to/bundle --out latest.json` verknüpft existierende Bundles mit ihren `.sig`-Dateien. Explizite Targets: `linux-x86_64`, `windows-x86_64`, `darwin-aarch64`, `darwin-x86_64`. Nur tatsächlich gebaute/getestete Plattformen aufführen.
- Versionierte Bundle-Assets unter `launcher-vx.y.z` veröffentlichen. Erst danach `latest.json` unter dem eigenen Updatekanal-Tag `launcher-stable` bereitstellen. Der native Updater prüft Bundles mit dem eingebauten öffentlichen Schlüssel. Kein LiquidLauncher-Updateendpunkt/Schlüssel im aktiven Nova-Pfad.
- Tauri-Updatersignaturen sind **nicht** Windows-Authenticode bzw. Apple-Code-Signing/Notarisierung. Diese Vertrauensketten benötigen zusätzliche Eigentümerzertifikate und eigene Plattformabnahmen; sie wurden hier nicht erstellt oder gekauft.
- Vor neuen Launcher-Releases Cargo-Workspace-, Tauri- und UI-Version gemeinsam erhöhen, Lockdateien prüfen. Private Signierschlüssel dauerhaft und sicher sichern; Verlust lässt sich nicht durch stille Schlüsselrotation reparieren.

## Konto und Offline

Microsoft-Device-Code verlangt ein gültiges Minecraft-Java-Profil. Keine Passwortfelder, keine Nova-/LiquidBounce-Premiumkonten. Tokens werden nicht an die Oberfläche zurückgegeben. Ohne „merken“ nur Sitzung; mit „merken“ OS-Credential-Store, kein Klartext-Fallback. Abmelden entfernt den lokalen Eintrag, ist keine serverseitige Tokenrevokation. OS-Speicherfehler werden angezeigt; Linux benötigt eine laufende Secret-Service-Sitzung, Windows/Mac ihre jeweiligen Kontospeicher. Echte Anmeldung/Refresh/Neustart/Logout auf allen Plattformen noch manuell abnehmen.

Für einen Launcherstart ohne automatische Netzaufrufe vorher den Offline-Modus in den Einstellungen speichern oder die native Anwendung mit `--offline` starten. Dieser Modus sperrt auch die nativen Online-Kommandos; Abmelden/lokaler OS-Kontospeicher bleiben verfügbar. Ein ausdrücklich gewählter Offline-Spielstart allein verhindert nicht die Onlineprüfung eines zuvor normal gestarteten Launchers. Offline verlangt ein lokales Offline-Profil oder ein zuvor gemerktes Microsoft-Profil und vorher vollständig online vorbereitete Spieldateien/Java. Lokale Profile sind explizit als nicht authentifiziert gekennzeichnet und berechtigen nicht zu authentifizierungspflichtigen Servern. Der Launcher ruft offline keinen Release-/Refreshpfad auf; Downloadhelfer verweigern fehlende Dateien und Assets werden lokal geprüft. Ein tatsächlicher netzisolierter **Linux-Launcher→Spiel→dieselbe gespeicherte Welt**-Wiederstart mit per IPC angelegtem lokalem Profil, automatischer gepinnter Temurin-25-Neuinstallation und unveränderter Java-Datei nach dem Neustart wurde im Entwicklungsstand `0163712` erfolgreich geprüft; reale Microsoft-Konten und macOS-Spielstarts bleiben offen. Der spätere Windows-Nachweis unten prüft Offline-Modus und native Netzwerkgates, aber keinen OS-Netzwerkentzug.

## Zusätzlicher automatisierter Paketstand

Die Debug-CI prüft jetzt echte Drei-Start-Settings-/Offline-IPC-Verläufe vor und nach Paketinstallation. Windows-NSIS, Linux-Debian und macOS-DMG einschließlich Deinstallation und erhaltener Testwelt sind auf `cdfcc76` bestanden. Die veröffentlichten Produktionspakete wurden zusätzlich für ihre jeweiligen Zielarchitekturen gebaut, aber noch nicht genauso vollständig physisch abgenommen. Das ist keine Signierung/Notarisierung und ersetzt keine reale Konto-/Minecraft-/Update-Abnahme. Die native Testintegration wird nicht in Releasebuilds kompiliert. [Genaue Protokolle und Vorläuferfehler](VALIDATION.md).

## Noch zwingende Gesamtabnahme

- [ ] Native Builds und Installer aller beanspruchten Plattformen grün, Installation/Deinstallation/Neuinstallation mit fremden Daten geprüft.
- [ ] Eigene Signierung, veröffentlichter Client- und Launcherkanal, gültige sowie manipulierte/veraltete Updates über echte installierte Versionen geprüft.
- [ ] Microsoft-Anmeldung, optionaler OS-Speicher, Refresh, Prozessneustart, Logout und fehlende/gesperrte Stores geprüft.
- [x] Linux: lokales Profil über echte IPC anlegen und wiederherstellen; automatische Java-25-Neuinstallation sowie frische Minecraft-/Assetinstallation bis Einzelspieler über **diesen** Launcher, anschließend netzisolierter Offline-Wiederstart derselben Welt mit derselben geprüften Java-Datei. [Entwicklungs-CI 47895826014](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47895826014), keine nachträgliche Änderung des veröffentlichten Preview-Artefakts.
- [x] Windows x64: öffentlicher Clientdownload über `nova_install`, verwaltetes Java 25, lokales Profil und Wiederstart derselben Welt erfolgreich auf `e316d7b` / [48077635442](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48077635442). Vier native Offline-Netzwerkgates geprüft, **keine OS-Netzwerkisolation**.
- [ ] Dieselbe Spielabnahme für reale Microsoft-Konten und macOS. macOS Intel scheitert auf der gehosteten virtuellen GPU weiterhin an OpenGL-Kontext/Vulkan-Pufferallokation (ursprünglicher Metal-SIGABRT mit CI-only MoltenVK-Option vermieden); kein bestandener Apple-Silicon-Spielnachweis.
- [ ] Abbruch, zweiter Prozess, Downloadunterbrechung, kaputte Dateien, Datenträger voll, Rechtefehler, Repair/Rollback, Launcher-/Gamecrash geprüft.
- [ ] Physische Tastatur-/Maus-/Skalierungs-/Screenreader-/Plattform-UI-Abnahme und sichere Protokolle geprüft.

Erst danach darf der Launcher „komplett fertig“ heißen. Die vollständige Client-Modulzusammenführung ist davon unabhängig weiterhin offen.


Die ausführbaren manuellen Konten-/UI-/Signierschritte stehen in [ACCEPTANCE.md](ACCEPTANCE.md). Neuere Desktop-/Pakettests aller drei Betriebssysteme einschließlich der UI-/Prozessdiagnostik-Korrekturen bestanden auf `e316d7b` / [48077635483](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48077635483). Diese Entwicklungsprüfungen ändern keine bestehenden Preview-Tags oder Binärassets und sind keine Produktionssignierung.
