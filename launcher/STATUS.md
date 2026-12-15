# Unknown Nova Launcher – aktueller Abschlussstand

**Der Launcher ist noch nicht vollständig abgeschlossen.** Neue Clientmodule bleiben bis zum Launcher-Abschluss zurückgestellt. Diese Übersicht trennt Implementierung, automatisierte Nachweise und offene Eigentümerabnahmen; die langen Abschnitte in `VALIDATION.md` sind historische Einzelstände.

## Aktueller Arbeitsstand

- Neues Inkrement: begrenzte reguläre Dateileser für Einstellungen, Profilwahl und Installationszeiger. Bereits vorhandene FIFO-/Socket-/Symlink-/Verzeichnisdateien vor blockierendem Lesen abweisen, Metadaten des geöffneten Handles nochmals prüfen, tatsächliche Lesegröße begrenzen. Existierende ungültige Daten bleiben Fehler, keine automatische Löschung/Defaults/Reparatur. Vorherige Limits/JSON-/Hash-/Profilregeln unverändert. Keine adversariale Dateisystem-/TOCTOU-Sandbox.
- Neue lokale Validierung: **368 Tests** (140 Node, davon 38 clientkompilierte Svelte; 123 Launcher-Python; 105 Client-Python), Build/Audit (0)/diff erfolgreich. Elf neue Rust-Tests auf Unix, sieben davon unter Windows ausführbar; lokal mangels Toolchain noch nicht ausgeführt. **Neue native Drei-OS-/Spielabnahme offen.** Folgende Ergebnisse betreffen ausschließlich die vorherige Basis.

- Letzter geprüfter Basis-Quell-/Nachweisstand: `b17d84572012618e333142a57529be3c9974fc45` – produktive begrenzte deutschsprachige Startfehler-Hinweise aus der aktuellen Spielausgabe für Grafik/Java-Heap/Fabric-Laden/Java-Klassenversion/Datenträgerspeicher. Originalfehler/Exitstatus erhalten; keine automatische Reparatur oder Einstellungs-/Modänderung. Keine zusätzlichen Rohlogs gespeichert; getrennte feste Musterzustände je Ausgabestrom/Start. Erfolg, bewusster Stop und Fehler vor Prozessstart bleiben ohne solche Hinweise.
- Vorherige Basis lokal: **362 Tests** (137 Node, davon 35 clientkompilierte Svelte; 120 Launcher-Python; 105 Client-Python), UI-Build, Audit (0), Diff erfolgreich. Sieben neue Rust-Tests inzwischen in CI auf drei OS ausgeführt; keine lokale Rust-Toolchain. Gezielte Svelte-Tests bleiben jsdom-/IPC-Doubles, keine physische Bedienungsabnahme.
- [Native Launcher-Matrix 49599817215](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49599817215): **alle vier Jobs erfolgreich**, Linux `152739710926`, Windows `152739711125`, macOS `152739711224`, Zielprüfung `152739710280`. Neue Rust-Erkennungsprüfungen, Original-Fabric-Differentialtest mit 23.154 Paaren sowie native Drei-Prozess-/Debugpaket-/Offline-Neustartregressionen bestanden.
- [Spielmatrix 49599817236](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49599817236): **9/10**. Öffentliche Windows-/Linux-Spieltests, isolierte Linux-Packwelt `152743554290` mit loopback-only Namespace und Windows-Packwelt `152743554216` mit nativen Offline-Gates samt Archiv-/Welt-/Launcher-Neustart bestanden. Windows bleibt **ohne OS-Netzwerkisolationsbehauptung**. Nur Mac-Intel `152742921090` wegen aktueller GLFW-/Vulkan-Grafikfehler fehlgeschlagen.
- Der echte Mac-Fehlerpfad lieferte nachweislich per nativer Spielstart-IPC den neuen `[graphics_initialization]`-Prüfhinweis zusammen mit `Process exited unsuccessfully: exit status: 255.` zurück; kein Java-Heap-Hinweis. Das bestätigt Fehleranreicherung, **keinen Mac-Spielerfolg und keine Fehlerbehebung**. Aktuelle Checkresultate/Annotationen unabhängig per GraphQL geprüft. Keine Artefaktarchivinspektion behauptet. Clientmodule und öffentlicher Preview-Release unverändert.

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
