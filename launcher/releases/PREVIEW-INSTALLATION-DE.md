> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](../../migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Unknown Nova 0.1.0-preview.1

> **Nur historisch – keine Installationsfreigabe für den unabhängigen Neubau.** Diese veröffentlichte Preview enthält die inzwischen verworfene Clientbasis und wird vom aktuellen Launcher über die Schema-1-Sperre nicht mehr installiert/gestartet. Releases wurden nicht nachträglich geändert; alte Launcher bleiben alte Programme. Für den neuen Client besteht noch keine öffentliche Releasefreigabe. Siehe [aktuellen Stand](../STATUS.md) und [Clientstatus](../../unknown-nova/STATUS.md).

**Öffentliche Vorabversion, kein fertig abgenommenes Gesamtprodukt. Minecraft Java 26.2, Java 25, Fabric. 26.3 wird NICHT unterstützt. Keine echte Live-Injection. Die Zusammenführung aller Upstream-Funktionen ist unvollständig.**

## Launcher

Downloads: https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/launcher-v0.1.0-preview.1

- Windows x86_64: `*-windows-x86_64-setup.exe` (NSIS; WebView2 wird benötigt).
- Linux x86_64: `*-linux-x86_64.deb` oder `*-linux-x86_64.AppImage`. Gebaut auf Ubuntu 24.04; nicht für beliebige ältere Distributionen freigegeben. AppImage benötigt eine kompatible FUSE-Umgebung; ausführbar machen und starten. Alternativ Debian-Paket mit dem Paketmanager installieren.
- macOS Apple Silicon: `*-macos-aarch64.dmg`.
- macOS Intel: `*-macos-x86_64.dmg`.
- Keine Windows-/Linux-ARM-, 32-Bit- oder Mobilpakete in diesem Release.

Alle Pakete sind **unsigniert/nicht notarisiert**. Windows/macOS können sie deshalb blockieren. Herkunft, Quellcode und `SHA256SUMS.txt` prüfen; bei Zweifel nicht ausführen. Sicherheitsprüfungen nicht pauschal deaktivieren. Prüfsummen sind ein Integritätsvergleich, kein unabhängiger Identitäts-/Signaturnachweis.

Dieser Launcher trägt sichtbar den **Preview-Kanal** und kann auch veröffentlichte `client-v*`-Vorabversionen aus diesem Repository laden. Stabile Launcher werden dadurch nicht auf Vorabversionen umgestellt. Automatische **Launcher-Selbstupdates sind deaktiviert**, bis eigene Signierschlüssel/Signaturprüfungen eingerichtet sind. Zum Aktualisieren bewusst ein neues Paket desselben Kanals installieren; Welten vorher sichern.

1. Launcher für deine Plattform installieren und öffnen.
2. Unter „Konten & Profile“ ein lokales Offline-Profil auswählen oder Microsoft-Anmeldung verwenden. Lokale Profile verleihen keinen Zugang zu authentifizierungspflichtigen Servern. Echte Microsoft-Anmelde-/Refreshabläufe sind noch nicht vollständig abgenommen.
3. Client installieren und den ersten Start mit Internet durchführen. Minecraft-Dateien, Assets und Java müssen vollständig vorbereitet sein; alternativ einen vertrauenswürdigen eigenen Java-25-Pfad wählen.
4. Für einen späteren Start ohne Launcher-Netzwerkaufrufe Offline-Modus speichern oder den Launcher mit `--offline` starten. Nur vollständig vorbereitete Dateien/Java funktionieren offline. Externe Multiplayer-/Mediendienste werden dadurch nicht offline verfügbar.

Eigene Daten liegen unter `UnknownNovaLauncher` im lokalen Benutzerdatenverzeichnis. Welten: `instances/default/saves`. Verwaltete Releases und Minecraft-Cache liegen getrennt; fremde Mods/Saves werden nicht pauschal gelöscht. Vorabversionen trotzdem nur mit Backups verwenden.

## Standalone-Mod (ohne Launcher)

Downloads: https://github.com/LeoGoettlinger/Unknown-Nova/releases/tag/client-v0.1.0-preview.1

1. Java 25 und **Minecraft Java 26.2 mit Fabric Loader 0.19.3** vorbereiten.
2. `unknown-nova.jar` und die mitgelieferte `fabric-api.jar` (Fabric API 0.155.2+26.2) in das `mods`-Verzeichnis dieser Clientinstanz legen. Keine zweite Fabric-API-Version oder zweite Nova-/Spectre-JAR parallel hinzufügen.
3. Mit dem Fabric-Clientprofil starten. `fabric-profile.json`, `minecraft-profile.json` und `unknown-nova-release.json` sind Launcher-Metadaten, keine zusätzlichen Mods.

Kein eigener Nova-Server und keine Nova-Servermod erforderlich. Das gilt auch für normale Einzelspielerwelten mit dem integrierten Minecraft-Server. Nicht als Server-JAR installieren. Erste offizielle Downloads und Microsoft-Anmeldung benötigen die jeweiligen Mojang-/Microsoft-/Fabric-Dienste; Nova-eigene Distribution liegt ausschließlich auf GitHub.

Der interne Client-Versionsstring bleibt in diesem ersten Preview-Build `0.1.0-dev+mc26.2`; die geprüfte Distribution/Launcher-Version ist `0.1.0-preview.1`. Die JAR ist das unveränderte, durch die Client-CI geprüfte Artefakt, kein nachträglich umgepackter Port.

## Nachweise und Grenzen

Client-Build, isolierte Entwicklungs-/Produktionsspiele und ein tatsächlicher Linux-Launcher-zu-Welt-Wiederstart werden vor der Veröffentlichung in CI geprüft. Installer werden als native Releasebuilds für die vier oben genannten Ziele gebaut; frühere Debug-Installerprüfungen sind keine vollständige manuelle Abnahme dieser Releasepakete. Windows-/macOS-Spielstarts, physische UI-/Barrierefreiheitsabnahme, reale Konten und signierte Updates bleiben offen. Details im zugehörigen Quellarchiv: `launcher/VALIDATION.md`.

Enthaltene Dateien: Prüfsummen, entsprechende vollständige Quellen sowie erhaltene Upstream-Lizenzen. Launcher basiert auf LiquidLauncher (CCBlueX, GPL-3.0); Client auf Spectre mit ausgewählten Donut-/Meteor-/LiquidBounce-Adaptionen. Nicht von Mojang/Microsoft herausgegeben oder unterstützt.
