> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](../migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

> **Spectre-Migration:** Der Workflow bricht vor dem Zugriff auf Signierzugangsdaten ausdrücklich ab, bis die neue Basis und alle Zielversionen abgenommen sind. Kein neues signiertes Paket.

# Windows Smart App Control und signierte Pakete

**Aktueller Nachweis:** kein neues vertrauenswürdig signiertes Windows-Paket, keine Smart-App-Control-Abnahme. Die historische Beta ist weiterhin unsigniert. Branding, selbst signierte Zertifikate und Hashlisten lösen dieses Problem nicht.

## Neue getrennte Signierstrecke

`.github/workflows/windows-signing.yml` ist ausschließlich manuell ausführbar, verwendet die GitHub-Umgebung **`windows-signing`** und veröffentlicht keinen Release. Ein Repository-Verantwortlicher muss diese Umgebung absichern und dort ein tatsächlich CA-ausgestelltes Code-Signing-Zertifikat konfigurieren:

- Secret `NOVA_WINDOWS_PFX_BASE64`;
- Secret `NOVA_WINDOWS_PFX_PASSWORD`;
- Variable `NOVA_WINDOWS_SIGNING_THUMBPRINT` mit dem erwarteten öffentlichen Zertifikatfingerabdruck.

**Keine Zertifikate, Passwörter oder Schlüssel in Chat, Git oder Konfigurationsdateien eintragen.** Hardware-/Cloud-Signer benötigen einen passenden separaten Signieradapter; ein nicht exportierbarer Schlüssel lässt sich nicht durch dieses PFX-Verfahren ersetzen.

`launcher/tools/windows-signing.ps1` prüft vor dem Import Identität, privaten Schlüssel, Code-Signing-EKU, Laufzeit sowie Vertrauenskette/Widerruf. Selbst signierte Zertifikate und fehlende Angaben führen zum Abbruch, nicht zu einem unsignierten Ersatzpaket. Tauri signiert ausführbare Anwendung und NSIS-Installer mit SHA-256 und RFC-3161-Zeitstempel. Danach müssen beide Dateien `Get-AuthenticodeSignature` und `signtool verify /pa /all /tw` bestehen. Erst dann werden Artefakte und ein öffentlicher Hash-/Signaturbericht hochgeladen. Der importierte Schlüssel wird im Always-Cleanup entfernt.

Diese Strecke ist **noch nicht mit echten Signierzugangsdaten ausgeführt**. Lokale Tests prüfen lediglich die Quellcode-/Workflowregeln. Die vorhandene unsignierte Beta-Strecke wird nicht heimlich als signiert bezeichnet.

## Was dies nicht garantiert

Authenticode ist von Tauri-Updatersignaturen verschieden. Ein gültig signiertes und zeitgestempeltes Paket verbessert die überprüfbare Herausgeberidentität, garantiert aber nicht, dass Windows Smart App Control/SmartScreen jede Datei akzeptiert. Reputation, Zertifikatvertrauen und das konkrete Paket müssen separat auf Windows geprüft werden. Der Workflow deaktiviert weder Defender noch Smart App Control und ändert keine Windows-Ausführungsrichtlinien.
