# Prüfprotokoll – 2026-12-05

## Verifizierte explizite Progress-HUD-Restzeit-Snapshots

- Build-/Spieltest-Commit: **`58bec076a4160527b7af224ccbcffc9093346000`** auf `arena/6cb35b11-unknown-nova`.
- [CI-Lauf 47571864244: BESTANDEN](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47571864244), alle vier Jobs `source-checks`, `build`, `offline-smoke`, `production-offline-smoke` erfolgreich.
- **80 Python-Tests**, Referenz-/Inventarprüfung, Java-25-Build einschließlich neuer `ProgressSnapshotChecks` in `progressChecks`, bisherige Clock-/Layout-/Bewegungs-/Workspace-/Medienchecks und Produktionspaketprüfung bestanden. Lokal Python-/Inventar-/Diffprüfung; Java-/Spielausführung im CI.
- Zwei neue explizite Actions im bestehenden `progress-hud`: Save erfasst Dauer/Restzeit in `config/unknown-nova/progress-timers.json`, ohne laufende Timer zu pausieren. Restore validiert vor jeder Änderung die komplette Datei und stellt alle drei Timer **pausiert** wieder her; weder Enable noch Start wird ausgelöst. Kein automatisches Laden/Speichern bei Start, Shutdown, Profilwechsel oder Modul-Lifecycle, keine neue Netzwerkquelle oder Hintergrundaufgabe.
- Versioniertes Schema enthält nur drei Dauer-/Restzeitpaare. 8-KiB-UTF-8-Grenze, begrenzte Verschachtelung/Arraylänge, doppelte Schlüssel, unbekannte Version/Felder, numerische Typ-/Grenzfehler und Symlinkpfade werden abgelehnt, ohne vorhandene Dateien still zu ersetzen. Unveränderte Ausgangsbytes vor Restore sowie vor/nach Save-Staging geprüft; atomischer Rename ohne nichtatomaren Fallback, nur eigene Staging-Datei aufgeräumt. Verweigerte Saves/Restores ändern keine Timer.
- Dateichecks in Wegwerfverzeichnissen bestanden: frischer Store-Rundlauf, eigene Updates, fehlende Datei ohne Verzeichnisanlage, exakte pausierte Modellwiederherstellung, kaputte/fremde/zu große/ungültig codierte Daten, Duplicate Keys, Wertebereiche, Symlinkdatei/-vorfahren, externe Dateierstellung/-änderung/-löschung und unveränderte Dateien bei Verweigerung.
- Beide Linux-Spieljobs bestanden die erweiterten registrierten Actions: laufenden Timer auf Platte sichern, neue **unregistrierte** Modulinstanz ohne Autoload/Enable/Start erzeugen und exakt pausiert daraus wiederherstellen, Dauer/Restzeit im registrierten Modul wiederherstellen, extern veränderte Datei anschließend gegen gecachten Restore und erneutes Save schützen. Bisherige ImGui-Geometrie-, Timer-/Modul-/Start-/Browser-nicht-initialisiert-Szenarien erneut bestanden. Dies rekonstruiert Objekte im selben Prozess, startet Minecraft nicht erneut.
- Vorlauf `47571403688`: Java-/Dateiprüfungen und Produktions-Spieljob bestanden, Entwicklungsjob scheiterte **vor der Snapshotphase** an einer bestehenden Auto-Respawn-Testmessung. Die POST-Anzahl wird nun synchron beim Versand der jeweiligen Vanilla-Anfrage eingefroren statt auch während späterer Serverantwortwartezeit geprüft; Observer-Guards an Produktionseligibilität angeglichen. Die exakten Assertions bleiben **21** bzw. **1**, und zwei echte Server-Todes-/Respawnfolgen sowie keine Duplikate bleiben zwingend. Kein Auto-Respawn-Produktionscode geändert.
- Beide Jobs verwenden weiterhin den zwingenden `progress-hud-game-pass.txt` erst nach der erweiterten Phase; allgemeiner Marker danach. Produktions-JAR unverändert aus demselben Build, Ursprung/SHA-256 geprüft, separater Treiber, externe Spielverbindungen blockiert. Paketprüfung verlangt Snapshot-Storeklasse und verbietet beide Progress-Helfertest-Entrypoints im normalen Paket.
- Referenz nun **120 Module, 838 modulbezogene Controls**. Donut bleibt Teilport; explizite Checkpoints ersetzen nicht dessen automatische Konfigurations-Restzeitpersistenz oder Migration.

**Grenzen:** Kein tatsächlicher Anwendungs-/Prozessneustart oder vollständiger Profilwechseltest. Kein adversarialer Dateisystem-Lock, kein garantiertes Power-Loss-fsync und keine vollständige Windows-Junction-/Reparse-Point-Abwehr; zwischen letztem Vergleich und Rename verbleibt ein Rennen. Keine vollständigen Disk-full-/Berechtigungs-/Atomic-Move-/Plattformfehlerfälle im Spiel. Datei während des Betriebs nicht parallel editieren; nach erkanntem Konflikt prüfen/sichern und neu starten. Snapshot-Restore ersetzt bewusst die drei Dauerwerte der aktuell verwendeten Konfiguration; Zähler/Position bleiben unberührt. [Bedienung/Format und genaue Grenzen](PROGRESS-SNAPSHOTS.md).

Nachfolgende Dokumentationsänderungen verändern den oben getesteten Produktions-/Treiberstand nicht. Kein Release und kein Merge nach `main`.

## Verifiziertes Donut-Progress-HUD: lokaler Countdown-/Meilenstein-Teilport

- Build-/Spieltest-Commit: **`acf8712ce0221840d6976cf9a7426f5bddf645fe`** auf `arena/6cb35b11-unknown-nova`.
- [CI-Lauf 47570446608: BESTANDEN](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47570446608), alle vier Jobs `source-checks`, `build`, `offline-smoke`, `production-offline-smoke` erfolgreich.
- **76 Python-Tests**, generierte Referenz/Inventar, Java-25-Build mit neuen reinen `progressChecks`, bisherigen Bewegungs-/Workspace-/Medienchecks und Produktionspaketprüfung bestanden. Lokal Python-/Inventar-/Diffprüfungen; Java-/Spielausführung im CI.
- Neues einziges Modul `progress-hud` in Kategorie Donut an vorhandene Registry, ActionSetting-Editor, HUD-Provider und Mascotkatalog angebunden. Keine neue Taste, Mixin-Injektion, Config-Registry oder Netzwerkfunktion. Donuts Konzept von drei unabhängigen Countdowns und manuellen Meilenstein-/Basiszählern adaptiert; MIT-Hinweise und eingebettetes `LICENSE_donut` erhalten.
- Drei explizit gestartete monotone Echtzeittimer, Default je eine Stunde pausiert, Dauer 1…359999 Sekunden. Start/Resume, Pause, Reset, Daueredit-Reset; Disable erfasst/pausiert, Enable startet nicht. Player-/Worldwechsel/Disconnect pausieren bei POST-Beobachtung. Menü/Fokusverlust/Pause/HUD-Verbergen halten einen bewusst laufenden Echtzeittimer dagegen nicht an. Kein Hintergrundthread oder Scheduler. Position/Skalierung und manuelle Zähler laufen über bestehende Settings; verbleibende Zeit und Laufzustand werden nicht gespeichert.
- Reine Clock-/Layoutchecks bestanden: unabhängige Timer, wiederholtes Start, Pause/Resume/Reset/Edit, exakter Ablauf, Rundung auf angebrochene Sekunden, Begrenzung bis 99:59:59, rückwärts gesetzte Testclock und nanoTime-Wrap. Viewportmatrix für kleine/leere/nichtendliche Größen, Skalen und Normalpositionen; Panelinhalt zusätzlich geclippt.
- Beide Linux-Spieljobs bestanden Registry-/Provider-Mitgliedschaft und alle neun ActionSetting-Aufrufe, pausierte Defaults, Start bei deaktiviertem Modul, echten monotonen Zeitablauf eines Timers bei zwei pausierten, Reset, Disable-Capture, kein Auto-Resume und Edit-Reset. Nach dem bisherigen Auto-Respawn-Test öffnet der Treiber den Workspace erneut und ruft das HUD über einen temporär verketteten ImGui-Overlaycallback in einem tatsächlichen Frame auf; der Vertex-Index muss sich ändern. Bestehender Callback und Work-Supplier werden danach wiederhergestellt; keine Produktionstelemetrie.
- Neuer zwingender Marker `progress-hud-game-pass.txt` in beiden bisherigen Evidenzartefakten, allgemeiner Passmarker erst danach. Frühere Modul-/Start-/UI-/Browser-nicht-initialisiert-Pfade erneut bestanden. Produktions-JAR unverändert aus demselben Build, Ursprung/SHA-256 geprüft, separater Treiber, externe Spielverbindungen weiterhin blockiert.
- Referenz jetzt **120 Module, 836 modulbezogene Controls**. Paketprüfer zählt den neuen Stand, verlangt registrierte HUD-/Helperklassen und verbietet zusätzlich den neuen Helpertest-Entrypoint. Bestehende Sicherheits-/Lizenz-/Wörterbuchprüfungen unverändert erhalten. Donut-Einträge bleiben im Inventar ausdrücklich Teilport.
- Vorläufe fanden einen falschen Schriftgrößentyp im Renderer, die noch auf 119 fixierte Paketanzahl und einen in imgui-java 1.90.0 nicht vorhandenen Testgetter. Korrigiert: Integer-Schriftgröße/Clipping, explizite Paketprüfung für Modul 120 und der im gepinnten Upstream vorhandene `getVtxCurrentIdx` statt einer angenommenen Puffergrößen-API. Die Geometrieassertion wurde nicht entfernt.

**Grenzen:** Der gezielte ImGui-Aufruf belegt Zeichenbefehle, **keine** Screenshot-/Lesbarkeits-/Donut-Paritätsabnahme oder vollständige Prüfung der normalen Provider-Zeichenreihenfolge. Aktionen werden direkt, nicht durch echte Maus-/Tastaturbedienung ausgeführt. Disconnect/Worldwechsel/Respawn während laufender Timer, Langzeitdrift und alle Fonts/Geräte/Plattformen nicht vollständig im Spiel geprüft. Donut-Shader, Hexagone/Blockicons, Drag-Editor, Restzeit-Persistenz/-Migration fehlen; Basis-/Stufenzähler sind rein manuell, keine Discovery-Automatik. [Bedienung und Grenzen](PROGRESS-HUD.md).

Nachfolgende Dokumentationsänderungen verändern den oben getesteten Produktions-/Treiberstand nicht. Kein Release und kein Merge nach `main`.

## Verifizierter Auto-Respawn-Delay mit echten Todes-/Respawn-Lebenszyklen

- Build-/Spieltest-Commit: **`ec685b50d7f8ab33f9318dfeb7d13b8973609f75`** auf `arena/6cb35b11-unknown-nova`.
- [CI-Lauf 47568505647: BESTANDEN](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47568505647), alle vier Jobs `source-checks`, `build`, `offline-smoke`, `production-offline-smoke` erfolgreich.
- **72 Python-Tests**, generierte Referenz/Inventar, Java-25-Build, neue reine `RespawnCycleChecks` in `movementChecks` sowie übrige Bewegungs-/Workspace-/Medienchecks und Produktionspaketprüfung bestanden. Lokal Python-/Inventar-/Diffchecks; Java-/Spielausführung im CI.
- LiquidBounces optionalen Delay in das vorhandene Auto Respawn integriert: stabile Modul-ID, `delay` 0…20 Client-POST-Ticks, Default 0 weiterhin sofort bei zulässigem Todesbildschirm. Vorherige normale Modulaktivierungs-Persistenz erhalten. Kein zweites Modul/Coroutine-System, kein neuer Dienst. Meteors Todeswegpunkt bleibt offen.
- Identitätsgebundene Wartezeit für Spieler/Welt/Todesbildschirm. Menüwechsel, Guard oder Einstellungsänderung beginnen die Wartezeit neu; Deaktivieren löscht sie. Nur bei tatsächlich totem Spieler, passender Welt/Verbindung, DeathScreen und zulässigem Fokus/Pause-/Overlay-/Spectatorzustand. Eine gesunde Person mit synthetischem DeathScreen löst keinen Respawn aus. Kein asynchron wartender Job und kein Schließen eines inzwischen ersetzten Bildschirms.
- Reine Checks prüfen alle 0…20 Grenzen, exakt ausgelassene POST-Beobachtungen, Lebens-/Screen-/World-Identitäten, Screenabbruch, Guard/Reset/Edit, lebend→tot sowie Null-/Extremwerte und Wiederholsperre. Innerhalb kontinuierlicher Aktivierung nur eine Anfrage je beobachtetem totem Leben; explizites Disable/Reenable kann bewusst neu scharfstellen.
- Beide Linux-Spieljobs bestanden **zwei echte `/kill`-/Todesbildschirm-/Serverrespawn-Zyklen** in der Wegwerf-Einzelspielerwelt. Keine künstlichen Gesundheitsflags während dieser Todesfolgen. Passiv gezählte Vanilla-`PERFORM_RESPAWN`-Pakete: beim ersten Tod Abbruch durch Screenwechsel und Disable/Reenable, dann volle 20 zusätzliche zulässige POST-Ticks (Anfrage auf Beobachtung 21); beim zweiten Tod Delay 0 auf Beobachtung 1. Jeweils tatsächlich ersetzter lebender `LocalPlayer`, anschließend zehn weitere lebende Ticks ohne Zusatzanfrage.
- Vor dem zweiten Kill wartet der Treiber mindestens **100 tatsächliche Server-Ticks**, damit die Vanilla-Respawn-Schutzphase unangetastet bleibt. Jeder Kill muss auch serverseitig einen toten Spieler hinterlassen. Der erste Spielvorlauf scheiterte am zu frühen zweiten Kill (keine zweite Todesfolge); der Test wurde nicht zu einem bloßen Anfragenzähler gelockert. Der frühere Test-Kompiliervorlauf erforderte außerdem den neuen Minecraft-26.2-DeathScreen-Konstruktor mit `LocalPlayer`.
- Neuer zwingender Marker `auto-respawn-game-pass.txt` in beiden Evidenzartefakten. Allgemeiner Passmarker erst nach dieser Phase; Air Jump, Anti AFK, Fast Climb, Anti Void und Start-/UI-/Browser-nicht-initialisiert-Pfade erneut bestanden. Produktions-JAR unverändert aus demselben Build, Ursprung/SHA-256 geprüft, Testtreiber separat, externe Spielverbindungen blockiert.
- Quellreferenz nun **119 Module, 819 modulbezogene Controls**. Meteor und LiquidBounce bleiben im Inventar ausdrücklich Teilports mit abweichender POST-/Guardsemantik, keine pauschale Upstream-Freigabe.

**Grenzen:** `/kill` in Creative ist kein natürlicher Combat-/Survival-Tod. Keine vollständige Inventar-/Drop-/Hardcore-/Multiplayer-/Anticheat-Abnahme. Focus/Overlay/Pause/Disconnect/Worldwechsel und fremde Paket-/Screenmanipulationen sind nicht als reale Auto-Respawn-Lebenszyklusfälle geprüft; die reinen Identitätschecks ersetzen dies nicht. Keine echten Geräte, Konten oder weiteren Plattformen. Wird eine Vanilla-Anfrage von anderen Mods blockiert/abgelehnt, erfolgt kein automatischer Wiederholungssturm. [Bedienung, genaue Ticksemantik und Grenzen](AUTO-RESPAWN.md).

Nachfolgende Dokumentationsänderungen verändern den oben getesteten Produktions-/Treiberstand nicht. Kein Release und kein Merge nach `main`.

## Verifizierter Anti-Void-Sprungmodus mit natürlichem Grenzübertritt

- Build-/Spieltest-Commit: **`94aa3572bb909e1f2a06d39e78e3f31412eb60aa`** auf `arena/6cb35b11-unknown-nova`.
- [CI-Lauf 47566786094: BESTANDEN](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47566786094), alle vier Jobs `source-checks`, `build`, `offline-smoke`, `production-offline-smoke` erfolgreich.
- **68 Python-Tests**, Referenz-/Inventarprüfung, Java-25-Build, erweiterte `AntiVoidRangeChecks`/übrige Bewegungs-, Workspace-/Medienchecks und Produktionspaketprüfung bestanden. Lokal Python-/Inventar-/Diffprüfung; Java-/Spielausführung im CI.
- Bestehender Jump-Modus jetzt nur bei endlichem, negativem Y-Tempo und ohne Bodenkontakt im bisherigen inklusiven Fenster Minimum-Y bis Minimum-Y−15. Kein wiederholter Impuls während Aufstieg/Stillstand. Zusätzliche Guards für Overlay/Pause/Fokus, Weltzuordnung, Fly/Tod/Spectator/Flug/Gleiten. Kein neues Setting, keine persistierte Aktivierung, keine Fly-Übernahme, Teleport-/Fall-Distance-Manipulation oder neuen Dienste im Produktionsmodul.
- Reine Grenzwertchecks einschließlich negativer/positiver/extremer Dimensionsminima, beider Höhenränder, Stillstand/signierter Null/Aufstieg und NaN/Unendlichkeit bestanden.
- Beide Spieljobs bestanden eine kontrollierte Public-Event-Matrix: Höhenränder, außerhalb des Fensters, Aufstieg/Stillstand/Boden, Menü, simulierter vorhandener GLFW-Fokuscallback, synthetischer Todes-/Flugzustand, tatsächliches Fly-Modul, synthetischer Freecam-Aktivzeiger, Deaktivieren/Reaktivieren. Die kontrollierte Matrix setzt Position/Geschwindigkeit/Gesundheit ausdrücklich synthetisch, testet aber das registrierte Modul.
- Anschließend auf dem integrierten Vanilla-Server einen Schacht freigeräumt und sieben Blöcke über der unteren Weltgrenze teleportiert. Nach Client-Empfang beobachten ausschließlich passive PRE-Listener den natürlichen Fall über der Grenze und den echten Anti-Void-Sprungimpuls beim Grenzübertritt. Kein manuelles Tick-Dispatch, Positions-/Boden-/Geschwindigkeitsschreiben oder Jump-Aufruf während dieses Fallabschnitts durch den Treiber. Der Aufwärtsimpuls muss den anschließenden Vanilla-Physikschritt überstehen. Danach Listener entfernt und serverseitig zurückteleportiert.
- Beide Jobs verlangen `anti-void-game-pass.txt` zusätzlich zu den bisherigen drei Modulmarkern; allgemeiner Passmarker erst nach dieser Phase. In beiden bisherigen Evidenzartefakten enthalten. Produktions-JAR erneut unverändert aus demselben Build mit Ursprungs-/SHA-256-Prüfung und separatem Testtreiber, Spieltests ohne externe Netzwerkverbindung. Air Jump/Anti AFK/Fast Climb und Start-/UI-/Browser-nicht-initialisiert-Prüfungen erneut bestanden.
- Weiterhin **119 Module, 818 modulbezogene Controls**. Anti Void bleibt Teilport: **Flight fehlt**, keine Übernahme konkurrierender Fly-Aktivierungen.

**Grenzen:** Natürlicher Fall in Creative prüft einen lokalen Clientimpuls, nicht Survival-Schaden/Rettung oder unabhängige Serverakzeptanz. Kein echtes Sterben/Respawn, keine echte Freecam-/Reit-/Spectator-/Elytra-Bedienung, keine vollständigen Welt-/Disconnect-/Effekt-/Modulkonfliktszenarien. Fokus ist simuliert, Overlay/Pause nur Quellguard, andere Plattformen offen. `jumpFromGround()` behält Vanilla-Sprint-/Effektsemantik; die X/Z-Assertions gelten mit Sprint aus. Kein Zurücksetzen der Fallhöhe oder garantierter Weg auf sicheren Boden. [Verhalten und genaue Grenzen](ANTI-VOID.md).

Nachfolgende Dokumentationsänderungen verändern den oben getesteten Produktions-/Treiberstand nicht. Kein Release und kein Merge nach `main`.

## Verifizierter Fast-Climb-Timer und gemeinsame Timerzuständigkeit

- Build-/Spieltest-Commit: **`afa85f2529b09a53988c7d2a9963561df963cfdf`** auf `arena/6cb35b11-unknown-nova`.
- [CI-Lauf 47552739750: BESTANDEN](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47552739750), alle vier Jobs `source-checks`, `build`, `offline-smoke`, `production-offline-smoke` erfolgreich.
- **64 Python-Tests**, Referenz-/Inventarprüfung, Java-25-Build, `movementChecks` einschließlich neuer `MovementTimerPolicyChecks`, Workspace-/Medienchecks und Produktionspaketprüfung bestanden. Lokal Python-/Inventar-/Diffprüfungen; Java-/Spielausführung im CI.
- Fast Climb um optionalen Timer-Modus ergänzt: Default weiter Velocity, bisherige ID/Speed 0.2872 unverändert. `timer-mode` aus, `timer` 1.436 im Bereich 1…5. Keine zusätzliche Mixin-Injektion: bestehender Timer-Hook fragt aktuelle Zuständigkeit ab. Fast Climb hat bei zulässigem Klettern Vorrang, sonst Speed; Faktoren werden nie multipliziert. Speed gibt seinen bisherigen Timer beim Klettern und weiteren Stopbedingungen frei. Kein gespeicherter Climb-Override, der nach Ausschalten/Moduswechsel bestehen bleiben könnte.
- Gemeinsame Timer-Guards für Menü/Overlay, Pause/Fokus, Spieler/Welt und besondere Bewegungszustände. Fast Climb nutzt die Sicherheitsguards auch im bisherigen Velocity-Modus. Kein eigener Serverdienst, keine neue Netzwerkquelle oder eigenen Bewegungspakete.
- Beide Linux-Spieljobs bestanden eine auf dem integrierten Server gebaute Leiter mit Client-Empfang/Teleport, kontrollierte Default-/Sichtbarkeits-/Velocity-/Timer-Prüfungen, Speed-Freigabe auf der Leiter, Sneak-/Intent-/Spider-/Fly-/Menü-/simulierte Fokusbedingungen, Moduswechsel/Deaktivieren/Reaktivieren sowie Speed-Rückkehr nach Verlassen der Leiter. Die tatsächliche injizierte Vanilla-Timerklasse wurde zusätzlich als neue isolierte Instanz mit 50 ms vorgerückt und auf den erwarteten Faktor geprüft, ohne den Engine-Timer umzuschreiben.
- Neuer zwingender Marker `fast-climb-game-pass.txt` in beiden bestehenden Evidenzartefakten. Allgemeiner Passmarker erst nach Fast Climb, Anti AFK und Air Jump; frühere Start-/UI-/Browser-nicht-initialisiert-Prüfungen erneut grün. Produktions-JAR unverändert aus demselben Build, Ursprung/SHA-256 geprüft, separater Treiber, externe Verbindungen im Spieltest blockiert.
- Quellreferenz jetzt **119 Module, 818 modulbezogene Controls**. Fast Climb bleibt im Inventar als Teilport gekennzeichnet; Speed ist nur hinsichtlich des dokumentierten Timerpfads geprüft.

**Grenzen:** Kontrollierte Spieler-/Keyflags und synthetischer GLFW-Fokuscallback, kein physisches Gerät oder natürliches Langzeitklettern. Leiteraufbau/-teleport und Ortswechsel laufen über den integrierten Server, die Matrix prüft überwiegend lokale Zustände. Vines/Powder Snow/Ausrüstung, sämtliche Welt-/Respawn-/Disconnect-Übergänge, alle Speed-Modi und weitere Konflikte sind nicht vollständig geprüft. Der Client-Timer beschleunigt nicht den Vanilla-Server. Keine Multiplayer-/Anti-Cheat-/Gesamtfreigabe. [Bedienung, Priorität und genaue Grenzen](FAST-CLIMB.md).

Nachfolgende Dokumentationsänderungen verändern den oben getesteten Produktions-/Treiberstand nicht. Kein Release und kein Merge nach `main`.

## Verifizierter Anti-AFK-Client-Spin (vor Fast-Climb-Erweiterung)

- Build-/Spieltest-Commit: **`7922d167808beaf53fe0ea19aecd5f6c77c2b4de`** auf `arena/6cb35b11-unknown-nova`.
- [CI-Lauf 47550349142: BESTANDEN](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47550349142), alle vier Jobs `source-checks`, `build`, `offline-smoke`, `production-offline-smoke` erfolgreich.
- **60 Python-Tests**, Referenz-/Inventarprüfung, Java-25-Produktionsbuild, `movementChecks` einschließlich neuem `AntiAfkCycleChecks`, Workspace-/Medienchecks und Paketprüfung bestanden. Lokal ebenfalls 60 Python-Tests, Inventarprüfung und `git diff --check`; Java-/Spieltests im CI, nicht lokal.
- Meteor-Client-Spin in das vorhandene `anti-afk` adaptiert: **Default aus**, sichtbare Yaw-Rotation vom jeweils aktuellen Winkel, einstellbar −30…+30 Grad pro zulässigem PRE-Tick, Default 7, kein Pitch-/Server-Rotationsspoofing. Jump/Swing und ihre IDs/Defaults bleiben; neue gemeinsame Stop-/Resetbedingungen und Intervalländerungs-Reset ergänzt. Modul weiterhin nicht automatisch aktiviert. [Bedienung und Unterschiede zum Upstream](ANTI-AFK.md).
- Reine Timerchecks bestanden: exakte 100-/6000-Tick-Grenzen, wiederholte Zyklen, Guard-/Reenable-Reset, Intervalländerung und Begrenzung negativer/überlaufender Dauern. Keine Minecraft-Abhängigkeit im Timerhelper.
- Beide Linux-Spieljobs bestanden zusätzlich eine kontrollierte Anti-AFK-Matrix am registrierten Modul: Default/Sichtbarkeit, positive/negative/Null-Drehung, geänderter Ausgangs-Yaw, Menü, simulierter bestehender GLFW-Fokuscallback, Angriff/Benutzung, Flug/Fly, volle Jump-Intervalle nach Guard/Änderung/Reaktivierung und deaktivierte Listener. Anschließend wurde die Rotation über **einen echten registrierten PRE-Spiel­tick** mit unverändertem Pitch geprüft. Auch die bisherigen Air-Jump- und Start-/UI-Pfade sind erneut bestanden.
- Beide Jobs verlangen zusätzlich `anti-afk-game-pass.txt`; er liegt in den bisherigen Entwicklungs-/Produktions-Evidenzartefakten. Der allgemeine Passmarker entsteht erst nach Anti-AFK- und Air-Jump-Checks. Produktions-JAR aus demselben Build unverändert übernommen, Mod-Ursprung und SHA-256 erneut geprüft, Treiber separat, kein Entwicklungsmodus; externe Verbindungen im Spieltest weiterhin blockiert.
- Quellreferenz neu erzeugt: **119 Module, 816 modulbezogene Controls**. Das Inventar hält Anti AFK weiterhin als Teilport fest und verweist bei den begrenzt geprüften Nova-Modulen auf dieses Protokoll, statt pauschal zu behaupten, es habe noch gar keine Spieltests gegeben.
- Der erste neue CI-Lauf scheiterte vor dem Spielstart am entfernten Minecraft-Fokussetter im Testtreiber. Der korrigierte Treiber ruft den bereits registrierten GLFW-Callback auf und stellt die Registrierung im `finally` wieder her; die Fokusguard im Produktionsmodul wurde nicht gelockert.

**Grenzen:** Die Matrix nutzt synthetische Boden-/Geschwindigkeits-/Keyzustände und manuell ausgelöste Tick-Events; sie wartet die Intervalle nicht in Echtzeit ab. Der Fokuscallback wird simuliert, kein Betriebssystemfenster tatsächlich unfokussiert. Ein realer PRE-Tick ist keine Langzeitprüfung. Echte Geräte-/Fokusereignisse, weitere komplette Lebenszyklen, automatisierte Combat-/Builder-Konflikte, Swing-Netzwerkmitschnitt und Windows/macOS bleiben offen. Es sind **keine** Chatnachrichten, Sneak-/Strafe-/Hotbaraktionen, Server-Spin oder neuen Webdienste portiert. Keine allgemeine AFK-Bypass-Zusage; normale Vanilla-Blick-/Bewegungsdaten können weiterhin an einen gewählten Minecraft-Server gehen.

Nachfolgende Dokumentation und zusätzliche Quellvertragsassertionen ändern den oben gebauten Produktions-/Spieltestcode nicht. Kein Release und kein Merge nach `main` vorgenommen.

## Verifizierte Air-Jump-Szenarien im Spiel (vor Anti-AFK-Erweiterung)

- Build-/Spieltest-Commit: **`e49e5e86bfa53f3dcb5e91782d3a70ccb42ab8f9`** auf `arena/6cb35b11-unknown-nova`.
- [CI-Lauf 47548316493: BESTANDEN](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47548316493), alle vier Jobs `source-checks`, `build`, `offline-smoke`, `production-offline-smoke` erfolgreich.
- **55 Python-Tests**, Modulreferenz-/Inventarprüfung, Java-25-Build, isolierte Bewegungs-/Workspace-/Medienchecks und Produktionspaketprüfung bestanden. Lokal ebenfalls 55 Tests, Inventarprüfung und `git diff --check`; Java-/Grafiktests im CI, nicht lokal.
- Die beiden Linux-Spieljobs verlangen nun nach dem bisherigen Titel-/Welt-/Workspace-/Player-Pfad zusätzlich die Live-Air-Jump-Prüfungen. Weltfixture jetzt flach; Flug aus, Clientphysik aktiv, virtuelle Anzeige, externe Netzwerkverbindungen weiterhin nicht verfügbar. Der Produktionsjob verwendet erneut die unveränderte JAR aus dem Build-Job mit separatem Testtreiber, ohne Entwicklungsmodus und mit Ursprungs-/SHA-256-Prüfung.
- **Kontrollierte Ereignismatrix am echten `LocalPlayer`:** Einschalten in der Luft ohne Budget, erster erlaubter Jump, Repeat/Release, gemeinsames Budget für Tastatur/Maus in beiden Reihenfolgen, Menü-Guard, Vanilla-Flugflag, tatsächlich aktiviertes Fly-Modul, Budgeterhalt durch Guards, Reset bei Deaktivieren/Reaktivieren, Free-Wiederholung, Free → Double ohne geschenktes Budget, Height Hold in Double deaktiviert und keine Sprünge bei ausgeschaltetem Modul.
- **Natürliche Clientphysik über Spielticks:** stabiler Bodenkontakt, initialer Vanilla-Bodenimpuls, erlaubter Extrasprung beim Fallen, messbare Bewegung im nächsten Tick, keine weiteren Impulse durch Repeat/erneuten Press/Mauswechsel, natürliche Landung am Startpunkt und erneut erlaubter Maus-Extrasprung nach zwei Bodenticks. In dieser Phase keine gefälschten Bodenflags oder manuell zusätzlichen Physikticks.
- `air-jump-game-pass.txt` wird nur nach allen Checks geschrieben und von **beiden Jobs zwingend verlangt**. Der bisherige `offline-smoke-pass.txt` wird ebenfalls erst danach geschrieben. Beide bestehenden Evidenz-Artefakte enthalten zusätzlich den Bewegungsmarker samt Modus-/Produktions-JAR-Provenienz. Der Paketprüfer verbietet den ganzen Offline-Testtreiber-Paketpfad im normalen Nova-Artefakt.
- Es wurde kein Produktionsmodul verändert; dieser Schritt erweitert Testtreiber, Paket-/CI-Verträge und Dokumentation. Ergebnisse früherer Spielstarts bleiben unten als Historie erhalten.

**Wichtige Grenze:** Die Eingaben werden über den öffentlichen Nova-Eventbus simuliert; die erste Bodenbewegung wird direkt über Vanillas `jumpFromGround()` ausgelöst. Die kontrollierte Matrix setzt Bodenflag/Geschwindigkeit ausdrücklich synthetisch. Nur der anschließende Physikbogen wartet auf tatsächliche Spielticks und Kollision/Landung. Das ist weder ein Test echter Geräte-/GLFW-Callbacks noch eine unabhängige serverseitige Bewegungsprüfung. `pauseOnLostFocus` ist im Wegwerf-Harness abgeschaltet; Fokusverlust bleibt ungeprüft. Death/Respawn, Welt-/Dimensionswechsel, Freecam/Elytra/Reiten/Spectator, vollständige Modulkonflikte, Survival/Combat und weitere Plattformen bleiben offen. [Szenarien, Cleanup und Grenzen](MOVEMENT.md).

Dokumentationsänderungen nach diesem Commit ändern dessen getesteten Code nicht. Kein Release und kein Merge nach `main` vorgenommen.

## Verifizierter Produktions-JAR-Start (vor Live-Bewegungsszenarien)

- Build-/Smoke-Commit: **`20ab6c9469721a7bb7893b2cb4e88fcdf7695c25`** auf `arena/6cb35b11-unknown-nova`.
- [CI-Lauf 47543374125: BESTANDEN](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47543374125), alle vier Jobs erfolgreich: `source-checks`, `build`, `offline-smoke`, **`production-offline-smoke`**.
- **50 Python-Tests**, Modulreferenz-/Inventarprüfung, Java-25-Build, Bewegungs-/Workspace-/Medienchecks und Produktionspaketprüfung bestanden. Lokal ebenfalls 50 Tests, Inventarprüfung und `git diff --check` bestanden. Die Java-/Spielausführung erfolgte im CI, nicht lokal.
- Der neue Job lud das Build-Artefakt aus **demselben Workflow-Lauf** herunter und prüfte die enthaltenen JARs gegen den dortigen SHA-256-Bericht. Nova wurde im Testjob nicht neu gebaut oder um einen Test-Entrypoint ergänzt.
- Looms `ClientProductionRunTask` startete das unveränderte Nova-Produktionspaket mit Fabric/KnotClient, gepinnter Fabric API und separater Test-Mod. Der Testtreiber prüfte vor den Spielschritten: **kein Entwicklungsmodus**, Nova-Ursprung genau auf der erwarteten heruntergeladenen JAR, deren SHA-256 unverändert und Test-Mod separat.
- Nach Online-Vorbereitung: frische Produktions-Testinstanz, Linux/Xvfb/Software-Renderer, nur Loopback ohne Routen, Gradle/Spiel als normaler Runner. **Titelmenü, lokale Creative-Welt, Workspace und passives Player-Fenster erreicht**, ohne angefragte Browser-/MCEF-Initialisierung oder Nova-Browserruntime-Verzeichnis. Passmarker zwingend geprüft. Der bestehende Entwicklungs-Smoke-Test bestand im selben Lauf erneut.
- Neues Nachweisartefakt **`unknown-nova-production-offline-evidence`**: `production-prepare.log`, `production-offline-smoke.log`, `offline-smoke-pass.txt` mit Artefaktnamen/SHA-256/Modus sowie Instanz-`logs/latest.log`. Die bisherige Entwicklungs-Evidenz und das installierbare Entwicklungsartefakt bleiben separat. Verfügbarkeit gemäß GitHub-Aufbewahrungsdauer.
- Vorläufe scheiterten korrekt am doppelt eingetragenen Ressourcenordner bzw. daran, dass Gradle nach der Vorbereitung den eigentlichen Start als `UP-TO-DATE` übersprang. Ein fehlender Passmarker ließ den Job trotzdem fehlschlagen. Der Ressourcenpfad ist jetzt eindeutig und die Starttask explizit nie up-to-date; die Prüfanforderungen wurden nicht gelockert.

**Grenzen:** Nachweis eines produktionsnahen **JAR-/Fabric-Ladepfads**, kein Endnutzer-Launcher-/Installations- oder Kontentest. Fabric erhält die Mods über `fabric.addMods`, nicht über eine geprüfte Launcher-Installation im `mods/`-Ordner. Ein externer Treiber und eine synthetische, nicht authentifizierte Sitzung steuern die Welt. Kein Nachweis einer gültigen Microsoft-/Offline-Kontositzung, vollständiger Modul-/Bewegungs-/Combat-/Survival-Funktion, visueller Donut-Gleichheit oder Windows/macOS. Externe Verbindungsversuche werden blockiert, aber nicht vollständig aufgezeichnet. [Aufbau und Reproduktion im Workflow](OFFLINE.md#zusätzlicher-test-der-unveränderten-produktions-jar).

Dokumentationsänderungen nach diesem Commit ändern dessen getesteten Code nicht. Kein Release und kein Merge nach `main` vorgenommen.

## Verifizierter Medien-/Offline-Teilstand (vor Produktions-JAR-Test)

- Build-/Smoke-Commit: **`94ab43e74c2cb8ff879238bcceda96a1bda29ca3`** auf Branch `arena/6cb35b11-unknown-nova`.
- [CI-Lauf 47528197303: BESTANDEN](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47528197303); alle drei Jobs `source-checks`, `build`, `offline-smoke` erfolgreich.
- **45 Python-Tests**, Modulreferenz-/Inventarprüfung, Java-25-Produktionsbuild, `movementChecks`, `workspaceChecks`, neue **`mediaChecks`** und Paketprüfung bestanden. Die Paketprüfung untersucht auch Version/Entrypoint der wirklich eingebetteten MCEF-JAR und protokolliert ihren SHA-256.
- **Tatsächlicher Minecraft-Entwicklungsstart unter Linux ausgeführt:** online vorbereitete Spieldateien/Abhängigkeiten, danach frisches Instanzverzeichnis; Xvfb/Software-Rendering; Gradle mit `--offline` und Spiel in einem eigenen Netzwerk-Namensraum mit ausschließlich Loopback und ohne Routen. Spiel und Gradle liefen als unprivilegierter Runner, nicht als root.
- Der Harness erreichte Titelmenü, gefüllte Modulregistry, eine neue lokale Creative-Welt, geöffneten Workspace sowie passiv geöffnetes und geschlossenes Player-Fenster. Er prüfte fortlaufend: keine Nova-Browseranfrage, keine MCEF-API-Initialisierung und kein Nova-Browserruntime-Verzeichnis. Der abschließende Marker wurde geschrieben und vom Workflow zwingend geprüft.
- Nachweisdateien im CI-Artefakt **`unknown-nova-offline-smoke-evidence`**: `offline-smoke.log`, `offline-smoke-pass.txt`, Instanz-`logs/latest.log`. Entwicklungs-JAR/Paketbericht separat als `unknown-nova-development-client`. Aufbewahrung gemäß GitHub-Artifact-Retention; keine realen Konten oder Benutzerspielstände verwendet.
- Lokal ebenfalls 45 Python-Tests, Inventarprüfung und `git diff --check` bestanden; Java/Grafik nur im genannten CI-Lauf geprüft. Dokumentationsänderungen nach diesem Commit ändern nicht dessen gebauten Code.

**Abgrenzung:** Dies ist ein vorbereiteter, unauthentifizierter **Entwicklungsstart**, kein Test einer installierten Produktions-JAR, einer gültigen Offline-Kontositzung oder des Launchers. Workspace/Player wurden geöffnet, aber nicht visuell gegen Donut abgenommen oder vollständig mit Maus/Tastatur bedient. Creative-Start ist kein Bewegungs-/Survival-/Combat-Test. Windows/macOS, expliziter Online-Browserstart/-Fehlerpfad und sämtliche übrigen manuellen Abnahmen bleiben offen. Ein Netzwerk-Namensraum blockiert externe Verbindungen, protokolliert jedoch nicht sämtliche Verbindungsversuche.

Die ersten Harness-Läufe schlugen korrekt fehl, zunächst bei der Namespace-Prüfung bzw. wegen nicht vorab geladener, erst beim JavaExec-Start aufgelöster Fabric-Entwicklungsbibliotheken. Die Vorbereitung löst deshalb jetzt `runtimeClasspath` explizit online auf; der eigentliche Spieltest bleibt netzisoliert. Ein sauberer Prozess-Exit ohne Passmarker wird ausdrücklich nicht als bestanden gewertet. [Details und Mediengrenzen](OFFLINE.md#browser-abgrenzung-und-automatischer-smoke-test-neuer-teilstand).

## Verifizierter UI-Teilstand

- Build-Commit: `67a1315dda2ee3dd94f9c866b24398d640ebf7f7` auf demselben Arbeitsbranch.
- [Erfolgreicher CI-Lauf 47524184860](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47524184860).
- `source-checks`: **BESTANDEN** – 40 Python-Tests sowie Modulreferenz-/Inventarprüfung.
- `build`: **BESTANDEN** – vollständiger Java-25-Build, bestehende `movementChecks`, neue `workspaceChecks`, Paketprüfung mit zusätzlichem Donut-Lizenztext und Upload des Entwicklungsartefakts.
- `workspaceChecks` prüft Metadatensuche, fixierte Auswahl, Layoutgrenzen für viele Auflösungen/Skalierungen und das lokale UI-Dateisystemverhalten. Es initialisiert weder Minecraft noch ImGui und benötigt keinen Server.
- Lokal ebenfalls 40 Python-Tests, Inventar-Aktualitätsprüfung und `git diff --check` bestanden.
- UI-Anleitung, konkrete Änderungen und offene manuelle Fälle: [UI.md](UI.md).

**Keine visuelle oder vollständige In-Game-Freigabe.** Der oben dokumentierte neue Entwicklungs-Smoke-Test ergänzt diesen älteren UI-Stand; die übrigen manuellen Laufzeit-/Plattformprüfungen bleiben offen. Dokumentationsänderungen nach diesem Build-Commit ändern nicht den oben identifizierten gebauten Quellstand.

## Geprüfter Grundlagenstand (vor dem UI-Teilport)

- Branch: `arena/6cb35b11-unknown-nova`
- Build-Commit: `72758e6f80826634e8057156130a392b233f7830`
- [GitHub Actions: erfolgreicher Lauf 47515979912](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47515979912)
- Workflow: `.github/workflows/build.yml`, Linux (`ubuntu-latest`), Temurin JDK 25, Gradle 9.5.1, Python 3.12.
- Nachfolgende Änderungen an diesem Protokoll und den Statushinweisen sind Dokumentation, nicht Teil des oben gebauten Commit-Hashes.

## Tatsächlich ausgeführt (Grundlagenstand)

| Prüfung | Ort | Ergebnis |
|---|---|---|
| 35 Python-Tests: Migration/Rollback, Dateischutz, Formate/Größenlimits, Link-Abweisung, Quellverträge, registrierte Module und Metadaten | Lokaler Sandbox-Lauf, zusätzlich CI-Job `source-checks` | BESTANDEN |
| Modulreferenz neu erzeugt und gegen eingecheckte Fassung verglichen | CI `source-checks` | BESTANDEN |
| Statisches Integrationsinventar auf Aktualität geprüft | Lokal und CI `source-checks` | BESTANDEN |
| `gradle --no-daemon :Spectre-26.2:build` mit JDK 25 | CI-Job `build` | BESTANDEN |
| `movementChecks`: Anti-Void-Grenzwerte und Air-Jump-Sprungbudget | Bestandteil von Gradles `check`/`build` | BESTANDEN |
| `verify-release.py`: Produktionsmetadaten, Entrypoint, vorhandene Lizenzen, keine Smoke-/Demo-Klassen, Modulreferenz, eingefrorenes Profilwörterbuch | CI-Schritt `Verify production packaging` | BESTANDEN |
| JARs und Paketprüfbericht als `unknown-nova-development-client` hochgeladen | CI-Schritt `actions/upload-artifact` | BESTANDEN |
| `git diff --check` vor dem Build-Commit | Lokal | BESTANDEN |

Das Entwicklungsartefakt kann im oben verlinkten Workflow-Lauf abgerufen werden, solange GitHub es aufbewahrt. Es ist **kein fertiger Gesamtclient und keine Releasefreigabe**. Der Launcher wurde weder geändert noch als Nova gebaut. Keine Veröffentlichung oder Zusammenführung nach `main` vorgenommen.

## Nicht ausgeführt / keine Aussage möglich

- Installation durch einen Endnutzer-Launcher in einer frischen Fabric-Instanz; vollständige UI-Bedienung und gezielte Abnahme jedes Mixins. Entwicklungs- und produktionsnaher JAR-Start sind inzwischen oben belegt.
- Vollständige Bewegungs-, Inventar-, Combat-, Netzwerk- und Modulkonfliktabnahme in einer laufenden Welt. Die oben genannten begrenzten Air-Jump-Szenarien sind inzwischen ausgeführt, nicht die übrige Testmatrix.
- Start einer vom Launcher installierten Instanz mit gültiger lokaler Kontositzung und systematischer Verkehrsaufzeichnung; expliziter Browserdownload/-Fehlerpfad. Der oben belegte netzisolierte Entwicklungsstart deckt nur seinen genannten Umfang ab.
- Migration mit realen Benutzerkonten oder wichtigen Spielständen; Tests nutzten ausschließlich synthetische Dateien.
- Windows-/macOS-Ausführung; der Windows-Lock-Fehler ist durch einen Handle-Lebenszyklustest abgedeckt, nicht durch einen echten Windows-Testlauf.
- Launcher-Installation, Microsoft-Login, Updates und Offline-Abnahme einer Nova-Instanz.
- Vollständiger Sicherheits-, Drittanbieter- und Lizenz-Audit.

Ein erfolgreicher Build bestätigt insbesondere **nicht**, dass alle fremden Module integriert sind, der Donut-UI-Port fertig ist oder die Mod offline fehlerfrei funktioniert. Dafür gelten weiter [Plan.md](../../Plan.md) und die [Offline-Abnahme](OFFLINE.md).
