# Aktuelle Fortsetzung: Inventarblock 0.2.0-port.4

**Auto Totem** (Donut/Meteor/LiquidBounce) und **Auto Replenish** (Meteor/LiquidBounce) sind als konservative Teilumfänge auf einer eigenen gemeinsamen Vanilla-SWAP-Koordination implementiert; neun kanonische Einträge insgesamt. Keine fremden Inventarframeworks, eigenen Paketmodi, Blickwinkel-/Slotspoofing-, Pickup-/Throw-Klickfolgen, Schadensprognosen oder neuen Mixins. Herkunft/Hash-/Lizenz-/Funktionsentscheidungen: [inventory-features.json](inventory-features.json). Nicht volle Gleichwertigkeit mit den Donor-Modulen behaupten.

Frische [CI 49740535806](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49740535806), Quellstand `7af452bb6864265ffa8a031c6d827c290d76e0ff`: alle sechs Jobs erfolgreich, beide Builds/JAR-Grenzen, neun Module, acht Screens und 9.878 neue generierte Planer-/Guard-/Budget-Assertions (keine einzelnen Gameplay-Szenarien). Ältere Nachweise unten bleiben historisch. Geprüfte Planer/Budgets, Leerstapel-Guards und ein No-World-Start beweisen keine tatsächlichen Inventartransaktionen oder Serverannahme und verhindern nicht garantiert Itemverlust/Tod. Normale ItemStack-Komponenten sind verbindungsgebunden; nichtleere Runtime-Vergleiche bleiben ausdrücklich einem echten Welt-Test vorbehalten, keine Registry-Bindung vorgetäuscht.

---

# Vorherige Fortsetzung: visueller Block 0.2.0-port.3

Zwei weitere kanonische Teilmodule: **Fullbright** (Gamma-only) und **HUD Privacy** (ausgewählte ganze HUD-Layer ausblenden). Jetzt sieben Einträge und genau zwei freigegebene Render-Mixins: PlayerOutlineMixin sowie LightmapGammaMixin. Keine gespeicherten Gamma-Optionen, Trankeffekte, Inventar-/Scoreboard-Daten oder Weltzeit geändert. Privacy ist **kein umfassender Name-/Anonymitätsschutz**: Chat/Hände/Inventar bleiben sichtbar. Quellen, Hashes, Lizenz- und Funktionsgrenzen stehen in [visual-features.json](visual-features.json). Kein fremder Blur, Namenssanitizer, Shader oder Clientframework importiert.

Die Nachweise des Fünf-Modul-Blocks unten sind historisch; für die Fortsetzung werden eigene Nachweise geführt. [CI 49736044719](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49736044719), Quellstand `3ef0e16a6940b495b717aaec9467cd0fdf9745e9`: alle sechs Jobs erfolgreich. Erweiterte Prüfabdeckung: sieben Einträge/default-off, sechs native Screens je 30 Frames, Lightmap-Mixin-Laden, Gamma-Bridge/Settings ohne Optionsänderung sowie selektive HUD-Delegation und simuliertes Cleanup. Das ersetzt keinen tatsächlichen Welt-/GPU-/F1-/Anonymitätsnachweis.

---

# Vorheriger kombinierter Modulblock 0.2.0-port.2

Die frühere Null-Port-Grenze unten ist **historisch**. Aktuell sind fünf kanonische Teilmodule registriert: Timer sowie Sprint, Auto Tool, Auto Respawn und Player ESP. Quellen/Hashes, Funktionsgrenzen und GPL-Herkunft der vier neuen Zusammenführungen: [combined-features.json](combined-features.json). Noch offene Donut-/Meteor-/LiquidBounce-Funktionen: [module-worklist.json](module-worklist.json). Kein vollständiger Clientimport, keine automatisierte Namensgleichheits-Fusion und keine fremden Laufzeitframeworks.

Die Oberfläche ist eigene native Zeichen-/Widgetlogik im Donut-inspirierten Stil, ohne fremde Assets. Neu ist genau ein allowlist-geprüfter lokaler Player-Outline-Mixin. Die Paketprüfung lässt nur eigene Klassen, konkrete Metadaten/Sprachdateien und erhaltene Lizenzhinweise zu. Das beweist weder vollständige Donor-Gleichwertigkeit noch In-World-Funktion. Frische CI-Nachweise werden getrennt von den älteren Timer-Nachweisen geführt.

---

# Aktuelle Einzelport-Entscheidungen

Der Nutzer hat denselben Donut-Stand erneut als ZIP auf `main` hochgeladen und die Vorgabe präzisiert: begrenzte abgeleitete Bestandteile sind akzeptabel, aber nicht als Clientbasis. Der Upload bleibt als **Referenzarchiv**; keine Gradle-Abhängigkeit und kein vollständiger Donor-Quellbaum. Das alte Audit unten ist ein historischer Ausschlussstand, nicht automatisch die heutige Einzel-Freigabeliste.

Aktuelle Datei-/Hash-/Lizenz-/Abhängigkeitsentscheidungen: **[donut-ports.json](donut-ports.json)**. Erster ausgewählter Teil: MIT-Countdown-Parsing und monotones Timerverhalten. Gemeinsame Donor-Konfiguration, gesamter Workspace, Renderer, Builder und Scanner nicht importiert. Eigene UI-/HUD-Integration; MIT-Lizenz als `unknown-nova/LICENSE_donut`. Ein Scannerfund oder fehlender Name ist weiterhin kein Herkunftsbeweis.

---

# Historischer Foundation-Ausgangsstand (vor den dokumentierten Ports)

## Was gelöscht wurde

Die vorherige Clientimplementierung einschließlich Basis, Erweiterungen, Mixins, Renderer/UI, Ressourcen und zugehöriger Tests ist nicht mehr Bestandteil des aktiven Projekts. Auch ihr Archiv ist entfernt. Die damals mitgelieferte Donut-Referenz enthielt ihrerseits ausdrücklich abgeleitete Workspace-/Widget-/HUD-/Builder-/Scannerbestandteile; deshalb wurden auch dieser gemischte Baum und sein Archiv entfernt. Nicht lediglich Namespace/Branding geändert.

Die Git-Historie und öffentliche Alt-Releases wurden nicht umgeschrieben. Alte veröffentlichte Binärdateien sind keine unabhängige Foundation. Der aktuelle Launcher weist ihre Schema-1-Distributionen zurück; bereits veröffentlichte alte Launcher werden dadurch selbstverständlich nicht nachträglich verändert.

## Audit statt Import

`donut-audit.json` enthält Identität des entfernten Ausgangsstands, Dateipfade, Größen, SHA-256 und explizite Alt-Herkunftsmarker. **Jede Datei steht auf `import_approved: false`.** Der Datensatz enthält keinen importierten Donor-Quellcode. Ein Flag ohne Fundstelle ist keine Freigabe und kein Beweis eigenständiger Herkunft. Transitive Abhängigkeiten, Entstehungsgeschichte und Lizenzen müssen vor einem späteren Port einzeln geprüft werden.

## Neue Implementierung

`unknown-nova/core` und `unknown-nova/fabric` wurden unabhängig neu geschrieben. Default-JAR: nur eigener Java-Namespace, Fabric-Metadaten und eigene GPL-Lizenz; keine übernommenen Renderer, Schriften, Bilder oder UI-Widgets. Native Minecraft-Widgets werden über die Ziel-API benutzt. Referenzbäume sind keine Gradle-Abhängigkeiten. Keine Donor-Module registriert und keine automatische Migration alter Einstellungen.

Die CI prüft explizit Paket-/Ressourcengrenzen und null deklarierte Ports. Das erkennt versehentliche Vermischung; es kann keine versteckte Kopie unter neuem Namen juristisch oder semantisch ausschließen. Allgemeine APIs, Buildwerkzeuge und Plattformabhängigkeiten sind von der eigenständigen Clientimplementierung zu unterscheiden.

## Verbleibende Referenzen

Meteor, LiquidBounce und LiquidLauncher bleiben als Referenzen beziehungsweise tatsächliche Launcherbasis vorhanden. Ein zusätzlicher Namens-/Textscan der drei verbliebenen Archive fand keine expliziten Alt-Herkunftsmarker in Pfaden und geprüften Textdateien; **kein vollständiges Herkunftsaudit und keine Modul-Importfreigabe**. Deren eigene Lizenzen bleiben unverändert. Der Launcher wird nicht mit dem entfernten Client verwechselt oder gelöscht.

## Vor einem Port erforderlich

1. Originaldatei plus transitive Abhängigkeiten und Ursprung nachvollziehen.
2. Abgeleitete Altkomponenten ausschließen; nötige Funktionen gegebenenfalls neu implementieren.
3. Lizenz und Hinweise des tatsächlich übernommenen Codes erhalten.
4. Pro Funktion kanonische Nova-Identität bestimmen; unterschiedliche Implementierungen nicht allein nach Namen vereinigen.
5. Beide Zielversionen kompilieren sowie Lifecycle, Fehlerbereinigung und tatsächliches Spielverhalten prüfen.
6. Erst danach eine dokumentierte Einzel-Freigabe und Integration. Keine pauschale Donut-/Meteor-/LiquidBounce-Freigabe aus der Buildmatrix ableiten.
