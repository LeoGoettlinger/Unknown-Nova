> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](../migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Verbleibende interaktive Launcher-Abnahme

> **Vorrangige Änderung: unabhängiger Clientneustart.** Historische Client-/Spielbelege und Downloadanleitungen unten gelten nicht für die neue Basis. Der neue Client steht inzwischen bei 13 kanonischen, überwiegend begrenzten Feature-Implementierungen (0.2.0-port.9), nicht bei einem vollständigen Drei-Client-Port. Ein durchgehender Linux-Launcher→Welt-Test für beide Ziele samt explizitem Testupdate und netzwerkisoliertem Offline-Neustart ist inzwischen grün (CI 49869170470); unveröffentlichte lokale Distribution und separate Testbegleitmod, keine Gesamt-/Windows-/macOS-Spiel-/Releaseabnahme. Alte Schema-1-Distributionen werden durch den aktuellen Launcher abgewiesen. Veröffentlichung eingefroren, öffentliche Altpreviews unverändert und keine empfohlene neue Installation. Der LiquidLauncher-basierte Launcher bleibt erhalten, ist aber nicht vollständig abgenommen. Aktueller Stand: [STATUS.md](STATUS.md) und [Clientstatus](../unknown-nova/STATUS.md).

Diese Liste ergänzt die automatisierten Nachweise in [VALIDATION.md](VALIDATION.md). Ein angekreuztes Feld ist ein **tatsächlich beobachtetes Ergebnis**, kein Implementierungsstatus. Keine Passwörter, Device-Codes, Tokens, privaten Schlüssel oder vollständigen Prozessargumente in Berichte/Screenshots kopieren. Nur eigene Wegwerf-Testinstanzen und gesicherte Welten verwenden.

## 1. Microsoft-Konto – auf dem jeweiligen echten OS

Voraussetzungen: eigenes berechtigtes Minecraft-Java-Konto, funktionierende offizielle Microsoft-Anmeldeseite und OS-Kontospeicher. Die Anmeldung führt die Kontoinhaberin/der Kontoinhaber selbst im offiziellen Browser durch, nicht ein CI-Bot. Niemals Zugangsdaten an den Agenten senden.

- [ ] Geprüfte Launcher-Version/Codecommit, OS/Architektur und Paketart notieren.
- [ ] Ohne „merken“ anmelden: nur offiziellen Browser öffnen, richtigen Kontonamen im Launcher sehen, Spiel starten. Launcher und Spiel vollständig beenden. Beim nächsten Launcherstart keine unerwartete Kontowiederherstellung.
- [ ] Gerätecode-Anmeldung abbrechen und ablaufen lassen: klare Meldung, keine endlose Sperre, kein zuvor anderes Profil still ersetzen.
- [ ] Mit „merken“ anmelden, vollständig neu starten: korrektes Profil aus OS-Speicher wiederhergestellt. Online-Spielstart muss Sitzung erneuern können; bei widerrufener Berechtigung/abgelaufener Anmeldung verständlicher Fehler, kein automatischer Wechsel zu einem lokalen Profil.
- [ ] Online vorbereitete Testwelt speichern. Launcher/Spiel beenden, Netzwerk trennen, Launcher mit `--offline` starten: gemerktes Profil, gleiche Welt/Identität, kein Microsoft-Refresh-/Releaseaufruf. Ein lokales Profil ist **kein** Ersatz für diesen Microsoft-Test.
- [ ] Abmelden, Launcher neu starten: Konto bleibt abgemeldet. Das beendet die lokale Sitzung, widerruft nicht automatisch alle Microsoft-Sitzungen.
- [ ] OS-Speicher fehlt/ist gesperrt/verweigert Zugriff: Fehlermeldung sichtbar; keine Tokens in `settings.json`, Profilpräferenz, Logs oder sonstigem Klartext-Fallback. Mit Erinnerungsfehler darf höchstens eine klar benannte Sitzung aktiv bleiben. Auf Linux eine eigene Test-Secret-Service-Sitzung verwenden, nicht den produktiven Schlüsselbund zerstören.

Ergebnisbericht nur mit Version/OS, Fallnummer, bestanden/fehlgeschlagen und bereinigter Meldung. Fehlerhafte Fälle bleiben offen; nie nur den erfolgreichen Login protokollieren.

## 2. macOS-Spiel auf echter Grafik und physische Oberfläche

- [ ] Auf einem unterstützten Intel-Mac und Apple-Silicon-Mac: jeweils eigene native Architektur installieren, Profil über UI anlegen, normale Java-Installation ohne eigenen Java-Pfad, Welt erstellen/speichern, gesamten Launcher beenden und dieselbe Welt erneut offline öffnen. Tatsächlich verwendete Grafik-API/GPU und Java-Version im bereinigten Bericht notieren. Gehostete CI-Paravirtual-Grafik scheitert trotz behobenem ersten Metal-Abbruch weiterhin an OpenGL-/Vulkaninitialisierung; deshalb darf der dort fehlgeschlagene Lauf nicht als Hardwarefreigabe zählen. Keine globalen MoltenVK-/OpenGL-Overrides oder externen Renderermods als angeblichen Standardstart unterschieben.

### Physische Oberfläche und Barrierefreiheit

Auf Windows, Linux und macOS mit echten Eingabegeräten; zusätzlich macOS Intel/Apple Silicon und relevante DPI-/Bildschirmkombinationen auseinanderhalten.

- [ ] 100/150/200 % Skalierung, minimale Fenstergröße, maximiert und Wechsel zwischen Monitoren: kein abgeschnittener Start-/Abbruch-/Anmeldeknopf, Text und Fehler vollständig lesbar.
- [ ] Nur Tastatur: jede Seite, Konten/Profile, Java/RAM, Installieren/Starten/Abbrechen/Stoppen erreichbar. Fokus sichtbar, Reihenfolge sinnvoll, keine Tastaturfalle. Enter/Space lösen nur die gewollte Aktion aus.
- [ ] Screenreader (Narrator/VoiceOver/Orca): Navigation, Formularnamen, Fehlermeldungen, Offline-/Preview-Status und Fortschritt verständlich; nicht jede Logzeile unaufhörlich vorlesen.
- [ ] Reduzierte Bewegung und hoher Kontrast: Inhalte/Fokus erkennbar, keine Funktion nur über Farbe oder Animation verständlich.
- [ ] Doppelklick und sehr frühe Eingabe während Initialisierung: keine zweite Installation/Anmeldung/Spielinstanz, keine verlorene Wiederherstellung.
- [ ] Welt speichern, Spiel schließen; Launcher nach Spielende weiterhin bedienbar. Stoppen/Abbrechen klar vom normalen Beenden unterschieden. Kein Test gegen ungesicherte wertvolle Welten.

Automatisierte DOM-/IPC-Verträge und CI-Software-Rendering ersetzen diese physische Abnahme nicht.

## 3. Produktionspakete und Fehlerszenarien

- [ ] Neues Paket installieren, deinstallieren und erneut installieren; separate fremde Welt/Datei und bisherige Nutzereinstellungen müssen erhalten bleiben. Vorher Backup erstellen.
- [ ] Kein Netz, abgebrochener Download, unvollständige Datei, falscher Hash: verständlicher Fehler; alter aktiver Client weiterhin startbar, keine fremden Mods/Saves gelöscht.
- [ ] In einer Wegwerf-Instanz: Datenträger-/Rechtefehler, zweiter Launcherprozess, Abbruch in Vorbereitung, Clientcrash. Recovery-Verzeichnisse nicht automatisch löschen.
- [ ] Beim tatsächlichen Releasebundle Debug-Testvariablen setzen: keine Test-IPC-Automation/alternativer Datenpfad. Signaturen/Architektur des **installierten** Programms prüfen, nicht nur Dateinamen.

## 4. Mods, Modpacks und Reparatur

- [ ] Separaten Modrinth-CDN-Download abnehmen: ohne Netzwerkzustimmung kein Request, Offline-/CLI-Sperre wirksam, nur direkte freigegebene HTTPS-JAR-Adressen, keine Weiterleitung. Index seit Vorschau verändert muss neue Vorschau/Zustimmung verlangen.
- [ ] Vorhandene Dateinamen (auch andere Groß-/Kleinschreibung) sowie fehlende, noch aktiv referenzierte Dateien dürfen nicht befüllt/überschrieben werden. Download selbst aktiviert nichts. Abbruch, falscher Hash/Größe, ungültige Fabric-Metadaten und HTTP-Fehler ohne sichtbare Teil-JAR; bereits vollständig geprüfte Downloads bleiben deaktiviert erhalten.
- [x] Automatischer tatsächlicher CDN-Download über native Zustimmungs-/Hash-/Fabric-Prüfkette plus deaktivierter Offline-Neustart auf Windows/Linux/macOS: [48369521972 / `aa9eda5`](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48369521972). Vorab gepinnte öffentliche Sodium-26.2/Fabric-JAR; keine Modausführung. Kein Mock-/Loopbackersatz.
- [ ] Zusätzliche Proxy-/Netzumgebungen und physische Download-/Abbruchbedienung separat prüfen. Der automatische Runner-Nachweis ist keine allgemeine Proxy-/physische UI-Freigabe und kein Kompatibilitätsnachweis des heruntergeladenen Mods.

- [ ] `.mrpack`-Offline-Vorschau mit passendem 26.2-/Fabric-0.19.3-Index prüfen: JARs lokal passend, fehlend und verändert; optionale Clientmods anfangs abgewählt, Serverdateien nicht aktiv. Vorschau verändert keine Auswahl. Nach expliziter Übernahme normale Start-/Metadatenprüfung.
- [ ] Archive mit Overrides müssen Übernahme blockieren; falsche Zielversion, Indexduplikat, Pfadtraversal und zu großer Index werden verweigert. Keine Dateien extrahiert oder Downloadadressen aufgerufen. Archivpfad bearbeiten verwirft alte Vorschau. Native Pfade/Tastatur-/Screenreaderbedienung physisch abnehmen.

- [ ] Mehrere Zusammenstellungen in Bibliothek sichern; Checkbox-Entwurf wird nicht ungefragt übernommen. Nach Launcher-Neustart wechseln und exportieren. Fehlende/veränderte JAR verweigern Aktivierung; vorhandene aktive Auswahl bleibt bei fehlgeschlagener Prüfung erhalten.
- [ ] Bibliothekseintrag entfernen zunächst abbrechen, dann ausdrücklich bestätigen; nur Metadateneintrag verschwindet, aktive Auswahl/JARs/Welten bleiben. Ungültigen/beschädigten Eintrag deutlich erkennen und entfernen können. Tastatur-/Screenreaderprüfung separat durchführen.

Automatisierte lokale/IPC-/Weltbelege sind separat dokumentiert; die folgenden Fälle müssen mit einer gesicherten eigenen Testinstanz tatsächlich beobachtet werden:

- [ ] Ordner über die native UI öffnen, vertrauenswürdige zusätzliche Fabric-JAR ablegen: zunächst abgewählt; auswählen/speichern, Spielstart und tatsächliche Modfunktion prüfen. Launcher vollständig neu starten; Auswahl bleibt erhalten. Offline ohne Netz dieselbe Welt öffnen.
- [ ] Gewählte JAR extern verändern/entfernen: Start muss vor der Ausführung verweigert werden. UI zeigt Änderung/Fehlen; nach explizitem Abwählen oder geprüfter neuer Freigabe wieder starten. Nie eine wertvolle Welt mit fehlenden Inhaltsmods öffnen.
- [ ] Nova-JSON exportieren, auf separater Wegwerf-Testinstallation mit identischen lokalen JARs importieren. Falsche Version, Hash, fehlende Datei, geschützte Mod-ID und Pfadnamen scheitern ohne Ändern der vorherigen Auswahl. Kein Netzwerk-/Archiv-/Tokenimport.
- [ ] Während laufendem Spiel/zweitem Launcher sind Modpackänderung und Reparatur durch native Instanzsperre blockiert. Standard-Mods-/Welten-/Einstellungsdateien bleiben erhalten.
- [ ] Nova-Dateiprüfung offline ausführen. Verwaltete Datei in Testinstallation beschädigen; Online-Reparatur stellt dieselbe installierte Releaseversion her, ohne Update. Alter beschädigter Releaseordner unter `recovery` erhalten; fremde Welten und Zusatzmods byteidentisch. Abbruch/fehlendes Netz/Rechte-/Platzfehler prüfen; keine manuellen Testschäden an Originalwelten.

## 5. Eigene Signierung – ausschließlich Eigentümergerät/Repository-Secrets

Die öffentliche Preview ist unsigniert/nicht notarisiert und schaltet keinen unsicheren Selbstupdate-Fallback frei. Schlüssel nicht im Agent-Workspace oder Chat erzeugen/übermitteln.

1. Eigene Tauri-Updaterschlüssel auf einem vertrauenswürdigen Eigentümergerät erzeugen und privat/offline sichern. Nur über die GitHub-Secrets-Oberfläche `NOVA_UPDATER_PUBLIC_KEY`, `TAURI_SIGNING_PRIVATE_KEY` und bei Bedarf `TAURI_SIGNING_PRIVATE_KEY_PASSWORD` konfigurieren. Niemals den Upstream-Schlüssel übernehmen.
2. Windows-Authenticode und Apple Developer-ID/Notarisierung sind **separate** Identitätsketten mit eigenen Zertifikaten und Berechtigungen; Tauri-Updatersignaturen ersetzen sie nicht. Keine Zertifikate kaufen oder private Schlüssel hochladen lassen, ohne ausdrückliche Eigentümerentscheidung.
3. Erst mit konfigurierten eigenen Schlüsseln neue signierte Bundles bauen. Versionierte neue Tags nutzen; bestehende Preview-Assets nicht ersetzen. Auf jedem tatsächlichen Zielgerät gültige Signatur und Architektur prüfen.
4. Vor einem stabilen Updaterkanal: echtes Update einer installierten Vorgängerversion; manipuliertes Bundle, falsche Signatur, veraltete Version, fehlendes Asset und unterbrochener Download müssen sicher scheitern. Keine ausgeschaltete Signaturprüfung als „Lösung“.

Solange diese realen Prüfungen fehlen, bleibt „komplett fertig / stabil / signiert“ ausdrücklich unzutreffend. Keine automatische Veröffentlichung aus dieser Checkliste.

## Kataloginkrement `1f51348`

Native Drei-OS-Prüfung [48417161449](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48417161449) vollständig erfolgreich einschließlich Katalog-/sensitiver-Header-/nativer Hilfstests, Paket- und Modrinth-Liveprüfungen. Öffentliches Windows-/Linux-Spiel mit Erstinstallation und Offline-Neustart in [48417161444](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48417161444) bestanden; Gesamtspielmatrix weiterhin 8/9, MacIntel GLFW/Vulkanfehler offen. Der öffentliche CI-Katalogzugriff ist jetzt ausdrücklich mit kurzlebigem nur lesendem Jobtoken über stdin isoliert. Nicht als unbegrenzter anonymer Produktionszugriff ausgeben: Releasepfad bleibt tokenfrei, Fehler werden ehrlich diagnostiziert, kein alter Katalog als Erfolg ausgegeben. Vollständige Launcherabnahme weiterhin nicht erreicht.

## Abhängigkeitssammlung `788fff4`

- Native Sammlung prüft vor lokalem Entwurf alle bewusst gewählten Versionspins erneut; fehlende Pflichtverweise, exakte Versionskonflikte, explizite Inkompatibilität und eingebettete Dubletten blockieren. Keine automatische Auswahl/Downloads/Aktivierung.
- Fünf neue Graphprüfungen, zehn native Offline-Gates und bestehende Desktop-/Paket-/CDNprüfungen auf drei OS in [48494917457](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48494917457) bestanden. Lokal 192 Tests/UIbuild.
- [48494917560](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48494917560) Spielmatrix 8/9; Windows/Linux öffentliche Welt-/Offlineprüfungen bestanden, MacIntel GLFW/Vulkan offen. Neue Sammlung selbst noch ohne separaten Live-Mehrmod-/physischen UI-Nachweis. Kein vollständiger Versionsbereichs-/Kompatibilitäts-/Override-/Updateabschluss.

## Live-Sammlungsnachweis `6907ad7`

[48730214227](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48730214227): native Zwei-Projekt-Sammlungs- und exakte Versionsnavigation auf Windows/Linux/macOS erfolgreich. Unabhängige Metadaten-/Sammlungspins vor Start; native Zustimmungs-/stale-Pin-/fehlende-Pflichtabhängigkeits-/Dublettenverweigerung, echte Archivvorbereitung und reihenfolgeunabhängige Wiederholung; tatsächlichen ZIP-Inhalt/Hashes nachprüfen und unveränderten Offline-Neustart belegen. Keine JARs oder Aktivierung/Modausführung. Drei Evidence-Artefakte bestätigt, lokal 203 Tests/UIbuild.

Spielmatrix [48730214213](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48730214213) 8/9, nur MacIntel GLFW/Vulkanfehler. Live-Sammlungsnachweis geschlossen; keine allgemeine Kompatibilitäts-, physische UI-, vollständige Pack-/Override-/Updatefreigabe. Veröffentlichtes Preview unverändert.

### Bewusste Zusatzmod-Versionsprüfung (automatisiert auf drei OS bestanden)

- Neue geprüfte Modrinth-CDN-Datei herunterladen, deaktiviert lassen; lokale Herkunft offline einlesen und nach Neustart unverändert prüfen. Legacy-/importierte JAR ohne Beleg muss unbekannt bleiben.
- Explizite Dateiauswahl/Zustimmung; ohne Zustimmung/mit gespeichertem oder CLI-Offline-Modus keine API-Abfrage. Lokal veränderte Bytes/Belege dürfen nicht zur bestätigten Herkunft werden. API-Ausfälle nicht als „aktuell“ anzeigen.
- Kandidaten sind spätere Veröffentlichungen, kein Semver-/Kompatibilitätsversprechen. Details laden darf weder auswählen noch herunterladen; alle weiteren Sammlung-/Entwurf-/Download-/Aktivierungsschritte getrennt bestätigen. Vorherige JARs/aktive Auswahl müssen erhalten bleiben.
- Automatisierter CDN-Nativablauf für `0984c97` erfolgreich auf Windows, Linux und macOS: [48733075897](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48733075897). Herkunft/Original-API-Identität und bytegleicher Offline-Neustart bestätigt; elf native Offline-Gates. **Physische UI-/Screenreaderabnahme und tatsächlicher bewusst durchgeführter Versionswechsel mit neuer Aktivierung bleiben getrennt offen.**

Separate Spiel-/Distributionsregression desselben Quellstands: [48733075905](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48733075905), **acht Jobs erfolgreich, einer fehlgeschlagen**. Öffentlicher Windows-/Linux-Kanal inklusive frischer Installation, Welt und Offline-Neustart sowie Linux-Launcher-Spielharness bestanden. Nur macOS Intel scheitert weiterhin am bekannten Grafikpfad: `GLFW_ERROR: 0x10009`, danach `VK_ERROR_INITIALIZATION_FAILED: Failed to allocate VkBuffer` (Job `149808247928`). Keine vollständig grüne Spielmatrix, kein neuer Clientmodulumfang und keine Releaseveröffentlichung.

### Gezielter lokaler Versionswechsel (native Offline-Fixture-Abnahme auf drei OS bestanden)

- Neue Version getrennt herunterladen, lokale Herkunft neu lesen. Aktive alte Datei und deaktivierte andere Version bewusst wählen, Vorschau prüfen; keine automatische Aktivierung. Andere aktive Mods müssen unverändert bleiben.
- Gleiche primäre Fabric-ID, nicht bloß Alias; manipulierte/veraltete Vorschau, Dateien, Belege, andere Auswahl, fehlende Zustimmung oder kaputte/volle Sicherung müssen den Wechsel verweigern.
- Nach Bestätigung genau ein aktiver Eintrag ändern; alte Auswahl in Bibliothek, beide Dateien/Fremdwelt erhalten. Offline-Neustart, bewusster Rückwechsel, weiterer Neustart und Sicherung prüfen. Keine Versionsbereichskompatibilität oder Modausführung aus synthetischen Tests ableiten.
- Neue native Fixture-Abnahme für `b9c00c4` auf Windows, Linux und macOS erfolgreich: [48787760336](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48787760336), drei Prozessstarts, Sicherungs-/Hash-/Identitäts-/Negativfälle und unveränderte Dateien. Keine echte API-/Modausführungs-/Kompatibilitätsabnahme dieser synthetischen Versionen. Physische UI-/Screenreaderabnahme bleibt offen.

Separate Spiel-/Distributionsregression für `b9c00c4`: [48787759781](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48787759781), **acht Jobs erfolgreich, nur macOS Intel fehlgeschlagen**. Öffentlicher Windows-/Linux-Kanal mit frischer Installation, Welt und Offline-Neustart sowie Linux-Launcher-Spielharness bestanden. macOS-Job `149995034181` zeigt erneut `GLFW_ERROR: 0x10009`, danach `VK_ERROR_INITIALIZATION_FAILED: Failed to allocate VkBuffer`; keine vollständig grüne Spielmatrix. Native macOS-Desktop-/Paket-/Offline-Wechselprüfungen bleiben davon getrennt erfolgreich. Keine Releaseveröffentlichung.

### Zwei reale Modrinth-Versionen statt nur Wechsel-Fixtures

Automatisierte Abnahme über native API-/Entwurfs-/CDN-/Herkunfts-/Einzelmodwechselbefehle für `5525700` auf **Windows, Linux und macOS bestanden**: [48809849290](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48809849290), alle vier nativen Jobs erfolgreich. Zwei vorab unabhängig gepinnte stabile Sodium-Fabric-26.2-Releases sind zwingend, keine synthetische Versionsfallback. Hinwechsel/Neustart/Rückwechsel/Neustart, vollständiger Erhalt beider JARs/Belege/Entwürfe und anderer aktiver Einträge/Sicherungen. Nur unverändert zu erhaltender Resteintrag synthetisch. Keine Ausführung der heruntergeladenen Mods, keine allgemeine Abhängigkeitskompatibilität oder physische UI-/Screenreaderabnahme daraus ableiten.

Separate Spielregression `48809849121`: acht erfolgreiche Jobs, nur bekannter macOS-Intel-Grafikfehler im Job `150073121047` (GLFW/Vulkan-Pufferallokation); keine vollständig grüne Spielmatrix. Physische UI, reale Modausführung/allgemeine Kompatibilität, Vollpack/Overrides, Microsoft-Konto und Signierung bleiben offen.

### Isolierte Override-Datenvorbereitung (native Drei-OS-/Paketabnahme bestanden)

- Lokales Archiv mit gemeinsamen/Client-/Server-Overrides offline prüfen; Client gewinnt nur bei exakt gleichem Ziel. Reine Vorschau schreibt nichts. Andere Client-Dateiarten blockieren den gesamten Schritt.
- Nur nach Bestätigung und unverändertem Inhaltspin isoliert vorbereiten. Wiederholung/Neustart prüft exakten Baum und Bytes; veränderte/unvollständige Vorbereitung niemals überschreiben. Aktive Auswahl, Instanzkonfiguration, JARs und fremde Welten unverändert halten.
- Pfad-/Fallkollisionen, Symlinks, ZIP-Spezialdateien, CRC-/Header-/Größenfehler, Skripte/Mods/Welten, fehlende Bestätigung und veralteten Pin ablehnen. Kein Netzwerk, keine verschachtelte ZIP-Extraktion oder Modausführung.
- Neue native Desktop-/Paketprüfungen für `7dc60fb` auf Windows, Linux und macOS bestanden: [48855390949](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48855390949), alle vier Jobs erfolgreich. Physische UI-/Screenreaderprüfung bleibt separat. Vollständige Packinstallation samt isoliertem Spielstart nicht durch Datenquarantäne ersetzt; alte Pack-Download-/Aktivierungssperren beibehalten.

Separate Spielregression zu `7dc60fb`: [48855390956](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48855390956), **8 Jobs erfolgreich, 1 fehlgeschlagen**. Windows-/Linux-Spieltest, Launcher-Spielstart, Distribution und Offline-Tests bestanden. `published-client-game-smoke (macos-15-intel)` scheitert erneut mit `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED` und `Failed to allocate VkBuffer` (Check `150233815042`). Kein erfolgreicher Mac-Intel-Spielnachweis; native macOS-Abnahme ist davon getrennt.

### Isolierte lokale Packinstallation und Startauswahl (Drei-OS-/Linux-Spielabnahme bestanden)

- [x] Vollständige Inhaltsprüfung, erforderliche lokale Clientmods, eigene Modkopien/Override-Seeds und Abschlussmanifest zuletzt; keine Downloads/Aktivierung beim Installieren.
- [x] Separate persistierte Auswahl/Standard-Rückkehr; Dateiprüfung und tatsächlicher Spielstart verwenden denselben Resolver, kein stiller Fallback.
- [x] Neue Rust-/native Drei-OS-/installierte Debugpaketmatrix für `8ab409c`: [48866976834](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48866976834), alle vier Jobs erfolgreich.
- [x] Echten Linux-Spielweltstart/Wiederherstellung mit ausgewählter isolierter Packinstanz abgenommen: `launcher-game-smoke` in [48866976854](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48866976854) erfolgreich. Öffentliche Preview-Tests bleiben separat Standardinstanztests.
- [ ] Breiterer Packumfang, fehlende Mods bei Override-Packs separat sicher beziehen, optionale Modauswahl, allgemeine Abhängigkeits-/Konfliktauflösung.

Details/Limits/Mutabilität siehe `VALIDATION.md`. Lokal 232 Tests/UI-Build bestanden. Spielmatrix 8/9: bekannter Mac-Intel-GLFW/Vulkan-Fehler erneut, kein Mac-Spielerfolg. Isolierte Windows/macOS-Spielweltabnahme bleibt offen. Kein fertiger universeller Packinstaller behauptet.

Spielweltabnahme erweitert und für Linux bestätigt (Quellstand `8ab409c`, siehe Ergebnis unten): Der Fixture-Launcher-Welttest installiert/wählt nun über echte IPC eine isolierte Packinstanz, verwendet einen zulässigen Text-Override als initialen Phasen-Seed, speichert eine echte Welt dort und öffnet sie nach Launcher-/Spielneustart offline erneut. Der öffentliche Preview-Test bleibt separat ein Standardinstanztest. Rust/Python verlangen den ausgewählten Pfad, erhaltene Modkopie/Seeds/Planidentität und unveränderte Standardinstanz. Ausschließlich Testharness-Änderung im Java-Testquellbaum, keine Client-Module geändert. Lokale Prüfsuite: 65 Node + 62 Launcher-Python + 105 Client-Python = 232 Tests erfolgreich, UI-Build/diff erfolgreich; neue Rust-/native Ergebnisse inzwischen wie unten belegt bestätigt.

### Fehlende JARs bei Override-Packinstanzen (native Drei-OS-Abnahme bestanden)

- [x] Vollständige Offline-Quellenprüfung trotz fehlender Pflichtmods, separater kompletter Inhaltspin.
- [x] Separat zugestimmte, ausdrücklich gewählte CDN-Transfers; gemeinsame Größen-/Hash-/Fabric-/No-clobber-/Herkunftssicherungen, keine Installation/Auswahl/Seedkopie.
- [x] Legacy-Override-Download-/JAR-only-Aktivierungssperren erhalten, alle nativen Offline-Gate-Suiten um neuen Onlinebefehl auf zwölf erweitert.
- [x] Quellstand `8939d70`, [48873977479](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48873977479): alle vier Jobs erfolgreich, neue Rust-/native Drei-OS-Live-CDN-/Desktop-/Paketprüfungen bestanden. [Spielregression 48873977478](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48873977478) 8/9: isolierter Linux-Packweltstart/Offline-Neustart und öffentliche Windows-/Linux-Spieltests erfolgreich, erneut bekannter Mac-Intel-GLFW/Vulkan-Fehler. Kein Mac-Spielerfolg oder Ausführung der live heruntergeladenen CDN-JAR behauptet.

Lokal 236 Tests/UI-Build/diff erfolgreich. Optionale Instanzmodauswahl/allgemeine Abhängigkeiten und weiterer Packumfang bleiben offen. Genauer Teilumfang und Grenzen siehe `VALIDATION.md`.

### Optionale Mods für isolierte Packinstanzen (Drei-OS-/Linux-Spielabnahme bestanden)

- [x] Standardmäßig abgewählt; nur bewusste optionale Client-Indexnamen, alle Pflichtmods unverändert zwingend; gewählte fehlende/abweichende Mods blockieren Installation.
- [x] Vollständiger Inhaltspin plus exakter Installationsplanpin und neue Bestätigung binden Auswahl; vor Schreiben erneut Quellen/Metadaten prüfen; alte Instanzschema/-identitäten unverändert.
- [x] UI trennt optionale Auswahl, separat zugestimmten Download, Installationsvorschau/-bestätigung und aktive Spielinstanz.
- [x] Quellstand `82de7b3`, [48877416656](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48877416656): alle vier Jobs erfolgreich, neue Drei-OS-Rust-/Desktop-/installierte Debugpaketprüfungen bestanden. [Spielmatrix 48877416612](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48877416612) 8/9: Linux-Spielwelt mit explizit optionalem Harness gespeichert und nach Neustart offline wiedergeöffnet; öffentliche Windows-/Linux-Spieltests bestanden, erneut bekannter Mac-Intel-GLFW/Vulkan-Fehler. Kein beliebiger Modausführungs-/Mac-Spielnachweis.

Lokal 241 Tests/UI-Build/diff erfolgreich. Allgemeine Versionsbereichs-/Abhängigkeitsauflösung und weiterer Packumfang bleiben offen; Details `VALIDATION.md`.

### Packs ohne Client-Seeds (Drei-OS-/Linux-Spielabnahme bestanden)

- [x] Interne vollständige Inhaltsprüfung/isolierte Installation ohne Overrides, eigenes leeres `game/`; volle Inhalts-/Planpins und separate Auswahl beibehalten.
- [x] Datenquarantäne bleibt nichtleer, alte erforderliche-Mod-/Instanzformate bleiben erhalten.
- [x] Native Drei-Instanz-/Neustart-/unabhängige Archiv-/Baumprüfung sowie seedlose echte Linux-Weltfixture erweitert; lokal 246 Tests/UI-Build/diff bestanden.
- [x] Quellstand `fa95b8f`: native Drei-OS-/Debugpaket-/Neustartabnahme [48880693983](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48880693983) **alle vier Jobs erfolgreich**. Spielmatrix [48880694040](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48880694040) **8/9**: echter seedloser Linux-Packweltstart und Wiederöffnung derselben Welt nach netzwerklosem Neustart sowie öffentliche Windows-/Linux-Spieltests erfolgreich. Nur macOS-Intel-Job `150323324697` fehlgeschlagen, erneut bestätigte `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED` und `Failed to allocate VkBuffer`. Kein Mac-Spielerfolg oder allgemeine Modkompatibilität behauptet.

Launcher bleibt vor Modulentwicklung; allgemeiner Solver/weiterer Packumfang und bekannte Mac-Grafik-/Konto-/Signier-/physische Abnahmen offen.

### Beschädigte Instanzen ohne Katalog-Blockade (Drei-OS-Abnahme bestanden)

- [x] Gesunde Einträge trotz unvollständiger Packs anzeigen, begrenzte sichtbare Diagnose statt automatischer Reparatur/Löschung.
- [x] Ungültige/fehlende Auswahl bleibt Startfehler, keine Standard-Fallbacks. UI erlaubt bewusstes Neuauswählen und erneute Diagnose; Symlink-Zeiger werden nicht ersetzt.
- [x] Neue Rust-/native Drei-Prozess-/Paketfixture plus unabhängige Dateierhaltungs-/Diagnosetests vorbereitet; lokal 252 Tests/UI-Build/diff bestanden.
- [x] Quellstand `4e3f2df`: [49015313377](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49015313377) **alle vier Jobs erfolgreich**, einschließlich neuer Rust-/nativer Drei-OS-/installierter Debugpaket-/Diagnose-/Auswahl-/Neustartprüfungen. Spielregression [49015313356](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49015313356) **8/9**: Linux-Packweltstart mit netzwerklosem Neustart und öffentliche Windows-/Linux-Spieltests erfolgreich; nur macOS-Intel-Job `150765237636` erneut mit bestätigten `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED` und `Failed to allocate VkBuffer` fehlgeschlagen. Kein Mac-Spielerfolg oder allgemeine Modkompatibilität behauptet.

Keine Clientmodule/Release geändert. Allgemeiner Solver, weiterer Packumfang und Eigentümer-/Signierungs-/physische/Mac-Spielabnahmen bleiben offen.

### Reversible Packinstanz-Archivierung (Drei-OS-/Linux-Weltabnahme bestanden)

- [x] Explizit bestätigte ganze Baumverschiebung gesunder, nicht ausgewählter Packinstanzen samt Welt-/Konfigurationsdaten; keine Löschung, Autoauswahl oder Zielüberschreibung.
- [x] Wiederherstellung und Archivdiagnosen, separate UI-Bestätigung/Abbruch, gemeinsame Spiel-/Datenlease, je 16 Einträge. Kein externes Backup/Platzfreigabeversprechen.
- [x] Rust-/native Drei-Prozess-/Debugpaket-/echte Linux-Weltfixture erweitert; lokal 259 Tests/UI-Build/diff bestanden.
- [x] Quellstand `c0730f8`: native Drei-OS-/Rust-/Debugpaket-/Archivierungs-/Wiederherstellungs-/Neustartabnahme [49220850540](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49220850540) **alle vier Jobs erfolgreich**. Spielmatrix [49220850511](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49220850511) **8/9**: echter Linux-Weltstart und erneute Öffnung derselben gespeicherten Welt nach Archivierung/Wiederherstellung und netzwerklosem Neustart erfolgreich, ebenso öffentliche Windows-/Linux-Spieltests. Nur macOS-Intel-Job `151423144024` erneut mit bestätigten `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED` und `Failed to allocate VkBuffer` fehlgeschlagen. Keine Mac-Spiel-/allgemeine Modkompatibilitätsabnahme behauptet. Launcher bleibt vor neuen Modulen; allgemeiner Solver und Eigentümer-/Signierungs-/physische/Mac-Spielabnahmen weiter offen.

### Optionale lokale Projektvorschläge (Drei-OS-UI-Abnahme bestanden)

- [x] Sodium/Iris als lokale Hinweise ohne Vorauswahl/Hintergrundabfrage, Netzwerksitzungszustimmung und bewusster Projektklick vor bestehender nativer Versions-/Lizenzprüfung.
- [x] Versionen weiter ausdrücklich wählen; keine JAR, Entwurf oder Aktivierung beim Projektklick, kein Kompatibilitätsversprechen. Offline-Abfrage gesperrt.
- [x] Native Drei-OS-Live-Sammlungsfixture um tatsächliche gerenderte UI-Navigation/Zustimmung/Klicks und Offline-Diagnose erweitert; lokal 270 Tests/UI-Build/diff bestanden.
- [x] Quellstand `2791ebf` (Vorschläge `85d725f` plus UI-Sperrkorrektur): [49223588944](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49223588944) **alle vier Jobs erfolgreich**; neue echte gerenderte Drei-OS-Navigation/Zustimmung/Projektklicks, Lizenz-/nicht vorausgewählte Versionsanzeige, Offline-Neustart und bestehende Rust-/Debugpaket-/Live-API-/CDN-/Sammlungsprüfungen bestanden. Spielmatrix [49223588984](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49223588984) **8/9**: öffentlicher Windows-/Linux-Spielstart und Linux-Packwelt samt Archivierung/Wiederherstellung/netzwerklosem Neustart erfolgreich; nur macOS-Intel-Job `151432150821` erneut mit bestätigten `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED` und `Failed to allocate VkBuffer` fehlgeschlagen. Keine Modausführung der vorgeschlagenen Projekte oder Mac-Spiel-/physische UI-Abnahme behauptet. Physische UI-/Konto-/Signierungs-/Mac-Spiel-/allgemeine Resolverabnahmen bleiben offen. Keine neuen Clientmodule/Release.

### Lokale gespeicherte Modrinth-Sammlungen (Drei-OS-Abnahme bestanden)

- [x] Benannte unveränderliche kanonische Pin-Schnappschüsse, offline lesen/speichern/gezielt entfernen; keine Netzwerkzustimmung/API- oder Lizenzfreigabe speichern.
- [x] Bewusstes Laden ersetzt nur Sitzungssammlung, keine JARs/Aktivierung; geladene Metadaten als nicht erneut geprüft markieren. Erneute API-/Pin-/Graphprüfung vor Entwurf weiterhin zwingend.
- [x] Rust-/native Drei-OS-Live-/Offline-Neustartfixture und unabhängige Snapshot-Identitäts-/Dateierhaltungsprüfungen erweitert; lokal 275 Tests/UI-Build/diff bestanden.
- [x] Quellstand `0e90012`: [49227280775](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49227280775) **alle vier Jobs erfolgreich**, einschließlich neuer Rust-/nativer Drei-OS-Pin-Speicher-/Lese-/Entfernungs-/Offline-Neustart-/Live-API-Wiederprüfungen und bestehender UI-/Debugpaket-/CDN-/Sammlungsabnahmen. Spielmatrix [49227280767](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49227280767) **8/9**: öffentliche Windows-/Linux-Spieltests und echte Linux-Packwelt samt Archivierung/Wiederherstellung/netzwerklosem Neustart bestanden. Nur macOS-Intel-Job `151444326388` erneut mit bestätigten `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED` und `Failed to allocate VkBuffer` fehlgeschlagen. Kein Mac-Spiel-/allgemeiner Modkompatibilitäts-/physischer UI-Nachweis behauptet. Allgemeiner Solver und Konto-/Signier-/physische/Mac-Spielabnahmen bleiben offen. Keine neuen Module/Release.

### Gerenderte Bedienungsprüfung gespeicherter Sammlungen (Drei-OS-Abnahme bestanden)

Die native Zwei-Prozess-Sammlungsfixture betätigt jetzt die echte Svelte-Bibliothek statt nur direkte IPCs: leere Sitzung beim Start, defekte Sammlung sichtbar/nicht ladbar, Laden und Ersetzen jeweils erst nach neuer Bestätigung, Abbrechen behält leere beziehungsweise veränderte Sitzung, Laden ersetzt statt zusammenzuführen. Gezielte Metadatenentfernung erst nach Bestätigung/Abbruchprüfung; Sitzung bleibt erhalten und wird über den echten Speicherknopf mit identischen Pins/Name/Identität erneut gespeichert. Geladene Zeilen müssen ausdrücklich ungeprüfte Lizenz/Abhängigkeiten zeigen, vorherige Versionsansicht ist gelöscht, Netzwerkzustimmung bleibt aus und Entwurf gesperrt. Derselbe DOM-Ablauf online ohne API-Zustimmung und nach Offline-Neustart. Keine Testzustandsinjektion/neue Produktions-IPC.

Unabhängiges Python bindet angezeigte Projekt-/Versionszeilen an Vorab-Pins und verlangt alle Bestätigungs-/Abbruch-/Offlineflags; Evidence Schema 4 ergänzt saved_collection_ui_verified. Lokale 279 Tests (96 Node-Skript-/DOM-Doubles, 78 Launcher-Python, 105 Client-Python) und UI-Build/diff erfolgreich. Doubles allein sind kein gerenderter nativer Nachweis. Quellstand `15d47cd`: [native Abnahme 49289745440](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49289745440) **alle vier Jobs erfolgreich**, einschließlich gerendertem Sammlungsablauf auf Windows, Linux und macOS in beiden Prozessen. [Spielregression 49289745400](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49289745400) **8/9**: echter Linux-Packweltstart, Archivierung/Wiederherstellung und erneute Öffnung derselben Welt nach netzwerklosem Neustart sowie öffentliche Windows-/Linux-Spieltests bestanden. Nur macOS-Intel-Job `151655941869` erneut fehlgeschlagen mit bestätigten `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED` und `Failed to allocate VkBuffer`. Keine Mac-Spiel-/allgemeine Modkompatibilitätsabnahme behauptet. Keine Konten, Downloads, Aktivierung, Module oder Releases geändert; physische Eigentümerabnahme bleibt separat offen.

### Portable Modrinth-Pinsammlungen (Abnahme läuft)

Gespeicherte lokale Sammlungen als JSON ins sichtbare Textfeld exportieren; bewusster Textimport mit nativer Offline-Vorschau von Name, einzelnen Projekt-/Versions-/Metadatenpins und kanonischer Identität. Striktes Schema 1, maximal 16 KiB Eingabe, unbekannte Felder/doppelte JSON-Schlüssel/ungültige Pins/geschützte Fabric API ablehnen. Import verlangt separate Bestätigung und unveränderte kanonische Vorschauidentität; Textänderung löscht UI-Vorschau und Zustimmung. Abbrechen schreibt nichts. Import speichert ausschließlich in derselben No-clobber-Bibliothek; Sitzung, aktuelle Metadaten, Netzwerkzustimmung, JARs und aktive Auswahl bleiben unverändert. Kein Lizenz-/Sicherheits-/Kompatibilitätsnachweis, keine API-Abfrage. Laden/neue API-/Graphprüfung/Downloads bleiben getrennt.

Zwei zusätzliche lokale IPCs für Vorschau/Import, keine zusätzlichen Online-Gates. Rusttests für echten Cross-root-Export/Import, Bestätigung, Wiederholung, veränderte Vorschauidentität, unbekannte Felder/doppelte Schlüssel, Größenlimit und Erhalt beschädigter Zieldatei ergänzt. Native Webview-Zwei-Prozess-Fixture erweitert um Export/Pinvergleich, native Eingabesperren, sichtbare Vorschau, Abbruch, Eingabeänderung und neue Bestätigung, ausschließlich metadatenbegrenztes Speichern. Unabhängiges Python bindet exportiertes vollständiges Snapshot-JSON/Identität und alle UI-Flags an Vorab-Pins (Evidence Schema 5). Lokal 284 Tests (99 Node-Doubles/Verträge, 80 Launcher-Python, 105 Client-Python), UI-Build/diff bestanden; neue native Drei-OS-/Spielmatrix ausstehend. Keine Module oder Releases geändert.

Quellstand `522b951` (Funktion `9f62594`, verstärkte Sitzungsprüfung `fe171ea`): [native Drei-OS-Abnahme 49294874206](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49294874206) und [Spielregression 49294874205](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49294874205) gestartet; Endergebnis **unbekannt**, GitHub-API-Statusabfrage mit HTTP 403/API-Ratenlimit verweigert. Kein Authentifizierungsfehler, keine bestandene Abnahme behauptet. Vorheriger nativer Versuch `49292818854` auf `fe171ea` scheiterte beim Lesen des noch leeren Exportfelds (`SyntaxError: Unexpected end of JSON input` auf Windows/macOS); Testtreiber wartet jetzt auf gerenderten JSON-Text und nach Klicks auf Sveltes Busy-Microtask statt den alten DOM-Zustand als Abschluss zu lesen. Die finale native Abnahme dieses korrigierten Ablaufs bleibt offen. Vorherige Abnahmen bis `15d47cd` bleiben getrennte historische Nachweise.

Die Importfixture hält vor Vorschau/Abbruch/Import bewusst eine andere, verkleinerte Sitzung vor und prüft deren unveränderten Inhalt unabhängig gegen Vorab-Pins. Erst ein anschließender eigener bestätigter Ladevorgang darf wieder die vollständige Sammlung setzen. Damit wird versehentliches Import-und-Laden nicht durch dieselben Ausgangspins verdeckt. Lokal weiterhin 284 Tests und UI-Build/diff bestanden; kein neuer Release-/Mac-Spiel-/physischer/Konto-/Signiernachweis.

### Lokale Tests der echten clientkompilierten Launcher-Oberfläche

Neue Tests bauen die unveränderte `App.svelte` über denselben Vite-/Svelte-Clientpfad und bedienen die tatsächlich gerenderten Formulare/Buttons in jsdom. Anders als die bisherigen DOM-Doubles werden Svelte-Zustand, Bindings, Microtasks, Events und deaktivierte Buttons hier wirklich ausgeführt. Acht Fälle: frühe Eingabe während Wiederherstellung/Offline-Start ohne Netzwerk-IPC; verzögerter Export mit sichtbarem JSON und Aktionssperre; Importvorschau/Abbruch/Eingabeänderung/neue Bestätigung mit bewusst anderer unveränderter Sitzung; fehlgeschlagener Import mit neuer Vorschau; fehlerhafter eingefügter Text ohne Schreibversuch; Aktionssperre während verzögertem Refresh; sichtbarer Refreshfehler ohne festhängende Sperre oder wiederverwendete Zustimmung; echte Browser-Vorschau ohne native IPC oder simulierten Erfolg.

IPC bleibt in dieser Suite ausdrücklich ein Double, kein Rust-/API-/OS-Dateisystem-/Webview-/physischer Nachweis. Test-Entry und Browserbundle werden temporär unter ausgeschlossenem node_modules gebaut und nach dem Lauf entfernt; weder Produktions-IPC noch ausgelieferte App geändert. jsdom ausschließlich Entwicklungsabhängigkeit, npm-/Bun-/Yarn-Locks synchronisiert. Alle Tests laufen über bestehendes `npm test --prefix launcher/ui`; keine neue separat zu vergessende Testsuite.

Lokal **292 Tests** (107 Node einschließlich acht clientgerenderter Tests, 80 Launcher-Python, 105 Client-Python), UI-Build, npm-Audit ohne gemeldete Schwachstelle und diff-Prüfung erfolgreich. Endergebnisse von nativ `49294874206` / Spielregression `49294874205` für portablen Import weiterhin nicht verifizierbar: GitHub verweigert die eigentlichen Run-Abfragen erneut mit HTTP 403/API-Ratenlimit. Eine erfolgreiche allgemeine Rate-Limit-Abfrage ist kein Nachweis, dass Actions-Run-Abfragen freigegeben sind; deshalb kein weiterer Abfrage-/Watcher-Dauerlauf. Frühere erfolgreiche Drei-OS-Abnahme `49289745440` gilt nur für Stand `15d47cd` ohne portablen Import. Neue native CI bleibt offen; kein zusätzlicher Modul-/Release-/Konto-/Signier-/Mac-Spielnachweis.

### Sammlungsbestätigungen: Tastaturfokus und Abbruch (native Abnahme offen)

Konkrete Bedienungslücke behoben: Importvorschau und temporäre Laden-/Entfernen-Abfrage der gespeicherten Modrinth-Sammlungen besitzen jetzt eine benannte nicht-modale Gruppe. Die Erklärung erhält sichtbaren programmatischen Fokus, niemals eine vorausgewählte Zustimmung oder eine direkt ausführende Schaltfläche. Escape innerhalb der Gruppe bricht ausschließlich die lokale Vorschau/Abfrage ab, solange keine Aktion läuft. Nach Schließen Fokus auf den ursprünglichen Auslöser zurückgeben; bei verschwundenem/deaktiviertem Auslöser auf Hauptinhalt. Wechsel von Laden zu Entfernen setzt Zustimmung zurück, aktualisiert Erklärung und Rücksprungziel. Tab wird nicht abgefangen, Fokus außerhalb der Gruppe nicht zurückgestohlen. Eingabeänderung im JSON-Feld behält dort den Fokus. Keine neuen IPCs, Netzwerkfreigaben, Downloads oder Modänderungen.

Das Importfeld verwendet nun das vorhandene dunkle Nova-JSON-Layout; lange Kennungen/Buttontexte dürfen umbrechen, Checkboxen werden nicht zusammengeschoben. Dies ist kein vermessener DPI-/Layoutnachweis.

Sechs zusätzliche clientkompilierte Tests prüfen Kontextfokus/ARIA-Verknüpfung, Escape ohne native Lese-/Entfernungs-/Importaktion, unveränderte Sitzung, Rücksprungziel, nicht abgefangenes Tab, Eingabeänderung ohne Fokusdiebstahl, Escape-Sperre während verzögertem Refresh, Navigation aus der nicht-modalen Gruppe, Fehler-/Hauptinhaltsfokus und Wechsel der offenen Aktion ohne wiederverwendete Zustimmung. Insgesamt **298 lokale Tests** (113 Node einschließlich 14 echter clientgerenderter Svelte-Tests, 80 Launcher-Python, 105 Client-Python), UI-Build/Audit/diff erfolgreich. IPC in lokalen UI-Tests bleibt ein Double; keine native Webview-, physische Tastatur-/Screenreader-/DPI-Freigabe behauptet. Die manuellen Hauptkästchen bleiben offen.

GitHub-Run-Abfrage weiterhin HTTP 403/API-Ratenlimit: Ergebnisse des portablen Imports `49294874206`/`49294874205` und späterer Stände nicht verifiziert. Neue Tastaturänderung nativ ebenfalls noch offen. Keine falsche Übertragung der alten erfolgreichen Drei-OS-Abnahme auf neue Stände. Launcher weiterhin vor Clientmodulen; kein neuer Release, keine neue Microsoft-/Signier-/Mac-Spielabnahme.

### Nachgeholte portable Importabnahme und weitere Bestätigungsbedienung

Nachgeholter Nachweis per gebündelter `gh api graphql`-CheckRun-Abfrage: Quellstand `1f49e90`, [native Launcher-Matrix 49296418492](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49296418492) **alle vier Jobs erfolgreich** (Linux `151677119321`, Windows `151677119396`, macOS `151677119440`, Zielprüfung `151677118912`). Damit sind portabler Pinexport/-import samt nativem Vorschau-/Abbruch-/Bestätigungs-/Offline-Neustartablauf und acht clientkompilierte UI-Tests auf diesem Stand bestätigt. [Spielmatrix 49296418622](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49296418622) **8/9**: öffentliche Windows-/Linux-Spieltests, Distribution und Linux-Packwelt/Offline-Neustart bestanden. Nur Mac-Intel `151679820026` fehlgeschlagen; GraphQL-Annotationen bestätigen `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED`, `Failed to allocate VkBuffer`. Kein Mac-Spiel-/allgemeiner Modkompatibilitätsnachweis. Vorgängerlauf `49294874206` war auf Linux abgebrochen (nicht vollständig bestanden), Windows/macOS erfolgreich; der spätere vollständige Stand ist maßgeblich. Artefakte hier nicht heruntergeladen oder entpackt.

Zusätzlich jetzt im Quellcode: Instanz-Archivierung/Wiederherstellung und lokale Modpack-Bibliotheksentfernung verwenden dieselbe benannte nicht-modale Kontextfokus-/Escape-/Rücksprungbehandlung wie die Sammlungsbestätigungen. Instanzzustimmung bleibt ungeprüft, gewählte/ungeklärte Instanzen gesperrt; bewusste Verschiebung ändert keine Auswahl. Bibliotheksentfernung bleibt eine eigene explizite Metadatenbestätigung, kein Löschen von JARs/Welten. Während laufender Aktion kein Escape-Abbruch einer bereits begonnenen Operation. Fehler sichtbar, danach wieder bedienbar. Keine neuen IPCs oder Dateiroutinen.

Sechs weitere clientkompilierte Tests: Archivieren/Wiederherstellen mit Kontextfokus, Escape ohne Befehl, neue Zustimmung und unveränderte Auswahl; Sperre ausgewählter/ungeklärter Instanzen; Archivierungsfehler ohne Zustandsänderung; Metadatenentfernung/Abbruch mit unveränderten aktiven Metadaten und Dateizeilen; Escape während verzögerter Lösch-IPC wirkungslos; fehlgeschlagene Bibliotheksentfernung danach abbrechbar. Diese IPCs sind Doubles, keine neue Weltdaten-/Dateisystemabnahme. Lokal **304 Tests** (119 Node einschließlich 20 clientgerenderter Svelte-Tests, 80 Launcher-Python, 105 Client-Python), UI-Build/Audit/diff bestanden. Native Abnahme der neuesten Fokusänderungen (ab `1530313` plus diesem Schritt) noch offen. Physische Tastatur-/Screenreader-/DPI-, Microsoft-, Signier- und Mac-Spielabnahmen bleiben offen; keine Clientmodule oder Releases geändert.

### Aktuelle Bestätigungsregression: Drei-OS-Matrix bestanden

Quellstand `feb498e92719d1971fa9bc696872af5a8ba17746`: [native Launcher-Matrix 49300480340](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49300480340) **alle vier Jobs erfolgreich** – Linux `151691470579`, Windows `151691469828`, macOS `151691470250`, Zielprüfung `151691470478`. Umfasst die nativen Rust-/App-/Debugpaket-/Modrinth-/portablen Import-/Offline-Neustartregressionen sowie die 20 clientkompilierten Bedienungstests. Die gezielten Fokus-/Escape-Ereignisse werden in jsdom mit IPC-Doubles geprüft; kein physischer Eingabe-/Screenreadernachweis daraus ableiten. [Spielmatrix 49300480320](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49300480320) **8/9**: öffentliche Windows-/Linux-Spieltests, Distribution und echte Linux-Packwelt-/Offline-Neustartregression bestanden. Nur Mac-Intel `151694789410` fehlgeschlagen; Annotationen bestätigen erneut `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED`, `Failed to allocate VkBuffer`. Ergebnisse/Annotationen per gebündelter GitHub-GraphQL-Abfrage verifiziert, nicht aus dem Exitcode des Beobachters gefolgert. Keine Artefakte heruntergeladen/entpackt.

Lokal weiterhin **304 Tests** (119 Node, 80 Launcher-Python, 105 Client-Python), UI-Build/Audit/diff bestanden. [Kompakter aktueller Abschlussstand](STATUS.md). Die dort genannten Produktumfangs-/Eigentümer-/Hardware-/Signiergrenzen bleiben offen; keine Module, Releaseartefakte oder öffentliche Preview geändert.

### Offline-Deklarationsdiagnose gespeicherter Zusatzmods (Drei-OS-Abnahme bestanden)

Neuer lokaler Befehl `nova_modpack_dependencies`: gespeicherte **Standard**-Zusatzmodauswahl lesen, maximal 512 MiB gesamt / 128 MiB pro JAR, vorhandene Datei-/Hash-/Pfadprüfungen unter Busy und Rootlease. Metadaten werden aus einem erneut größen-/SHA-256-geprüften In-Memory-Snapshot gelesen (einziges begrenztes fabric.mod.json, maximal 256 KiB); keine Extraktion oder JAR-Ausführung. Auswahl und Dateihashes vor Rückgabe erneut prüfen. Bericht enthält Auswahl-SHA-256, Quellen/IDs/Versionen/Aliasse und deklarierte verschachtelte JAR-Anzahl; `depends`, `breaks`, `conflicts`, `recommends`, `suggests` separat, maximal 2048 Relationen/512 Identitäten. Anforderungen maximal 16 ODER-Alternativen à 128 Bytes. Fehlerhafte Formen/IDs/Größen verweigern statt still verschwinden.

Bewusst konservativer Teilvergleich: stabile numerische Versionen bis vier Komponenten, =/>/>=/</<=, UND-Leerzeichen, ODER-Arrays und alleinstehendes *. Führende Nullen, Vorab-/Buildversionen, ^/~, Teil-Wildcards und sonstige Syntax unbekannt. Zielwerte Java 25 / Minecraft 26.2 / Fabric Loader 0.19.3 sind ausdrücklich **keine Messung einer laufenden JVM**. Nicht direkt aufgeführte Anbieter sind nicht sicher fehlend (verschachtelte/verwaltete/Spielordner-Mods), Aliasversionen und verwaltete Modversionen ungeklärt. Kein allgemeiner Fabric-Solver, keine rekursive Metadatensuche, keine Kompatibilitätsfreigabe und kein neuer Start-/Aktivierungsblocker.

UI fragt nur nach bewusster Aktion ab, sendet keine Checkbox-Entwürfe und bezeichnet die Standardauswahl ausdrücklich. Bericht bei nachfolgendem Refresh/Fehler verwerfen, keine persistierte Erlaubnis. Keine API-/CDN-Anfrage oder Auswahländerung; weiterhin zwölf Online-Gates. Native Drei-Prozess-Fixture prüft absichtlich deklarierte Java-Abweichung, harten/soften Konflikt, unbekannten/verwalteten Anbieter und nach Abwahl leere Auswahl; JARs bleiben synthetische nicht ausgeführte Fixtures. Unabhängiges Python bindet alle sieben Zeilen, Zielversionen, Kennzahlen und typed Auswahlpin. Rust-Teilvergleichs-/Metadaten-/Grenztests erweitert, vier neue clientkompilierte UI-Tests plus drei Python-Evidenztests. Lokal **311 Tests** (123 Node, davon 24 clientgerenderte Svelte-Tests, 83 Launcher-Python, 105 Client-Python), UI-Build/Audit/diff erfolgreich. Quellstand `64f49993089978f6aee4d296b0482985b0895050`: [native Launcher-Matrix 49306937442](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49306937442) **alle vier Jobs erfolgreich** – Linux `151713802834`, Windows `151713802614`, macOS `151713802759`, Zielprüfung `151713802142`. Neue Rust-Teilvergleichs-/Metadatenprüfungen und echte lokale Diagnose über native IPC in drei Prozessen sowie installierten Debugpaketen bestanden. Python prüft Auswahlpin, alle sieben Relationszeilen, Zielwerte/Kennzahlen und unveränderte JAR-/Welt-/Bibliotheksdateien unabhängig; die leere CLI-Auswahl ergibt leeren Bericht. Die vier gezielten UI-Tests bedienen die clientkompilierte Svelte-App mit IPC-Doubles und bleiben davon getrennt. [Spielmatrix 49306937285](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49306937285) **8/9**: öffentliche Windows-/Linux-Spieltests, Distribution und echte Linux-Packwelt-/Offline-Neustartregression bestanden. Nur Mac-Intel `151716598303` fehlgeschlagen; Annotationen bestätigen erneut `GLFW_ERROR: 0x10009`, `VK_ERROR_INITIALIZATION_FAILED`, `Failed to allocate VkBuffer`. Ergebnisse/Annotationen per GitHub-GraphQL verifiziert; keine Artefakte heruntergeladen/entpackt. Kein Mac-Spiel-, vollständiger Solver- oder allgemeiner Kompatibilitätsnachweis. Kein Clientmodul/Release geändert.


### Ausgewählte Instanz: gezielte manuelle Diagnoseabnahme (offen)

Standarddiagnose und ausgewählte Instanz getrennt betätigen; bei isoliertem Optionspack müssen dessen Kopien/Instanz-ID und Kontextpin sichtbar sein. Nach bewusstem Instanzwechsel alten Bericht verwerfen. Defekte/veraltete Auswahl darf nicht automatisch Standarddaten anzeigen. Keine Download-/Start-/Aktivierungswirkung. Lokale DOM-/IPC- und Python-Prüfungen ersetzen keine physische Tastatur-/Screenreaderabnahme; native CI dieses Ausbaus auf `076e632` bestätigt ([49376801178](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49376801178), alle vier Jobs erfolgreich). Physische Bedienungs- und Mac-Spielabnahme bleiben offen.


### Stabile Versionsbereiche (manuelle Bedienungsabnahme offen)

Bereichsangaben müssen unverändert im Diagnosebericht erscheinen. Fabric-Caret auch bei Major 0, Tilde mit fester Major-/Minorlinie und begrenzte Endwildcards ausdrücklich von npm-Auslegung unterscheiden. Unbekannte Anbieter und nicht unterstützte Syntax nicht als kompatibel darstellen. Optionale Empfehlung mit abweichender Version bleibt Hinweis, kein zusätzlicher Startblocker. Die neuen automatisierten DOM-/IPC-Tests ersetzen keine physische Bedienungsabnahme. Native Drei-OS-Abnahme auf `c41cb85` bestätigt ([49486926262](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49486926262), alle vier Jobs erfolgreich); Mac-Spielabnahme weiter offen.


### Original-Fabric-Referenzvergleich (automatisiert bestätigt, kein physischer Nachweis)

Quellstand `6cd93c8`, [native Drei-OS-Matrix 49580148968](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49580148968): originale hashgeprüfte Fabric-0.19.3-Prädikatklassen unverändert kompiliert, jeweils 10.071 Paare und expliziter Rust-Differentialtest bestanden. Bestimmte Antworten im Korpus stimmen überein; unbekannte Syntax/Anbieter und vollständige Abhängigkeitsauflösung bleiben außerhalb der Freigabe. Diese Referenzprüfung ersetzt weder physische Bedienung noch Konten-/Signierungs- oder Mac-Spielabnahme.


### Vorab-/Builddiagnose (manuelle Bedienungsabnahme offen)

Originalversionen einschließlich Vorab-/Buildkennungen im Bericht sichtbar halten. Stabile Version darf nicht mit ihrer Vorabversion gleichgesetzt werden; reine Buildabweichung beeinflusst die Versionsreihenfolge nicht. Empfehlungen bleiben Hinweise, unbekannte Aliasversionen unbekannt. Leere/überdimensionierte/nicht unterstützte Kennungen nicht als kompatibel darstellen. Automatisierte DOM-/IPC-Tests und native Drei-OS-Matrix auf `57d7278` erfolgreich ([49590214378](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49590214378)), einschließlich erweitertem Original-Java-/Rust-Vergleich. Sie ersetzen keine physische Bedienungs-/Screenreaderabnahme; Mac-Spielabnahme weiterhin offen.


### Windows: isolierte Packwelt (automatisiert bestätigt; physische Abnahme offen)

CI-Pfad auf `812db91` bestätigt ([Job 152725941108](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49595127713/job/152725941108)): bewusst gewählter optionaler Harness, isolierte Welt, Archivierung/Wiederherstellung und Wiederöffnung derselben Instanz nach Launcher-Neustart. Quellen-/Instanz-/Release-/Java-/Harnessbelege müssen übereinstimmen. Native Offline-Gates sind keine OS-Netzwerkisolation. Physische Windows-Bedienungs-/Grafikabnahme bleibt separat; macOS-Packwelt-/Spielnachweis weiterhin offen.


### Startfehler-Hinweise – begrenzter automatisierter Nachweis

Stand `b17d845`: neue sieben Rust-Tests, bestehende native Drei-OS-Regressionen und UI-Tests in [49599817215](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49599817215) bestanden (alle vier Jobs). Zwei gezielte clientkompilierte UI-/IPC-Double-Tests beweisen Fehler-/Exitstatusanzeige, Textescaping, keine automatische Reparatur und ausdrücklichen erneuten Start, nicht die physische Bedienung. Vier Python-Quellverträge bleiben Verdrahtungsprüfungen. Lokal insgesamt 362 Tests plus Build/Audit (0)/diff erfolgreich.

[Spielmatrix 49599817236](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49599817236): 9/10; Linux-/Windows-Spiel- und isolierte Archiv-/Welt-/Launcher-Neustartpfade bestanden. Mac-Intel-Spieljob `152742921090` weiterhin Grafikfehler; aktuelle Annotationen enthalten tatsächlich den nativen Spielstart-IPC-Fehler mit `[graphics_initialization]` und unverändertem Exitstatus 255. Nur Fehleranreicherung belegt, keine Behebung oder Mac-Spielabnahme. Statische Hinweise sind keine gesicherte Ursache, Reparaturerlaubnis oder allgemeine Modkompatibilität. Keine neuen Clientmodule, keine Release-/Konten-/Signierungsfreigabe.


### Lokale Startzustandsdateien – begrenzte native Fehlerfallabnahme

Stand `0e1ed98`: Einstellungen/Profilwahl/Installationszeiger verwenden den gemeinsamen regulären begrenzten Dateileser. [Native Matrix 49612697092](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49612697092) alle vier Jobs erfolgreich: elf neue Rust-Tests unter Linux/macOS, sieben portable davon unter Windows, einschließlich nativer Tests des produktiven Einstellungslesers ohne globale App-Daten-/Umgebungsänderungen. Grenzen exakt 16.383 / 4.096 / 1 MiB, fehlende Datei bleibt vom Fehler getrennt. Vorhandene Verzeichnisse, leere/beschädigte/überdimensionierte Dateien unverändert als Fehler erhalten; Lesefehler und endloses Eingabewachstum modelliert, keine partiellen Daten akzeptiert. Vorhandene FIFO-/Socket-/Symlinkpfade auf Unix ohne blockierendes Öffnen verworfen. Keine Windows-Reparse-/adversariale TOCTOU-/Netzlaufwerks-/Stromausfall-/Produktionspaketfehlerfreigabe.

Drei neue Svelte-Tests bleiben clientkompilierte jsdom-/IPC-Doubles für sichtbare Status-/Profilfehler, gesperrten Start und fehlende automatische Konto-/Netz-/Schreibaktionen. Drei Python-Quellverträge sind keine native Ausführung. Lokal 368 Tests/Build/Audit (0)/diff erfolgreich. [Spielmatrix 49612697182](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49612697182) 9/10; öffentliche Windows-/Linux- und isolierte Packwelt-Neustarts bestanden. Mac-Intel `152788966385` weiterhin mit aktuell bestätigtem GLFW-/Vulkan-Grafikfehler und unverändertem Exitstatus 255 fehlgeschlagen. Kein Fix/Mac-Spielerfolg oder vollständiger Launcherabschluss.


### Index-Ressourcen-/Shader-ZIPs – automatisierte Instanzabnahme und verbleibender Realpfad

Stand `0588a77`: [native Drei-OS-Matrix 49627542892](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49627542892) alle vier Jobs erfolgreich. Zehn neue Rusttests unter Unix/neun unter Windows für feste URL-/Pfad-/Hash-/Größen-/Headergrenzen, lokale tatsächliche HTTP-200/302/407-/Trunkierungs-/Abbruchfälle, No-Clobber/Cachequota und isolierten Instanzplan. Native Drei-Prozess-/Debugpaketfixture auf allen drei OS mit erforderlicher Ressourcen-ZIP und bewusst optionaler Shader-ZIP sowie unabhängiger Python-Prüfung von Typed-Plan/Index/Cache/Kopien/Archiv-/Neustarterhalt bestanden. Das sind synthetische lokale Daten: kein tatsächlicher neuer ZIP-CDN-, Minecraft-Ressourcen- oder Shader-Renderer-Nachweis. Lokal 375 Tests/Build/Audit (0)/diff erfolgreich. Keine allgemeine ZIP-/Sicherheits-/Kompatibilitätsfreigabe.

- [ ] Mit vertrauenswürdigem öffentlichem, gezielt gepinntem Ressourcen-/Shaderpaket den **ZIP**-CDN-Transfer über echte native Zustimmung prüfen; bestehender Sodium-JAR-CDN-Beleg ersetzt das nicht. Ohne Zustimmung/offline kein Request, keine Redirects/anderen Hosts, kein Überschreiben oder Aktivieren; neuer expliziter Versuch nach Abbruch. Quellen-/Lizenz-/Hashbeleg bereinigt protokollieren, keine privaten Packdateien hochladen.
- [ ] Nach bestätigter neuer isolierter Installation nur diese Instanz auswählen. Ressourcen bzw. unterstützte Shader bewusst **im Spiel** aktivieren und auf echter unterstützter Grafik prüfen; keine entsprechende Aktivierung durch den Launcher behaupten. Shader können zusätzliche kompatible Modsoftware benötigen. Neue ZIP-Header-/Hashprüfung ist keine vollständige Archiv- oder Shaderprüfung.

[Spielregression 49627542886](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49627542886) 9/10: Windows-/Linux- und bisherige isolierte Packwelten erfolgreich, nur aktueller Mac-Intel-Grafikfehler `152843200180` offen. Kein neuer Ressourcen-/Shader-Spielnachweis. Übrige Eigentümer-/Produktionsabnahmen oben bleiben offen.
