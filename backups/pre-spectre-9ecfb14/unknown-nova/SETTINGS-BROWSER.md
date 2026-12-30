> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Drei Werkzeuge für die gemeinsamen Moduleinstellungen

Eigene Nova-Erweiterung der vorhandenen Einstellungs- und Werteprüfung.
Weiter **19 Module /34 bekannte additive Profilfelder**, keine neuen Settings,
Dateien, Donorübernahmen, Eingabehooks oder Gameplay-Renderer.

## 1. Einstellungen eines Moduls finden

`-` → Modul → **Details** → **Werte finden**.
Die Suche vergleicht ausschließlich **Setting-ID und Titel**. Mehrere Wörter
müssen alle vorkommen; Groß-/Kleinschreibung, kombinierte Akzente und ß/ss
werden normalisiert. Maximal128 Zeichen, keine Steuerzeichen. Aktuelle Werte,
Standardwerte, Profile, Welt-/Spieler-/Kontodaten werden nicht indiziert.

Die ursprüngliche Settingreihenfolge bleibt erhalten; Seiten sind begrenzt und
leere Ergebnisse ausdrücklich sichtbar. Ein Treffer öffnet **denselben vorhandenen
Einstellungseditor**, direkt auf der Seite dieses Settings und mit Fokus auf
seinem Zahlenfeld bzw. Boolean-Button. Kein zweiter Werteeditor. Zurück bringt
die Suche/Ansicht zurück. Normales Weiter-/Zurückblättern im Editor beendet die
explizite Zielverankerung; Resize berechnet eine noch verankerte Zielseite neu.

## 2. Nur abweichende Werte ansehen

**Ansicht: alle → Ansicht: geändert** mit der Suche kombinieren.
Geändert bedeutet typisierter aktueller Wert ungleich eingebautem Standardwert,
nicht „seit Öffnen geändert“, nicht Unterschied zu einer gespeicherten Datei.
Ein `*` markiert abweichende Treffer. Kein Export der tatsächlichen Werte in
den Suchindex und kein automatisches Laden oder Speichern eines Profils.

Die Liste beobachtet Settingrevisionen einschließlich ändern-und-zurück und
Modul-Lifecycle-Änderungen. Alte Trefferaktionen werden nach einem Neuaufbau
verworfen, statt einen inzwischen anders gefilterten Zeilenindex zu verwenden.
Zurück aus einer bestätigten Rücksetzung entfernt ein nun standardmäßiges
Setting aus der geänderten Ansicht. Such-/Ansichtszustand ist nur diese Ansicht,
keine globale oder persistente Benutzereinstellung.

## 3. Genau einen eingebauten Standardwert bestätigt übernehmen

Am Treffer **Standard** wählen. Die separate umgebrochene/paginierte Prüfung
zeigt Modul, Setting-ID/-Titel und erfassten aktuellen → eingebauten Standardwert.
Erst **Diesen Wert zurücksetzen** verändert genau dieses Setting.

- Das betroffene Modul muss **DISABLED** und fehlerfrei sein. Kein automatisches
  Ausschalten oder Fehlerreset, keine Aktivierung. Nach eigenem Ausschalten
  eine neue Prüfung öffnen; alte Lifecycle-Freigaben werden nicht wieder gültig.
- Nur die Revision dieses Settings und die globale Registry-Lifecycle-Revision
  werden für den Einzelreset erfasst. Auch Umschalten eines anderen Moduls
  invalidiert konservativ die Freigabe. Eine zwischenzeitliche Änderung dieses Werts – auch
  ändern-und-zurück – verwirft die Freigabe.
- Andere Settings dürfen inzwischen geändert werden. Sie werden weder
  zurückgesetzt noch mit einer alten Ansicht überschrieben. Das unterscheidet
  die Einzelprüfung ausdrücklich vom bisherigen Gesamtmodul-Reset, der weiter
  sämtliche Modulsettings erfasst und prüft.
- Die native Trefferzeile ist konservativer: noch vor Öffnen einer Prüfung
  invalidiert jede beobachtete Änderung des Modul-Settingbestands ihren alten
  Callback. Nach frischem Listenaufbau kann der Nutzer erneut ausdrücklich wählen.
- Client-thread-/Besitzer- und Einmaligkeitsregeln des bisherigen Resetplans
  bleiben erhalten. Der ausgewählte typisierte Standard wird vor Mutation
  validiert. Produktionsvalidatoren sind reine Typ-/Bereichsprüfungen; keine
  Isolation beliebiger fremder Validator-Callbacks mit Seiteneffekten.
- Die gemeinsame native Prüfung verwirft Bestätigung nach Resize, Entfernen/
  Zurück, beobachtetem Fokusverlust oder Welt-/Verbindungswechsel. Keine Zusage
  über unbemerkte physische OS-Ereignisse.
- Keine Timerdauer/-Restzeit, andere Settings/Favoriten, Sessionlisten, Tasten,
  Profil-/Quelldateien oder Zwischenablage werden durch den Resetplan verändert.
  Ein manuelles Fortschritts-/HUD-Setting kann natürlich der ausdrücklich
  gewählte zurückzusetzende Wert sein; kein automatisches Speichern.

Der bestehende Button **Standards prüfen** bleibt ein separater, unverändert
vollständiger Reset dieses Moduls. Beide Wege verlangen dieselben bewussten
Deaktivierungs-/Fehler-/Review-Grenzen und verwenden dieselbe Implementierung.

## Nachweise und Grenzen

Gemeinsam lokal bestanden: **142 Quellverträge, 44 CI-Auswahl-/Workflowverträge,
6 Launcher-Release-Quelltests** und `git diff --check`. Java25 und Minecraft sind
lokal nicht verfügbar. Gemeinsame ausführbare26.2/26.3-Verifikation **SUCCESS**:
[51437661547](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51437661547)
auf Implementierung `48627b2b69c78a7ea198a741153f7cb9633442f8`.
Alle **neun ausgewählten Jobs**, beide Builds, **alle zehn Core-Suiten**, je
**47 native Screens ×30 Frames /1.048 Weltassertions** und beide Linux-Launcher-
Produktionswelt-/isolierten Offline-Neustartpfade bestanden. Unbetroffene
Distribution übersprungen, nicht als neue Abnahme gezählt.

| Nachweis | 26.2 | 26.3 |
| --- | --- | --- |
| Build | 158947258730: SUCCESS | 158947258764: SUCCESS |
| Native Screens und Welt | 158947918296: SUCCESS | 158947918261: SUCCESS |
| Launcherwelt und Offline-Neustart | 158947918430: beide SUCCESS | 158947918297: beide SUCCESS |

Core-Job158946842956: **73.861 Core**,794 Timer,3.405 Combined,31 Visual,
22.556 Inventory,50.547 View,274.248 Milestone,775 Profile,228.232 Sound und
374.626 Environment-Verträge. Große Anteile sind generierte Richtlinien-/
Geometriekombinationen, keine unabhängigen Spielszenarien.

Der native Browsermarker und die47-Screen-/1.048er-Gesamtmarker wurden aus beiden
Runtime-Annotationen gelesen. Der frühere separate Browser-Weltmarker liegt
außerhalb beider Annotationstails; kein separat gelesener Volltext behauptet.
Das unbedingte Weltfixture auf genau diesem SHA lief vor den erfolgreichen
Gesamtläufen. Launcherbelege sind die erfolgreichen benannten GitHub-Schritte,
keine zusätzliche Marker-/Screenshotinspektion.
[Exakte maschinenlesbare Provenienz](../provenance/settings-browser.json).

Java-Verträge prüfen0–64 Settings, normalisierte Metadatensuche, keine
Werteindexierung, geänderte Mengen/stabile Reihenfolge/unveränderliche Listen,
Einzelreset/Peer-Erhalt, ABA/Lifecycle/Thread und abgelehnten dynamischen Standard.
Native Fixtures benutzen echte Screen-Handler mit isoliertem Wertefixture;
Weltfixtures benutzen das registrierte Status-HUD und exakte Profilsnapshots,
keine künstlich aufgerufenen Registryticks. Bildschirmtests sind synthetische
Eingaben und Software-Extraktion, keine physische Maus-/Tastatur-, Fokus-, DPI-,
Screenreader-, Pixel-/GPU-, Windows/macOS-, externe Server-, Account-, Signierungs-
oder Releaseabnahme. Gesamtclient und Launcher bleiben unvollständig.
