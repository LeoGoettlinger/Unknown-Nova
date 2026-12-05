# Ohne eigenen Server / Offline-Abnahme

## Verbindliche Bedeutung

- Unknown Nova soll als Fabric-**Client-Mod** in Minecraft **26.2 / Java 25** laufen, ohne eigenen Webservice, Lizenzserver, Mod-Server oder verpflichtenden Launcher-Backend-Dienst.
- Einzelspieler nutzt Minecraft-intern einen integrierten Server. Das ist kein zusätzlicher Server, den der Benutzer einrichten muss.
- Ein externer Minecraft-Server ist nur nötig, wenn der Benutzer Multiplayer spielen möchte. Die Mod muss dafür nicht auf dem Server installiert werden. Funktionen unterliegen weiterhin den Regeln und Möglichkeiten der Spielwelt; ein Client kann keine fehlenden Serverfunktionen ersetzen.
- „Ohne eigenen Server“ ist nicht gleich „erstmalige Installation ohne Internet“. Spieldateien, Fabric, Fabric API, Java und ihre Abhängigkeiten müssen bereits legal vorhanden sein. Offline-Nutzung ist kein Ersatz für einen gültigen Spielbesitz oder die offizielle Anmeldung.

## Geprüfte Quellstellen und noch offene Netznutzung

| Funktion | Zweck / Netzwerk | Default / Grenze |
|---|---|---|
| Client-Entrypoint | Fabric-Clientinitialisierung, Module, UI, lokale Konfiguration | Kein Nova-Backend-Endpunkt hinzugefügt; kein Server-Entrypoint. Keine Laufzeit-Netzwerkaufzeichnung durchgeführt. |
| Microsoft-/Session-Anmeldung | Microsoft Live, Xbox, Minecraft Services zur ausdrücklich gestarteten Anmeldung/Profilvalidierung | Online-Funktion. Übernommene lokale Tokenablage unverschlüsselt; wird nicht migriert. |
| Skin Change | Mojang-Profil-/Sessiondienste und zurückgelieferte Skin-URLs | Nur bei entsprechender Nutzung. Nicht für Offline-Abnahme aktivieren. |
| Media Player | YouTube/SoundCloud; JCEF/Chromium kann beim ersten Start seine Laufzeit herunterladen | Eigener `MediaRuntime.initialize()`-Pfad lazy. Das ebenfalls eingebettete MCEF-Mod und seine Initializer/Abhängigkeiten müssen separat auf Startdownloads geprüft werden. Vollständiger Offline-Start ist daher **noch nicht belegt**. |
| Desktop-Medien-HUD | Lokale System-Mediensitzung und optional Lyrics-Suche | `Lyrics Online` ist in Modul und Service jetzt standardmäßig aus. Bereits vorhandene Nova-Konfigurationen werden nicht heimlich umgeschrieben; Import aus Spectre setzt den Wert aus. |
| Online-Lyrics | Track-/Künstlerdaten an `lrclib.net` | Nur nach expliziter Aktivierung; optional. Ausschalten beendet laut Quellpfad Online-Nutzung, noch per Mitschnitt zu verifizieren. |
| Proxyprüfung | Verbindung durch den gewählten Proxy zu `1.1.1.1:443` | Benutzeraktion/Proxy-Funktion; nicht für Offline-Abnahme aktivieren. Proxy-Passwörter werden nicht migriert. |
| Module für einen bestimmten Spielserver | In-Game-Befehle/Interaktionen, z. B. serverbezogene Donut-Funktionen | Keine Funktionszusage im Einzelspieler; für UI-Erreichbarkeit von ihrer tatsächlichen Verfügbarkeit unterscheiden. |
| Addons | Installierter fremder Fabric-Code | Beliebiger Code; nicht von diesem Testumfang abgedeckt. |
| Vorhandener LiquidLauncher | LiquidBounce-API, Buildauswahl, Marketplace, Updates, Anmeldung | Noch **kein Nova-Launcher**. Nicht für Nova-Offline-Abnahme verwenden. |

Dies ist eine Übersicht eigener bekannter Pfade, **keine vollständige Firewall-Allowlist**. Bibliotheken, Minecraft, Redirects, eingebettete Webseiten und fremde Mods können weitere Verbindungen verwenden. Der historische `SECURITY-REPORT.md` gilt nur für die dort beschriebene Spectre-Version, nicht pauschal für Nova.

## Manuelle Abnahme – bisher nicht ausgeführt

Für jeden Durchlauf OS, CPU-Architektur, JDK-/Minecraft-/Loader-/API-Version, Git-Commit, JAR-SHA-256, Schritte und tatsächliches Ergebnis protokollieren. Keine Kontentokens, privaten Weltstände, Screenshots mit Geheimnissen oder vollständigen Konfigurationsordner veröffentlichen. Nur Wegwerf-Welten verwenden.

| Fall | Durchführung | Erwartung / Freigabekriterium | Stand |
|---|---|---|---|
| Frischer Start | Neue isolierte Instanz mit bereits installierten Zielabhängigkeiten; nur Nova und Fabric API | Titelmenü, Right Shift und Modulregistrierung ohne Nova-Dienst erreichbar; keine Mixin-/Classloading-Fehler | OFFEN |
| Kein eigener Backend-Server | Alle nicht offiziellen Dienste blockieren, Netzwerk beobachten; Browser/Lyrics/Skins nicht aktivieren | Keine Pflichtabfrage an Maintainer-/Nova-/LiquidBounce-Dienste | OFFEN |
| Vollständig offline | Nach Vorbereitung Netz trennen; frische Nova-Konfiguration, bestehende gültige lokale Spielsitzung | Start und lokale Welt funktionieren; fehlende Medienlaufzeit blockiert nicht das ganze Spiel | OFFEN |
| Erstlauf ohne Browsercache | Noch kein `config/unknown-nova/media/runtime`, Netzwerk blockiert, Player geschlossen halten | Keine Browserdownload-Pflicht beim normalen Start. Falls MCEF dies erzwingt: Integration ändern, keine Offline-Freigabe | OFFEN |
| Offline-Fehlerbehandlung | Player/Lyrics ausdrücklich offline öffnen/aktivieren | Verständlicher Fehler, kein Hängen/Crash; Schließen und normales Weiterspielen möglich | OFFEN |
| Einzelspieler | Neue flache Creative- und Survival-Welt öffnen, Module zunächst aus | Grundspiel und UI funktionieren, kein externer Server nötig | OFFEN |
| Double Jump | Modus wählen, Boden berühren, abspringen, einmal neu Jump drücken, danach erneut drücken | Genau ein Zusatzsprung pro Landung; gehaltene Taste/Keyrepeat gewährt keinen weiteren | OFFEN |
| Eingabegeräte | Jump auf Tastatur, dann Maus binden; GUI öffnen/schließen, Fokus verlieren | Kein doppelter Extrasprung über zwei Eingabepfade; keine Sprünge beim Bedienen eines Menüs | OFFEN |
| Moduswechsel | Free verwenden, in der Luft nach Double Jump wechseln | Kein durch Moduswechsel geschenkter Zusatzsprung; Maintain Level nur Free | OFFEN |
| Reset | In der Luft deaktivieren/aktivieren, sterben/respawnen, Welt/Dimension wechseln | Budget wird zurückgesetzt; kein übertragener Sprung ohne neuen Bodenkontakt | OFFEN |
| Konkurrierende Bewegung | Fly, Freecam, Elytra, Spectator, Reiten, Air Jump, Auto Jump, Anti Void und Fast Climb gezielt kombinieren | Kein unerwartetes Überschreiben von Bewegung/Eingaben; Guards prüfen; sonst Konflikt explizit lösen | OFFEN |
| Migration | Synthetische Legacy-Dateien, Dry-run/Apply, Neustart, Rollback ohne/mit Änderungen | Original unverändert, getrennte Pfade, keine fremden Dateien überschrieben; dokumentierte Verweigerungen | Python-Dateisystemtests vorhanden; Spieltest OFFEN |
| Spectre parallel | Beide Test-JARs installieren | Fabric weist auf inkompatible Kombination hin, statt beide Pakete/Mixins zu laden | OFFEN |
| Betriebssysteme | Unterstützte Windows-/Linux-/macOS-Architekturen einzeln starten | UI, Eingabe, natives ImGui/MCEF und Speicherpfade geprüft; keine pauschale Plattformzusage | OFFEN |

**Keine Veröffentlichung als fertiger Offline-Gesamtclient, solange diese Abnahme und die übrigen Planpunkte offen sind.**
