> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](../../migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

## Unknown Nova Launcher — erste öffentliche Vorabversion

**Native Releasebuilds, keine Debug-Launcher:**

| Plattform | Download |
| --- | --- |
| Windows x86_64 | `*-windows-x86_64-setup.exe` |
| Linux x86_64 (Ubuntu 24.04-Buildbasis) | `*-linux-x86_64.deb` oder `*-linux-x86_64.AppImage` |
| macOS Apple Silicon | `*-macos-aarch64.dmg` |
| macOS Intel | `*-macos-x86_64.dmg` |

**Unsigniert / nicht notarisiert.** Betriebssystem-Schutzwarnungen sind möglich. Herkunft und Prüfsummen prüfen; bei Zweifel nicht ausführen. Keine Windows-/Linux-ARM- oder 32-Bit-Unterstützung zugesagt.

Der sichtbare **Preview-Kanal** lädt den [Nova-26.2-Previewclient](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/client-v0.1.0-preview.1) aus diesem Repository. Installierte Dateien, Bibliotheken und Assets werden geprüft; normale Instanzdaten bleiben getrennt. Lokale Offline-Profile und Microsoft-Anmeldeoberfläche sind vorhanden. Der Inject-Tab erkennt lediglich laufende Instanzen – **keine Live-Injection**.

Automatische **Launcher-Selbstupdates sind ohne eigene Signierschlüssel deaktiviert**. Die Mod-Zielversion ist **26.2, nicht 26.3**. Der erste Spielstart benötigt Internet zur Dateivorbereitung. Lokale Profile ersetzen keine Microsoft-Berechtigung für authentifizierte Server.

Ein echter Linux-Launcher-zu-Welt-Start und der Wiederstart derselben Welt mit `--offline` ohne externe Netzwerkverbindung werden in CI geprüft. Keine abgeschlossene Microsoft-Konto-, Windows-/macOS-Spiel-, manuelle UI- oder Produktionssignierungsabnahme. Deshalb ausdrücklich **Prerelease**, nicht „komplett fertig“. Vor Benutzung Welten sichern.

**INSTALLATION-DE.md**, **SHA256SUMS.txt** und entsprechende **Quellen** sind beigefügt. Kein eigener Nova-Backendserver; eigene Releases/Updates ausschließlich GitHub. Upstream-Urheber-/Lizenzhinweise bleiben erhalten.

### Build- und Veröffentlichungsnachweis

Release-Code: `2b2da44c94748779b84e22ec1f3e52fe34f7f521`. Im [Releaseworkflow](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47888337734) bestanden alle **vier Paketbuilds und sechs Verifikationsjobs**. Der Publishjob hielt an GitHubs temporären Draft-URLs an; nach Korrektur der reinen Veröffentlichungsprüfung wurden beide vollständigen Entwürfe erneut geprüft, bewusst veröffentlicht und die öffentlichen Tags, endgültigen URLs sowie GitHub-SHA-256-Digests erfolgreich verifiziert. Die Binärdateien blieben unverändert. Deshalb ist der ursprüngliche Publishjob rot, nicht die Build-/Spielprüfung. Apple Silicon wurde mit dem aarch64-Target auf Intel-macOS crosskompiliert, nicht auf Apple Silicon laufzeitgeprüft.
