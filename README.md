# Unknown Nova

**Richtungsänderung: unabhängiger modularer Neubau, ohne die bisherige Clientbasis.**

Auf Nutzerwunsch wurden die alte Clientimplementierung samt Assets/Tests und der gemischt hergeleitete Donut-Referenzbaum aus dem aktiven Checkout gelöscht. Der Donut-Quellstand wurde anschließend vom Nutzer erneut als ZIP hochgeladen und liegt nun ausschließlich als geprüfte Referenz vor, nicht als Projektbasis. Git-Historie und bereits veröffentlichte Releases wurden nicht umgeschrieben; sie sind **keine empfohlene Installation des neuen Clients**.

## Aktuell

- **Neuer Welt-Test für 26.2/26.3:** [CI 49743898567](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49743898567) **6/6 grün**, je **116 Assertions** in einer frischen Einzelspielerwelt: echte Totem-/Replenish-SWAPs samt Serverzustand und Itemerhalt, GUI-/Benutzen-Sperre, gemeinsames Tickbudget, synthetisches Minus im Spiel und tatsächliches Disconnect-Cleanup. Kein Totem-Pop-/Kampf-/Multiplayer-/Hardware-/Releasebeleg. [Details](provenance/inventory-features.json). Die folgenden älteren Nachweise behalten ihren damaligen begrenzten Umfang.

- **Fortsetzung 0.2.0-port.4:** **Auto Totem** und **Auto Replenish** als begrenzte zusammengeführte Implementierungen, jetzt neun kanonische Teilmodule. Ein gemeinsamer normaler SWAP-Koordinator mit Cursor-/GUI-/Fokus-/Eingabeschutz, Quell-/Zielprüfung, Wartezeit und maximal einem Klickversuch pro Tick. Beide starten aus. [Frische CI 49740535806](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49740535806) **6/6 grün**: beide Builds/JAR-Grenzen und echte Acht-Screen-Starts ohne Welt. Tatsächliche Inventar-/Serveraktionen und nichtleere Komponentenvergleiche in einer Welt sind noch nicht nachgewiesen. [Quellen/Grenzen](provenance/inventory-features.json).

- **Fortsetzung 0.2.0-port.3:** zwei weitere kanonische Teilmodule: **Fullbright** (Lightmap-Gamma ohne gespeicherte Optionen/Trankeffekte) und **HUD Privacy** (ausgewählte ganze HUD-Bereiche ausblenden, **Chat/Hände/Inventar bleiben sichtbar**). Insgesamt sieben Einträge. [Frische CI 49736044719](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49736044719): beide Builds/JAR-Prüfungen und erweiterte Start-/Settings-/Render-Bridge-Tests grün, **6/6**. Keine echte Welt-/Bild-/Releaseabnahme. [Quellen/Hashes/Grenzen](provenance/visual-features.json).

- [Eigenes Core-/Fabric-Grundgerüst](unknown-nova/README.md): Lifecycle, typisierte Settings, Events, Ressourcenbereinigung, kanonische Modul-IDs, Metadatensuche und selbst implementierte native UI unter `/nova`.
- **Größerer Integrationsblock 0.2.0-port.2:** Minus-Taste, Donut-inspirierte dunkle/violette Oberfläche, Session-Favoriten, gemeinsame Einstellungen sowie kanonische Teilmodule **Sprint, Auto Tool, Auto Respawn, Player ESP** neben den Timern. Doppelte Funktionen werden in der eigenen Nova-Basis zusammengeführt, nicht als parallele Clientframeworks eingebettet. [Frische CI 49732211602](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49732211602): beide Zielversionen bauen, JAR-Grenzen und echte Bootstrap-/synthetische Keymapping-/Settings-Starttests sind grün (6/6). Keine Welt-/Hardware-/Releasefreigabe.
- Donut dient als gewünschte funktionale/visuelle Richtung, aber nicht als blind kopierbare Basis: die mitgelieferte Version enthielt selbst ausdrücklich abgeleitete Komponenten. [Hash-/Herkunftsaudit](provenance/donut-audit.json), Einzelübernahmen werden jetzt in [donut-ports.json](provenance/donut-ports.json) dokumentiert; das ursprüngliche Audit bleibt historisch unverändert.
- Meteor-/LiquidBounce-Teilfunktionen werden jetzt gezielt adaptiert: [Quellen/Hashes/Lizenzen und Grenzen](provenance/combined-features.json). Noch sind nicht „alle drei Clients“ portiert; [offene Module und Modi](provenance/module-worklist.json) bleiben ausdrücklich offen.
- [LiquidLauncher-basierter Nova-Launcher](launcher/README.md) bleibt unabhängig erhalten. **Nicht komplett abgeschlossen.** Alte Schema-1-Clientdistributionen sind für den neuen Stand gesperrt; Releasepipelines eingefroren. Keine alten Welten oder Nutzerprofile auf dem Benutzergerät gelöscht.

## Prüfen und bauen

Siehe [Client-Anleitung](unknown-nova/README.md), [aktuellen Clientstand](unknown-nova/STATUS.md), [Launcherstatus](launcher/STATUS.md) und [Plan](Plan.md). Historische Nachweise vor dem Neustart gelten nicht für den neuen Client. Ohne tatsächliche Build-/Spielnachweise wird keine Versionskompatibilität behauptet.

Kein eigener Backend-/Servermod, normaler Einzelspieler bleibt vorgesehen. Kein Bypass-Versprechen und kein Umgehen von Serverregeln garantiert. Eigener Code GPL-3.0-only; verbleibende Referenzen und LiquidLauncher behalten ihre Lizenz-/Urheberhinweise.
