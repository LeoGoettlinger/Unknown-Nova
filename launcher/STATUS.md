# Unknown Nova Launcher – aktueller Abschlussstand

**Der Launcher ist noch nicht vollständig abgeschlossen.** Neue Clientmodule bleiben bis zum Launcher-Abschluss zurückgestellt. Diese Übersicht trennt Implementierung, automatisierte Nachweise und offene Eigentümerabnahmen; die langen Abschnitte in `VALIDATION.md` sind historische Einzelstände.

## Aktueller Arbeitsstand

- Letzter vollständig nativ bestätigter Quell-/Nachweisstand: `57d7278` – begrenzte semantische Vorab-/Buildversionsdiagnose zusätzlich zu ^/~ und Endwildcards. Originalversionen bleiben sichtbar; stabile Version folgt ihren Vorabversionen, Buildkennungen beeinflussen die Reihenfolge nicht. 182 feste Vektoren und je 23.154 Original-Fabric-0.19.3-Vergleichspaare auf drei Systemen geprüft. Bestimmte Antworten stimmen im Korpus überein; unbekannte Anbieter/Formen bleiben unbekannt, kein allgemeiner Solver.
- Aktueller Nachweisausbau: echter isolierter Windows-Packweltstart/Archiv-/Offline-Modus-Neustart zusätzlich zu Linux, gebundene Wiederöffnungsevidenz und gemeinsame gepinnte Mesa-CI-Action. Neue Abnahme noch ausstehend; produktives Verhalten unverändert.
- Lokal: **356 Tests** (135 Node, davon 33 clientkompilierte Svelte-Bedienungstests; 116 Launcher-Python; 105 Client-Python), UI-Build, npm-Audit (0) und Diff-Prüfung erfolgreich. Separater Original-Java-/Rust-Referenztest zwingend in CI, nicht in normalen lokalen Offline-Tests.
- Native Launcher-Matrix: [49590214378](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49590214378), **alle vier Jobs erfolgreich** (Windows/Linux/macOS plus Zielprüfung). Neue Rust-/Original-Java-Prüfungen, zwölf exakt erwartete native Diagnose-Relationszeilen in drei Prozessen sowie bisherige Debugpaket-/Offline-Neustartregressionen bestanden. Gezielte UI-Ereignisse bleiben clientkompilierte jsdom-Tests mit IPC-Doubles, keine physische Tastaturfreigabe.
- Aktuelle [Spielmatrix 49590214364](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49590214364) auf `57d7278`: **8/9**. Öffentliche Windows-/Linux- und echte Linux-Packwelt-/Offline-Neustarttests bestanden. Mac-Intel-Job `152708130007` erneut mit per aktuellen Annotationen bestätigten `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED`, `Failed to allocate VkBuffer`. Native macOS-Launcherabnahme ist kein macOS-Spielerfolg.

## Bereits vorhanden, mit begrenztem und dokumentiertem Umfang

- LiquidLauncher-Minecraft-/Java-/Authentifizierungskern aktiv übernommen; Nova-Oberfläche, eigener GitHub-Kanal, keine LiquidBounce-Premium- oder Nova-Backend-Abhängigkeit.
- Minecraft **26.2**, Java **25**, Fabric Loader **0.19.3**. Geschützte Nova-/Fabric-Komponenten, Hashprüfung, Installer-/Runtimecache, Abbruch-/Instanzsperren und getrennte Datenpfade.
- Microsoft-Device-Code-Pfad und OS-Kontospeicher implementiert; lokale Offline-Profile samt ehrlicher Beschränkung gegenüber authentifizierten Servern. Echte Microsoft-Eigentümerabnahme weiterhin offen.
- Zusatz-JAR-Auswahl, aktive Zusammenstellung, lokale Auswahlbibliothek, Export/Import, Offline-Prüfung und getrennte Reparatur der installierten Clientversion.
- Begrenzter `.mrpack`-Pfad: Vorschau, ausdrücklich gewählte/hashgeprüfte Downloads, optionale Clientmods, isolierte Instanzen, begrenzte Overrides, Startauswahl, beschädigungsfeste Diagnose und reversible Archivierung/Wiederherstellung. Keine allgemeine Archivextraktion oder Löschung von Welten.
- Bewusste Modrinth-Suche und Versions-/Lizenzanzeige, lokale optionale Projektvorschläge, exakte Metadatenpins, gemeinsame Entwürfe mit begrenzter Abhängigkeits-/Konfliktprüfung, lokale Herkunftsbelege und gezielter Einzelversionswechsel.
- Getrennte explizite Offline-Abhängigkeitsdiagnose der gespeicherten Standard-Zusatzmods und der ausgewählten Spielinstanz samt isolierter optionaler Kopien: hashgebundene oberste Fabric-Metadaten, begrenzter semantischer Vergleich einschließlich Fabric-Caret/Tilde/Endwildcards und Vorab-/Buildkennungen und klare Ungeklärt-/Konflikthinweise. Keine automatische Auflösung, Downloads, Startblockade oder Gesamtfreigabe; verschachtelte Anbieter und nicht unterstützte Versionssyntax bleiben ungeklärt.
- Benannte Offline-Pinsammlungen und portables JSON mit nativer Vorschau/Bestätigung. Pins sind keine aktuellen API-/Lizenz-/Kompatibilitätsnachweise; Laden, erneute Onlineprüfung, Downloads und Aktivierung bleiben getrennt.
- Read-only-**Inject**-Ansicht für lokale Prozesse. Kein vorgetäuschtes Live-Injection-Ergebnis; ein Neustart ist kein Inject.

## Noch offen – keine Fertigmeldung aus Einzeltests ableiten

### Produkt-/Kompatibilitätsumfang

- Allgemeine Fabric-Versionsbereichs-/Abhängigkeitsauflösung, vollständige Konfliktbehandlung und breitere Update-/Packabdeckung. Die exakte Sammlungsprüfung und die neue konservative Offline-Deklarationsdiagnose sind kein allgemeiner Solver.
- Weiterer `.mrpack`-Umfang einschließlich bisher nicht unterstützter Nicht-JAR-Indexdateien. Ein beliebiges fremdes Pack ist nicht als kompatibel freigegeben.
- Minecraft **26.3**: Ziel, kein freigegebener Port. Vorhandene Upstream-Artefakte beweisen keine Nova-Kompatibilität.
- Weitere Upstream-Marktplatz-/Addonfunktionen nur nach tatsächlicher Prüfung; keine fremden Premiumdienste oder ungeprüften Erweiterungen anschließen.
- Live-Injection bleibt technisch nicht freigegeben; keine Funktion behaupten, die der frühe Fabric-/Mixin-Startpfad nicht zuverlässig leisten kann.

### Eigentümer-/Hardware-/Releaseabnahme

- Echtes berechtigtes Microsoft-Konto: Anmelden, Abbrechen/Ablaufen, OS-Speicherfehler, Wiederherstellung, Online-Erneuerung, Offline-Neustart und Abmelden auf den Zielsystemen.
- macOS-Spiel auf echter unterstützter Intel-/Apple-Silicon-Grafik; isolierte Windows-/macOS-Packweltabnahme separat von öffentlichen Standardinstanztests.
- Physische Tastatur-/Screenreader-/DPI-/Kontrastabnahme; automatisierte DOM-Fokusereignisse ersetzen keine Eingabegeräte oder Assistenzsoftware.
- Produktionspaket-/Recovery-/Proxy-/Dateisystemfehlerfälle im dokumentierten Umfang; Debugpakettests nicht als Produktionsfreigabe ausgeben.
- Eigene Updater-/Authenticode-/Apple-Signierketten und Notarisierung über Eigentümergerät/Repository-Secrets. Keine Schlüssel im Chat oder Agent-Workspace erzeugen oder ablegen.

Die öffentliche unsignierte Preview bleibt unverändert; dieser Arbeitsstand ist kein neuer Release.

## Nachweise und Bedienung

- [Bedienung und Sicherheitsgrenzen](README.md)
- [Automatisierte Einzelabnahmen mit Commits/Läufen](VALIDATION.md)
- [Noch tatsächlich auszuführende interaktive Abnahme](ACCEPTANCE.md)
- [Quellgenauer LiquidLauncher-Abgleich](UPSTREAM-REUSE.md)
