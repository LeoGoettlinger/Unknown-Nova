# Unknown Nova – Entwicklungsplan

Projektleitung: SampleCraft. Ziel: ein Fabric-Client für Minecraft **26.2** mit Donuts UI, zusammengeführten Funktionen und einem auf LiquidLauncher basierenden Launcher. Der aktuelle Stand ist ein **unfertiger Entwicklungsstand**, kein fertiger gemeinsamer Client.

## Bereits vorhanden

- [x] Spectre 0.9.1 als Client-Basis importiert; angezeigter Modname und Projektleitung angepasst. Interne Mod-ID und Konfigurationen heißen weiterhin `spectre`.
- [x] Ursprungsprojekte und Lizenztexte entpackt: Donut, Meteor und LiquidBounce unter `upstream/`, LiquidLauncher unter `launcher/`.
- [x] Spectres Workspace an Donuts Farbpalette angelehnt; noch keine vollständige Donut-UI.
- [x] Aus Meteor übernommen bzw. adaptiert: Auto Respawn (ohne Todespunkt-Wegpunkt), Air Jump, Parkour als Auto-Jump-Option, Anti Void (nur Sprungmodus), Fast Climb (nur Geschwindigkeitsmodus) und Anti AFK (nur Springen/Schwingen).
- [x] GitHub-Actions-Build und ein Grenzwerttest für Anti Void eingerichtet. Ein erfolgreicher Build ist kein Nachweis für Funktion im Spiel.

## 1. Grundlage und Qualität

- [ ] Minecraft 26.2, Java 25, Fabric Loader und Fabric API als verbindliche Zielumgebung dokumentieren und regelmäßig auf Kompatibilität prüfen.
- [ ] Inventar aller Module und Einstellungen aller drei Client-Quellen erstellen: Ursprung, Version, Abhängigkeiten, Äquivalent, Unterschiede, Portierungs- und Teststatus.
- [ ] Konflikte für doppelte Module, Keybinds, Mixins, Pakete und Einstellungen analysieren. Gemeinsam nutzbare Funktionen in ein Modul mit klaren Modi integrieren; alte Einstellungen bei Bedarf migrieren.
- [ ] Automatisierte Modul-, Konfigurations- und Regressionstests ergänzen; isolierte Einzelspieler-Welten für Spieltests verwenden. Besonders Bewegung, Inventar, Netzwerk und konkurrierende Module testen.
- [ ] Interne Mod-ID, Speicherpfade, Branding und Konfigurationsmigration auf Unknown Nova umstellen. Migrations- und Rollbackpfade testen; parallele Installation mit Spectre erst danach erlauben.

## 2. Donut-UI

- [ ] Donuts UI-Komponenten, Interaktionen, Einstellungseditoren, Suchfunktion, Profile und HUD für 26.2 portieren und an die Spectre-Modulregistrierung anbinden.
- [ ] Alle Module und Einstellungen aus einer Oberfläche zugänglich machen; Eingabe, Skalierung, Drag-and-drop, Persistenz und Barrierefreiheit testen.
- [ ] Darstellung und Bedienung mit Donut vergleichen; an mehreren Fenstergrößen und im Spiel prüfen.

## 3. Module zusammenführen

- [ ] Fehlende Donut-Module und ihre Abhängigkeiten portieren; vorhandene Spectre-Äquivalente auf Funktionsunterschiede prüfen.
- [ ] Meteor- und LiquidBounce-Module für 26.2 einzeln portieren bzw. mit Äquivalenten kombinieren. Die Ausgangsversionen von Meteor und LiquidBounce zielen auf 26.3, Donut auf 1.21.11; APIs und Mixins müssen angepasst werden.
- [ ] Teilportierungen vervollständigen (z. B. Meteor Anti AFK, Fast Climb und Anti Void) und das Zusammenspiel von Bewegungs- und Combat-Modulen testen.
- [ ] Datenflüsse, Netzwerkzugriffe und mitgebrachte Sicherheitsberichte prüfen; externe Dienste transparent dokumentieren und nur bei Bedarf verwenden.

## 4. Launcher

- [ ] LiquidLauncher als Basis behalten, aber LiquidBounce-spezifische Build-Auswahl, API, Marketplace und Updates nicht als Unknown Nova ausgeben.
- [ ] Ein echtes Unknown-Nova-Verteilungsformat und vertrauenswürdige Downloadquelle definieren; Client, Fabric Loader und Fabric API passend zu Minecraft 26.2 installieren und aktualisieren.
- [ ] Microsoft-Anmeldung, Instanzen, Java, Fortschritt, Fehlermeldungen und Offline-Verhalten testen. Bestehende Nutzerdaten und fremde Mods dürfen nicht unbeabsichtigt überschrieben oder gelöscht werden.
- [ ] Eigenes Branding, isolierte Datenpfade, Build und Tests für unterstützte Betriebssysteme ergänzen. Der derzeitige `launcher/` startet weiterhin LiquidBounce und ist **kein** Unknown-Nova-Launcher.

## 5. Veröffentlichung

- [ ] Upstream-Copyright, Lizenzen und erforderliche Quellenangebote für alle übernommenen Teile beibehalten; Lizenzverträglichkeit und Drittanbieter-Abhängigkeiten prüfen.
- [ ] Saubere Builds, automatisierte Tests und dokumentierte Spieltests auf Zielplattformen bestehen lassen.
- [ ] Erst nach funktionsfähiger Client- und Launcher-Integration versionierte Artefakte und Installationsanleitung veröffentlichen.
