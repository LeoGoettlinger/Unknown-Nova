# Unknown Nova Launcher – aktueller Abschlussstand

**Der Launcher ist noch nicht vollständig abgeschlossen.** Neue Clientmodule bleiben bis zum Launcher-Abschluss zurückgestellt. Diese Übersicht trennt Implementierung, automatisierte Nachweise und offene Eigentümerabnahmen; die langen Abschnitte in `VALIDATION.md` sind historische Einzelstände.

## Aktueller Arbeitsstand

- Neues funktionales Abschlussinkrement: `.mrpack`-Index-ZIPs direkt in resourcepacks/ und shaderpacks/ einschließlich Pflicht-/bewusster optionaler Auswahl. Getrennte inaktive SHA-512-Cacheablage, festes CDN ohne Redirects, 128 MiB/Datei, 512 MiB/Gruppe bzw. ausgewähltem Instanzinhalt, 1 GiB/256 Cachedateien. Hash-/ZIP-Headerprüfung, keine Extraktion oder automatische Spielaktivierung. Isolierte Kopie erst mit gebundenem vollständigem Plan und Bestätigung; kein Standardinstanzeingriff, kein Überschreiben und keine stillen Index-/Override-Kollisionen. ZIP-Header/Hash sind keine vollständige Archiv-/Sicherheits-/Kompatibilitätsprüfung.
- Neue lokale Validierung: **375 Tests** (144 Node, davon 40 clientkompilierte Svelte; 126 Launcher-Python; 105 Client-Python), Build/Audit (0)/diff erfolgreich. Zehn neue Rust-Tests (neun portable plus ein Unix-Spezialdateitest); drei native Phasen prüfen zusätzlich erforderliche/optionale ZIP-Kopien und Archiv-/Neustarterhalt mit unabhängiger Python-Prüfung. **Neue native Drei-OS-/Spielabnahme offen**, keine lokale Rust-Toolchain. Nachfolgende Ergebnisse betreffen die getrennte Basis.

- Letzter geprüfter Basis-Quell-/Nachweisstand: `0e1ed9831bc78e581ed0b4034b8e83afba6cd413` – begrenzte reguläre Dateileser für Einstellungen, Profilwahl und Installationszeiger. Bereits vorhandene FIFO-/Socket-/Symlink-/Verzeichnisdateien werden vor blockierendem Lesen abgewiesen; Typ/Größe des geöffneten Handles nochmals geprüft und tatsächliche Eingabe begrenzt. Existierende ungültige Daten bleiben Fehler, keine automatische Löschung/Defaults/Reparatur. Bisherige Limits/JSON-/Hash-/Profilregeln unverändert. **Keine adversariale Dateisystem-/TOCTOU-Sandbox**; nicht alle sonstigen Dateileser migriert.
- Vorherige Basis lokal: **368 Tests** (140 Node, davon 38 clientkompilierte Svelte; 123 Launcher-Python; 105 Client-Python), UI-Build, Audit (0), Diff erfolgreich. Elf neue Rust-Tests auf Linux/macOS und sieben portable davon unter Windows inzwischen in CI ausgeführt; keine lokale Rust-Toolchain. Drei neue Python-Tests sind Quellverträge, drei Svelte-Tests jsdom-/IPC-Doubles, keine physische Abnahme.
- [Native Launcher-Matrix 49612697092](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49612697092): **alle vier Jobs erfolgreich**, Linux `152786074975`, Windows `152786075547`, macOS `152786075399`, Zielprüfung `152786075522`. Neue Core-/native Einstellungslesertests, bestehende Original-Fabric-Differentialtests mit 23.154 Paaren sowie native Drei-Prozess-/Debugpaket-/Offline-Neustartregressionen bestanden.
- [Spielmatrix 49612697182](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49612697182): **9/10**. Öffentliche Windows-/Linux-Spieltests, isolierte Linux-Packwelt `152789399128` mit loopback-only Namespace und Windows-Packwelt `152789399083` mit nativen Offline-Gates samt Archiv-/Welt-/Launcher-Neustart bestanden. Windows bleibt **ohne OS-Netzwerkisolationsbehauptung**. Nur Mac-Intel `152788966385` wegen aktueller GLFW-/Vulkan-Grafikfehler fehlgeschlagen.
- Aktuelle Mac-Annotationen erneut auf `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED`, `Failed to allocate VkBuffer` sowie nativen `[graphics_initialization]`-Fehlerhinweis mit unverändertem Exitstatus 255 geprüft. **Keine Behebung und kein erfolgreicher Mac-Spieltest**. Checkresultate/Annotationen per aktuellem GraphQL geprüft; keine Artefaktarchivinspektion behauptet. Clientmodule und öffentlicher Preview-Release unverändert.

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
- Weiterer `.mrpack`-Umfang jenseits der nun unterstützten Index-ZIPs in resourcepacks/shaderpacks (z. B. andere Nicht-JAR-Indexdateien). Kein beliebiges fremdes Pack und keine Ressource/Shader als kompatibel freigegeben. Reale neue ZIP-CDN-Übertragung bleibt getrennt von den lokalen HTTP-/Dateikopierfixtures nachzuweisen.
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
