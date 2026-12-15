# Unabhängiger Neustart – aktueller Nachweisstand

- Alte Basis samt Quellen, Ressourcen, Integrationscode und darauf beruhenden Tests aus dem aktiven Checkout entfernt.
- Gemischten Donut-Referenzbaum und dessen Archiv ebenfalls entfernt: vorhandene Herkunftshinweise betreffen unter anderem Workspace/HUD/Builder/Scanner. Kein Port daraus freigegeben; nur Hash-/Herkunftsaudit behalten.
- Eigenes modulares Core-/Fabric-Grundgerüst und eigene native durchsuchbare Oberfläche implementiert. **0 Donor-Module**, noch keine Einstellungseditoren/Profile/Right-Shift-Bindung.
- Zwei getrennte Zielbuilds 26.2/26.3 eingerichtet. **Neue CI-Kompilierung und Core-Ausführung ausstehend**; keine lokale Java-Toolchain. Keine erfolgreiche neue Spiel-/GUI-/26.3-Laufzeitabnahme behauptet.
- Alte Spiel-/120-Modul-/Offline-Weltbelege gelten nicht für diesen Neubau. Alte Pipelines in Git-Historie, nicht als neue erfolgreiche Spieltests ausgegeben.
- Veröffentlichung eingefroren. Launcher akzeptiert keine Schema-1-Clientdistribution mehr. Eigene neue Schema-2-Distribution frühestens nach tatsächlich bestandenen neuen Spiel-/Paketprüfungen. Bereits veröffentlichte Releases/Tags nicht verändert.

## Nächste Entwicklung

1. Beide Adapter tatsächlich kompilieren, Core-Verträge ausführen, JARs auf Paket-/Assetgrenzen prüfen.
2. Echten neuen Clientstart, `/nova`, Tastatur-/Such-/Fenstergrößen- und Weltwechseltests für beide Versionen ergänzen.
3. Donut-Dateien nur nach Herkunfts- und Abhängigkeitsaudit einzeln als Ports freigeben. UI unabhängig weiterentwickeln.
4. Pro Feature kanonische ID, Verhalten/Settings/Abhängigkeiten vergleichen und zusammenführen; nicht automatisch aus Namensähnlichkeit kombinieren. Keine Aktivierung alter Profile.
5. Launcher-Restpunkte samt tatsächlichem ZIP-CDN-, neuen Spiel-, Konto-, Hardware-/Signierungsnachweisen abschließen. Keine Gesamtfreigabe durch Quelltests.
