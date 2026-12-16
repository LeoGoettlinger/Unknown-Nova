# Unabhängiger Neustart – aktueller Nachweisstand

- Alte Basis samt Quellen, Ressourcen, Integrationscode und darauf beruhenden Tests aus dem aktiven Checkout entfernt.
- Gemischten Donut-Referenzbaum und dessen Archiv ebenfalls entfernt: vorhandene Herkunftshinweise betreffen unter anderem Workspace/HUD/Builder/Scanner. Kein Port daraus freigegeben; nur Hash-/Herkunftsaudit behalten.
- Eigenes modulares Core-/Fabric-Grundgerüst und eigene native durchsuchbare Oberfläche implementiert. **0 Donor-Module**, noch keine Einstellungseditoren/Profile/Right-Shift-Bindung.
- **Neue Foundation-CI vollständig erfolgreich (6/6)**: [Lauf 49645377736](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49645377736), tatsächlicher geprüfter Quellstand `8fdf050cdf802a1e3e649b48d1aa5f7a0617263d`. Acht Python-Herkunfts-/Paket-/Diagnoseverträge, 42 Java-Core-Vertragsprüfungen unter echtem JDK 25, beide separaten Fabric-Builds und JAR-Grenzprüfungen erfolgreich. Gradle 9.8.0, aktuelle Command-/GUI-Extraktions-APIs; keine bloß geweiteten Metadaten.
- **Echter Start-/UI-Smoke für 26.2 und 26.3 erfolgreich**, jeweils Linux/Xvfb mit expliziter Mesa-Softwaregrafik: 30 extrahierte native Screenframes und programmatischer Suchwert-Roundtrip. 26.2 Job `152904404054`, 26.3 Job `152904404051`; beide PASS-Marker in den Check-Annotationen nachgelesen. Keine Welt, keine physischen Tasten, kein Screenshotvergleich, keine Audio-/Konto-/GPU-Hardwareabnahme. Testquellen/-Entrypoint nur explizit im isolierten Smoke-Build, nicht im Default-JAR.
- Vorheriger 26.3-Lauf `49642624655` endete mit Exit 124. Erhaltene Diagnose: OpenGL konnte kein passendes GLX-Visual finden; Vulkan ohne `VK_KHR_surface`. Danach Mesa-Vulkantreiber, explizites Lavapipe-ICD, X11/GLX und Softwaregrafik im CI-Test konfiguriert. **Kein erzwungener OpenGL-Versionsstring, keine abgesenkten Erfolgskriterien, kein physischer Grafikfix behauptet.**
- Alte Spiel-/120-Modul-/Offline-Weltbelege gelten nicht für diesen Neubau. Alte Pipelines in Git-Historie, nicht als neue erfolgreiche Spieltests ausgegeben.
- Veröffentlichung eingefroren. Launcher akzeptiert keine Schema-1-Clientdistribution mehr. Eigene neue Schema-2-Distribution frühestens nach tatsächlich bestandenen neuen Spiel-/Paketprüfungen. Bereits veröffentlichte Releases/Tags nicht verändert.

## Nächste Entwicklung

1. Erfolgreiche Core-/Build-/JAR-/Start-/UI-Smokes für beide Versionen erhalten. Diese begrenzte Foundation-Abnahme nicht als Donor-/Welt-/Releasefreigabe verwenden.
2. Tatsächlichen `/nova`-Befehl in einer Welt sowie echte Tastatur-/Fenstergrößen-/Weltwechsel-/Dimension-/Disconnecttests für beide Versionen ergänzen. Bisher öffnet der CI-Test den Screen direkt und schreibt den Suchwert programmatisch.
3. Donut-Dateien nur nach Herkunfts- und Abhängigkeitsaudit einzeln als Ports freigeben. UI unabhängig weiterentwickeln.
4. Pro Feature kanonische ID, Verhalten/Settings/Abhängigkeiten vergleichen und zusammenführen; nicht automatisch aus Namensähnlichkeit kombinieren. Keine Aktivierung alter Profile.
5. Launcher-Restpunkte samt tatsächlichem ZIP-CDN-, neuen Spiel-, Konto-, Hardware-/Signierungsnachweisen abschließen. Keine Gesamtfreigabe durch Quelltests.

## Nachweismatrix des unabhängigen Clients

| Prüfung | 26.2 | 26.3 |
| --- | --- | --- |
| Eigenen Adapter + Core kompilieren, Default-JAR prüfen | erfolgreich | erfolgreich |
| Frische echte Spielinstanz + native Nova-Oberfläche, Linux-Softwaregrafik | erfolgreich | erfolgreich |
| Programmatischer Suchwert, mindestens 30 UI-Extraktionsframes | erfolgreich | erfolgreich |
| Echte Tastatureingabe, `/nova` in Welt, Fenstergrößen/DPI/Screenreader | offen | offen |
| Einzelspieler-/Weltwechsel-/Modulfunktionen | offen, 0 Ports | offen, 0 Ports |
| Neues Clientspiel auf Windows/macOS/physischer GPU | offen | offen |
| Standalone-/Launcher-Produktionsrelease/Signierung | gesperrt | gesperrt |

Lokale Resetprüfungen: **276 Python-/Node-Tests** (8 Foundation-Python, 124 Launcher-Python, 144 Node), UI-Produktionsbuild, npm audit (0 gemeldete Schwachstellen im geprüften Lockstand) und `git diff --check` erfolgreich. Die 42 Java-Prüfungen und tatsächlichen Minecraft-Starts liefen separat in CI, nicht lokal. Rust-/native Launcher-Abnahme: [Launcherstatus](../launcher/STATUS.md).
