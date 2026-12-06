# Donut-Workspace-Integration – zweiter Umsetzungsschritt

**Teilportierung, kein fertiger Donut-UI-Nachbau.** Donuts Favoriten-/Filter- und Workspace-Bedienkonzept ist an die vorhandene Unknown-Nova-Registry adaptiert. Donuts fest codierte Modulindizes und seine 1.21.11-Renderer/Controller werden nicht parallel in den 26.2-Client kopiert. Die bestehenden spezialisierten Einstellungseditoren bleiben erhalten.

## Was sich im Code geändert hat

- **Favoriten:** `*` rechts oben auf einer Modulkachel setzt/entfernt einen Favoriten. Der Filter „Favorites“ kombiniert sich mit Kategorie, Suchtext und „Enabled only“. Favoriten sind reine UI-Daten und schalten keine Module ein. Bis zu 512 IDs; temporär fehlende Addons verlieren ihre Favoriten-IDs nicht.
- **Metadatensuche:** Modulname, stabile ID, Beschreibung, Kategorie sowie Bezeichnungen/IDs aller registrierten Einstellungen sind durchsuchbar. Mehrere Suchwörter müssen alle passen. Groß-/Kleinschreibung, Akzente und Trennzeichen werden normalisiert; z. B. `airjump`, `air-jump` und `air jump`. **Keine Einstellungswerte, Tokens, Kontendaten oder serialisierten Konfigurationen im Suchindex.** Bedingt ausgeblendete Einstellungen machen ihr Modul auffindbar, werden aber nicht gegen ihre Sichtbarkeitsregeln eingeblendet.
- **Fixierte Auswahl:** Ein ausgewählter Editor bleibt beim Überfahren anderer Kacheln unverändert. Ohne Auswahl gibt es auf großen Fenstern weiterhin eine Hover-Vorschau. Wechsel der Auswahl beendet laufende Tastenerfassung/Farbfenster, ohne dafür vorhandene Tastenbelegungen zu löschen.
- **Kompakte Ansicht:** Bei wenig horizontalem Platz wird die Einstellungsspalte zu einer eigenen Seite mit „Back to modules“. Kategorieeinträge haben einen eigenen Scrollbereich. Unter 640 × 400 Framebuffer-Pixeln erscheint eine Größenhinweisseite statt negativer Teilfenstergrößen. Das ist noch kein visueller Abnahmetest für alle GUI-/DPI-Skalierungen.
- **Builder getrennt erreichbar:** Die Kategorie „Base Builder“ zeigt jetzt ihre registrierten Module. Der separate „Builder tool“-Schalter öffnet die bisherige Bauplan-Arbeitsfläche. Werkzeug und Modulkategorie verdecken sich dadurch nicht mehr gegenseitig.
- **Grundlegende Tastaturnavigation:** Workspace-Tabs, Kategorien, Filter und Kacheln verwenden native ImGui-Buttons mit Fokusmarkierungen statt ausschließlich unsichtbarer Mausflächen. Tab/Shift+Tab und die ImGui-Aktivierungstasten können diese Bereiche bedienen; Ctrl+F fokussiert die Suche, Esc schließt zunächst den aktiven Editor bzw. leert danach den Suchtext. Vorhandene Spezialeditoren sind damit **nicht automatisch vollständig tastatur- oder Screenreader-bedienbar**.
- **Profile:** Beim Wiederherstellen des zuletzt geöffneten Profiles-Tabs wird die Profilliste neu eingelesen; dabei wird kein Profil automatisch angewendet.
- **Schließen ohne unbeabsichtigtes Entbinden:** `ImGuiScreen.removed()` ruft jetzt eine eigene Cleanup-/Speicherfunktion auf, nicht die Escape-Entbindeaktion. Ein explizites Esc während der Tastenerfassung behält weiterhin die bestehende „Unbind“-Bedeutung.
- **Addon-Einstellungen:** Alle neun vorhandenen Setting-Klassen verwenden weiter ihre bestehenden Editoren. Unbekannte neue Setting-Typen werden als nicht unterstützt angezeigt statt stillschweigend als leere Zeile zu verschwinden.

## Speicherung und Grenzen

Nur `config/unknown-nova/workspace.json` wird für diese UI-Daten verwendet:

- Schema `version: 1`;
- letzter Workspace-Tab, Kategorie-ID, ausgewählte Modul-ID;
- Suchtext (maximal 128 Unicode-Codepoints), Filter und Favoriten-IDs.

Gespeichert wird beim Schließen der Oberfläche; ein harter Prozessabbruch kann daher die letzten UI-Änderungen verlieren. Das Laden aktiviert weder Module noch Aktionen. Moduleinstellungen bleiben in ihrem bisherigen Store. Baupläne, Konten, Proxys und fremde Konfigurationen werden nicht verändert. Der neue UI-Zustand wird **nicht** automatisch aus Spectre oder Donut importiert.

Fehlende Dateien verwenden Defaults, ohne beim bloßen Laden Ordner zu erstellen. Kaputte, übergroße, unbekannte oder verlinkte Zustandsdateien werden nicht überschrieben. Unbekannte Felder innerhalb des unterstützten Schemas bleiben erhalten. Änderungen durch andere Editoren seit dem Laden führen zur Verweigerung des Speicherns. Dateigrößen sind auf 64 KiB begrenzt, Schreibvorgänge verwenden eine eigene temporäre Datei und – soweit das Dateisystem es erlaubt – atomaren Ersatz. Fehler werden im Instanzlog gemeldet; es gibt keinen Netzwerkzugriff und keinen UI-/Backend-Server.

Diese Vorkehrungen sind keine Transaktionsgarantie gegen bösartige lokale Prozesse oder gleichzeitiges Bearbeiten während des Schreibens. Java-Symlinks werden abgewiesen; Windows-Junctions und echte Windows-/macOS-Dateisysteme sind hier noch nicht abgenommen. Suchtexte können privat sein; `workspace.json` nicht ungeprüft veröffentlichen.

## Automatisierte Prüfungen

```sh
python3 -m unittest discover -s unknown-nova/tools/tests -v
cd unknown-nova
gradle :Spectre-26.2:workspaceChecks
```

Die neuen Java-Checks testen **ohne Minecraft-Fenster oder Server**:

- Suche nach Metadaten, AND-Verknüpfung, Locale-/Trennzeichen-/Akzentbehandlung, Registry-Wechsel und leeren Registries;
- fixierte Editorwahl statt Überschreiben durch Hover;
- Geometriegrenzen für viele Auflösungen und Skalierungen, kompakte Ansicht und zu kleine/ungültige Viewports;
- Round-trip, Favoriten-Deduplizierung, unbekannte Addon-IDs und unbekannte JSON-Felder;
- Erhalt beschädigter/zukünftiger Dateien, strikte Feldtypen, ungültiges UTF-8, Größenlimits, externe Änderungen, Symlinks, Verzeichnisse und temporäre Dateien.

`workspaceChecks` ist Teil von Gradles `check`/`build`. Python ergänzt Quellvertragstests für Registry-Anbindung, alle neun Setting-Editoren, Cleanup, Lizenzhinweise und fehlende Netzwerk-/Modulaktivierungsabhängigkeiten der Helfer. **Kein Test davon klickt eine laufende Spieloberfläche oder beweist ihre visuelle Fehlerfreiheit.** Das tatsächliche CI-Ergebnis steht im [Prüfprotokoll](VALIDATION.md).

Zusätzliche netzisolierte Minecraft-Smoke-Tests im Entwicklungsmodus und mit unveränderter Produktions-JAR/separatem Testtreiber haben inzwischen lokale Welt, Workspace- und passives Player-Fenster geöffnet und den Abschlussmarker erreicht. Das ist keine visuelle Donut-Abnahme und klickt keine Einstellungen; exakter Stand und Grenzen siehe [VALIDATION.md](VALIDATION.md).

## Ergänzende Editor-/Maskottchen-Regression

Der separate Progress-HUD-Positionseditor hat inzwischen direkte Screen- sowie synthetische **registrierte GLFW-Keycallback**-Checks für Pfeile/Shift/Tab/Enter/Escape, Fokusverlust über einen tatsächlichen Screen-Tick und native Fensteränderung mit Wiederherstellung bestanden. Dieser Test gilt nicht pauschal für alle Spezialeditoren oder physische Geräte. Die Rückkehr in den Workspace deckte fehlende `progress-hud`-Zeichen-Art auf; die drei Timerdials/Balken mit Meilensteinflagge sind ergänzt. Reine `workspaceChecks` führen zusätzlich die 115 katalogisierten Maskottchenidentitäten mit endlicher Geometrieprüfung und reduziertem/animiertem Modus aus. Keine Aussage vollständiger visueller Parität oder eigener Props für alle 120 Module. Beide Spieljobs und Java-Checks bestanden ([CI 47631402832](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47631402832)); [genauer Nachweis und Vorläufe](VALIDATION.md), [Bedienung](PROGRESS-HUD.md).

## Manuelle Abnahme weiterhin offen

1. Start mit leerer UI-Datei, Modul auswählen, bearbeiten, über andere Kacheln fahren: Editor bleibt fixiert. Esc/Back und danach neue Auswahl prüfen.
2. Alle 120 Module über „All modules“ und die Kategorien erreichen; alle sichtbaren Einstellungen einschließlich Block-/Itemlisten, Farbe, Keybinds und Aktionen bedienen. „Base Builder“ und „Builder tool“ gesondert prüfen.
3. Favoriten/Enabled/Kategorie/Suche kombinieren, keine Treffer, deaktiviertes oder entferntes Modul, fehlende Addons und Wiederherstellung nach Neustart prüfen.
4. Tab/Shift+Tab/Enter/Space, Ctrl+F, Esc und Mausbindungen prüfen. Insbesondere Schließen mit aktiver Tastenerfassung, Fokusverlust, Dropdowns und Farbfenstern.
5. Auflösungen 640×400, 854×480, 1280×720, 1920×1080 und HiDPI mit verschiedenen UI-/Minecraft-Skalierungen testen; lange Labels, viele Addon-Kategorien, Scrollbars und Fensterwechsel prüfen.
6. Bestehende Profile/HUD/Drag-and-drop-Pfade auf Regression prüfen. Deren Vorhandensein ist keine neue vollständige Donut-Portierung.
7. Darstellung/Interaktionen mit Donut vergleichen und die übrigen UI-Komponenten/HUD sowie vollständige Barrierefreiheit separat portieren.
