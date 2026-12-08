# Verbleibende interaktive Launcher-Abnahme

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

## 4. Eigene Signierung – ausschließlich Eigentümergerät/Repository-Secrets

Die öffentliche Preview ist unsigniert/nicht notarisiert und schaltet keinen unsicheren Selbstupdate-Fallback frei. Schlüssel nicht im Agent-Workspace oder Chat erzeugen/übermitteln.

1. Eigene Tauri-Updaterschlüssel auf einem vertrauenswürdigen Eigentümergerät erzeugen und privat/offline sichern. Nur über die GitHub-Secrets-Oberfläche `NOVA_UPDATER_PUBLIC_KEY`, `TAURI_SIGNING_PRIVATE_KEY` und bei Bedarf `TAURI_SIGNING_PRIVATE_KEY_PASSWORD` konfigurieren. Niemals den Upstream-Schlüssel übernehmen.
2. Windows-Authenticode und Apple Developer-ID/Notarisierung sind **separate** Identitätsketten mit eigenen Zertifikaten und Berechtigungen; Tauri-Updatersignaturen ersetzen sie nicht. Keine Zertifikate kaufen oder private Schlüssel hochladen lassen, ohne ausdrückliche Eigentümerentscheidung.
3. Erst mit konfigurierten eigenen Schlüsseln neue signierte Bundles bauen. Versionierte neue Tags nutzen; bestehende Preview-Assets nicht ersetzen. Auf jedem tatsächlichen Zielgerät gültige Signatur und Architektur prüfen.
4. Vor einem stabilen Updaterkanal: echtes Update einer installierten Vorgängerversion; manipuliertes Bundle, falsche Signatur, veraltete Version, fehlendes Asset und unterbrochener Download müssen sicher scheitern. Keine ausgeschaltete Signaturprüfung als „Lösung“.

Solange diese realen Prüfungen fehlen, bleibt „komplett fertig / stabil / signiert“ ausdrücklich unzutreffend. Keine automatische Veröffentlichung aus dieser Checkliste.
