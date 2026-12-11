# LiquidLauncher-Basis und gezielte Wiederverwendung

Unknown Nova basiert bereits auf dem mitgelieferten **LiquidLauncher**-Quellstand, nicht auf einem unabhängig neu geschriebenen Minecraft-Starter. Originalquellen, Copyright und GPL-Hinweise bleiben erhalten. Der aktive Einstieg ist `crates/launcher/src/nova.rs`, die aktive Oberfläche `ui/src/App.svelte`.

„Alles Nützliche übernehmen“ bedeutet Funktionsabdeckung und sorgfältige Adaption – nicht alle alten Netzwerkendpunkte, Schlüssel, Konten und destruktiven Dateiroutinen wieder zu aktivieren. Die Nova-Oberfläche hängt nicht vom LiquidBounce-Premiumkonto oder einem Nova-Backend ab.

## Abgleich mit dem enthaltenen Upstream

| LiquidLauncher-Teil | Nova-Stand / konkrete Verwendung |
|---|---|
| `crates/minecraft/src/launcher/` | **Aktiv übernommen:** Startprofile zusammenführen, Bibliotheken, Assets, Client-JAR, native Bibliotheken, Sprachvorgaben und echter Java-Kindprozess. Keine Attrappe um einen Gradle-Spielstart. |
| `crates/minecraft/src/java/` | **Aktiv übernommen/adaptiert:** Java-Auswahl, verwaltete Temurin-Runtime, Plattform-/Architekturauswahl, Hashprüfung, Cache und Lease. Nova verlangt Java 25 und manifestgepinnten Ursprung. |
| `crates/minecraft/src/auth/` | **Aktiv übernommen:** Minecraft-Kontomodell/Device-Code-Anmeldung und lokale Profile. Nova ergänzt explizite Profilauswahl und Tokenablage ausschließlich im OS-Kontospeicher. Reale Microsoft-Gesamtabnahme bleibt offen. |
| Prozessausgabe, Fortschritt, Abbruch, Stop | **Aktiv:** native Ereignisse an UI, deutsche Upstream-Fortschrittsübersetzungen, Downloadgeschwindigkeit aus dem übernommenen Bytezähler/Sampler, begrenztes Protokoll, tokenbereinigte Ausgabe, Kindprozessende/Abbruch. Zusätzliche Regressionen gegen verlorene letzte Fehlermeldungen und verwaiste Prozesse. |
| `liquidbounce/src/prelauncher.rs::custom_mods_directory` und Modzustände | **Konzept adaptiert, jetzt aktiv:** separate lokale JARs unter `custom-mods/26.2`; eigener Tab **Mods & Modpacks**, bewusste Auswahl, gespeicherte Zusammenstellung und normale Fabric-Zusatzmod-Startargumente. Kein zweiter Spielstarter. |
| `liquidbounce/src/modrinth.rs::fabric_mod` | **Metadatenkonzept adaptiert:** begrenztes Lesen genau einer `fabric.mod.json`, keine ZIP-Extraktion. Neue Nova-Prüfung verweigert Server-only-JARs, geschützte Kernidentitäten und doppelte zusätzliche IDs/Aliasse. Kein vollständiger Abhängigkeitsresolver. |
| Upstream `recommendedMods` und `customMods` in `ui/src/lib/main/MainScreen.svelte` | **Grundfunktion übernommen, kein ungeprüftes Gesamtpaket:** optionale Zusätze von erforderlichem Nova/Fabric-Kern getrennt. Export/Import eines lokalen, hashgepinnten Nova-Modpackmanifests ergänzt. Eine Empfehlung ist kein Kompatibilitätsnachweis. |
| Modrinth-Suche, Projektzuordnung, Versionssuche und Updates | Quellcode als Referenz vorhanden, **noch nicht im aktiven Nova-Pfad**. Vor Aktivierung: explizite Netzwerkzustimmung, Plattform-/MC-/Loader-/Abhängigkeitsprüfung, Hash-/Größenprüfung, Lizenz-/Weiterverteilung und Offline-/Abbruchverhalten abnehmen. Der alte Hash-Lookup übermittelt Dateihashes an einen Drittanbieter; nicht heimlich beim lokalen Scan einschalten. Ein fremder Modrinth-Dienst wäre kein eigener Nova-Server, aber trotzdem eine gesonderte externe Datenverbindung. |
| LiquidBounce-spezifische `Client`, `LaunchManifest`, Builds und JVM-API-Tokens | **Bewusst ersetzt:** Nova nutzt den eigenen GitHub-Releasekanal, feste Manifestregeln und keine fremden Premium-/Builddienste. Die aktive Launcher-Crate hängt nicht von der LiquidBounce-Crate ab. |
| `prelauncher.rs::clear_mods` | **Bewusst nicht aktiviert:** löscht Upstream-seitig reguläre Dateien im Mods-Verzeichnis. Nova darf fremde Mods und Saves nicht leeren; Zusatzmods werden ohne Kopier-/Löschrunde ausgewählt. |
| Marketplace/Add-ons | Referenz vorhanden, nicht einfach an Nova angeschlossen. Fremde Add-ons können nicht ohne Prüfung als kompatible Nova-Erweiterung versprochen werden. |
| Instance-/Mehrfachstartmodell | Nova nutzt bisher eine isolierte `instances/default`-Instanz mit exklusiver Betriebssystemsperre. Kein vollständiger Mehrinstanz-/Mehrversionsmanager behauptet. |
| Updater und native Installer | Tauri/Plattformgrundlage übernommen; eigene App-ID/Assets/Pakete. Nur eigener eingebauter Nova-Updaterschlüssel zulässig. Authenticode/Apple Developer ID/Notarisierung sind getrennte, eigentümerabhängige Abnahmen. |
| Frühere UI | Im Quellbaum als Referenz erhalten. Aktive Oberfläche ist Nova-gebrandet; die nicht eingebundenen alten Svelte-Komponenten sind keine zusätzlich fertigen Nova-Funktionen. |

## Lokale Modpacks bedienen

1. Im nativen Launcher **Mods & Modpacks → Zusatzmodordner öffnen** wählen.
2. Eigene vertrauenswürdige **Fabric-JARs für 26.2** ablegen. Erlaubt sind einfache Dateinamen aus Buchstaben, Zahlen, `-`, `_`, `.`, `+` mit `.jar` am Ende; keine Pfade, Leerzeichen oder Listentrennzeichen. Maximal 128 JARs à 128 MiB. Versteckte, Windows-reservierte oder mehrdeutige Dateinamen und Nicht-Dateien (z. B. Symlinks/FIFOs) werden verweigert. Der Ordner wird nicht automatisch geleert.
3. **Dateien neu prüfen**. Neue JARs sind immer abgewählt. Der Launcher zeigt SHA-256, Größe, Auswahlzustand sowie fehlende/veränderte Dateien.
4. Gewünschte Dateien und Packnamen auswählen; **Auswahl prüfen und speichern**. Es werden Hashes und grundlegende Fabric-Identitäten geprüft. Die Speicherung ersetzt nur `active-modpack.json` atomar und erfordert die Instanzsperre. Ein bereits laufendes Spiel wird nicht verändert.
5. Normal starten. Die ausgewählten JARs gehen zusätzlich zu den unveränderlichen Nova-/Fabric-Dateien durch `fabric.addMods` in **denselben** LiquidLauncher-Startpfad. Vor jedem Start werden Existenz, Größe, SHA-256 und Basismetadaten erneut geprüft. Veränderte/fehlende ausgewählte Dateien führen zu einem Fehler statt zu stiller Ausführung oder einem Download.
6. **Gespeichertes Modpack exportieren** schreibt dessen JSON in das Textfeld. Mit normalem Kopieren als Datei sichern. Import dieses JSON prüft und aktiviert ausschließlich bereits lokal vorhandene, exakt passende Dateien. Kein URL-Download, kein Archiv-Entpacken, keine Account-/Token-/Weltübernahme.

**Veränderte JARs:** bleiben als verändert erkennbar und sind im UI-Entwurf zunächst abgewählt. Die gespeicherte alte Auswahl bleibt bis zur nächsten bewussten Speicherung bestehen und verhindert einen Start mit einem unerwarteten Hash. Zum erneuten Freigeben Datei/Quelle prüfen, Checkbox setzen und speichern; zum Entfernen aus der Auswahl abwählen und speichern. Die JAR selbst wird nicht gelöscht.

**Wichtige Grenzen:** Nova-JSON bleibt lokal. Zusätzlich gibt es nun eine begrenzte `.mrpack`-Offline-Vorschau mit lokaler JAR-Übernahme (siehe unten), aber keinen vollständigen `.mrpack`-/CurseForge-Installer und kein automatisch heruntergeladenes, fertig kuratiertes LiquidBounce-Modpaket. Das portable Nova-Manifest enthält Dateinamen/Hashes, aber weder die JARs noch ein Weiterverteilungsrecht. Grundlegende ID-Prüfung ersetzt keine vollständige Analyse verschachtelter JARs, Mixinkonflikte oder Fabric-Versionsbereiche; diese prüft Fabric beim tatsächlichen Start. Manuell in `instances/default/mods` abgelegte JARs lädt Fabric unabhängig von der Nova-Zusatzmodauswahl. Die lokalen Schutzregeln sind kein Sandboxversprechen gegen manipulierte Dateisysteme oder bösartige Mods.

## Prüfen und Reparieren

- **Nova-/Zusatzmod-Dateien prüfen:** funktioniert ohne Netzwerk; prüft die vier aktiv verwalteten Client-/Fabric-/Profil-Dateien plus die ausgewählten Zusatzmoddateien. Keine vollständige Java-/Minecraft-Bibliotheks-/Asset-Cacheprüfung behauptet.
- **Installierte Version reparieren:** benötigt Netzwerk, verwendet genau das bereits installierte validierte Manifest, nicht den aktuellsten Katalogeintrag. Keine unerwartete Versionsanhebung. Der bestehende transaktionale Installer lädt bei beschädigtem Release die vier verwalteten Releaseinhalte neu; der beschädigte alte Releaseordner wird gegebenenfalls unter `recovery` erhalten. Welten, Einstellungen und Zusatzmods werden nicht repariert/gelöscht.
- **Client installieren / aktualisieren:** bleibt davon getrennt und darf bewusst den aktuellen passenden GitHub-Kanaleintrag wählen.
- Reparatur ist ein zusätzlicher expliziter nativer Online-Befehl; der Offline-Test verlangt deshalb jetzt **fünf** native Netzwerksperren statt vier. Er setzt den bekannten macOS-Grafikfehler nicht auf „bestanden“.

## Nachweise und offene Arbeit

Die lokale Modpacklogik hat Rusttests für Hashänderung, fehlende JAR, Transaktionsabbruch, Pfad-/Namens-/Schema-/Duplikatfehler, Symlinks und Metadaten. Der Minecraft-Kern prüft begrenzte/fehlende/doppelte ZIP-Metadaten. Node-Vertragstests prüfen die Entwurfs-/Freigabesemantik; sie simulieren keine bestandene native Abnahme.

Die native Drei-Prozess-/Paketsuite wählt über echte IPC eine nur für CI erzeugte Zusatz-JAR, verweigert falschen Hash/Pfad/geschützte Identität und prüft die Auswahl nach Prozessneustart sowie die unveränderten Originaldateien. Im eigentlichen Spieltest wird jetzt der separate Weltprüfmod **über diese reguläre Modpackauswahl** geladen, nicht mehr durch direktes Kopieren in Fabric `mods`. Ein erfolgreicher Weltprüfer ist damit zugleich ein Nachweis, dass der Zusatzmod-Startpfad wirklich verwendet wurde. Die Produktionsmod bleibt unverändert; der Testmod wird nicht ausgeliefert.

Konkrete CI-Ergebnisse werden in [VALIDATION.md](VALIDATION.md) getrennt von Implementierung dokumentiert. Reale Microsoft-/Geräte-/Signiertests und die macOS-Grafikabnahme bleiben in [ACCEPTANCE.md](ACCEPTANCE.md). Die Client-Vollzusammenführung ist danach weiterhin ein eigenes umfangreiches Portierungsprojekt; die bestehenden 120 Module sind ausdrücklich nicht alle Funktionen aus Meteor, LiquidBounce und Donut.

## Ergänzung: lokale Auswahlbibliothek

`nova-core/src/modpacks/library.rs` und aktive Nova-Modoberfläche ergänzen die übernommene Modzustandsidee um bis zu 64 benannte, inhaltsadressierte Snapshots. Kein blindes `clear_mods`, keine Kopie ganzer Instanzen, kein Download. Gemeinsame Hash-/Fabric-Validierung beim Wechsel und Instanzsperre bleiben maßgeblich. Einzelner Export und bestätigtes Entfernen ändern keine aktiven Mods oder Welten. Das schließt die bisher nötige manuelle Zwischenablage mehrerer Nova-JSON-Auswahlen, **nicht** die weiterhin offenen Standardpack-/Modrinth-/Mehrinstanzenfunktionen. Native Bibliotheks-/Neustart-/Installerbelege: Drei-OS-Matrix `48122719004` für `c5826e4` vollständig erfolgreich; siehe `VALIDATION.md`.

## Ergänzung: Modrinth-Archiv offline übernehmen

`nova-core/src/modpacks/mrpack.rs` liest Format-1-Indizes aus lokalen `.mrpack`-Archiven. Der retained Minecraft-ZIP-Kern liest genau einen größenbegrenzten `modrinth.index.json` plus begrenzte Eintragsnamen, extrahiert aber nichts. Aktive Nova-IPC `nova_mrpack_preview` verlangt eine reguläre lokale Archivdatei bis 64 MiB und hält die Instanzsperre. Kein Modrinth-Netzwerkzugriff und kein Upload von Dateihashes.

Unterstützter Umfang: exakt Minecraft 26.2 / Fabric Loader 0.19.3, maximal 128 Indexdateien, nur einfache Client-JAR-Namen direkt unter `mods/`; lokale Zuordnung über Indexgröße und SHA-512, anschließend Nova-SHA-256. Erforderliche fehlende/veränderte Dateien sperren die Übernahme. Optionale Clientmods bleiben zunächst abgewählt, reine Serverdateien werden ausgewiesen/nicht übernommen. Client-/gemeinsame Overrides blockieren eine teilweise Übernahme; fremde/unzulässige Archiveinträge werden verweigert. Keine Konfigurations-/Welten-/Accountübernahme.

Vorschau und Aktivierung sind getrennt: UI-Auswahl explizit bestätigen, danach derselbe native `nova_modpack_apply`-Pfad einschließlich erneuter Hash-/Fabric-Identitätsprüfung. Es wird nur die aktive Zusatzmodauswahl ersetzt; keine Listenfusion und keine JAR-Löschung. Vorherige Auswahl bei Bedarf in Bibliothek sichern. Dies ist **keine vollständige Modrinth-/Standardpackinstallation**, kein Downloadresolver und keine Kompatibilitätsfreigabe. Empfehlungen, Downloads, Modrinth-Suche/Updates und vollständige Standardpack-/Mehrinstanzenabläufe bleiben offen.

## Ergänzung: expliziter Download fehlender Modpack-JARs

`modpacks/mrpack/download.rs` ergänzt einen getrennten, zustimmungspflichtigen Downloadpfad. Die Offline-Vorschau selbst bleibt ohne Netzwerk. Endpunkte aus Archiven werden nicht allgemein vertraut: nur `https://cdn.modrinth.com/data/<Projekt>/versions/<Version>/<Datei>.jar`, ohne Zugangsdaten, Query/Fragment oder fremden Port; **keine Redirects**. Kein Hash-Lookup/Upload und kein eigener Backenddienst. Herkunft und Datenverbindung werden in der UI genannt.

Jede Aktion benötigt eine explizite Dateiauswahl plus einmalige Zustimmung. Der native Befehl liest das Archiv unter der Instanzsperre neu; Fingerprint aus Index und ZIP-Namen verhindert die Verwendung einer veränderten Vorschau. Client-Overrides und nicht freigegebene Quellen bleiben gesperrt. Maximal 512 MiB pro Gruppe. Bestehende Ziele, Groß-/Kleinschreibungsvarianten und noch aktive Referenzen sind gesperrt; ein Download darf keine vorher fehlende aktive Mod still lauffähig machen. Zusatzmodordner bleibt auf 128 JARs begrenzt.

Streaming über unsichtbare `.part`-Dateien, exakte Größe/SHA-512 plus Nova-SHA-256, native Fabric-Identitätsprüfung vor exklusiver Ablage ohne Ersetzen. Danach **keine automatische Aktivierung**. Abbruch/Fehler entfernt laufendes Staging; vorher vollständig geprüfte JARs bleiben deaktiviert, daher keine atomare Zusage für ganze Downloadgruppen. Einstellungen/Welten/aktive Auswahl bleiben unberührt. Neue Zustimmung vor weiterem Download; Auswahlübernahme weiterhin getrennt.

Native Offlineprüfungen verlangen nun **sechs** Gates einschließlich `nova_mrpack_download`. Reale Streaming-/HTTP-/Abbruchtests benutzen Loopbackantworten, nicht das öffentliche CDN; native Tests prüfen verweigerte Zustimmung, veralteten Index, bestehende Ziele und Pfade. Ein erfolgreicher Live-CDN-/TLS-/Proxy-Ende-zu-Ende-Nachweis wird damit nicht behauptet. Vollständige Standardpack-Overrides, Modrinth-Suche/Updates, Empfehlungen und Mehrinstanzenverwaltung bleiben offen.

Nachweis zum Downloadinkrement `83d561f`: native Drei-OS-/Paketmatrix `48334109510` vollständig erfolgreich inklusive Loopback-HTTP-Transportregressionen, nativer Vorprüfung und sechs Offline-Gates. Kein Ersatz für echte CDN-/TLS-/Proxyabnahme. Separate Spielmatrix `48334109557` mit sieben Erfolgen, Linux öffentlich am GitHub-Katalog HTTP 403 gescheitert und macOS Intel am bekannten Grafikfehler; nicht insgesamt grün. Details in `VALIDATION.md`.


## Ergänzung: Live-CDN-Testpfad (CI-only)

Der separate `tools/modrinth-smoke.py`/`nova/cdn-smoke.js`-Ablauf ermittelt nur öffentliche Sodium-26.2/Fabric-Metadaten für einen konkreten Vorab-Pin. Download erfolgt anschließend ausschließlich durch die unveränderte produktive Befehls-/Prüfkette, nicht durch Python/Fixturekopie. Dedizierte, explizit aktivierte Debugphase in ausschließlich neuem Testverzeichnis; keine Ausnahme in Releasebuilds oder normalen Smokes. Zweiter nativer Prozess prüft unveränderte, nicht aktivierte JAR plus sechs Offline-Gates. Keine Ausführung des Mods und keine Zusage der Kompatibilität. HTTP-/CDN-/Hashnachweis inzwischen auf Windows/Linux/macOS erfolgreich: native Matrix `48369521972` / `aa9eda5` vollständig grün, einschließlich wirklichem CDN-Transfer und deaktiviertem Offline-Neustart; siehe `VALIDATION.md`. Zusätzliche Proxy-/physische UI- und Modkompatibilitätsabnahme bleiben getrennt offen. URLpolitik erlaubt jetzt einfach kodierte sichere Dateinamenszeichen (insbesondere `%2B`), ohne kodierte Pfadtrenner zu erlauben.

## Ergänzung: produktive Modrinth-Suche und feste Versionsauswahl

Die aktive Nova-Oberfläche übernimmt das nützliche Such-/Versionskonzept aus LiquidLaunchers `liquidbounce/src/modrinth.rs`, ohne dessen Konten-, Hash-Lookup- oder Servicekopplung. Native Befehle `nova_modrinth_search`, `nova_modrinth_versions`, `nova_modrinth_prepare`: ausdrückliche Metadatenzustimmung, feste HTTPS-API ohne Redirects, maximal 2 MiB Antwort/45 Sekunden, Filter auf stabile clientfähige Fabric-26.2-Modversionen. Suchtexte/IDs werden übertragen; keine lokalen Dateihashes/Konten. Keine Hintergrundsuche oder Remote-Bilder.

Version muss ausdrücklich ausgewählt werden. Lizenz und deklarierte Abhängigkeiten/Konflikte werden gezeigt; erforderliche/inkompatible Einträge brauchen Kenntnisnahme, werden aber **nicht automatisch aufgelöst**. SHA-256-Metadatenpin bindet Auswahl und erneute Versionsabfrage. Danach entsteht nur ein lokales begrenztes Ein-Mod-`.mrpack`-Archiv, ohne Überschreiben existierender veränderter Entwürfe. Die vorhandene Offline-Vorschau → separate CDN-Downloadzustimmung → separate Aktivierung bleibt unverändert. Entwürfe maximal 64; keine automatische JAR-Installation/Aktivierung, kein Update-/Empfehlungssystem oder vollständiger Packinstaller. Alle drei neuen Befehle werden in den nativen Offline-Neustartprüfungen geprüft (jetzt neun Gates).

### Live-Abnahme der Such-/Versionskette

Quellstand `cd7fb40`, [48406969381](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48406969381): alle drei nativen OS-/Paketjobs erfolgreich. Die echte produktive API-Suche findet den vorab unabhängig gepinnten Sodium-Eintrag; Version/Lizenz, Zustimmungssperren, veränderter Metadatenpin und wiederholter Entwurf werden geprüft. ZIP-Inhalt/Fingerprint werden unabhängig nachgelesen und nach Offline-Neustart bytegenau verglichen. Kein JAR vor ausdrücklichem getrennten Download, keine Aktivierung oder Modausführung. Dies schließt den bisherigen separaten Live-Suchnachweis, nicht jedoch physische UI-, allgemeine Modkompatibilitäts-, vollständige Pack-/Override-/Resolver-/Updateabnahme ab.

### GitHub-Katalogrobustheit und getrennte CI-Autorisierung

Nova-Katalogtransport ergänzt sichere Rate-Headerdiagnose, begrenzte selektive Wiederholungen und revalidierenden ETag-Prozesscache (kein alter Stand bei Fehler). Assets bleiben in derselben öffentlichen, hashgeprüften Installerkette. Ausschließlich der Debug-CI-Erstinstallationstest benutzt ein kurzlebiges nur lesendes Jobtoken über stdin an die feste API-Adresse, ohne Weitergabe an Dateisystem/UI/Spielumgebung oder Releaseasset-Client. Kein Nova-Backend und keine Tokenkonfiguration im ausgelieferten Launcher. `1f51348`: native Drei-OS-Matrix `48417161449` erfolgreich, separate Spielmatrix `48417161444` acht Erfolge/weiterhin MacIntel-Grafikfehler. Öffentlicher Windows-/Linux-Welt-/Offlineablauf bestanden; normale anonyme Produktions-API-Kontingente bleiben real.

### Explizite Modrinth-Abhängigkeitssammlungen

Nova ergänzt das übernommene Such-/Versionskonzept um manuell gewählte, maximal 16 Versionen umfassende Sitzungssammlungen. Kein automatischer Resolver/Netzwerkbaum: Abhängigkeitsprojekt oder exakte Versions-ID bewusst öffnen, Lizenz/Version prüfen, bewusst aufnehmen. Native Sammlungsvorbereitung fragt alle Pins innerhalb 120s erneut ab und prüft deklarierte Pflicht-/exakte Verweise, Konflikte und eingebettete Dubletten. Optionale Mods bleiben ungewählt; bei bewusster Mitwahl müssen exakte bekannte Vorgaben passen. Fabric API bleibt ausschließlich Nova-verwaltet (keine erfundene exakte Modrinth-Versionszuordnung). Kanonischer gemeinsamer `.mrpack`-Entwurf benutzt denselben exklusiven Writer/Preview/Download-/Aktivierungspfad; keine JARs vor getrennter Zustimmung.

`788fff4`: native Drei-OS-Matrix `48494917457` vollständig erfolgreich, inklusive fünf neuer Graphprüfungen und zehn Offline-Gates. Spielmatrix `48494917560` 8/9, nur bekannter MacIntel-Grafikfehler. Noch kein eigener Live-Mehrmod-Sammlungs-/physischer UI-/allgemeiner Versionsbereichs- oder Modkompatibilitätsnachweis; vollständige Pack-Overrides/Updates weiter offen.

### Live-Nachweis der Sammlung

Quellstand `6907ad7`, native Matrix [48730214227](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/48730214227) vollständig grün auf Windows/Linux/macOS. Dedizierte Debugphase mit eigenem Eigentumsmarker erlaubt ausschließlich API-Metadaten, nicht CDN-JAR-Downloads. Tatsächliche Iris-/Sodium-Sammlung gegen vorab unabhängig berechnete Versions-/Sammlungspins prüfen; genaue Versionsnavigation ohne Projekt-ID, negative Zustimmungs-/Pin-/Pflichtabhängigkeits-/Dublettenfälle, reihenfolgeunabhängiger Entwurf, native ZIP-Vorschau und unverändertes Offline-Archiv nachgewiesen. Kein JAR-/Modstart; Evidence nur JSON/Metadaten. Bisherige CDN-/Paketnachweise weiterhin bestanden. Separate Spielmatrix `48730214213` 8/9, MacIntel-Grafikfehler offen. Der zuvor offene Live-Sammlungs-/genaue-Navigationsnachweis ist damit geschlossen, nicht der vollständige Pack-/Override-/Update-/Versionsbereichs- oder physische UI-Abschluss.

### Bewusste Zusatzmod-Versionsprüfung statt LiquidBounce-Hashlookup

Der neue Quellstand ergänzt LiquidLaunchers nützliches Modrinth-Versionskonzept um lokale unveränderliche Downloadbelege und bewusste Update-Metadatenprüfung. Kein LiquidBounce-Dienst, Konto oder eigener Backendserver. Kein Upload lokaler Dateihashes: Größe/SHA-256/SHA-512 lokal prüfen, dann ursprüngliche Projekt-/Versions-/CDN-Identität mit der festen Modrinth-API bestätigen. Erst danach später veröffentlichte stabile Fabric-26.2-Kandidaten anzeigen. Kein automatischer Download, Versionswechsel, Löschen oder Aktivieren. Bestehende Dateien ohne Beleg bleiben unbekannt. Lokale Vertrags-/Buildprüfungen erfolgreich; native Drei-OS-Abnahme dieses Inkrements noch offen, siehe `VALIDATION.md`.
