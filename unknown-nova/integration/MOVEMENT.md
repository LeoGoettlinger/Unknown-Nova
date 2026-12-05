# Air Jump – laufende Spiel-Szenariochecks

## Zweck und Einbindung

Die isolierten Java-`movementChecks` testen weiterhin `AirJumpBudget` und Anti-Void-Grenzen ohne Minecraft. Der zusätzliche Testtreiber `AirJumpGameChecks` läuft dagegen **in einer geladenen lokalen Minecraft-Welt**, mit dem registrierten `AirJumpModule`, echten `LocalPlayer`-/Settings-/Modulobjekten und Novas öffentlichem Eingabe-Eventbus. Keine Reflexion auf private Modulmethoden und keine direkte Manipulation des privaten Sprungbudgets.

Der Treiber liegt ausschließlich unter `src/offlineSmokeTest`, wird für den Produktions-JAR-Test in die **separate** Harness-Mod kompiliert und ist kein Teil der normalen Nova-Distribution. `verify-release.py` weist nun sämtliche Klassen unter `/client/offline/` im Produktionspaket zurück, nicht nur den bisherigen Entrypoint.

Beide vorhandenen netzisolierten CI-Spieljobs müssen zusätzlich `air-jump-game-pass.txt` vorfinden. Auch `offline-smoke-pass.txt` wird erst **nach** den Bewegungschecks geschrieben. Der Produktionslauf behält die Prüfung von Nicht-Entwicklungsmodus, erwarteter Nova-JAR und SHA-256 bei. Ergebnis und exakter geprüfter Commit: [VALIDATION.md](VALIDATION.md).

## Ebene 1: kontrollierte Zustände / öffentliche Ereignisse

Diese Szenarien laufen synchron am realen Spielerobjekt. Bodenflag und vertikale Geschwindigkeit werden dabei ausdrücklich als **synthetische Testzustände** gesetzt, um jeweils eine Bedingung zu isolieren. Das ist kein Nachweis einer natürlichen Landung oder eines echten Gerätetreibers.

| Szenario | Geprüfte Eigenschaft |
|---|---|
| Double Jump in der Luft einschalten | Kein geschenktes Budget ohne vorherigen Bodenkontakt |
| Ground-Beobachtung und erster Tastendruck | Ein erlaubter Extrasprung setzt eine positive Sprunggeschwindigkeit |
| Release und GLFW-Repeat | Kein Verbrauch und kein Extrasprung durch diese Ereignistypen |
| Tastatur, danach auf Maus umgebunden | Kein separates Budget pro Eingabepfad |
| Maus zuerst, danach Tastatur | Dieselbe Beschränkung in umgekehrter Reihenfolge |
| Offenes Workspace-Fenster | Kein Air Jump; nach Schließen bleibt das nicht verbrauchte Budget nutzbar |
| Vanilla-Flugflag | Kein Air Jump während Flug; Guard verbraucht das Budget nicht |
| Tatsächlich aktiviertes Fly-Modul | `FlyModule.active` gesetzt, Air Jump blockiert; nach Deaktivierung Budget noch nutzbar |
| Deaktivieren / in der Luft erneut aktivieren | Alter Bodenkontakt wird nicht übernommen |
| Free-Modus | Wiederholte Sprünge weiterhin erlaubt |
| Free-Sprung, danach Double Jump | Moduswechsel vergibt kein neues Budget |
| Alter `Maintain Level = true`-Wert in Double Jump | Kein Height-Hold-Sprung; normaler erlaubter Press bleibt möglich |
| Deaktiviertes Modul | Eingabeereignis verursacht keinen Sprung |

Ein blockierter Test setzt eine eindeutig negative Ausgangsgeschwindigkeit. Positive Gegenproben verhindern, dass ein fehlender Listener versehentlich als korrekt blockierender Guard durchgeht.

## Ebene 2: natürlicher Client-Physikbogen

Die Wegwerf-Welt ist jetzt **flach**, damit der gleiche Start-/Landepunkt ohne Bäume, Wasser oder Decken reproduzierbar ist. Für diese Phase wird Flug abgeschaltet; es bleibt eine Creative-Testwelt, keine Survival-Abnahme. `pauseOnLostFocus` wird im isolierten Harness deaktiviert, damit der virtuelle CI-Bildschirm den Physiktest nicht pausiert.

1. Auf zwei tatsächliche Bodenbeobachtungen über die laufenden Spielticks warten. Kein gefälschtes Bodenflag innerhalb dieser Phase.
2. Initialen Vanilla-Bodenimpuls über `LocalPlayer.jumpFromGround()` auslösen; die weitere Bewegung läuft durch die wirklichen Client-Physikticks.
3. Erst beim nachgewiesenen Fallen über dem Absprungpunkt ein simuliertes Press-Ereignis senden. Sofortige positive Vertikalgeschwindigkeit und fortgesetzte Aufwärtsbewegung im nächsten Tick verlangen.
4. Im Folgetick Repeat, erneuten Press und auf Maus umgebundenen Press senden. Die bereits abgeklungene Geschwindigkeit darf sich durch keinen davon erhöhen. So wird nicht nur zweimal im selben Frame dieselbe Maximalgeschwindigkeit verglichen.
5. Ohne weitere Sprungimpulse bis zur natürlichen Landung am ursprünglichen Höhenpunkt warten. Kein unerwarteter Luft-Boost erlaubt.
6. Nach zwei weiteren Bodenticks erneut abspringen und beim Fallen per simuliertem Maus-Press einen wieder erlaubten Extrasprung verlangen.

Maximal 180 Clientticks für die Szenariophase, zusätzlich zum äußeren Smoke-Timeout. Fehler oder fehlende Marker lassen den CI-Job fehlschlagen. Settings, Jump-Bindung/-Heldzustand, Air-Jump-Aktivierung sowie veränderte lokale Spielerzustände werden im Test-Cleanup wiederhergestellt; Fly ist als anfangs inaktiv vorausgesetzt und wird wieder deaktiviert. Dies ist keine serverseitige Welt-Rollback-Garantie. Ausschließlich Wegwerf-Instanzen verwenden.

## Was damit ausdrücklich nicht abgenommen ist

- GLFW-/Betriebssystem-Callback bis Eventbus, echte Tastatur-/Maustasten, Scan-Code-Bindungen, Keybind-Editor und Fokusverlust;
- vollständige Bildschirmbedienung: der Menü-Guard nutzt ein gesetztes echtes Screen-Objekt, keine automatisierten Maus-/Tastaturklicks auf dessen Widgets;
- integrierter Server als unabhängige Bewegungs-Referenz, Multiplayer, Latenz, Korrekturpakete, fremde Serverregeln oder Anticheat-Kompatibilität;
- Death/Respawn, Spieler-/Welt-/Dimensionswechsel, Spectator, Reiten, Elytra, Freecam sowie die vollständige Kombination mit Auto Jump, Anti Void und Fast Climb;
- Survival-Fall-/Schadensverhalten, Wasser/Lava, Effekte, verschiedene Sprungstärken, Slime-/Honigblöcke, Treppen und bewegte Kollisionen;
- Windows/macOS, tatsächliche Hardware und vollständige manuelle Bewegungsabnahme.

Die Checks belegen nur die konkret beschriebenen registrierten Modul-/Clientpfade. Sie sind weder eine vollständige Meteor-/LiquidBounce-Portierung noch eine Gesamtfreigabe gemäß [Plan.md](../../Plan.md).
