# Unknown Nova

Projektleitung: **SampleCraft**. Die Urheber der übernommenen Projekte bleiben in den jeweiligen Lizenz- und Quelltext-Hinweisen genannt.

Unknown Nova soll ein Minecraft-Fabric-Client mit der Oberfläche von Donut und Funktionen aus den mitgelieferten Clients werden. Zielversion ist **Minecraft 26.2**; ein eigener Launcher ist ebenfalls vorgesehen.

## Aktueller Stand

Unter [`unknown-nova/`](unknown-nova/) liegt als **erster Ausgangspunkt** der Quellcode von Spectre 0.9.1 für Minecraft 26.2. Der angezeigte Modname wurde in Unknown Nova geändert. Die interne Mod-ID `spectre`, Ressourcenpfade und Konfigurationen bleiben vorerst unverändert, um die Spectre-Basis nicht zu beschädigen. Nicht gleichzeitig mit Spectre installieren.

**Neu portiert:** Auto Respawn aus Meteor (ohne Meteors Todespunkt-Wegpunkt), Air Jump mit optionaler Höhenhaltung und Meteors Parkour-Kantensprung als „At Edge“-Option im bestehenden Auto Jump statt als doppeltes Modul. Hinzu kommen Fast Climb (Geschwindigkeitsmodus), Anti Void (Sprungmodus; kein garantierter Schutz) und ein eingeschränktes Anti AFK (Springen/Schwingen, keine Nachrichten oder Drehung). Die übrigen Meteor- und LiquidBounce-Module und Donuts Module sind noch nicht systematisch portiert oder zusammengeführt. Die Spectre-Workspace-Oberfläche wurde an Donuts Farbpalette angelehnt und umbenannt; sie ist noch keine vollständige Portierung der Donut-UI. Der Launcher startet noch kein Unknown Nova. Die Ausgangsprojekte wurden unter `upstream/` entpackt; sie sind keine eingebundenen Mods. `launcher/` enthält den unveränderten LiquidLauncher als Ausgangsbasis, startet aber weiterhin LiquidBounce und kommuniziert mit dessen Diensten. Die Zusammenführung erfordert die Anpassung an Minecraft 26.2 und die jeweilige Modul- und UI-Architektur; bloßes Zusammenkopieren würde nicht funktionieren.

## Basis bauen

Voraussetzungen: JDK 25, Gradle 9.5.1 und Zugriff auf die in `unknown-nova/settings.gradle` und `unknown-nova/Spectre-26.2/build.gradle` angegebenen Repositories. Im Verzeichnis `unknown-nova` ausführen:

```sh
gradle :Spectre-26.2:build
```

Unter Windows kann alternativ das mitgelieferte `build.ps1` verwendet werden. Das Build-Ergebnis liegt unter `unknown-nova/Spectre-26.2/build/libs/`; wegen der beibehaltenen internen Identität heißt die Datei derzeit noch `spectre-...jar`. Für die Installation werden Fabric Loader 0.19.3 oder neuer und Fabric API 0.155.2+26.2 benötigt. Die GitHub Action „Build Unknown Nova“ baut die Basis und stellt die JAR-Dateien als Artefakt bereit. Ein Build ersetzt keinen Spieltest.

Der detaillierte Arbeitsstand und die nächsten Schritte stehen in [Plan.md](Plan.md).

## Nächste Schritte

1. Donuts Click-GUI für Minecraft 26.2 auf Spectres Modul- und Einstellungssystem portieren und im Spiel testen.
2. Funktionen aus Donut, Meteor und LiquidBounce einzeln portieren, auf Überschneidungen und Kompatibilität prüfen und in der GUI verfügbar machen.
3. LiquidLauncher so anpassen, dass er die tatsächliche Unknown-Nova-Version installiert und startet; Installation und Aktualisierung testen.
4. Interne Identität, Konfigurationsmigration, Branding und Lizenzhinweise vor einer Veröffentlichung vervollständigen.

## Herkunft und Lizenzen

Die Spectre-Basis stammt aus `Spectre-main.zip` und steht unter GPL-3.0-only; ihre Lizenz und ursprünglichen Hinweise liegen in `unknown-nova/`. Die Quellen in `upstream/` und `launcher/` enthalten ihre jeweiligen Lizenzen. Die genannten Meteor-Funktionen sind unter GPL-3.0 übernommen; die Lizenz liegt auch in den Ressourcen des Clients. Beim Portieren müssen Urheber- und Lizenzhinweise erhalten und die Lizenzverträglichkeit geprüft werden.
