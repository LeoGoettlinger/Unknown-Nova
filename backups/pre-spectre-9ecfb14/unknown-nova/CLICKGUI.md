# Neue Nova ClickGUI

## Neuer Aufbau statt eingefärbter alter Seitenleiste

`NovaScreen` wurde neu aufgebaut: schwebendes lila Workspace-Fenster, kompakte N-/Stern-Marke, Kopfzeile mit tatsächlicher Aktivzahl, horizontal angeordnete Kategorie-Tabs, Such-/Status-/Sortierleiste, responsives Modulraster und ein eigener Detailinspektor auf breiten Ansichten. Die alte linke Kategorie-/Werkzeug-Seitenleiste ist entfernt.

- Karten: explizites Modul-Toggle, Favorit und Detailauswahl. Aktive/ausgewählte Karten haben unterschiedliche Akzente; der Status steht zusätzlich im nativen Buttontext.
- Breite Ansichten: Modulbeschreibung, Kategorie, Zustand und eigene Aktionen für Toggle, Favorit und vollständige Einstellungen im Inspektor.
- Kleine Ansichten: Details öffnen direkt die vollständigen Einstellungen, statt einen unbenutzbar schmalen Inspektor zu erzwingen.
- Werkzeuge unten: Wegpunkte, HUD Layout, Profile und Modul-Tasten. Vorhandene spezialisierte Einstellungs-/Reviewabläufe werden weiterverwendet, nicht durch Attrappen ersetzt.
- Unverändert: kombinierbare Suche/Kategorie/Favoriten/Status, Sortierung, begrenzte Seitengröße, Fehlerzustand ohne stillen Reset, keine automatische Aktivierung oder Speicherung.

Die gemeinsame `NovaTheme` verwendet ein abgestimmtes dunkles Lila/Lavendel-System. Native Minecraft-Buttons und EditBoxen behalten Hit-Testing, Fokus, Tastaturbedienung und Narration. Kein fremdes GUI-Framework oder neuer Renderer.

## Prüfumfang

`WorkspaceLayout` berechnet die Geometrie ohne Spielabhängigkeit. Die erweiterten CoreContracts prüfen Karten-/Fenstergrenzen, Spalten, Reihen, Inspektorabstand und ungültige Indizes über kleine bis große logische Viewports.

Die tatsächliche FoundationSmoke-Prüfung enthält zusätzlich `UNKNOWN_NOVA_NEW_CLICKGUI_PASS`: native Controls bei 320×240, 640×360 und 1024×600, keine Widgetüberschneidung, echte Modulsuche, verbundener Inspektor und unverändertes Profil nach Suche/Resize/Auswahl. **Dieser neue Spielnachweis ist erst nach erfolgreichem CI-Lauf vorhanden.** Lokale Geometrieverträge sind keine physische Maus-/Tastatur-, DPI-, GPU-Pixel- oder Spielabnahme.

Kein neues Modul und kein neuer Profil-/Einstellungsschlüssel allein durch den GUI-Neubau. Ein möglicher Spectre-Basiswechsel ist ausdrücklich nicht umgesetzt: erst konkreten Quellstand, Lizenz und Zielversionen prüfen.
