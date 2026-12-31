> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](../../migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

## Unknown Nova Mod — erste öffentliche Vorabversion

**Minecraft Java 26.2 · Java 25 · Fabric Loader 0.19.3. Nicht für 26.3.**

Für den eigenständigen Client `unknown-nova.jar` **und** `fabric-api.jar` herunterladen und beide in das Client-`mods`-Verzeichnis legen. Keine Nova-Servermod notwendig. Alternativ den [passenden Preview-Launcher](https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/launcher-v0.1.0-preview.1) verwenden.

Dies ist eine unvollständige, experimentelle Zusammenführung, keine Zusage sämtlicher Upstream-Funktionen. Keine Live-Injection. Der interne Mod-Versionsstring bleibt `0.1.0-dev+mc26.2`, damit die JAR unverändert dem geprüften Build entspricht.

Client-Build, isolierte Entwicklungs-/Produktionsspiele und der echte Linux-Launcher-zu-Offlinewelt-Wiederstart wurden vor der Veröffentlichung erfolgreich geprüft. Windows-/macOS-Spielmatrix und vollständige Konto-/UI-Abnahme bleiben offen. Nur mit gesicherten Welten testen.

Siehe **INSTALLATION-DE.md** für Installation, Grenzen und Lizenzen; **SHA256SUMS.txt** für Integrität und **unknown-nova-source.tar.gz** für die entsprechenden Quellen. Die JSON-Dateien sind Verteilungsmetadaten, keine Mods. Kein eigener Nova-Backendserver.

### Build- und Veröffentlichungsnachweis

Release-Code: `2b2da44c94748779b84e22ec1f3e52fe34f7f521`. Im [Releaseworkflow](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47888337734) bestanden alle **vier Paketbuilds und sechs Verifikationsjobs**. Der Publishjob hielt an GitHubs temporären Draft-URLs an; nach Korrektur der reinen Veröffentlichungsprüfung wurden beide vollständigen Entwürfe erneut geprüft, bewusst veröffentlicht und die öffentlichen Tags, endgültigen URLs sowie GitHub-SHA-256-Digests erfolgreich verifiziert. Die Binärdateien blieben unverändert. Deshalb ist der ursprüngliche Publishjob rot, nicht die Build-/Spielprüfung. Apple Silicon wurde mit dem aarch64-Target auf Intel-macOS crosskompiliert, nicht auf Apple Silicon laufzeitgeprüft.
