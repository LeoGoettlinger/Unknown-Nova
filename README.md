# Unknown Nova

**Richtungsänderung: unabhängiger modularer Neubau, ohne die bisherige Clientbasis.**

Auf Nutzerwunsch wurden die alte Clientimplementierung samt Assets/Tests und der gemischt hergeleitete Donut-Referenzbaum aus dem aktiven Checkout gelöscht. Auch die beiden zugehörigen Archive sind entfernt. Git-Historie und bereits veröffentlichte Releases wurden nicht umgeschrieben; sie sind **keine empfohlene Installation des neuen Clients**.

## Aktuell

- [Eigenes Core-/Fabric-Grundgerüst](unknown-nova/README.md): Lifecycle, typisierte Settings, Events, Ressourcenbereinigung, kanonische Modul-IDs, Metadatensuche und selbst implementierte native UI unter `/nova`.
- **Null portierte Donor-Module.** Separate Buildziele für Minecraft **26.2 und 26.3**, kein vermeintlicher Universal-JAR. Beide Builds und frische Start-/UI-Smokes unter Linux-Softwaregrafik erfolgreich; noch keine Welt-/Modul-/Hardware-/Releasefreigabe.
- Donut dient als gewünschte funktionale/visuelle Richtung, aber nicht als blind kopierbare Basis: die mitgelieferte Version enthielt selbst ausdrücklich abgeleitete Komponenten. [Hash-/Herkunftsaudit](provenance/donut-audit.json), noch keine Datei importfreigegeben.
- Meteor/LiquidBounce bleiben unverbundene Referenzen. Noch sind nicht „alle drei Clients“ portiert. Zusammenführung erst nach einzelnen Herkunfts-, Versions- und Funktionsprüfungen.
- [LiquidLauncher-basierter Nova-Launcher](launcher/README.md) bleibt unabhängig erhalten. **Nicht komplett abgeschlossen.** Alte Schema-1-Clientdistributionen sind für den neuen Stand gesperrt; Releasepipelines eingefroren. Keine alten Welten oder Nutzerprofile auf dem Benutzergerät gelöscht.

## Prüfen und bauen

Siehe [Client-Anleitung](unknown-nova/README.md), [aktuellen Clientstand](unknown-nova/STATUS.md), [Launcherstatus](launcher/STATUS.md) und [Plan](Plan.md). Historische Nachweise vor dem Neustart gelten nicht für den neuen Client. Ohne tatsächliche Build-/Spielnachweise wird keine Versionskompatibilität behauptet.

Kein eigener Backend-/Servermod, normaler Einzelspieler bleibt vorgesehen. Kein Bypass-Versprechen und kein Umgehen von Serverregeln garantiert. Eigener Code GPL-3.0-only; verbleibende Referenzen und LiquidLauncher behalten ihre Lizenz-/Urheberhinweise.
