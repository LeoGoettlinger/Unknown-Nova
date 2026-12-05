# Anti AFK – begrenzter Meteor-Teilport

## Herkunft und bewusste Unterschiede

Referenz ist `upstream/meteor-client-master/src/main/java/meteordevelopment/meteorclient/systems/modules/player/AntiAFK.java` (Meteor, Zielversion 26.3). Copyright-/GPL-Hinweise bleiben im Modul und als `LICENSE_meteor` erhalten. Nova integriert die Funktion in das **vorhandene** registrierte Modul `anti-afk`, nicht über einen zweiten Meteor-Entrypoint oder Eventbus.

Zusätzlich zum bereits adaptierten Jump/Swing ist jetzt Meteors **sichtbare Client-Rotation** angepasst. Anders als bei Meteor ist sie in Nova **standardmäßig aus**. Jump/Swing bleiben deterministisch intervallgesteuert statt zufällig. Eine serverseitige Rotationswarteschlange oder gefälschte, von der lokalen Ansicht getrennte Rotation wird nicht portiert.

Weiterhin **nicht übernommen**: Server-Spin/Pitch-Spoofing, Sneak-Pulse, Strafe, Hotbarwechsel und Chatnachrichten. Diese Lücken bleiben im Inventar als Teilport dokumentiert. Es gibt keine Zusage, dass ein bestimmter Spielserver diese Aktionen als Aktivität akzeptiert; dessen Regeln gelten weiterhin.

## Bedienung / Defaults

| ID | Oberfläche | Default / Bereich | Bedeutung |
|---|---|---|---|
| `jump` | Jump | an | Beim Intervall nur am Boden und ohne Sneaken springen |
| `swing` | Swing | aus | Beim Intervall mit der Haupthand schwingen |
| `interval` | Interval (seconds) | 30; 5–300 | Jump/Swing alle N × 20 **zulässigen Clientticks**; keine Echtzeituhr-Garantie |
| `spin` | Spin (client) | **aus** | Sichtbare lokale Yaw-Rotation in jedem zulässigen PRE-Tick, unabhängig vom Jump/Swing-Intervall |
| `spin-speed` | Spin speed (degrees/tick) | 7; −30 bis +30 | Nur bei aktivem Spin sichtbar. Negativ dreht andersherum, null dreht nicht |

Das Modul startet weiterhin deaktiviert, ohne neue Keybind-Vorbelegung. `persistEnabled() == false`: eine gespeicherte Konfiguration aktiviert es nicht automatisch beim nächsten Start. Alte IDs/Defaults von Jump/Swing/Intervall bleiben erhalten. Fehlende neue Settings in alten Nova-Dateien verwenden die ausgeschaltete Spin-Vorgabe; vorhandene Einstellungen werden nicht heimlich umgeschrieben. Die Oberfläche nutzt die bestehenden Boolean-/Number-Editoren, keine separate Konfigurations-UI.

Rotation beginnt **vom jeweils aktuellen** Spieler-Yaw, nicht von einer beim Einschalten gemerkten Blickrichtung. Manuelle Blickänderungen werden dadurch nicht auf einen alten Zielwinkel zurückgesetzt. Pitch wird nicht verändert. Beim Ausschalten wird die alte Orientierung nicht erzwungen wiederhergestellt. Normale Vanilla-Interpolation bleibt bestehen; der Port normalisiert nicht einseitig nur den aktuellen Yaw an der ±180°-Grenze.

**Kein automatischer Idle-Detektor:** Wer Spin aktiviert, lässt die Ansicht fortlaufend drehen, auch beim Gehen. Zum normalen Weiterspielen deaktivieren. Das Modul pausiert nicht automatisch bei jeder Mausbewegung oder jedem Bewegungs-Key.

## Gemeinsame Stop-/Resetbedingungen

Alle drei Aktionen bleiben aus, solange eine dieser Bedingungen gilt:

- kein Spieler oder keine Welt, geöffneter Screen oder Overlay;
- Minecraft pausiert oder Fenster laut Minecraft nicht aktiv;
- aktives Freecam-/Fly-Modul;
- Angriff-/Benutzungstaste gehalten oder Spieler benutzt bereits ein Item;
- Spieler tot, auf einem Fahrzeug, Spectator, Vanilla-Flug oder Elytra-Flug.

Jede blockierte Beobachtung **startet den vollen Jump/Swing-Zeitraum neu**, statt einen Countdown im Hintergrund auflaufen zu lassen. Bei Spieler-/Weltwechsel, Deaktivieren/Reaktivieren und Intervalländerung wird ebenfalls zurückgesetzt. Nach Freigabe kann Spin im ersten zulässigen Tick wieder drehen; Jump/Swing warten das volle Intervall. Kein Catch-up-Stapel verpasster Aktionen.

Der Modulcode hält oder löst keine Tasten, wechselt keine Inventarplätze, konstruiert keine eigenen Pakete und sendet keinen Chat. Deshalb ist auch kein fremder Key-Heldzustand beim Deaktivieren zu überschreiben. **Client-Rotation ist nicht „netzwerkunsichtbar“:** Vanilla überträgt den veränderten Blickwinkel über die normale Minecraft-Verbindung; Schwingen/Bewegung nutzen ebenfalls das reguläre Spielprotokoll. Kein externer Webdienst, Nova-Backend oder Companion-Server wird dafür gebraucht.

Die Guards sind keine vollständige Konfliktlösung mit allen anderen Rotations-/Combat-/Builder-Modulen. Ein automatisches Aim-Modul kann unabhängig von den physischen Angriffstasten aktiv sein; dieses Zusammenspiel bleibt separat zu prüfen.

## Automatisierte Nachweise und Grenzen

- `AntiAfkCycleChecks` läuft ohne Minecraft als Bestandteil von `movementChecks`/Gradle `check`: exakte 100-/6000-Tick-Grenzen, mehrere Zyklen, vollständiger Reset, Intervalländerung und sichere Begrenzung ungültiger/überlaufender Dauerwerte.
- Python prüft stabile IDs/Defaults, Source-Wiring, Guard-Reihenfolge, keine neu eingebauten Chat-/Inventar-/Key-/Packetaktionen und verpflichtende Spieltestmarker. Das allein ist kein Funktionsnachweis.
- Der externe `AntiAfkGameChecks`-Treiber verwendet das registrierte Modul in der laufenden Einzelspielerwelt. Er prüft Defaults und Sichtbarkeit, positive/negative/Null-Rotation, geänderten Ausgangs-Yaw, Menü-/simulierte-Fokuscallback-/Angriff-/Benutzung-/Flug-/Fly-Guards, exakte Jump-Zeitpunkte nach Blockierung, Änderung und Reaktivierung, deaktivierte Listener und anschließend Rotation über **einen wirklichen registrierten PRE-Tick**. Pitch muss unverändert bleiben.
- Die Matrix verwendet ausdrücklich **manuell ausgelöste Tick-Events und synthetische Boden-/Geschwindigkeits-/Key-Flags und Aufrufe des bereits registrierten GLFW-Fokuscallbacks** am echten Objekt. Ihre Sekunden werden nicht als reale Wartezeit durchlaufen. Der Fokuscheck verlangt die Zustandsänderung durch den vorhandenen Callback und stellt dessen Registrierung sofort wieder her; er ist trotzdem kein Test eines echten Betriebssystem-Fokuswechsels. Die abschließende PRE-Gegenprobe läuft über den normalen Spieltick.
- Der Testtreiber liegt außerhalb der normalen Distribution und stellt seine Settings/Spieler-/Key-/Fensterflags in der Wegwerf-Instanz wieder her. Entwicklungs- und Produktions-JAR-Job müssen zusätzlich `anti-afk-game-pass.txt` verlangen; der allgemeine Passmarker entsteht erst danach.

**Bestanden:** [CI 47550349142](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47550349142), Spieltestcode `7922d167808beaf53fe0ea19aecd5f6c77c2b4de`, 60 Python-Tests sowie Java-Build/Helferchecks/Paketprüfung und beide erweiterten Spieljobs. Exakter Umfang: [VALIDATION.md](VALIDATION.md). Zusätzlich offen: echte Fokus-/Geräteereignisse, Overlay/Pause/Item-Use als komplette Lebenszyklen, Tod/Respawn, Welt-/Dimensionswechsel, Freecam-/Combat-/Builder-Konflikte, Swing-Paketmitschnitt, langfristiges Dauerverhalten und Windows/macOS. Kein allgemeiner AFK-Bypass-, Sicherheits- oder Plattformnachweis.
