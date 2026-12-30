> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Published beta: 0.2.0-beta.1

> **Neuer Arbeitsstand:** echter [LiquidLauncher-UI-Fork](launcher/LIQUIDLAUNCHER-FORK.md) statt der alten Nova-Startoberfläche; [neue Ingame-ClickGUI](unknown-nova/CLICKGUI.md). [Fabric API164..170 für Minecraft26.3](FABRIC-API-COMPATIBILITY.md) ist als neue Testmatrix vorbereitet, noch nicht vollständig spielvalidiert. Historische Beta-Artefakte bleiben unverändert. Spectre-Basiswechsel erst nach Source-/Lizenzprüfung.

**Three public prereleases are available:** exact Minecraft26.2 and26.3 clients,
plus production launchers for Windows/Linux x86_64 and macOS Intel/ARM64.
[Downloads, installation and limits](BETA-RELEASE.md).
[Release CI52803497820: SUCCESS](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52803497820).
Immutable release source: `a8e2e30a3300fbe493f9bfacdf60959e1a0e920b`; later docs commits
are not replacement binaries. Both client build/distribution/runtime/world paths,
core/source checks, native launcher acceptance on Linux/Windows/Intel macOS, all
four production package targets and verified publication passed on that source.
The separate launcher UI-only job was skipped; native launcher jobs ran their
UI tests/builds. No skipped job is presented as fresh success.

Client scope remains54 canonical IDs/36HUD cards/372additive keys/35required
mixins/cap378, not54 completed donor ports. Targets:26.2/Loader0.19.3/API0.155.2+26.2
and26.3/Loader0.20.1/API0.169.0+26.3, Java25 for both. ARM64 production is cross-built
on Intel and final-DMG verified, not fresh native Apple Silicon runtime acceptance.
Unsigned/unnotarized; no self-update, physical/GPU/account/remote-multiplayer or
all-module-parity certification. Stable publishing remains blocked. Source,
notices and checksums accompany every release. Historical records below do not
override this verified release result or its limits.

## Historical implementation/evidence records

# Current migration batch: Auto Tool inventory and near-bed integrations

Six further behavior areas implemented under the same Auto Tool ID:36-slot
Dynamic selection, fixed hotbar anchor, guarded chained restoration, real
start/click/movement/rotation/breaking constraints, last-priority shared vanilla
SWAP arbitration, and bounded loaded-only near-bed gating. Defaults remain off;
Legacy/Meteor/Static never borrow from inventory.10 new fields;32 tool controls,
54 modules /36 HUD cards /276 additive keys /27 required mixins.

**Fixture`0eee203` /[run52410988777](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52410988777):
SUCCESS8/8selected.** Builds367/368 and368/368entries;140 native screens×30software
frames and2005 disposable-world assertions per target; both native launcher
install/world/update and network-isolated restart/world paths PASS. Final core/
standalone distribution skipped, not new passes. Affected core Combined1336371,
Inventory26653 and Profile2585 PASS`0bea724` with identical final core tree; both
standalone distribution probes PASS`072f485` with unchanged builder/client inputs.

**Every-module/every-setting migration remains unfinished.** SilentHotbar,
InfinityMiner, remaining donor inventory-scheduler/close/miss/travel settings and
full global layer-aware bed tracking remain absent. No physical-input/GPU-pixel/
external-server/public-release certification.429 source declarations still do not
mean429 completed ports; all-three completeness flags remain false.

[Implemented scope, exact checks, retained failures and limitations](unknown-nova/AUTO-TOOL-INVENTORY.md).

## Earlier selected batches (historical scope, not current validation)

# Current migration batch: Auto Tool donor selection and mining protection

Six substantive areas implemented together under the existing `auto-tool` ID:
Legacy/Meteor/LiquidBounce Dynamic/Static selection, enchantment scoring,
required-enchantment candidate policies, item/block/Silk filters, per-block delay
and quiet return/manual ownership, actual initial/continued anti-break hooks with
sneak/local combat gates. Legacy defaults remain unchanged.19 new fields,
22 Auto Tool settings;54 modules /36 HUD cards /266 additive keys /27 required mixins.

**Fixture code`cd1c506` /[run52392022749](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52392022749):
SUCCESS8/8selected.** Both production builds363/364 and364/364entries;
140 native screens×30software frames and1985 disposable-world assertions per
target; both native launcher install/world/update and network-isolated restart/
world paths PASS. Final core/distribution jobs SKIPPED, not new passes.
Combined282583 PASS`b31c1f8` with unchanged scoring/timing; Profile2535 PASS`33717fd`
with identical final core tree. Local234source/61policy/27affected launcher PASS.

**Not every module or every Auto Tool integration is complete.** LiquidBounce
inventory swaps/constraints, SilentHotbar and near-bed tracking plus Meteor
InfinityMiner integration remain missing. No physical-input, hardware-GPU,
external-server or release certification. Source catalogue still429 declarations,
38 candidate existing-ID overlaps and391 unported/unmapped entries, not completed ports.

[Detailed implemented scope, fixes, evidence and limits](unknown-nova/AUTO-TOOL-PARITY.md).

## Earlier migration batches (historical evidence, not current validation)

# Current migration batch: Zoom + Auto Respawn, not all modules complete

Existing partial modules expanded first: one Zoom ID now has legacy, Meteor-factor
and LiquidBounce-absolute-FOV models, donor easing/smooth exits, separate raw and
accumulated-wheel handling, cinematic/sensitivity, HUD and hand controls.
Auto Respawn adds an explicit immediate death-screen path sharing its delayed
one-attempt gate.13 new fields;54 modules /36 HUD cards /247 additive keys /
26 required mixins. No saved camera options are overwritten.

**Codeb81c054 /[run52381716191](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52381716191): SUCCESS8/8selected.**
Both builds360/361 and361/361 entries;140 native screens×30software frames and
1971 world assertions per target; both native install/world/update/network-isolated
restart paths PASS. View285525 PASS9df7099 (final core tree unchanged), Profile2423
PASS7d7289a (profile inputs unchanged). Final core/distribution SKIPPED; both separate
distribution probes passed7d7289a. Local230source/60policy/27affected-release PASS.

The pinned source declaration catalogue now records429 entries:20 Donut,170 Meteor,
239 LiquidBounce.38 have proposed existing-ID matches;391 are unported or unmapped.
This is not429 completed ports, nor a full mode/setting acceptance inventory.
**Every-module/every-feature migration remains unfinished.** Full Meteor Waypoints
and LiquidBounce NoFov integrations, larger unported source scope, physical input,
GPU-pixel and external-server acceptance are not claimed.

[Detailed implemented scope, limits and exact evidence](unknown-nova/ZOOM-RESPAWN-PARITY.md).
[Per-ID audit](unknown-nova/MODULE-PARITY-AUDIT.md) · [source catalogue](provenance/source-module-catalogue.json).

## Historical batch records (not new validation for current changes)

# Current scope: honest parity audit + Auto Totem / Fullbright expansion

**Not every registered module is a full three-client port.** All54 IDs now have an
explicit per-module status:30 original Nova instruments,17 partial/unreviewed donor
adaptations,5 validated pinned-Donut checklists and2 scoped, tested expansions.
No module is certified as containing every feature from all three clients.

This batch implements Donut's complete two-mode Auto Totem controller alongside
conservative mode, and Fullbright fixed/ramped Gamma,420/1337 Potion and Vanilla
block/sky/entity Luminance.12 added settings/profile keys (234 total), no new
module IDs or HUD substitutes. Optional Sodium/Meteor GPU-white backend and broader
Meteor/LiquidBounce totem policies remain explicitly unported, not silently complete.
Code35b1c1d /[run52334095490](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52334095490) SUCCESS8/8selected:
both builds357/358entries,140native screens×30frames,1954world assertions per target,
both native install/world/update/offline restart paths PASS.226source/27affected
launcher checks PASS. Two affected core suites pass at unchanged702e7cb core;
final core/distribution skipped. Earlier standalone26.3 distribution preparation
failure remains recorded, not silently turned into a pass.
[Per-module audit, exact features and limits](unknown-nova/MODULE-PARITY-AUDIT.md). Historical evidence below
belongs to its documented revisions, not to this new batch.

# Active batch: complete Triggerbot + Anchor Macro

Actual pinned Donut controller/settings/support-hook ports, not HUD counters.
54 modules /36 HUD cards /222 explicit additive keys. All14 settings per module,
shared named friends, required Vanilla input/prediction/confirmation hooks and
inventory/combat coordination implemented before combined checking. Local221
source/packaging checks PASS. Code d3aa852 /[run52319411614](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52319411614)
SUCCESS: both production builds,140 native screens ×30 frames,1934 world assertions
per target and both native install/world/update/offline restart paths PASS. Final
core/distribution skipped; all10 core suites and separate distribution probes passed
at documented unchanged/prior revisions. Synthetic hosted evidence, not physical input
or external-server acceptance.
[Feature inventory and honest validation scope](unknown-nova/COMBAT-PARITY.md). The previous Aim/Fly
results below do not validate this new batch.

# Current reference-parity batch: Aim Assist + Fly

Actual Donut dcbb34b behavior ports, not more HUD counters: all eleven Aim Assist
settings, targeting/visibility/weapon/smoothing behavior; Fly's client/hosted-server
permissions, save hook and restoration lifecycle. **52 modules /36 HUD cards /191
explicit additive keys**. Neither module starts enabled or bound.

**Validated code `3ae5e98`, [run52305306384](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52305306384): SUCCESS, all8 selected jobs PASS.**
Both26.2/26.3 builds,138screens×30frames and1893world assertions each, plus both
native launcher install/world and update/restart paths PASS. Core/distribution
jobs were skipped, not new passes. The identical core tree passed all10 suites
at07b8cde/run52303152810; that earlier run failed on the now-fixed SDL/GLFW import.
Local216 source/59 CI-policy/27 affected launcher release tests PASS.

[Feature checklist, prior failures and exact evidence](unknown-nova/AIM-FLY-PARITY.md). Missing donor
builders/Triggerbot call sites remain conditional/unexercised. Remote Fly cannot
grant server permissions. Physical input/pixels/GPU, external-server combat and
saved-world reload acceptance are not claimed. Other partial modules and full
reference-client parity remain unfinished.

## Previous reference batch: Freecam

The pinned standalone camera port was validated at93d2673/run52296060838:
both builds/distribution and136screens/1824world assertions per target, native26.2
PASS; that historical run remained FAILURE10/11 because native26.3 hit official
Java metadataHTTP403 before game. No unchanged retry or guard weakening.
The later Aim/Fly run above now passes both native targets. [Historical scope](unknown-nova/FREECAM-PARITY.md).

# Previous batch: six own-player survival/orientation modules (2026-12-05)

Added independent default-off Armor Condition, Air Supply, Effect Timers, Heading
HUD, Recovery Position and Attack Cooldown: **49 modules /36 HUD cards /175
explicit additive profile keys**. Own bounded data only, no scans/gameplay actions
or automatic persistence;24 new explicitly reviewed upgrade keys. All six
implemented before combined testing. Local206/155/58PASS. At a2150f1:core204143
combined checks, both builds/distribution/native install-world+update-restart PASS.
Screen-fixture correction65b80bb/run52168682978:both135screens×30frames PASS;
core/distribution/native-world and separate world steps correctly skipped there. [Behavior/limits](unknown-nova/SURVIVAL-MODULES.md).

# Previous batch: six NEW item/location modules (2026-12-05)

Added Food Info, Enchantment HUD, Held Container Summary, Ammo Reserve, Item Use
HUD and Chunk Position as independent default-off/unbound canonical modules.
**43 modules /30 HUD cards /151 additive profile keys** (24 new explicit-only
upgrade keys). Bounded own received items/position, shared HUD placement/privacy,
no world scans, inputs, inventory actions or automatic persistence. All six
implemented before combined checks. Local202/155/57 tests PASS. Exact18bc32b
CI52139599440: both builds/runtimes/native launcher-world PASS (129 screens×30
frames,1705 world assertions per runtime). Core/distribution skipped on that
fixture-only correction; their implementation-commit06170e2 jobs PASS. [Behavior/limits](unknown-nova/ITEM-MODULES.md).

# Previous batch: six bounded utility session tools (2026-12-05)

Implemented copied-slot stack distributions, aggregate eligible mapping ticks,
separately reviewed timer laps, nominal received-clock milestones, FPS-report
percentiles and own received-latency summaries. Existing six utility modules,
activation windows/default HUDs,37modules /24HUD cards /127profile keys unchanged.
No extra world reads, input generation, pings, export or persistence. All six
implemented before combined testing. Exact `2f52c42` / run51958854514:
Combined203905; both builds/JAR checks,123screens ×30frames /1627world assertions,
native26.3 and distribution26.2 PASS. Local198/155/56PASS. **Run FAILURE:9/11 jobs**;
native26.2 metadataHTTP403 and distribution26.3 preparation failure (cause unconfirmed),
with downstream steps skipped. Rerun refused. See `provenance/utility-sessions.json`. [Behavior/limits](unknown-nova/UTILITY-SESSIONS.md).

# Previous batch: six frozen waypoint-set analyses (2026-12-05)

Implemented dimension census, inclusive enclosing bounds/exact volume,
centroid/RMS spread, exact closest and farthest XYZ pairs, and open stored-order
polyline totals. One frozen64-point snapshot; explicit source-dimension scope,
stable-ID pair ties, no target/order changes, route planning or world reads.
**37 modules /24 HUD cards /127 additive profile keys** unchanged. All six
implemented before combined checks. Exact `bfe0c6f` / run51952977657: both target
builds,110screens ×30frames /1555world assertions and distribution checks PASS;
ViewContracts284716, local194/155/55PASS. **10/11 jobs passed; run FAILURE**:
native26.3 descriptor preparation hit GitHub metadata HTTP403 rate limit; its
install/world/offline steps did not run. Native26.2 passed. Rerun/dispatch denied.
Evidence and remaining gate: `provenance/waypoint-sets.json`. [Behavior/limits](unknown-nova/WAYPOINT-SETS.md).

# Previous batch: six manual waypoint geometry tools (2026-12-05)

Implemented two-point measurement, negative-safe midpoint copies, Vanilla-bearing
offsets, nearest global XZ grid copies, inclusive cuboid dimensions/exact volume
and captured own-position line-segment projection. Explicit paged reference
selection preserves the active target; creation requires separate one-shot review.
**37 modules /24 HUD cards /127 additive profile keys** remain unchanged; no new
settings, scans, gameplay actions, export or persistence. All six implemented
before combined checks. Exact `26e8f20` / run51836049502: **11/11 selected jobs PASS,
no skips**, ViewContracts265623, both103screens ×30frames /1481world assertions,
distribution and native production-world/offline paths. Local190/155/54PASS.
Evidence: `provenance/waypoint-geometry.json`. [Behavior/limits](unknown-nova/WAYPOINT-GEOMETRY.md).

# Previous batch: six practical adventure tools (2026-12-05)

Implemented single-pass six-type item reserves, nominal XP goals, bounded weather
signal journal, own mount trip meter, bow draw guide and reviewed manual odometer
checkpoints. **37 modules /24 HUD cards /127 additive profile keys**. Existing
defaults preserved, numeric details frozen and session-only, no automation/export.
All six implemented before combined checks. Validated exactd658731 via run51818017131:
**all11 selected jobs PASS/no skips**, Combined190495/Profile2249, both90screens
×30frames /1422world assertions, distribution and native world/offline paths.
Local186/155/53 checks pass; exact scope in `provenance/adventure-tools.json`.
[Behavior/limits](unknown-nova/ADVENTURE-TOOLS.md). [Whole-project progress](PROJECT-PROGRESS.md): no defensible overall
percentage until the full remaining scope and acceptance gates are inventoried.

# Previous batch: six opt-in field session tools (2026-12-05)

Implemented target observation windows/distances, per-hand cooldown activity,
fall episodes, bounded glide travel, inventory type gain/loss totals and own-hook
observation summaries in the existing six field modules. **37 canonical modules,
24 HUD cards,120 explicitly additive profile keys**. Six new options default off;
frozen read-only details, no automation/IO/new mixin or alias modules. All six
preceded combined checks. Validation completed at962773e: run51786900804
SUCCESS, nine selected jobs (standalone distribution intentionally skipped),
Combined160235, both78 screens ×30frames /1411world assertions and both native
world/offline paths. Profile2228 passed the first attempt on unchanged profile
sources; local182/155/53 checks pass. Prior failed attempt and exact boundaries
remain documented in `provenance/field-sessions.json`.
[Behavior and limits](unknown-nova/FIELD-SESSIONS.md). Historical proof below keeps its original scope.

# Previous batch: six passive field modules (2026-12-05)

Target HUD, Held Cooldowns, Fall Monitor, Glide HUD, Inventory Delta and Fishing
HUD are implemented independently, default-off/unbound: **37 canonical modules,
24 HUD cards, 114 additive profile keys**. All six preceded combined testing.
**Run 51776422464 SUCCESS, all 11 selected jobs** at `5b7b480`: both exact-target
builds/JAR verifiers, 72 screens × 30 frames and 1,399 world assertions per target,
both distribution probes and Linux native
production-world/network-isolated offline restarts. Four selected JVM suites
also passed (not all ten). Presentation-only fixture follow-up 51777939126 also
SUCCESS, all 8 selected jobs, unchanged production code; core/distribution skipped
there. No automation, new mixin/dependency or release claim.
[Behavior and test boundaries](unknown-nova/FIELD-INSTRUMENTS.md). Historical results below keep their exact scope.

> **Previous client-module batch:** Item Counter, XP HUD, Weather HUD, Mount HUD,
> Bow Charge and Movement Odometer are implemented, independently default-off
> and unbound. Registry31 / HUD editor18 / explicit additive profile keys89.
> [Behavior, limits and exact validation](unknown-nova/ADVENTURE-INSTRUMENTS.md).
> Both26.2/26.3 standalone builds/runtime PASS:66 screens and1338 world
> assertions each. Native launcher-world plus offline restarts also PASS; run51766858101
> SUCCESS, all8 selected jobs. No release/physical acceptance claim. Historical results below retain their original25-module scope.

# Aktueller Sechserblock: verlässlicher Java25-Katalog für den Launcher

Der Release-Builder verwendet den offiziellen GitHub-Releasekatalog desselben
bereits erzwungenen Temurin25-Repositories statt des mit HTTP403 blockierten
Adoptium-API-Endpunkts. Sechs zusammen implementierte Funktionen: ein stabiler
Release-Snapshot/optionaler Tag, exakte fünf JRE-Plattformen, validierte
Digest-/offizielle Sidecar-Pins, expliziter replaybarer Java-Lock plus Bytebericht,
begrenzter HTTPS-/Retry-Pfad und stagingbasierte No-Clobber-Bundle-Erstellung.
Schema2/vier verwaltete Dateien, Runtime-Prüfungen,25 Clientmodule/65 additive
Profilfelder bleiben unverändert. Keine Veröffentlichung oder Fremddatenlöschung.

**Java-Metadatenblocker in echten Pfaden behoben:**
[51760024041](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51760024041)
auf `b06e73cf380eb596d9f909f38888f3df95d2a999` **SUCCESS, alle acht ausgewählten
Jobs**: beide26.2/26.3-Standardbuilds/JAR-Grenzen, beide echten Distributions-
Installer-/Offline-Probes sowie beide Linux-Launcher→Produktionswelt-/netzwerk-
isolierten Offline-Neustartpfade PASS. Vier neue Katalogmarker gelesen:
ein offizieller Release und identischer Lockhash. Core/separate Standalone-
Runtime absichtlich SKIP, keine neuen60-Screen-/1.273-Welt-Zahlen daraus.

Lokale **155 Launcher-Python (davon27 Builder),170 Client-Quell-/53 CI-Auswahl-
und153 Node-Tests**, UI-Build und Audit mit0 Findings PASS. CI deckte einen
Python-Recursion-Unterschied auf: jetzt explizite64er-Nestinggrenze vor Parsing.
Zusätzliche Auditkorrektur: Dev-jsdom27.0.1/parse58.1.1, Gate nicht abgesenkt.
**Separate Drei-OS-Matrix ebenfalls SUCCESS:**
[51760798007](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51760798007)
auf `5d01849cdc938a2c99bd732f1ed54b4d15c0a187`: alle vier ausgewählten Jobs,
inklusive Windows/macOS/Linux-Audit-/Test-/Native-/Debug-Paketpfaden PASS.
Builder-/Client-/Weltfixture-Quellbytes gegenüber dem Weltlauf unverändert; getrennte
Commits/Scopes dokumentiert. Frühe Fehl-/Abbruch-/Skip-Läufe bleiben solche. [Bedienung/Grenzen](launcher/JAVA-CATALOG.md) ·
[Exakte Teilbelege](provenance/launcher-java-catalog.json). Gesamt-/Konto-/physische-/Signierungs-/Releaseabnahme
bleibt offen.

---

# Aktueller Sechserblock: passive In-World-Anzeigeoptionen

Zusammen implementiert: eigene Lebens-Prozentwarnung, Effektklassenfilter,
lokale Angriffsladung, TNT-Abstandswarnung, optionale Blickblockdetails beim
Vanilla-Abbau und Chunk-/Abschnitts-/Chunk-intern-Koordinaten. Bestehende Defaults
bleiben erhalten: neue Werte0/false, weiter25 Module und12 Layoutkarten, jetzt
**65 explizit additive Profilfelder**. Keine Aktion, kein zusätzlicher Scan,
Mixin, automatisches Laden/Speichern oder Aktivieren. Blickziel ist ausdrücklich
kein bestätigtes Abbauziel; Nähe keine Explosions-/Schadensprognose.

**Standalone bestanden, Gesamtlauf nicht grün:**
[51681422859](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51681422859)
auf `924a8d7541977b5fd6a4bb578af39153b8a508ca`: beide26.2/26.3-Builds und
je **60 native Screens ×30 Softwareframes /1.273 Weltassertions** PASS,
einschließlich ausgeführtem neuen Sechs-Optionen-/Profilkopie-Marker beider Targets.
Sechs ausgewählte Jobs PASS, beide Launcher-Jobs FAIL: **Adoptium-Java-Metadaten
HTTP403** beim Descriptorbau, vor Installation/Spiel/Offline-Neustart. Kein neuer
Launcher-/Offline-/Distributionnachweis, keine Download-/Prüfschutzabsenkung.
Core im finalen Fixturelauf SKIP; identischer Core-Teilbaum im ersten Lauf
51680012714 / Job159753076186: **219.677 View-/274.248 Milestone-/2.048
Profilchecks** PASS, nicht sieben weitere Suiten. Lokal **170 Quell-/50
CI-Auswahl-/6 Release-Quelltests** PASS. Keine physische/GPU-/Pixel-/Cross-OS-
oder Releaseabnahme. Historische Belege unten gelten nur für ihre alten Stände.
[Bedienung und Grenzen](unknown-nova/PASSIVE-DISPLAY-OPTIONS.md) · [Exakte Teilbelege/Blocker](provenance/passive-display-options.json).
Gesamtprojekt weiterhin unvollständig.

---

# Unknown Nova

**Neu: sechs HUD-Workflow-Tools** unter **HUD Layout → Werkzeuge**: Karten direkt
suchen, nur Auswahl als Muster zeigen, X/Y-Editor direkt öffnen, X/Y/XY-Prozente
separat geprüft kopieren, nur Positionsstandards geprüft zurücksetzen sowie
revisionsgebundenes Undo/Redo mit ABA-Schutz. Weiter **25 Module /12 Layoutkarten /
59 Profilfelder**, keine neuen Keys, Aktivierung, automatische Datei-/Clipboard-
Aktion oder Live-Telemetrie durch die Tools.

Gemeinsam26.2/26.3 grün: je **60 native Screens ×30 Softwareframes /1.265
Weltassertions**, beide Builds und beide Linux-Launcher-Produktionswelt-/Offline-
Neustarts. Drei Core-Suiten auf unverändertem Core zuvor bestanden:88.740 View-/
274.248 Milestone-/1.555 Profilchecks. Beide Distribution-Probes im separaten
Packaginglauf bestanden; keine erneuten finalen Core-/Distribution-Pässe behauptet.
Lokal166 Quell-/49 CI-Auswahl-/6 Release-Quelltests. Endliches JAR-Budget256→320
mit Grenztests, weiterhin16MiB/Namespaces/Pfade/Mixins/Testcode-Schutz; Smoke-
Budget120→180s bei weiterhin30 Frames je Screen. Keine physische/GPU-/Cross-OS-/
Releaseabnahme, Gesamtprojekt unvollständig.
[Bedienung und Grenzen](unknown-nova/HUD-WORKFLOW.md) ·
[Exakte Belege](provenance/hud-workflow-tools.json).

**Vorheriger Layoutkarten-Block:**

**Neu: alle sechs Utility-Karten im gemeinsamen HUD-Layout** – jetzt **12 statt6
Karten**, weiter **25 Module /59 Profilfelder**, keine neuen Keys. Inventory
Summary, Keystrokes, Session Timer, World Clock, FPS HUD und Connection HUD nutzen
vorhandenes Drag/Nudge/Snap/Undo und dieselben numerischen Positionen. Optionale
Details erscheinen als explizite **MUSTER**, nicht als Live-Spielerdaten. Pending
Drags lehnen Darstellungs-/Positions-/Snapziel-Änderungen inklusive ABA ab.

Gemeinsam26.2/26.3 grün: beide Builds, je **57 native Screens ×30 Softwareframes /
1.251 Weltassertions**, beide Linux-Launcher-Produktionswelt-/Offline-Neustarts.
Drei ausgewählte Core-Suiten bestanden im Erstlauf auf danach unverändertem Core:
60.553 View-/274.248 Milestone-/1.555 Profilchecks; final nicht erneut ausgeführt.
Eine Inventar-Beobachtungsrace der26.3-Fixture wurde vor dem grünen Gesamtlauf
synchronisiert, ohne Runtimeänderung oder Lockerung der36-Lesegrenze. Lokal161
Quell-/48 CI-Auswahl-/6 Release-Quelltests. Separate Distribution nicht neu geprüft;
keine physische/GPU-/Cross-OS-/Releaseabnahme, Projekt unvollständig.
[Bedienung und Grenzen](unknown-nova/UTILITY-MODULES.md) ·
[Exakte Belege](provenance/utility-layout.json).

**Vorheriger Utility-Erweiterungsblock:**

**Neu: sechs Utility-Erweiterungen**, weiter25 Module: optionale Hotbar-/Hauptteil-
Summen, eigener Bewegungszustand, Menü-/Fokus-Zeitregeln, nominale Weltphase,
maximal60 FPS-Tickreports mit Min/Mittel/Max und eigene Latenzschwelle. Sieben
Default-erhaltende Settings, Profilfelder52→**59**, ausschließlich explizite
geprüfte neue Profilkopie. Keine neuen Gameplay-/Netzwerkaktionen.
Gemeinsam26.2/26.3 grün: **56.908 Combined-/1.555 Profil-Core-Checks**, beide Builds,
je **57 native Screens ×30 Softwareframes /1.195 Weltassertions** und beide Linux-
Launcher-Produktionswelt-/Offline-Neustartpfade.157 Quell-/47 CI-Auswahl-/6 Release-
Quelltests lokal. Distribution-Probes/andere acht Core-Suiten nicht neu ausgeführt.
Keine physische/GPU-/Cross-OS-/Releaseabnahme; Projekt unvollständig.
[Bedienung und Grenzen](unknown-nova/UTILITY-MODULES.md) ·
[Exakte Belege](provenance/utility-extensions.json).

**Vorheriger Modulblock:**

**Neu: sechs echte eigenständige Utility-Module** – Inventory Summary,
Keystrokes, Session Timer, World Clock, FPS HUD und Connection HUD. Alle
standardmäßig aus/Hotkey unbelegt, eigene numerische HUD-Positionswerte,
F1/Nova-Privacy/Clipping, keine Gameplay-/Netzwerkaktionen. Jetzt**25 Module**.
Profile:34→**52 additive Felder** (12 Positionen +6 Favoriten); alte Profile nur
bewusst als neue geprüfte Kopie ergänzen, keine Auto-Migration/Aktivierung.
Beide26.2/26.3 grün:7.338 Combined-/840 Profil-Core-Assertions, beide Builds,
je57 native Screens ×30 Frames /1.182 Weltassertions, beide Linux-Launcher-
Produktionswelt-/Offline-Neustarts und Distribution-Probes. Lokal154 Quell-/47
CI-Auswahl-/6 Release-Quelltests. Keine physische/OS-/Releaseabnahme; kein neuer
Donor-Komplettport. [Bedienung, Grenzen und Belege](unknown-nova/UTILITY-MODULES.md).

**Vorheriger Sechserblock – lokale Respawn-Versuche:** normalisierte Mehrwortsuche,
kombinierte Todpunkt-Ergebnis-/Fehlende-Position-Ansichten, volle eingefrorene
Details, separat geprüfter Filterexport, bestätigtes Eintragsentfernen und
Historienleeren mit Todpunkt-/Zielwahl-/Anfragezählererhalt. Keine Server-Erfolgs-
oder Todesgrundbehauptung, keine zusätzlichen Respawn-Anfragen. Weiter19 Module/
34 additive Profilfelder. Gemeinsame26.2/26.3-Prüfung grün:6.853 generierte Combined-
Core-Assertions, beide Builds, je51 native Screens ×30 Frames /1.124 Weltassertions
und beide Linux-Launcher-Produktionswelt-/Offline-Neustartpfade. Lokal150 Quell-/
46 CI-Auswahl-/6 Release-Quelltests. Keine physische/OS-/Releaseabnahme, Projekt
unvollständig. [Bedienung und Belege](unknown-nova/RESPAWN-HISTORY-TOOLS.md).

**Vorheriger Sechserblock – Sound-Historie:** normalisierte Mehrwortsuche,
neu/ID/eingefrorene Distanzsortierung, vollständige eingefrorene Ereignisdetails,
separat geprüfter Filterexport, bestätigtes Eintragsentfernen und bestätigtes
Historienleeren mit HUD-/Regelerhalt. Weiter19 Module/34 additive Profilfelder.
Beide26.2/26.3-Builds, je49 native Screens ×30 Frames /1.089 Weltassertions und
beide Linux-Launcher-Produktionswelt-/Offline-Neustartpfade grün.233.399 Sound-
Core-Assertions auf unverändertem Core vor Weltfixture-Bestätigungskorrektur;
146 Quell-/45 CI-Auswahl-/6 Launcher-Release-Quelltests lokal bestanden.
Sechs Funktionen vor gemeinsamen Tests ist der neue Arbeitsrhythmus.
Keine Akteurs-/Basiserkennung, physische/OS-/Releaseabnahme; Projekt unvollständig.
[Bedienung und exakte Belege](unknown-nova/SOUND-HISTORY-TOOLS.md).

**Vorheriger Einstellungs-Dreierblock:** Setting-ID/Titel suchen, nur Abweichungen
vom eingebauten Standard ansehen und genau einen Wert separat bestätigt
zurücksetzen. Treffer öffnen den vorhandenen Editor; andere Settingänderungen
bleiben beim Einzelreset erhalten. Weiter19 Module/34 additive Profilfelder.
Gemeinsam26.2/26.3 grün: alle zehn Core-Suiten, beide Builds, je47 native Screens
×30 Frames /1.048 Weltassertions und beide Linux-Launcher-Produktionswelt-/Offline-
Neustartpfade. Lokal142 Quell-/44 CI-Auswahl-/6 Launcher-Release-Quelltests.
[Bedienung und genaue Nachweisgrenzen](unknown-nova/SETTINGS-BROWSER.md).

**Vorheriger Wegpunkt-Dreierblock:** Koordinaten duplizieren, versetzte Kopien
und nominale Overworld-/Nether-X/Z-Kopien. Immer neue Namen/IDs, separate volle
Quellen-/Ergebnisprüfung und einmaliges Anhängen; Original/Ziel behalten.
Keine Portalvorhersage, Teleports oder neuen Profileinstellungen. Weiter19 Module/
64 RAM-Punkte/34 additive Profilfelder. Gemeinsame26.2/26.3-Prüfung grün: beide
Builds, je46 native Screens ×30 Frames /1.024 Weltassertions und beide Linux-
Launcher-Produktionswelt-/Offline-Neustartpfade. Lokal137 Quell-/44 CI-Auswahl-/6
Launcher-Release-Quelltests bestanden; keine physische/OS-/Releaseabnahme.
[Bedienung und Belege](unknown-nova/WAYPOINT-TOOLS.md).

**Vorheriger Progress-HUD-Dreierblock:** Größe50–200 %, drei feste Akzentpaletten
und0–100 % relative Paneldeckkraft; gleicher Renderer und begrenzte Geometrie
in Live-HUD und beiden Vorschauen. Standards unverändert, Größen-ABA verwirft
unfertige Gesten. Weiter19 Module/drei Timer, jetzt34 ausdrücklich additive
Profilfelder statt31; alte Profile nur über bewusste Ergänzungsprüfung.
Gemeinsam26.2/26.3 grün: beide Builds, je45 native Screens ×30 Frames /987
Weltassertions sowie beide Linux-Launcher-Produktionswelt-/Offline-Neustartpfade.
Betroffene Timer-/Milestone-/Profilverträge und lokal132 Quell-/43 CI-Auswahl-/6
Launcher-Release-Quelltests bestanden; keine physische/OS-/Releaseabnahme.
[Bedienung, Profilkompatibilität und Belege](unknown-nova/PROGRESS-APPEARANCE.md).

**Vorheriger Watch-Dreierblock:** Such-/Profilzustandsansichten, separat bestätigte
Entfernung eines erfassten Listeneintrags mit Erhalt fremder Ereignisse und
bestätigtes Leeren des Profilverlaufs. Weiter19 Module/32 RAM-Einträge/64 Ereignisse/
31 additive Profilfelder, keine automatische Identitätsabfrage oder Persistenz.
Gemeinsame26.2/26.3-Verifikation grün: beide Builds, betroffene Core-Suiten,
je44 native Screens ×30 Frames /971 Weltassertions und beide Linux-Launcher-
Welt-/Offline-Neustartpfade bestanden.
[Bedienung und genaue Belege](unknown-nova/WATCH-MANAGEMENT.md).

**Vorheriger Modul-Tasten-Dreierblock:** exakte Vanilla-/Nova-Konfliktpartner lesen,
Suche mit Konflikt-/Belegt-/Unbelegt-Ansichten kombinieren und genau eine erfasste
Nova-Taste separat bestätigt lösen. Weiter19 Module/31 additive Profilfelder,
Belegung weiter in Vanilla-Optionen statt Nova-Profilen. Gemeinsam für26.2/26.3
grün: alle zehn Core-Suiten, beide Builds, je44 native Screens ×30 Frames /959
Weltassertions und beide Linux-Launcher-Welt-/Offline-Neustartpfade.
[Bedienung und genaue Belege](unknown-nova/BINDING-TOOLS.md).

**Vorheriger Timer-Dreierblock:** begrenzte ±60-s-Restzeitkorrektur ohne Dauer-
änderung oder Autostart, separat bestätigte Vorgabenkopie nur auf pausierte Ziele
und paginierter16-Einträge-RAM-Ablaufverlauf mit bestätigtem Leeren/Weltcleanup.
Weiter drei Timer/19 Module/31 additive Profilfelder. Gemeinsame26.2/26.3-
Verifikation grün: je44 native Screens ×30 Frames /950 Weltassertions, beide
Linux-Launcher-Welt-/Offline-Neustartpfade und drei betroffene Core-Suiten bestanden.
[Bedienung und genaue Belege](unknown-nova/TIMER-TOOLS.md).

**Vorheriger Sound-Regel-Dreierblock:** passive konkrete Sound-ID-Prüfung ohne
Cooldownverbrauch, Hinweise auf vollständig durch frühere Muster überdeckte Regeln
und separat bestätigte Entfernung einer erfassten stabilen Regel-ID. Dieselbe
16-Regeln-RAM-Liste, keine neuen Module/Profileinstellungen. Für26.2/26.3 gemeinsam
mit je44 nativen Screens ×30 Frames /934 Weltprüfungen sowie beiden Linux-Launcher-
Welt-/Offline-Neustartpfaden grün; ABA-Callback-Neuaufbau korrigiert.
[Bedienung, Grenzen und genaue CI-Belege](unknown-nova/SOUND-DIAGNOSTICS.md).

**Vorheriger Wegpunkt-Dreierblock:** stabile Erstellung-/Namens-/Entfernungsansicht,
explizites Bearbeiten vorhandener Punkte mit gleicher ID und bestätigtes
Aufräumen der aktuellen Dimension. Dieselben RAM-64-Punkte/19 Module, keine
neuen Profileinstellungen. Für26.2/26.3 gemeinsam mit je44 nativen Screens ×30
Frames /902 Weltprüfungen und beiden Linux-Launcher-/Offline-Neustartpfaden grün.
[Bedienung, Löschumfang und CI-Nachweise](unknown-nova/WAYPOINT-MANAGEMENT.md).

**Vorheriger Diagnose-Dreierblock:** geladener Vanilla-Zielblock mit Kontext-/
Reichweitengrenzen, eigene Luft-/lokale Feuerticks mit Hungerwarnung und optionale
Lichtraster-Extrempositionen im unveränderten 27-Positionen/Tick-Scan. Alle vier
Settings standardmäßig aus; 31 ausdrücklich ergänzbare Profilfelder, weiter
19 Module. Beide Ziele mit je 44 nativen Screens ×30 Frames / 884 Weltprüfungen
und beiden Linux-Launcher-/Offline-Neustartpfaden verifiziert.
[Bedienung, Grenzen und genaue CI-Belege](unknown-nova/DIAGNOSTIC-DISPLAYS.md).

**Vorheriger Gameplay-Dreierblock:** optional weiches Hineinzoomen, eigene
Ausrüstungs-Haltbarkeit und TNT-Zündzeitpriorität im vorhandenen Framework.
[Bedienung, explizite Profilergänzung und CI-Nachweise](unknown-nova/GAMEPLAY-DISPLAYS.md).

**Vorheriger Dreierblock:** erfasster Modul-Standardreset, schreibgeschützter
Vergleich gespeicherter Profile und revisionsgeprüfte Speicher-/Löschaufträge.
[Bedienung, Grenzen und gemeinsame CI-Nachweise](unknown-nova/PROFILE-REVIEWS.md).

**Neuer verifizierter Dreierblock:** Vanilla-Modul-Tasten (standardmäßig unbelegt),
Workspace-Statusfilter/stabile Sortierung und separate erfasste Profil-Ladeprüfung.
[Bedienung und CI-Nachweise](unknown-nova/WORKSPACE-TOOLS.md).
Gesamtzusammenführung/Launcher weiterhin unvollständig, keine Produktionsfreigabe.

**Richtungsänderung: unabhängiger modularer Neubau, ohne die bisherige Clientbasis.**

Auf Nutzerwunsch wurden die alte Clientimplementierung samt Assets/Tests und der gemischt hergeleitete Donut-Referenzbaum aus dem aktiven Checkout gelöscht. Der Donut-Quellstand wurde anschließend vom Nutzer erneut als ZIP hochgeladen und liegt nun ausschließlich als geprüfte Referenz vor, nicht als Projektbasis. Git-Historie und bereits veröffentlichte Releases wurden nicht umgeschrieben; sie sind **keine empfohlene Installation des neuen Clients**.

## Aktuell: drei zusammenhängende Sitzungswerkzeuge

**Sound-Regel-Editor mit Prioritäten**, **geordneter Sound-Regeltransfer** und
**Beobachtungslistentransfer** gemeinsam implementiert: separate eingefrorene
Vorschau/Bestätigung, atomar anhängen, eigene begrenzte Clipboardformate,
keine Aktivierung oder importierten Profil-/Staff-Behauptungen. Weiter 19
kanonische Einträge und unverändertes Profillayout. Lokal 95 Quell-/42
CI-Auswahltests grün. [CI 50461700741](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50461700741):
**8 ausgewählte Jobs grün**, beide Builds, je **38 native Screens / 785
Welt-Assertions**, beide Linux-Launcher→Welt-/Offline-Neustartpfade. Core-Verträge
separat grün dokumentiert; unveränderte Core-Suiten/unbetroffene Distribution
zuletzt übersprungen. Gesamtprodukt/Launcher weiterhin nicht vollständig.
[Bedienung/Formate](unknown-nova/SESSION-TOOLS.md), [Nachweise](provenance/session-tools.json).

## Vorheriger Block: Auto-Respawn-Verlauf und optionaler Tod-Wegpunkt

Bestehendes Auto Respawn erweitert, kein neues Modul: maximal 16 lokale Versuche
im RAM; default-off Tod-Wegpunkt vor der normalen Anforderung, kollisionsfreies
Anhängen ohne Zielwechsel. Native Verlaufsliste mit explizitem Kopieren und
vorhandener separater Wegpunktprüfung/-bestätigung; Weltwechsel leert Verlauf,
Modul-Aus erhält ihn. **Versuch ist keine Serverbestätigung**, Position ist die
erste empfangene Totposition, kein Treffer-/Killernachweis. Neue boolesche
Profileinstellung mit explizitem 22-Feld-Upgrade; keine Positionspersistenz.
[CI 50396525086](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50396525086):
**9 ausgewählte Jobs grün**, 3.405 Combined-/316 Profilverträge, beide Builds,
je 35 native Screens × 30 Frames / 746 Welt-Assertions, beide Linux-Launcher→Welt-
und netzwerkisolierte Offline-Neustartpfade. Lokal 91 Quell-/41 CI-Auswahltests grün;
unbetroffene Distribution nicht erneut gestartet. Keine Gesamtfreigabe.
[Bedienung/Grenzen](unknown-nova/README.md), [Nachweise](provenance/respawn-history.json).

## Gesamtstatus: nicht vollständig

**Weder sind Donut, Meteor und LiquidBounce vollständig kombiniert, noch ist der Launcher vollständig fertig oder freigegeben.** 19 kanonische Feature-Implementierungen auf eigener Nova-Basis sind überwiegend Teilumfänge, keine drei vollständig integrierten Clients. Noch große Funktionsblöcke fehlen: [Modul-Arbeitsliste](provenance/module-worklist.json). Der LiquidLauncher-basierte Launcher besitzt eigene implementierte Teilpfade; der neue Linux-Pfad installiert/startet inzwischen beide Zielversionen bis in echte Wegwerf-Welten, aktualisiert einen unveröffentlichten Testdescriptor und startet anschließend netzwerkisoliert offline neu ([10/10 CI-Jobs](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49869170470)). Lokaler CI-Transport und separate Testbegleitmod, keine veröffentlichte Distribution oder Gesamtfreigabe. Windows-/macOS-Spielstarts der neuen Basis, 26.3-Modpacks, echte Konto-/Hardware-/Signierungsabnahmen und weitere Produktfunktionen bleiben offen: [Launcherstatus](launcher/STATUS.md). Grüne Teil-CI ist keine Gesamtfertigmeldung.

## Aktuell

- **Auto Replenish erweitert:** optional vorhandene Offhand-Stapel sowie leere Hotbar-Slots aus höchstens neun beobachteten RAM-Vorlagen; beide Optionen **standardmäßig aus**. Exakte Komponenten, keine unbekannte Slottyp-Inferenz, aktiver Slot weiter geschützt, GUI/Fokus/Welt/Disable verwirft Vorlagen; Use-Eingabe sperrt Aktionen, Drop/Handtausch löscht Vorlagen und sperrt beide Inventarautomatiken. Derselbe einzelne SWAP-Pfad und Ein-Aktions-Budget, Totem-Priorität bleibt. Zwei neue Profilkeys ausdrücklich mit `false` ergänzbar, keine Itemdaten gespeichert. [Bedienung/Grenzen](unknown-nova/README.md), [Nachweise](provenance/replenish-modes.json): [Weltlauf 50385767962](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50385767962), alle 8 ausgewählten Jobs grün, beide Builds, je 34 native Screens/731 Weltassertionen und beide Launcher-Welt-/Offline-Neustartpfade; unveränderter Core aus Lauf 50384525542: 22.556 Inventar-/312 Profilverträge. 88 Quellprüfungen. Kontrolliertes Server-Leeren ist Testfixture, keine natürliche Verbrauchs-/Totem-Pop-/physische Eingabe-/Gesamtfreigabe.

- **Block ESP / Amethyst zusammengeführt:** derselbe Eintrag `amethyst-scanner` hat jetzt zusätzlich **standardmäßig ausgeschaltete Lager-, ausgewählte Erz- und Spawnergruppen**. 14 Fundarten, sieben Listenfilter, ein gemeinsames 128-Positionen-Tickbudget/32-nächste-Funde-Limit und bestehender Tiefentest-Renderer; kein zweiter Scanner und keine Inhalts-/Basis-/Durch-Wand-/verdeckte Serverdaten-Garantie. Nicht-Amethyst-Funde nutzen Kopieren und den bestätigten Wegpunktpfad. Drei neue Profilfelder können ausdrücklich mit `false` ergänzt werden; normales Laden bleibt strikt. [Bedienung/Grenzen](unknown-nova/README.md), [Nachweise](provenance/block-esp.json): [Lauf 50361510914](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50361510914), alle 9 ausgewählten Jobs grün; 295 Profil-/367.822 synthetische Umwelt-/Scannerassertionen, beide Builds, je 34 native Screens/616 Weltassertionen und beide Launcher-Welt-/Offline-Neustartpfade. Weiterhin 19 kanonische Teileinträge; keine Gesamtfreigabe.

- **Fundlisten → Wegpunkte:** Amethyst-Funde und positionierte Sound-Verlaufzeilen haben jetzt **Wegpunkt …** → vorhandene fünf vorausgefüllte Koordinatenfelder → **Prüfen → Bestätigen**. Erfasster Fund statt beweglichem Listenindex; negative Soundpositionen werden korrekt abgerundet. Keine automatische Anlage/Zielwahl, keine Clipboard-/Profil-IO; Quellen-/Welt-/Sitzungsgrenzen geprüft. [Bedienung](unknown-nova/README.md), [Nachweise/Grenzen](provenance/observed-waypoints.json): [Weltlauf 50329994051](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50329994051), alle 8 ausgewählten Jobs grün, beide Builds, je 34 native Screens/581 Weltassertionen und beide Launcher-Welt-/Offline-Neustartpfade. Core unverändert aus Lauf 50328463934: 23.370 View-Assertions; lokal 82 Quell-/40 Auswahlprüfungen. Soundposition ≠ Verursacher-/Basisbeweis; geöffnete Fundmasken sind nicht durch HUD Privacy redigiert. Keine Gesamtfreigabe.

- **Wegpunkte mit manuellen Koordinaten und Clipboard-Transfer:** `-` → Wegpunkte → **Koordinaten** / **Transfer**. Fünf absolute Felder mit separater Prüfung/Bestätigung, versionierter Unicode-Nova-Text bis 32 KiB/64 Punkte, erfasste Vorschau und ausschließlich Anhängen mit frischen IDs. Keine Überschreibung, Zielwahl, Teleport, Serverbefehle oder Dateipersistenz; Disconnect leert weiterhin den RAM. [Bedienung/Grenzen](unknown-nova/README.md), [Nachweise](provenance/waypoint-exchange.json): [Lauf 50241176778](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50241176778), alle 9 ausgewählten Jobs grün; View 23.327, beide Builds, je 34 native Screens/551 Weltassertionen und beide Launcher-Welt-/Offline-Neustartpfade. Lokal 79 Quell-/40 CI-Auswahlprüfungen. Koordinaten/Clipboard sind privat, geöffnete Screens werden nicht von HUD Privacy redigiert. Kein neuer Modul-/Profilkey, keine Gesamtfreigabe.

- **HUD Privacy auf sieben selektive Bereiche erweitert:** zusätzlich Chat-HUD, Bossleisten, Titel/Untertitel+Aktionsleiste und die sechs Nova-HUDs ausblenden – reine Render-Gates, keine Nachrichtenlöschung, Timerpause oder Änderung der Sound-Erfassung. Nova-Anzeigen unabhängig vom verborgenen Chat wieder einschaltbar; Modul bleibt default-off. **Kein NameProtect/Vollschutz:** Welt-Namen, Hände, Inventar und geöffnete Screens können Daten zeigen. Vier normale Profilfelder, expliziter bekannter Ergänzungspfad jetzt16Felder. [Bedienung/Grenzen](unknown-nova/README.md), [Nachweise](provenance/privacy-expansion.json): [Lauf 50239453374](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50239453374), alle9ausgewählten Jobs grün; Profile262, beide Builds, je32native Screens/537Weltassertionen und beide Launcher-Welt-/Offline-Neustartpfade. Lokal76Quell-/39CI-Auswahlprüfungen; sieben Selektoren in128Masken. Keine pixelweise Datenschutz- oder Gesamtproduktfreigabe.

- **Sechs-Karten-HUD statt getrennter Positionierung:** Progress Timers und Sound Detector jetzt zusätzlich im gemeinsamen **HUD Layout** (`-` / `/nova hud`), mit bestehenden Positionsfeldern, Raster, magnetischen Kartenhilfen und exaktem Undo. Reine Musterwerte, keine Timer-/Soundaktivierung. Die alte Progress-Einzelvorschau schreibt nun erst beim Loslassen und überschreibt bei Abbruch keine neueren Positionsänderungen; ein dabei gefundener Tiny-Viewport-Randfall im gemeinsamen Drag wurde korrigiert. [Bedienung](unknown-nova/README.md), [Nachweise/Grenzen](provenance/unified-hud.json): [finaler Lauf 50136155216](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50136155216), alle 8 ausgewählten Jobs grün; beide Builds, je 32 native Screens/525 Weltassertionen und beide Launcher-Welt-/Offline-Neustartpfade. Core View23.266/Milestone33.211/Profile246; lokal 73 Quell-/39 CI-Auswahlprüfungen. Weiterhin 19 Teileinträge, kein neues Profilfeld, keine vollständige Produktfreigabe.

- **HUD Layout mit Raster und Kartenausrichtung:** `-` → HUD Layout oder `/nova hud`; lokale optionale 8/16/32-GUI-Pixelraster, magnetische Ränder/Mitten anderer Musterkarten und Hilfslinien. Shift behält Bildschirm-Rand/Mitte und übersteuert beides. Erst Loslassen übernimmt; exaktes Undo, Modus-/Ankeränderungen verwerfen laufende Gesten. Keine neuen Module/Profilfelder, keine Kollisionserkennung oder Voll-HUD-/Progress-/Sound-Ausrichtung. [Bedienung/Grenzen](unknown-nova/README.md), [Nachweise](provenance/hud-alignment.json): [Lauf 50128900756](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50128900756), alle 9 ausgewählten Jobs grün; View 23.218/Profile 245, beide Builds, je 32 native Screens/506 Weltassertionen und beide Launcher-Welt-/Offline-Neustartpfade. Lokal 70 Quell-/39 CI-Auswahlprüfungen. Mustergeometrie ist keine pixelgenaue Live-Inhaltsvorschau; Gesamtprodukt bleibt unfertig.

- **Eigene ältere Profile gezielt ergänzen:** Profile → Transfer / Kopie → **Nova ergänzen: AN**, zwölf erlaubte fehlende Sound-/Amethyst-/Utility-Felder mit eingebauten statt aktuellen Standardwerten prüfen, paginiert anzeigen und separat als neue Datei speichern. Normales Laden bleibt strikt; keine Quelle überschreiben, Einstellungen anwenden, Module toggeln oder Timer neu starten. Kein Donor-/Allversionsmigrator. [Bedienung/Grenzen](unknown-nova/README.md), [Nachweise](provenance/profile-upgrade.json): [korrigierter Lauf 50121992657](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50121992657), alle 8 ausgewählten Jobs grün; beide Builds, je 32 native Screens/499 Weltassertionen und beide Launcher-Welt-/Offline-Neustartpfade. Core 44 Framework-/245 Profilverträge; lokal 68 Quell-/38 CI-Auswahlprüfungen. Weiterhin 19 Module, keine Gesamtfreigabe.

- **Auto Tool + Auto Respawn abgesichert und im Spiel geprüft:** reale Blocktreffer, geladene erreichbare Abbauziele, Haltbarkeits-/Werkzeugstufenprüfung, manuelle Priorität bis beobachtetem Angriffsloslassen und optionaler Rückwechsel; Kreativmodus explizit optional. Respawn mit Fokusstandard, zusammenhängender Wartezeit und einem automatischen Versuch pro beobachtetem Spielertod statt pro neuem Todesscreen. Weiterhin 19 Module. [Bedienung/Grenzen](unknown-nova/README.md), [Nachweise](provenance/utility-safety.json): [korrigierter Lauf 50091968040](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50091968040), alle 8 ausgewählten Jobs grün; beide Builds, je 31 native Screens/472 Weltassertionen und beide Launcher-Welt-/Offline-Neustartpfade. Core 3.394 Combined-/170 Profilverträge; lokal 65 Quell-/38 CI-Auswahlprüfungen. Erste Fixturesequenz korrigiert, Produktionssperre nicht gelockert; kein Hardcore-/physischer Fokus-/Releasepass.

- **Amethyst Scanner ausgebaut:** alle Wachstumsstufen wählbar, Radius 1–16 bei weiterhin höchstens 128 Positionen/Tick und 32 nächsten Funden, Suche/Artfilter/stabile Koordinatenkopien sowie farbige, tiefengeprüfte Weltkonturen. Kein Laden von Chunks, Durch-Wände-Modus, automatischer Wegpunkt oder Geoden-/Basisnachweis; weiterhin 19 Module. [Bedienung/Grenzen](unknown-nova/README.md), [Nachweise](provenance/amethyst-expansion.json): [korrigierter Lauf 50001139426](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50001139426), alle 8 ausgewählten Jobs grün; beide Builds, je 30 native Screens/458 Weltassertionen und beide Launcher-Welt-/Offline-Neustartpfade. Core 367.489 Environment-/165 Profilverträge; lokal 62 Quell-/38 CI-Auswahlprüfungen. Der erste Lauf fand einen behobenen HUD-API-Compilefehler. Kein Release.

- **Sound Detector erweitert:** 16 lokale Exact-/Präfixregeln, getrenntes HUD/Verlauf/Ignorieren und Regelabstände; durchsuchbarer Verlauf mit ausdrücklich kopierten Wiedergabekoordinaten; positionierbares geclipptes HUD mit Richtung und optionalen Koordinaten. Regeln bleiben RAM-/weltbezogen, sechs normale HUD-Einstellungen nur über explizite Profile; ältere abweichende Profil-Layouts werden strikt abgelehnt. Weiterhin 19 Module, keine Audiomanipulation oder Spieler-/Basiszuordnung. [Bedienung](unknown-nova/README.md), [Nachweise](provenance/sound-routing.json): [Lauf 49997045877](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49997045877), alle 9 ausgewählten Jobs grün; beide Zielbuilds, je 30 native Screens/438 Weltassertionen und beide Launcher-Welt-/Offline-Neustartpfade. Core 217.132 Sound-/165 Profilverträge; lokal 59 Quell-/37 CI-Auswahlprüfungen. Kein Release.

- **Sitzungs-Wegpunkte + Navigation:** `-` → Wegpunkte oder `/nova waypoints`, maximal 64 explizite aktuelle Blockpositionen mit Dimension, Zielwahl, Umbenennen, Suche/Dimensionsfilter, Kopieren und separat bestätigtes Löschen. Vorhandenes World Info kann Richtung/XZ-/3D-Luftlinie/Höhendifferenz anzeigen, ohne Bewegung/Teleport/Chunk-Anfragen. PLAY-Verbindung als Sitzungsgrenze: echte Dimensionswechsel erhalten Punkte, Disconnect/JOIN leert sie; Proxy-Unterserver derselben Verbindung nicht automatisch unterscheidbar. Keine Persistenz oder neuen Profilfelder, weiterhin 19 Module. [Bedienung/Grenzen](unknown-nova/README.md), [Nachweise](provenance/waypoints.json). Lokal 56 Client-Quell-/36 CI-Auswahlprüfungen; Core 15.372 View-/163 Profilverträge; [korrigierter gemeinsamer Lauf 49993574795](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49993574795) alle 8 ausgewählten Jobs grün: beide Builds, je 29 native Screens/418 Weltassertionen sowie beide Launcher-Welt-/Offline-Neustartpfade. Erster Lauf fand einen inzwischen behobenen Disconnect-Aufräumfehler. Kein Release.

- **Gemeinsamer HUD-Layouteditor:** `-` → HUD Layout oder `/nova hud`, vier vorhandene Karten auswählen/ziehen, Pfeil-Feinschritte, Shift-Rand-/Mitte-Einrasten, Zentrieren und Rückgängig. Entwürfe bleiben bis zum Loslassen außerhalb der Einstellungen; Abbruch/Resize/Fokusverlust/Kartenwechsel verwirft sie. Gemeinsamer geclippter Zeichner für Vorschau und echte Anzeigen; ausdrücklich Musterwerte, keine Aktivierung oder automatische Speicherung. Weiterhin 19 Module und dasselbe Profillayout. [Bedienung/Grenzen](unknown-nova/README.md), [Nachweise](provenance/hud-layout.json). [CI 49988765946](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49988765946): **6 ausgewählte Jobs grün**, beide Zielbuilds/JAR-Grenzen, 28 native Screens und je 391 gemeinsame Welt-Assertions. Unveränderte Platzierungs-/Profilregeln (12.449/160) und beide abhängigen Linux-Launcher→Welt-/Offline-Neustartpfade bereits für den Implementierungsstand geprüft. Rein native 120s-Testbudgetkorrektur separat in [CI 49989597281](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49989597281) ebenfalls 6 ausgewählte Jobs grün; keine Weltwiederholung. Lokal 53 Client-Quell- und 35 CI-Auswahlprüfungen grün. Kein Release.

- **Raven als Referenz abgeschlossen:** ZIP auf Wunsch aus dem aktuellen Projektbaum entfernt, historische Herkunfts-/Hashnotizen bleiben. Kein weiterer Raven-Vollport als Projektziel; bereits eigenständig umgesetzte Konzepte bleiben erhalten. **Fortsetzung:** Camera Comfort (Render-only Schadens-/Todestaumeln und Geh-/Handwackeln), World Info mit Richtung/lokaler Horizontalbewegung/geladenem Biom und geclipptem positionierbarem HUD, Status-Effektsortierung und Umgebungsfilter. Jetzt **19 kanonische Teileinträge**. [Bedienung/Grenzen](unknown-nova/README.md), [Nachweise](provenance/camera-comfort.json). [CI 49911544693](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49911544693): **8 ausgewählte Jobs grün**, beide Builds/JAR-Grenzen, 27 native Screens, je 385 gemeinsame Standalone-Welt-Assertions und beide Linux-Launcher→Welt-/Offline-Neustartpfade. Gezielte Core-Verträge (11.889/150) und Distributionen für unveränderte Produktlogik bereits im Erstlauf bestanden. Lokal 50 Client-Quell-, 6 Release-Builder-, 34 CI-Auswahlprüfungen grün. Neue exakte Profilfelder, keine automatische Migration. Kein vollständiger Donorport oder Release.

- **Größerer Raven-Vergleichsblock implementiert:** bisheriges Player ESP als ein gemeinsames **Entity ESP** für Spieler/optional Mobs, Drops und TNT erweitert; dazu **Status HUD**, **TNT Timer** und **Break Progress**. Damals 18 begrenzte kanonische Einträge auf eigener Nova-Basis. ZIP im Arbeitsbranch gefunden und [inventarisiert](provenance/raven-audit.json), mangels belegter Lizenz keine Raven-Code-/Assetübernahme. [Bedienung und klare Grenzen](unknown-nova/README.md), [Nachweise](provenance/raven-features.json). [CI 49906075810](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49906075810): **8 ausgewählte Jobs grün**, beide Zielbuilds/JAR-Grenzen, 26 native Screens, je 307 Standalone-Welt-Assertions und beide Linux-Launcher→Welt-/Offline-Neustartpfade. Core-Verträge (217/11.697/146) und beide Distributionen bereits für unveränderte Produktlogik im Erstlauf bestanden, nicht erneut gestartet. Lokal 47 Client-Quell-, 6 Release-Builder-, 33 CI-Auswahlprüfungen grün. Aufsammelbares Testobjekt und nachgelagerte CI-Skip-Lücke korrigiert; kein physischer-/Konto-/Multiplayer-/Releasebeleg. Neue exakte Profilschlüssel: ältere Profile werden atomar abgelehnt; neue unter neuem Namen speichern. Kein vollständiger Port oder Release.

- **Lokale Profile: Import/Export + Kopien**, ohne neue Modul-/Setting-/Profilfelder. Unter `-` → Profile → Transfer / Kopie gespeicherte Nova-Texte kopieren, prüfen und nach separater Bestätigung ausschließlich als neue Datei speichern. Kein Überschreiben, Laden/Aktivieren oder Timerreset; Clipboard/Quelldatei nach Prüfung eingefroren. `/nova timers` behält beim Zurück-/Esc-Rückweg die vollständige Oberfläche. [CI 49897926663](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49897926663) **7 ausgewählte Jobs grün** für 26.2/26.3: 132 Profilverträge, 22 Screens, je 274 bestehende Welt-Assertions; unbetroffene Launcher-/Installer-/CDN-Pfade nicht erneut gestartet. [Bedienung/Grenzen](unknown-nova/README.md), [Nachweise](provenance/local-profiles.json). Kein Produktionsrelease.
- **Neuer gemeinsamer Donut-Beobachtungsblock:** Staff Detector (ausdrückliche RAM-/UUID-Liste, nur empfangene Profile) + Amethyst Scanner (geladener Blockwürfel, max. 128 Positionen/Tick, nächste 32 Koordinaten). Gemeinsame Nova-Ansicht unter Details → Beobachtungen oder `/nova observe`, keine automatische Aktivierung/Speicherung und kein Chatversand. Damals insgesamt **15 begrenzte kanonische Einträge**. [CI 49882564782](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49882564782) **11/11 ausgewählte Jobs grün**, beide Builds/JAR-Grenzen, 15 Suchen/21 Screens, je 274 Standalone-Welt-Assertions sowie beide Distributionen/Linux-Launcher→Welt-/Offline-Neustartpfade. Keine Staff-/Vanish-, Geoden-/Basis- oder Gesamtfreigabe; kein Spectre-Scanner integriert. [Bedienung und Profilgrenze](unknown-nova/README.md), [Quellen/Nachweise](provenance/passive-observations.json).
- **Fortschritts-HUD:** frei ziehen, Pfeile 1 GUI-Pixel, Shift+Pfeile 10, Shift+Ziehen optional Rand-/Mitte-Einrasten; vorhandene Profile ausdrücklich speichern. [Gezielter Nachweis](provenance/progress-milestones.json). Kein neues Modul und keine automatische Aktivierung.

### Vorherige Meilensteine

- **0.2.0-port.9: Time Changer + World-Info-Lichtdiagnosen**, dreizehn kanonische Einträge. `-` → Time Changer (nur Kameradarstellung, keine Welt-/Serverzeitänderung); World Info → Lichtraster (nur geladene Werte, keine Quellen-/Spawn-/Basiserkennung). Gemeinsame Einstellungsseiten mit Seitennavigation. [CI 49837657019](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49837657019) **6/6 grün** für 26.2/26.3, je 215 Welt-Assertions/16 Screens, echte Nether-/Rückkehr-Übergänge. [Nachweise/Grenzen](unknown-nova/STATUS.md). Alte exakte Profillayouts nicht migriert. Vorhandene AGPL-Projektlizenz unverändert, Metadaten daran angeglichen, Donorhinweise behalten. Kein Produktionsrelease.

- **0.2.0-port.8: Sound Detector**, zwölf kanonische Einträge. `-` → Sound Detector → Details → Sound-Verlauf; lokaler räumlicher Soundlistener, begrenzte RAM-Historie, eigene HUD-Karte. Keine Spieler-/Basiserkennung. [CI 49831778642](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49831778642) **6/6 grün** für 26.2/26.3, je 182 Welt-Assertions/15 Screens. [Nachweise und Profilkompatibilitätsgrenze](unknown-nova/STATUS.md). Alte port.7-Profile wegen des erweiterten exakten Layouts nicht migriert; neues Profil unter neuem Namen speichern. Kein Produktionsrelease.

Die nachfolgenden Meilensteine sind historische Stände.

- **0.2.0-port.7: explizite lokale Nova-Profile** über **`-` → Profile** oder `/nova profiles`: Einstellungen, Favoriten und Timerdauern speichern/laden, auch manuelle Fortschrittswerte. Zweite Bestätigung, kein Auto-Laden und keine Modulaktivierung/Timerfortsetzung. [CI 49827400171](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49827400171) **6/6 grün**, je 167 Welt-Assertions für 26.2/26.3. Dateizugriff aktuell nur mit sicheren Verzeichnishandles; Windows-/macOS-Abnahme offen. [Nachweise/Grenzen](provenance/local-profiles.json). Weiterhin elf kanonische Module, kein Produktionsrelease.

- **0.2.0-port.6: Donut-Progress-Erweiterung** im vorhandenen Timer-Eintrag: manuelle drei Fortschrittsstufen/Fundzahl, eigener Editor und HUD-Vorschau, X-/Y-Prozentposition. `/nova timers` → **Fortschritt**. Weiterhin elf kanonische Teilmodule, keine automatische Basiserkennung oder Persistenz. [CI 49818290460](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49818290460) **6/6 grün** auf 26.2/26.3, je 146 Welt-Assertions inklusive bisheriger Regressionen. [Quellen und Grenzen](provenance/progress-milestones.json). Die folgenden älteren Nachweise bleiben historisch.

- **0.2.0-port.5: Zoom + World Info**, insgesamt **elf kanonische Teilmodule**. Zoom bewusst aktivieren und **C halten**; eigener Kamera-FOV-Hook ohne gespeicherte FOV-/Mausänderung. World Info zeigt Koordinaten, optionale Nether-/Overworld-Umrechnung und lokale Lichtwerte; kein Scanner, Koordinaten in Aufnahmen sichtbar. [CI 49799811838](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49799811838) **6/6 grün** für 26.2/26.3, je 136 Welt-Assertions einschließlich bisheriger Inventarregressionen und synthetischem F1-/Zoomtest. [Quellen, Nachweise und Grenzen](provenance/view-features.json). Kein vollständiger Donor-Port oder Release.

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

Kein eigener Backend-/Servermod, normaler Einzelspieler bleibt vorgesehen. Kein Bypass-Versprechen und kein Umgehen von Serverregeln garantiert. Die unveränderte Projekt-/Clientlizenz ist AGPL-3.0-only; einzelne Donor-Adaptionen und der LiquidLauncher-basierte Launcher behalten ihre jeweiligen Lizenz-/Urheberhinweise.
