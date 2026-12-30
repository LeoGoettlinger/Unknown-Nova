> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Published beta: 0.2.0-beta.1

## Aktueller Kurs: tatsächlicher LiquidLauncher-Fork / neue ClickGUI

- Alte Nova-Startoberfläche entfernen, nicht nur einfärben/einbetten: umgesetzt im Arbeitsstand. Echter LiquidLauncher-ZIP-Einstieg und aktive Komponenten, Nova-Clientadapter; siehe `launcher/LIQUIDLAUNCHER-FORK.md`.
- Neue Ingame-Haupt-ClickGUI: schwebender Workspace, horizontale Kategorien, Raster und adaptiver Inspektor. Bestehende vollständige Einstellungs-/Reviewabläufe weiterverwenden.
- Fabric API164..170 nur passend zu Minecraft26.3: Metadaten/zehn Release-Testpfade vorbereitet, neue echte Spielabnahme ausstehend. Keine cross-Minecraft-/Zukunfts-Kompatibilitätsbehauptung.
- Spectre erst nach konkretem Source-/Lizenz-/Zielversionsaudit beurteilen; kein unbekannter Download und kein voreiliger Basiswechsel.
- Signierung bleibt eigener geschützter, manuell konfigurierter Nachweis; Windows-Schutz nicht umgehen. Kein neuer Release in diesem Schritt.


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

## User-reported Fabric API mismatch

Published beta26.3 requires exact API0.169.0+26.3; screenshot has0.170.0+26.3
and duplicate aggregate jars. [Safe current-beta remedy and source fix](FABRIC-API-COMPATIBILITY.md).
Development26.3 now builds/manages170 with bounded169..170 metadata, exactMC26.3
retained.26.2 unchanged. Both169/170 real native/world probes required before
compatibility acceptance. No existing release artifact edited or new release made.

## Current development: six final-fog/background additions

Continue existing time-changer/Ambience: independent environmental and render
fog ranges, sky/cloud fog ends, final fog RGBA and background-clear RGBA. All six
flags default off;20new profile fields/40controls.54IDs/36HUD/399additive/
40required mixins/cap384. No world/weather/effect/Options/gameplay writes.
[Scope and honest evidence](unknown-nova/AMBIENCE-FOG.md). Affected local
Environment1,435,803/Profile4,972 +276source/28distribution-tool checks pass;
required dual-target production/native/world validation pending. Six substantive
features before combined testing; only affected/transitive paths, no skipped-job
success claims. Published beta assets immutable, no new release requested.

## Previous accepted batch: six Freecam camera/input additions

Continue actual module donor feature unions, six substantive features before
combined testing. Existing Freecam gains retained entry sneak, static movement
FOV/bob, applied-correction exit, independent pre-collision requested-XZ exit,
rotation interpolation and bounded loaded-only camera jump. All flags default off;
no player teleport or camera interaction.17 controls/7new profile fields,
54 IDs/36HUD/379additive/38required mixins/cap381. Scope and validation limits:
[Freecam continuation](unknown-nova/FREECAM-CONTINUATION.md).
Accepted01cb5d9/run52832563552 SUCCESS8selected: both builds/native17controls,
standalone2547/2544world assertions and native install/update/isolated restarts.
Final core skipped; exact unchanged core tree passed6,403,462Combined/4,664Profile
at ec481b0/run52831729636. Distribution skipped final; earlier metadata probes
are not final-binary attestation after the action-drain change. Test affected
source/profile/render/build/distribution/native-world paths; skips are not passes.
No new release requested, published assets remain immutable.

Launcher Inject removal is committed at9545585. Local401tests/build/audit passed.
Hosted52821111129 client/distribution run succeeded. Launcher52821111031 Windows
and Linux passed; macOS cancelled, so three-OS native acceptance is not complete.

## Historical implementation/evidence records

# Accepted selected batch: six Camera Comfort render effects (2026-12-05)

Existing camera-comfort, six independent Meteor NoRender adaptations: nausea
HUD+warp, totem-only activation image, precipitation, blindness fog, darkness fog,
Vanilla distance fog. All false by default; previous tilt/bob/overlay defaults
retained. Own world camera/client thread; no gameplay/health/effects/weather/
items/options/packet writes. No Sodium/Iris/lightmap/sky/particle/sound parity.
54IDs/36HUD/372additive/14controls. Three distinct renderer hooks and a version-specific activation adapter are
explicitly added:35mixins, archive cap374→378 with exact-class boundary tests.
All six implemented before combined affected tests. Local266 source contracts/
diffcheck PASS. Accepted4f64e19/run52732490295 SUCCESS8selected: both production
builds377/378 and378/378; all14actual controls320x240, six-key explicit false-default
upgrade, no-world delegation; world2533/2530assertions and both new screen/world
markers; three real server-confirmed consumed-totem/living pops per target;
both native install/world/update/isolated restart paths PASS. Required activation
adapter is GameRenderer26.2/LocalPlayer26.3, not an optional hook. Fixture-only
repairs preserve actual callbacks/lethal-pop assertions and restore disposable
arena/body/flight/effects/options. Core/distribution skipped, not fresh evidence:
identical coreb6f119fc passed View310120/Profile4611 in174513c/run52727561586;
unchanged production main/core/target adapters/NOTICE passed both distribution
targets ina449f68/run52728943913. Only affected/transitive paths. Linux/software
extraction, not physical input/GPU pixels/external-server/signed-release proof.
[Scope](unknown-nova/CAMERA-COMFORT-EFFECTS.md),
[provenance](provenance/comfort-effects.json). Full donor/all-module parity false.

# Accepted selected batch: six HUD Privacy details (2026-12-05)

Existing hud-privacy only: independent Meteor NoRender crosshair, potion icons,
vignette, spyglass overlay, title/subtitle-only and held-item-name-only selectors.
Original seven broad true defaults retained; six new false, module off/unbound.
World/player/client-thread exact delegation; no F1/options/effects/items/scoping/
content writes or anonymity. Same31required mixins/cap374,54IDs/36HUD/366additive/
13actual controls. All six completed before combined affected tests.

Local263 source contracts/diffcheck PASS. Accepted4e1ff6e/run52612912330 SUCCESS8:
both builds373/374,374/374; all13controls320x240/6false-default explicit upgrade,
all-six-on no-world delegation, original7surfaces/all128masks,140screens x30frames;
world2482/2479assertions with both new markers; both native install/world/update/
isolated restart PASS. Core/distribution skipped, not fresh success. Unchanged
core3e46768c passed Visual68,499/Profile4,164 in1272273/run52610405548/job162799038301;
same production main/core/NOTICE passed both distribution targets in that initial
overall-failed run. No unrelated JVM suite refresh claimed; totals include required
transitive world fixtures. Fixture fixes retained exact original surface checks,
resolved saved-options lambda shadowing and preserved finite-effect expiry; no
production change or assertion waiver. Only affected/transitive paths.
[Exact scope/evidence](unknown-nova/HUD-PRIVACY-DETAILS.md),
[provenance](provenance/privacy-details.json). Full NoRender/donor/all-module
parity false; names/screens/inventories/world labels remain exposed.

# Accepted selected batch: six Camera Comfort overlays (2026-12-05)

Extended existing camera-comfort with six independent Meteor NoRender features:
fire, underwater, in-wall, portal, exact Vanilla pumpkin and powder-snow overlays.
All six default false; prior tilt/bob true defaults and module off/unbound retained.
Own local first-person world camera only; no saved option/player flag/effect/block/
equipment/inventory writes, no geometry removal/immunity.31required mixins/cap374,
54IDs/36HUD/360additive/8actual controls. All six built before combined testing.

Implementation c41cae3/run52603122422 SUCCESS11 selected jobs. Local260 source
contracts/diffcheck PASS. JVM View297,828/Profile3,715 (two affected suites) PASS;
both builds373/374,374/374; native8controls320x240/6false-default explicit upgrade,
140screens x30frames; runtime world2429/2426assertions with both comfort markers;
both distribution checks and native install/world/update/isolated restart PASS.
No unrelated JVM suite refresh claimed; totals include transitive world fixtures.
No waived runtime assertions. Old local Thread( source ban narrowed to new Thread(
so valid isSameThread() eligibility is not confused with allocation; allocation
ban remains. Only affected/transitive paths; skips never fresh evidence.
[Exact scope/evidence](unknown-nova/CAMERA-COMFORT-OVERLAYS.md),
[provenance](provenance/comfort-overlays.json). Full NoRender/donor/all-module
parity false; portal distortion/fog/weather/particles/shaders remain outside scope.

# Accepted selected batch: six Entity ESP donor areas (2026-12-05)

Existing player-esp only: exact entity types, independent LB objects/own-vehicle
exclusion, third-person self, distinct RGB/category/health/distance modes, explicit
Meteor/LB friend/hurt/invisibility priorities, actual crosshair highlight. All six
completed before combined affected tests. Default Vanilla selection/colors retained;
transient EntityRenderState outline only, no synchronized entity/team/option writes.
54IDs/36HUD/354additive/31mixins/cap374;31actual controls/25explicit-only keys.

257 source tests/diffcheck PASS. Runtime fixture e19c298/run52599696920 SUCCESS8:
26.2/26.3 builds373/374,374/374; native31controls320x240/25field upgrade and
140screens x30frames; world2372/2373assertions, both ESP markers; both native
install/world/update/isolated restart PASS. Core/distribution skipped, not fresh
success. Unchanged core b0c50303 in fbab990/run52596597193/job162751679891:
Combined6,369,821/Visual65,421/Profile3,268 PASS; unchanged distribution targets
both PASS in that initial overall-failed run. No unrelated suites freshly claimed.
Two fixture-only fixes: compatible type/position lookup and single-target ride
selector. Production unchanged. Full donor/all-module parity false: no custom
shaders/boxes/2D/tracers/true-sight/fade/alpha/friend or scoreboard framework.
[Exact scope/evidence](unknown-nova/ENTITY-ESP-PARITY.md),
[provenance](provenance/entity-esp-expansion.json).

# Accepted batch: six Freecam donor areas (2026-12-05)

Existing partial ID only: Donut/default preserved, Meteor/LiquidBounce horizontal
models, proportional session wheel speed, observed health-loss exit, independent
body-X/Z/water/lava guards, optional hands and loaded-terrain/cave-culling policy.
All six implemented before combined tests. Ten native controls/eight explicit-only
fields;54IDs/36HUD/329additive/31mixins/cap374. Mandatory input/action isolation;
no body/ability/options/packet/inventory writes, no camera interactions/pathfinder.
Local254 source contracts/diffcheck PASS. Selected603c11a/run52583007631 SUCCESS8:
both builds373/374 and374/374;all10 native controls/8-field upgrade;
140screens x30softwareframes;runtime2313/2310world assertions (114 new each);
both native install/update and separate network-isolated restart worlds PASS.
Core/distribution skipped there: exact unchanged3055aa95 core tree passed
6,369,749Combined/3,070Profile atf0d4ca3/run52577043376/job162684062460;
both distribution targets passed there too (162685316048/162685316086).
Three retained fixture failures corrected owned-settings cleanup and final
received creative/airborne stationary setup; no production change/assertion waiver.
Test only affected/transitive paths; skipped jobs are not fresh evidence. Tick observations are not full donor packet/event
semantics; no GPU/physical/external-server/full donor parity claim.
[Scope](unknown-nova/FREECAM-EXPANSION.md),
[provenance](provenance/freecam-expansion.json).

# Accepted batch: six Time Changer camera-ambience areas (2026-12-05)

Existing partial ID only: exact six LB presets/NoChange, signed Meteor absolute
visual clock, sky/cloud/base-fog/skylight RGB through the existing main-camera
probe. All six implemented before combined tests. Legacy phase6000, flags-off
and unsupported fixed/Nether/End delegation retained. No level/server time/weather,
packet, options, gameplay light, inventory or GPU lightmap writes.
**54IDs /36HUD /321 additive keys /31mixins /cap374;20 controls/19 new fields.**
Local251 source contracts PASS. Selected77a03d2/run52571091589 SUCCESS9:
affected JVM Environment1,433,021/Profile2,930; both builds373/374 and374/374;
all20 native controls/19-field upgrade/140screens x30softwareframes; runtime
world2,199 (26.2)/2,196 (26.3); both native install/update and separate
network-isolated restart worlds PASS. Distribution skipped, not fresh proof.
Affected/transitive paths only; selected scope accepted, full donor parity false. Limits include base
fog/environment skylight only, RGB alpha retention, finite±2b absolute ticks and
no weather/dimension palettes/full lightmap backend. All-module completion false.
[Scope](unknown-nova/TIME-AMBIENCE-PARITY.md),
[provenance](provenance/time-ambience-expansion.json).

# Active batch: six Auto Totem offhand-policy areas (2026-12-05)

Existing partial ID only: Strict/inclusive health+absorption Smart, equipped/actual
Elytra flight override, own missing-armor override, four safe preferred items,
sword/axe enchanted/regular apple priority and exact original-offhand return lease
with delayed recovery/manual/source/target/GUI/settings-ABA invalidation. All six
implemented before combined tests. Legacy and Donut defaults unchanged; Donut
sequence mode takes precedence. **54IDs /36HUD /302 additive keys /31mixins/cap374.**
Eight new explicit-only fields;19 native controls; no new production classfiles.
No damage prediction, silent hotbar, scheduler/direct-send/absent combat integration.
Local248 source contracts PASS. Selected310e07c/run52565082486 SUCCESS8:
both builds373/374 and374/374 entries;2,137world assertions per target;
all19native Totem controls/8-field upgrade/140screens×30softwareframes;
both native install/update worlds + separate network-isolated restart worlds PASS.
Core skipped final fixture run: unchanged2640df54 tree at75a15ac /
52561377106 /162629467421 passed Combined6,059,732 /Inventory743,807 /
Profile2,783 (three affected suites). Distribution skipped, not fresh proof.
Two retained fixture failures corrected Vanilla absorption capacity and one
client-prediction/server-processing assertion barrier; no production changes.
Selected scope complete; remaining donor gaps are explicit. Affected/transitive CI only, skipped jobs not fresh
proof. [Behavior/limits](unknown-nova/OFFHAND-PARITY.md),
[provenance](provenance/offhand-policy-expansion.json). All-module completeness false.

# Active batch: six Auto Replenish areas (2026-12-05)

Existing partial module only; no new IDs/HUD/mixins. Implemented all six areas
before combined testing: observed-empty offhand with Totem ownership, worn
unstackable replacements/optional enchant matching with exact other components,
protected main-first hotbar fallback without template ping-pong, bounded item
exclusions/settings-ABA invalidation, largest/smallest-sufficient SWAP policy and
threshold0 empty-only, stable exact-candidate ticks/monotonic milliseconds.
**54 IDs /36 HUD cards /294 additive keys /31 required mixins; archive cap374.**
Defaults retained; eight explicitly reviewed additive keys, canonical resource-ID
profile encoding,13 actual native controls. Low-stack swaps still require a reserve
above threshold; hotbar fallback only for empty targets and never selected source.
Ten private count1 templates; no inventory item data persisted. No cursor merges,
PICKUP/PICKUP_ALL, container scheduler/cleanup/chest integration, or natural
consumption/break acceptance claim. All-module and full donor parity remain false.
Local245 source contracts PASS. Selected814ced4/run52535125674 SUCCESS8:
both builds373/374 and374/374 entries,140native screens×30softwareframes,
all13 controls/explicit8-field upgrade,2,074 world assertions/target and both
native install/update worlds plus separate network-isolated restart worlds PASS.
Core skipped there: exact unchanged9abef164 tree passed Combined6,059,732 /
Inventory112,680 /Profile2,706 at7b3a080/run52533514410/job162532952470.
Initial worlds failed at a fixture missing client receipt barrier before filter
ABA;814ced4 awaits actual empty receipt, no production change. Distribution
skipped, not fresh release proof. Selected scope complete; donor gaps retained.
See [selected scope](unknown-nova/REPLENISH-PARITY.md) and
[exact provenance](provenance/replenish-expansion.json). Affected/transitive CI only;
skipped jobs are not fresh proof. Historical Sprint acceptance remains attached to
its own recorded code and is not evidence for this expansion.

# Current work: source-complete modules, not more HUD counters

User correction: prioritize the full reference behavior/settings of actual modules.
First target: **Freecam against Donut dcbb34b**, including movement/look/boost,
input/action isolation, hand/body/overlay/terrain rendering and lifecycle cleanup.
**50 registry modules /36 HUD cards /178 additive keys**; no extra HUD card.
Reference checklist and exact source fingerprints recorded. Exact93d2673 /
52296060838: all10 JVM suites, both builds/distribution,136screens×30frames /
1824world assertions each and native launcher26.2 PASS. Run FAILURE10/11:
native launcher26.3 official Java metadataHTTP403 before game, not a pass.
Local210/155/59PASS. Other partial modules are NOT declared complete.
[Feature-by-feature scope](unknown-nova/FREECAM-PARITY.md).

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

# Previous batch: six passive adventure modules (2026-12-05)

Implemented Item Counter, XP HUD, Weather HUD, Mount HUD, Bow Charge and Movement
Odometer as independent default-off/unbound modules. **31 canonical modules,
18 HUD layout cards, 89 reviewed additive profile keys** (24 newly introduced).
All six implementations preceded combined testing. Both26.2/26.3 standalone
build/runtime jobs PASS:66 screens ×30 frames and1338 world assertions each,
run51766858101 at582d939. Four selected JVM suites passed across the documented
exact revisions; no all-core-suite claim. Both native launcher-to-world jobs and network-isolated updated-descriptor
offline restarts also PASS; run51766858101 SUCCESS, all8 selected jobs.
No automation, new mixin or dependency was added.
[Behavior and limits](unknown-nova/ADVENTURE-INSTRUMENTS.md).
Historical counts/results below refer to their own exact revisions, not this batch.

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

# Neuer Sechserblock: HUD-Layout-Workflow

`-` → **HUD Layout** → **Werkzeuge** ergänzt sechs zusammen implementierte Tools:

1. **Karte suchen:** normalisierte ID-/Titel-Mehrwortsuche mit direkter Auswahl,
   Paging und Schutz vor alten Such-/Seiten-/Screen-Callbacks.
2. **Fokusansicht:** nur ausgewählte Musterkarte zeichnen/treffen/snappen;
   keine Live-HUD-Sichtbarkeit oder Aktivierung, Standard bleibt alle12 Muster.
3. **X/Y bearbeiten:** vorhandenen begrenzten numerischen Editor direkt auf dem
   passenden Positionsfeld öffnen, keine zusätzlichen Positionswerte.
4. **Positionskopie prüfen:** andere Karte als Quelle, X/Y/XY-Prozente einfrieren,
   vor/nach separat prüfen und einmalig übernehmen, keine Zwischenablage.
5. **Positionsstandard prüfen:** nur eingebaute X/Y-Standards der Auswahl, keine
   anderen Optionen, Timer, Modulzustände, Tasten oder Profile zurücksetzen.
6. **Revisionsgebundenes Undo/Redo:** maximal64 eigene Positionsänderungen,
   Drags/Pfeile/Zentrieren/geprüfte Kopie/Reset verkettet rückgängig/wiederholen.
   Externe Positionsänderung inklusive ABA verwirft nur die Historie dieser Karte;
   neue echte Änderung verwirft Redo, gleicher Wert nicht. Kein externes Überschreiben.

Weiter **25 Module /12 Layoutkarten /59 explizit additive Profilfelder**, keine
neuen Keys oder automatisches Speichern/Aktivieren. Ansicht/Journal nur am
Layout-Screen-Objekt, kein Profilinhalt. Prozentkopie ist keine Pixelangleichung;
Muster sind keine Live-Kartengrößen/Kollisionsvermeidung. Prüfungen sind eingefroren,
thread-/owner-/quell-/zielrevisionsgebunden und einmalig; gemeinsame UI-Prüfung
verwirft Lifecycle/Fokus/Welt/Resize/Back. Beide Koordinaten vor erstem Write validiert.
Numerische Fremdedits werden nicht nachträglich ins Journal aufgenommen.

**Gemeinsam SUCCESS:** [51613536852](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51613536852),
exakt `2917cc4a499b343c59d24349baa30c45e85f51ee`, alle **acht ausgewählten Jobs**:
beide26.2/26.3-Builds, je **60 native Screens ×30 Softwareframes /1.265
Weltassertions**, beide Linux-Launcher-Produktionswelt-/Offline-Neustartpfade.
Gelesene neue Native-/Weltmarker und Gesamtsummen beider Targets vollständig;
keine zusätzliche Volltext-/Screenshot-Pixelinspektion.

Core auf identischem Teilbaum bereits im ersten Core-Job159521368096 /
Lauf51610459969 bestanden: **88.740 View-/274.248 Milestone-/1.555 Profilchecks**.
Dortiger Gesamtlauf scheiterte am alten256-Eintragsbudget; bewusst endliche320
inklusive exakter319/320/321-/Duplikat-/Pflichtklassenchecks, weiter16MiB/exakte
Namespaces/Pfade/Metadaten/Mixins/kein Default-Testcode. Separater grüner
Lauf51611139835: beide echte Distribution-Installer-/Offline-Probes (kein Spiel).
Core und Distribution im finalen Fixturelauf nicht erneut gezählt, sieben andere
Core-Suiten nicht neu ausgeführt. Native Testkorrekturen: konsumierten Callback
direkt statt active-only Helper aufrufen;60-Screen-Budget120→180s, weiterhin30
Frames je Screen. Fehl-/Teilläufe ausdrücklich in Provenance, nicht als grün gezählt.
Lokal **166 Quell-/49 CI-Auswahl-/6 Release-Quelltests** bestanden.
Kein lokales Java25/Minecraft, keine physische/GPU-/Cross-OS-/Releaseabnahme;
Gesamtprojekt bleibt unvollständig. [Bedienung](unknown-nova/HUD-WORKFLOW.md) ·
[Exakte Belege](provenance/hud-workflow-tools.json).

---

# Neuer Sechserblock: alle sechs Utility-Karten im HUD-Layout

Die bestehende gemeinsame Layoutansicht umfasst jetzt **12 statt6 Karten**:

1. **Inventory Summary:** Drag/Nudge/Snap/Undo mit optionalen Hotbar-/Hauptteil-
   Musterzeilen, aus denselben existierenden Positionssettings.
2. **Keystrokes:** platzierbare Musterkarte mit optionalem getrenntem lokalen
   Bewegungszustand; keine Tasten-/Spielerdaten für die Vorschau.
3. **Session Timer:** platzierbare Musterzeit mit Menü-/Fokusregel-Kennzeichnung,
   keine Abfrage oder Veränderung der laufenden lokalen Zeiterfassung.
4. **World Clock:** optionale nominale Zyklus-/Phasenmuster im gemeinsamen Editor,
   keine zusätzliche Weltuhr-/Dimensionserfassung.
5. **FPS HUD:** optionale Statistik-Musterzeilen, keine FPS-Messung/Report-Sammlung
   durch die Vorschau.
6. **Connection HUD:** Musterlatenz150ms mit inklusiver Anzeige der konfigurierten
   Warnschwelle; ausdrücklich kein echter Ping oder Netzwerkzugriff.

`-` → **HUD Layout**, **Anzeige:** durchschalten. Alle sechs nutzen vorhandene
X/Y-Felder, gemeinsamen geklippten Renderer und vorhandene Maus-/Pfeil-/Raster-/
Karten-Snap-/Undo-Funktionen. **MUSTER** bleibt sichtbar; variable Livekartengrößen
sind nicht identisch mit repräsentativen Mustergrößen, kein Kollisionsversprechen.
Weiter **25 Module /59 explizit additive Profilfelder**, keine neuen Keys,
Aktivierung oder automatische Profilspeicherung. Alle sechs vor gemeinsamen Tests.

Ausstehende Drags verwerfen ausgewählte Darstellungsänderungen und Änderungen
an X/Y jetzt auch bei zwischenzeitlichem Zurücksetzen (**ABA**). Karten-Snapping
friert Positions-/Darstellungsrevisionen aller12 Karten ein; auch geänderte und
zurückgesetzte Ziele verwerfen die Bewegung. Bestehendes Undo behält seinen
Wertkonfliktschutz; **kein** neuer revisionsgebundener Undo-Anspruch. Back/Resize/
Fokusverlust/Auswahl-/Moduswechsel brechen weiterhin ausstehende Bewegungen ab.

**Gemeinsam SUCCESS:** [51594187753](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51594187753),
exakt `9a61dbad91475bcfa3fbd3e6b17fcf78d8e4ecab`, alle **acht ausgewählten Jobs**:
beide26.2/26.3-Builds, je **57 native Screens ×30 Softwareframes /1.251
Weltassertions**, beide Linux-Launcher-Produktionswelt-/Offline-Neustartpfade.
Core unverändert im finalen Fixturelauf übersprungen: erster Lauf51592821392,
Core-Job159462429405 bestand **60.553 View-/274.248 Milestone-/1.555 Profilchecks**
auf identischem Core-Teilbaum. Andere sieben Core-Suiten und separate Distribution
nicht neu ausgeführt. Erster Lauf scheiterte insgesamt an einer26.3-Inventar-
Fixture: aktuelle empfangene Slots wurden mit dem vorherigen HUD-Tick verglichen;
jetzt gleicher Callback nach exakt passender Beobachtung und gegebenen Stacks,
unveränderte36-Lesegrenze/Runtime. Keine Behauptung, der erste Lauf sei grün.
Beide neuen Layout-Native-/Weltmarker und Gesamtsummen beider Targets vollständig
in Check-Annotationen gelesen, keine Volltext-/Screenshot-Pixelinspektion.
Lokal **161 Quell-/48 CI-Auswahl-/6 Launcher-Release-Quelltests** bestanden.
Kein lokales Java25/Minecraft; keine physische/GPU-/Cross-OS-/Releaseabnahme.
Gesamtprojekt bleibt unvollständig. [Bedienung](unknown-nova/UTILITY-MODULES.md) ·
[Exakte Belege](provenance/utility-layout.json).

---

# Neuer Sechserblock: Utility-Module gezielt erweitert

Weiter **25 Module**, alle neuen Utility-Module standardmäßig aus / Hotkey unbelegt.
Dieser Block ergänzt **sechs Verhaltensfunktionen**, keine sechs weiteren IDs:

1. **Inventory Summary:** optionale getrennte Hotbar-/Hauptteil-Summen aus
   denselben36 eigenen Slotbeobachtungen, keine zusätzlichen Inventarzugriffe.
2. **Keystrokes:** optionaler echter lokaler Sprint-/Duck-/Bodenzustand getrennt
   von aktuellen Vanilla-Tastenmappings; keine Eingabesynthese/-aufzeichnung.
3. **Session Timer:** unpausierte Menüs optional ausschließen und/oder Fokus
   verlangen; bisherige Zählregeln bleiben Standard, keine Aktivitätsüberwachung.
4. **World Clock:** optionaler nullbasierter nominaler Zyklus/Tick/Tag-Nachtphase;
   feste Dimensionen verweigern die Phase, keine Licht-/Schlafprognose.
5. **FPS HUD:** optionale Min/Mittel/Max-Auswertung der letzten maximal60
   Client-Tickreports; keine60-Frame-/Sekunden-/Frametime- oder1%-Low-Messung.
   Ungültige Reports altern alte Werte aus; Option/Revision/Disable/Weltgrenze
   löscht den Ring, einschließlich Aus/Ein-ABA.
6. **Connection HUD:** optionale inklusive Latenzschwelle0–5000ms,0=aus;
   unbekannt/negativ bleibt unbekannt, nur eigener empfangener Wert, kein Ping.

**Sieben neue Settings**, alle bisherigen Defaults erhalten. Explizit additive
Profilfelder **52→59**; alte25-Modul-Profile nur bewusst über geprüfte neue Kopie
um sieben eingebaute Defaults ergänzen (alte19-Modul-Profile:25 Felder), keine
Auto-Migration/Aktivierung. Gemeinsame Tests erst nach allen sechs Funktionen.
Disconnect-Assertions wurden aus einer zu frühen Wegpunktprüfung hinter das
wirkliche Schließen der Welt verschoben und prüfen nun befüllte Split-/FPS-Caches;
die frühere Utility-Disconnect-Behauptung ist dadurch für diesen Block präzisiert,
nicht rückwirkend neu bewiesen. Kein neuer Mixin/Donorimport oder Gameplaypfad.

**Gemeinsam SUCCESS:** [51583535652](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51583535652),
exakt `e729e47b4777bbe145d38530a600d175064be4de`, alle **neun ausgewählten Jobs**.
Beide26.2/26.3-Builds, **56.908 Combined-/1.555 Profil-Core-Checks**, je **57 native
Screens ×30 Softwareframes /1.195 Weltassertions**, beide Linux-Launcher-
Produktionswelt-/Offline-Neustartpfade. Andere acht Core-Suiten und separate
Distribution-Probes nicht neu ausgeführt. Beide neuen nativen/Weltmarker und
Gesamtsummen beider Targets vollständig in Check-Annotationen gelesen; keine
Volltextlog-/Screenshot-Pixelinspektion. Lokal **157 Quell-/47 CI-Auswahl-/6
Launcher-Release-Quelltests** bestanden. Kein lokales Java25/Minecraft,
keine physische/GPU-/Cross-OS-/Releaseabnahme; Gesamtprojekt bleibt unvollständig.
[Bedienung](unknown-nova/UTILITY-MODULES.md) · [Exakte Belege](provenance/utility-extensions.json).

---

# Neuer Modul-Sechserblock: sechs eigenständige Utility-Module

Auf ausdrücklichen Nutzerwunsch jetzt **echte separat registrierte Module**, nicht
weitere Historienwerkzeuge. Alle starten **ausgeschaltet / Hotkey unbelegt**:

1. **Inventory Summary:** eigene36 Hauptinventar-/Hotbar-Slots, belegt/frei und
   Itemsumme; keine Container-/Shulker-/Rüstungsinhalte oder Itemaktionen.
2. **Keystrokes:** sieben aktuelle Vanilla-Bewegungstasten; auch automatisierte
   Holds, keine physischen Tasten-/Maus-/Textaufzeichnungen oder Eingabesynthese.
3. **Session Timer:** monotone lokale Aktivzeit dieser Modulperiode in geladener,
   nicht pausierter Welt; Disable/Weltwechsel setzt zurück, keine Persistenz.
4. **World Clock:** empfangene Weltuhr als Minecraft-HH:MM; getrennt vom visuellen
   Time Changer, feste Dimensionen ausdrücklich gekennzeichnet.
5. **FPS HUD:** Vanilla-Client-FPS, kein GPU-Benchmark oder Server-TPS.
6. **Connection HUD:** nur eigene empfangene PlayerInfo-Latenz; unbekannt bleibt
   unbekannt, keine Pings, Adressen, Serverliste oder TPS-Schätzung.

Jetzt **25 kanonische Module** statt19; zwei vorhandene numerische HUD-Positions-
Settings je neuem Modul. **52 ausdrücklich additive Profilfelder** statt34:
12 neue Positionswerte +6 Favoriten. Alte Profile nur über bewusste geprüfte neue
Kopie ergänzen, Defaults/Favorit=false statt aktueller Werte, keine Auto-Migration/
Aktivierung. Neuer Code eigenständig, kein zusätzlicher Mixin/Donorimport.
Die sechs Karten nutzen F1/Nova-Privacy/Clipping, sind aber noch **nicht** im alten
Sechs-Karten-Drag-Editor; kleine Viewports können manuelle Positionierung erfordern.

**Gemeinsam SUCCESS:** [51579173677](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51579173677),
alle **elf ausgewählten Jobs**: beide Builds, **7.338 Combined-/840 Profil-Core-
Assertions**, je **57 native Screens ×30 Frames /1.182 Weltassertions**, beide
Linux-Launcher-Produktionswelt-/Offline-Neustartpfade und beide Distribution-
Installer-/Offline-Probes. Andere acht Core-Suiten nicht neu ausgeführt. Neue
Native-/Weltmarker und Gesamtsummen beider Targets gelesen;26.3-Weltmarkerzeile
im Annotationstail abgeschnitten, keine zusätzliche Volltext-/Pixelinspektion.
Lokal **154 Quell-/47 CI-Auswahl-/6 Launcher-Release-Quelltests** bestanden.
Java25/Minecraft lokal nicht vorhanden. Keine physische/OS-/Releaseabnahme;
Gesamtclient/Launcher bleiben unvollständig.
[Bedienung und Profilhinweise](unknown-nova/UTILITY-MODULES.md), [exakte Belege](provenance/utility-modules.json).

---

# Vorheriger Sechserblock: lokale Respawn-Versuche sicher verwalten

1. **Mehrwortsuche:** normalisierte Suche in ID, gespeichertem Namen, Dimension,
   Blockkoordinaten und Todpunkt-Ergebnis; maximal64 Zeichen, neueste zuerst.
2. **Ergebnisansichten:** alle / Todpunkt aus / angelegt / nicht angelegt /
   Position fehlt; mit Suche kombinierbar, **keine Respawn-Erfolgsklassifikation**.
3. **Volle Details:** eingefrorene ID, Todpunkt-Ergebnis, Name, Dimension und
   Blockposition oder ausdrücklich unbekannt; lesbar auch nach Historienlöschung.
4. **Gefilterter Export:** gesamte Trefferliste separat prüfen und einmalig
   kopieren; ausdrücklicher Kein-Server-Acknowledgement-Header, kein Importformat.
5. **Ein Versuch entfernen:** exakte erfasste Identität separat bestätigen;
   unabhängig gespeicherte Tod-/Wegpunkte und Zielwahl bleiben bestehen.
6. **Verlauf leeren:** vollständige Prüfung auch filterverdeckter Versuche,
   separates Bestätigen; keine Punktlöschung, neue Anfrage oder Modulumschaltung.

Weiter **19 Module /34 additive Profilfelder**, maximal16 RAM-Einträge/8KiB Export.
Keine neuen Settings, Listener, Dateien, Uhren, Scans oder automatischen Anfragen.
Owner-/Client-thread-/Identitäts-/Revisions-/Einmaligkeitsgrenzen sowie native
Fokus-/Welt-/Verbindungs-/Resize-/Back-Grenzen schützen Bestätigungen. Fehlende
Positionen bleiben unbekannt, nicht0/0/0. „Todpunkt angelegt“ bezeichnet den
aufgezeichneten Append, nicht den heutigen Bestand oder eine Serverbestätigung.

**Gemeinsam SUCCESS:** [51572810990](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51572810990),
alle **neun ausgewählten Jobs**: betroffene Core-Suite **6.853 generierte Combined-
Assertions**, beide Builds, je **51 native Screens ×30 Frames /1.124 Weltassertions**,
beide Linux-Launcher-Produktionswelt- und isolierten Offline-Neustartpfade.
Andere neun Core-Suiten nicht neu ausgeführt; Distribution unbetroffen übersprungen.
Neue Tools-/Gesamtmarker direkt aus beiden Runtime-Annotationen gelesen; keine
zusätzliche Volltext-/Screenshot-/Pixelabnahme behauptet. Native Records isoliert
synthetisch; Weltwerkzeuge nutzen drei vorhandene echte gegatete Versuche ohne
neue Testtode/erfundene Beobachtungen. Todpunkte/Book-Revision/Zielwahl, Profilbytes,
Anfragezähler und Modulstatus unverändert. Lokal **150 Quell-/46 CI-Auswahl-/6
Launcher-Release-Quelltests** bestanden. Java25/Minecraft lokal nicht vorhanden.
Keine physische/OS-/Releaseabnahme; Gesamtclient/Launcher bleiben unvollständig.
[Bedienung](unknown-nova/RESPAWN-HISTORY-TOOLS.md), [exakte Belege](provenance/respawn-history-tools.json).

---

# Vorheriger Sechserblock: sichere lokale Sound-Historie

1. **Mehrwortsuche:** normalisierte ID-/Blockkoordinaten-Suche, negative Werte
   korrekt abrunden, maximal64 Zeichen.
2. **Sortierung:** neueste / ID / Distanz zu einem ausdrücklich erfassten eigenen
   Standort; `Standort neu` erneuert ihn, kein stilles Mitwandern oder Teleport.
3. **Ereignisdetails:** vollständige eingefrorene ID, Dimension, exakte/Block-
   Position, Gruppenzahl und Alter beim Öffnen; volle Leseansicht mit Seiten.
4. **Ansicht exportieren:** komplette gefilterte Reihenfolge separat prüfen und
   einmalig bestätigen; kein automatisches Kopieren oder Importversprechen.
5. **Eintrag entfernen:** genau die erfasste Historienidentität separat bestätigen.
6. **Historie leeren:** auch filterverdeckte Einträge prüfen; separates Bestätigen
   leert nur die Historie, **nicht HUD-Beobachtungen oder Regeln**.

Weiter **19 Module /34 additive Profilfelder**, maximal32 RAM-Gruppen/8KiB Export,
keine zusätzlichen Listener/Settings/Dateien/Scans oder Akteurs-/Basiserkennung.
Neue/gruppierte/abgelaufene Ereignisse, Lebensdauer-ABA, Fokus-/Weltwechsel,
Resize und Entfernen verwerfen ausstehende Schreib-/Löschfreigaben.

**Gemeinsam SUCCESS:** [51459914782](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51459914782),
alle **acht ausgewählten Jobs**: beide Builds, je **49 native Screens ×30 Frames /
1.089 Weltassertions**, beide Linux-Launcher-Produktionswelt- und isolierten
Offline-Neustartpfade. Neue Sound- und Gesamtmarker aus beiden Runtime-
Annotationen gelesen. **233.399 generierte Sound-Core-Assertions** im vorherigen
Core-Job erfolgreich; dessen Gesamtlauf scheiterte am alten Sofortlöschen-Test.
Nur dieser Weltfixture-Pfad wurde auf die neue separate Bestätigung korrigiert;
Core/Produktionscode unverändert, Core im grünen Folgelauf korrekt übersprungen,
Distribution ebenfalls unbetroffen. Keine zusätzliche Volltext-/Pixelinspektion.
Lokal **146 Quell-/45 CI-Auswahl-/6 Launcher-Release-Quelltests** bestanden.
Java25/Minecraft lokal nicht vorhanden; keine physische/OS-/Releaseabnahme.
Gesamtclient/Launcher bleiben unvollständig. Workflow ab jetzt: **sechs vollwertige
Funktionen implementieren, dann gemeinsam prüfen**, statt Dreierblöcken.
[Bedienung](unknown-nova/SOUND-HISTORY-TOOLS.md), [exakte Belege](provenance/sound-history-tools.json).

---

# Vorheriger Einstellungs-Dreierblock: Suche, geänderte Werte und Einzelreset

1. **Einstellungen finden:** begrenzte normalisierte Mehrwortsuche nur in
   Setting-ID/-Titel; Treffer öffnen direkt die richtige Seite des vorhandenen
   gemeinsamen Editors. Keine aktuelle Werte-/Profil-/Weltindexierung.
2. **Ansicht geändert:** mit Suche kombinierbare Abweichungen vom eingebauten
   Standard, stabile Reihenfolge und revisionsbasierter Listenaufbau; kein
   Unterschied zu einer gespeicherten Profildatei.
3. **Ein Wert zurücksetzen:** vollständige separate Prüfung von Modul/Setting/
   aktuellem → eingebautem Wert. Einmaliges Anwenden nur bei ausgeschaltetem,
   fehlerfreiem Modul; Target-ABA/Registry-Lifecycle verwerfen Freigaben.
   Andere Settingänderungen bleiben erhalten. Gesamtmodulreset bleibt separat.

Weiter **19 Module /34 additive Profilfelder**, keine neuen Settings, Dateien,
Hooks oder zweite Werteeditoren. Treffer-Generationen, Client-thread und die
vorhandenen gemeinsamen Fokus-/Welt-/Resize-/Entfernen-Grenzen bleiben wirksam.

**Gemeinsam SUCCESS:** [51437661547](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51437661547),
alle **neun ausgewählten Jobs**: alle zehn Core-Suiten, beide Builds, je **47 native
Screens ×30 Frames /1.048 Weltassertions**, beide Linux-Launcher-Produktionswelt-
und isolierten Offline-Neustartpfade. Native und Gesamt-Weltmarker gelesen;
der frühere einzelne Browser-Weltmarker liegt außerhalb der Annotationstails,
keine zusätzliche Volltext-/Screenshotinspektion behauptet. Unbetroffene
Distribution übersprungen, nicht neu gezählt. Lokal **142 Quell-/44 CI-Auswahl-/6
Launcher-Release-Quelltests** bestanden. Java25/Minecraft lokal nicht vorhanden.
Keine physische/OS-/Releaseabnahme; Gesamtclient/Launcher bleiben unvollständig.
[Bedienung](unknown-nova/SETTINGS-BROWSER.md), [exakte Belege](provenance/settings-browser.json).

---

# Vorheriger Wegpunkt-Dreierblock: Kopieren, Versatz und Dimensionskoordinaten

1. **Koordinatenkopie:** gewählten Punkt mit ausdrücklich neuem Namen als neue
   stabile ID duplizieren. Original und bisheriges Navigationsziel bleiben.
2. **Versetzte Kopie:** ganzzahlige X/Y/Z-Deltas zu gespeicherten Koordinaten
   addieren, alle Eingaben/Ergebnisse begrenzen; kein Verschieben des Originals.
3. **Nominale Dimensionskopie:** nur exakte Vanilla-Overworld-/Nether-IDs,
   X/Z8:1, negative Division abrunden, Y unverändert. Keine Portal-/Gelände-/
   Sicherheitsvorhersage, kein Teleport oder automatischer Zielwechsel.

Jedes Ergebnis geht durch eine **separate vollständige Quellen-/Ergebnisprüfung**
und einmaliges bewusstes Anhängen. Quellen-/Ziel-/Listenrevision einschließlich
ABA, Besitzer/Client-thread, Widgetgeneration, Fokus und Welt-/Verbindungskontext
schützen den vorhandenen64-Punkte-RAM-Pfad. Weiter **19 Module /34 additive
Profilfelder**, keine neuen Settings, Dateien, Netzwerkaktionen oder Renderer.

**Gemeinsam SUCCESS:** [51424322274](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51424322274),
alle **neun ausgewählten Jobs**: beide Builds, je **46 native Screens ×30 Frames /
1.024 Weltassertions**, beide Linux-Launcher-Produktionsweltpfade und isolierte
Offline-Neustarts. Betroffene Core-Suite: **50.547 View-Verträge**; andere neun
nicht erneut ausgeführt. Unbetroffene Distribution übersprungen, nicht neu gezählt.
Lokal **137 Quell-/44 CI-Auswahl-/6 Launcher-Release-Quelltests** bestanden.
Java25/Minecraft lokal nicht vorhanden. Keine physische/OS-/Releaseabnahme;
Gesamtclient und Launcher bleiben unvollständig.
[Bedienung und Grenzen](unknown-nova/WAYPOINT-TOOLS.md), [genaue Belege](provenance/waypoint-tools.json).

---

# Vorheriger Progress-HUD-Dreierblock: Größe, Akzente und Paneldeckkraft

1. **Größe 50–200 %:** komplette Karte einschließlich Text skalieren; Live-HUD,
   separate Progress-Vorschau und gemeinsamer HUD-Editor verwenden dieselben
   begrenzten Abmessungen. Hitbox, Pfeile und Snapping folgen der Größe.
2. **Drei Paletten:** Nova/Ozean/Abend färben abgeschlossene Stufen und gefüllte
   Timerbalken; Text und unvollständige Flächen behalten ihre Farben.
3. **Paneldeckkraft 0–100 %:** nur den bisherigen Hintergrund ausblenden, nicht
   Text oder Balken. Standards bleiben **100 % / Nova /100 %**.

Weiter **19 Module /drei Countdown-Timer**, jetzt **34 ausdrücklich additive
Profilfelder** statt31. Alte Profile bleiben streng abgelehnt, bis die drei
neuen Werte über die vorhandene erfasste Ergänzungsprüfung bewusst in ein neues
Profil geschrieben werden. Keine stillschweigende Migration oder Live-Übernahme.
Größenrevisionen einschließlich Änderung-und-zurück verwerfen unfertige Gesten
in beiden Editoren; Darstellungsänderungen schalten nichts und ändern weder
Timerdauer/-Restzeit noch manuelle Fortschritts-/Zählerwerte.

**Gemeinsam SUCCESS:** [51420499372](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51420499372),
alle **neun ausgewählten Jobs**: beide Builds, je **45 native Screens ×30 Frames /
987 Weltassertions**, beide Linux-Launcher-Produktionsweltpfade und isolierte
Offline-Neustarts. Betroffene Core-Suiten: **794 Timer-/274.248 Milestone-/775
Profilverträge**. Andere sieben Suiten nicht erneut ausgeführt; unbetroffene
Distribution übersprungen, nicht neu gezählt. Lokal **132 Quell-/43 CI-Auswahl-/6
Launcher-Release-Quelltests** bestanden. Java25/Minecraft lokal nicht vorhanden.
Keine physische/OS-/Releaseabnahme; Gesamtclient und Launcher bleiben unvollständig.
[Bedienung und Grenzen](unknown-nova/PROGRESS-APPEARANCE.md), [genaue Belege](provenance/progress-appearance.json).

---

# Vorheriger Watch-Dreierblock: Zustandsansichten, Einzeleintrag und Verlauf

1. **Suchansichten:** explizite Eingabe, gespeicherten Namen und gebundene UUID
   mit Mehrwortsuche filtern. Alle/Empfangen/Nicht empfangen/Ungeprüft bleiben
   getrennt; nicht empfangen ist kein Offline-/Vanish-/Staff-Beweis.
2. **Eintrag entfernen:** Originaleingabe/Name/UUID und zugeordnete Ereigniszahl
   separat prüfen/bestätigen. Nur diese Definition und ihre UUID-Ereignisse
   entfernen, anderen Verlauf erhalten; keine Löschung über bewegte Zeilenindizes.
3. **Profilverlauf leeren:** sämtliche erfassten RAM-Ereignisse prüfen und erst
   separat bestätigen. Neue Ereignisse verwerfen alte Freigaben; Definitionen,
   aktuelle Samples, Scanner und Modulaktivierung bleiben unverändert.

Weiter **19 Module /32 RAM-Definitionen /64 Ereignisse /31 additive Profilfelder**.
Keine neuen Settings, Dateien, Netzwerkabfragen, Renderer oder Module. Besitzer-,
Thread-, Definitions-/Sample-/Verlaufsrevision und vorhandene native Kontext-/
Resize-/Back-/Entfernen-Grenzen. Identische Samples bleiben gültig; beobachtete
Änderung-und-zurück-Änderung invalidiert. Welt-/Disable-Cleanup bleibt bestehen.

**Gemeinsam SUCCESS:** [51405739601](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51405739601),
alle **neun ausgewählten Jobs**: beide Builds, je **44 native Screens ×30 Frames /
971 Weltassertions**, beide Linux-Launcher-Produktionsweltpfade und isolierte
Offline-Neustarts. Betroffene Core-Suiten: **374.626 Environment-/673 Profilverträge**.
Andere acht Suiten nicht erneut ausgeführt, unbetroffene Distribution übersprungen,
nicht neu gezählt. Lokal **127 Quell-/42 CI-Auswahl-/6 Launcher-Release-Quelltests**.
Keine physische Eingabe-/Fokus-/GPU-/Windows/macOS-/Account-/Releaseabnahme;
Gesamtclient und Launcher bleiben unvollständig.
[Bedienung und Grenzen](unknown-nova/WATCH-MANAGEMENT.md), [exakte Nachweise](provenance/watch-management.json).

---

# Neuer Tasten-Dreierblock: Konfliktpartner, Suchansichten und bestätigtes Lösen

1. **Konfliktpartner:** vollständige umgebrochene/paginierte Namen und Tokens
   anderer Vanilla-/Nova-Belegungen mit derselben exakten Plattformtaste.
   Erfasste schreibgeschützte Liste, keine automatische Konfliktbehebung.
2. **Suchansichten:** normalisierte Mehrwortsuche mit Alle/Konflikte/Belegt/
   Unbelegt kombinieren. Stabile Reihenfolge, Pagination und frische Zeilen-
   Callbacks nach beobachteten Änderungen; keine neuen Profileinstellungen.
3. **Eine Belegung lösen:** genaue Nova-Modul-Taste → Unbelegt separat prüfen
   und bestätigen, Peer-Tasten/Modulstatus/Profilbytes erhalten. Vanilla speichert
   danach seine aktuellen Optionen; Nova-Eingabequeues/-Freigaben werden verworfen.

Weiter **19 Module / standardmäßig unbelegte Modul-Tasten /31 additive
Profilfelder**. Normales Zuweisen bleibt in Vanilla-Steuerung; kein eigener
Dateischreiber, keine neue Eingabehook-/Mixin- oder Auto-Zuweisungslogik.
Revisionsschutz gilt für **beobachtete** Plattformänderungen, nicht für fremdes
vollständig zwischen zwei Beobachtungen verstecktes Umbelegen-und-zurück.

**Gemeinsam SUCCESS:** [51366629172](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51366629172),
alle **neun ausgewählten Jobs**: beide Builds, je **44 native Screens ×30 Frames /
959 Weltassertions**, beide Linux-Launcher-Produktionsweltpfade und isolierte
Offline-Neustarts. **Alle zehn Core-Suiten** bestanden, darunter71.762 CoreContracts
mit neuer BindingCatalog-Logik. Unbetroffene Distribution übersprungen, nicht neu
gezählt. Lokal **123 Quell-/42 CI-Auswahl-/6 Launcher-Release-Quelltests**.
Keine physische Eingabe-/Fokus-/GPU-/Windows/macOS-/Account-/Releaseabnahme;
Gesamtclient und Launcher bleiben unvollständig.
[Bedienung und Grenzen](unknown-nova/BINDING-TOOLS.md), [exakte Nachweise](provenance/binding-tools.json).

---

# Neuer Timer-Dreierblock: Restzeit, Vorgabenkopie und Ablaufverlauf

1. **Restzeit korrigieren:** ±60 Sekunden im vorhandenen Timer-Werkzeugtab,
   begrenzt auf null bis Vorgabe. Dauer bleibt gleich, pausiert bleibt pausiert;
   manuelles null erzeugt kein Ablaufereignis und startet nichts automatisch.
2. **Vorgabe kopieren:** Quelle wählen, beide bereits pausierten Ziele mit
   Vorher-/Nachher-Dauer prüfen, separat bestätigen. Nur Ziele zurücksetzen;
   Quellfortschritt und laufende Quelle bleiben unangetastet. Besitzer-/Revision-
   und native Widget-/Kontextgrenzen verhindern alte oder doppelte Freigaben.
3. **Ablaufverlauf:** maximal16 lokal beobachtete Abläufe im RAM, neueste zuerst,
   paginiert und separat bestätigt leerbar. Tatsächlicher Weltwechsel pausiert
   alle Timer und leert den Verlauf; keine Persistenz oder Serverzeitaussage.

Weiter **19 Module / drei Timer / 31 bekannte additive Profilfelder**, keine
neuen Settings/Profilkeys/Renderer. Bestehende Dauerfelder bleiben erhalten,
Korrektur/Kopie/Verlauf aktivieren weder Modul noch Timer automatisch.

**Gemeinsam SUCCESS:** [51362408896](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51362408896),
alle **neun ausgewählten Jobs**: beide Builds, je **44 native Screens ×30 Frames /
950 Weltassertions**, beide Linux-Launcher-Produktionsweltpfade samt isoliertem
Offline-Neustart. Betroffene Core-Suiten: **794 Timer /33.211 Fortschritt /
673 Profilverträge**. Andere sieben Suiten nicht erneut ausgeführt; unbetroffene
Distribution übersprungen, nicht neu gezählt.
Lokal **119 Quell-/42 CI-Auswahl-/6 Launcher-Release-Quelltests** bestanden.
Keine physische Eingabe-/Fokus-/GPU-/Windows/macOS-/Account-/Releaseabnahme;
Gesamtclient und Launcher bleiben unvollständig.
[Bedienung und Grenzen](unknown-nova/TIMER-TOOLS.md), [genaue Nachweise](provenance/timer-tools.json).

---

# Neuer Sound-Regel-Dreierblock: Definition testen, Überdeckung und sichere Entfernung

1. **Sound prüfen:** konkrete ID im bestehenden Regelfeld testen; dieselbe erste
   passende Regel wie live, aber nur konfigurierte Route/Priorität/Abstand.
   Kein Audio, keine Uhr-/Cooldown-/Verlauf-/HUD-Mutation oder Modulaktivierung.
2. **Überdeckung:** vollständig durch ein einzelnes früheres Muster abgedeckte
   Regeln mit stabiler Verursacher-ID markieren; maximal120 Musterpaare, keine
   Teilüberschneidungs-, Soundexistenz- oder Quellenbehauptung.
3. **Entfernen:** genaue Regel/Revision erfassen, vollständiges Muster im vorhandenen
   Eingabefeld inspizieren, separat einmalig bestätigen. Nur dieser ID-Cooldown
   entfällt; fremde Regeln/Abstände bleiben erhalten. Kein Undo/Auto-Backup.

Weiter **19 Module / 16 RAM-Regeln / 31 bekannte additive Profilfelder**, keine
neuen Settings/Renderer/Listener. Feld-, Fokus-, Welt-, Resize-, Back- und
Revisionsgrenzen bleiben strikt. Die Liste baut nach geändert-und-zurückgeändert
auch bei gleichen Werten anhand der Revision neue gültige Zeilen-Callbacks auf.

**Gemeinsam SUCCESS:** [50997052745](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50997052745),
8 ausgewählte Jobs: beide Builds, je **44 native Screens ×30 Frames /934 Welt-
Assertions**, beide Linux-Launcher-Weltpfade samt isoliertem Offline-Neustart.
**228.232 SoundContracts** im Erstlauf bestanden; dieser scheiterte danach am
ABA-Zeilen-Neuaufbau. Produkt-UI korrigiert, neue Fresh-Capture-Assertion ergänzt,
keine Sicherheitsprüfung gelockert. Unveränderte Core-Suite und unbetroffene
Distribution im Folgelauf übersprungen, nicht neu gezählt; andere neun Core-Suiten
in diesem Block nicht wieder ausgeführt. Lokal **115 Quell-/42 CI-Auswahltests**.
Keine physische Audio-/Eingabe-/Fokus-/GPU-/Windows/macOS-/Account-/Releaseabnahme;
Gesamtclient und Launcher bleiben unvollständig.
[Bedienung und Grenzen](unknown-nova/SOUND-DIAGNOSTICS.md), [genaue CI-/Fehlernachweise](provenance/sound-diagnostics.json).

---

# Neuer Wegpunkt-Dreierblock: Sortieren, Bearbeiten und Dimension aufräumen

1. **Listenansicht:** Erstellung/Name/Entfernung, bestehende Suche und Pagination;
   Entfernung nur innerhalb derselben Dimension, fremde zuletzt, Name/ID als
   Gleichstand. Reihenfolge bleibt zwischen Listenaktionen stabil.
2. **Ziel bearbeiten:** bestehende fünf Felder mit erfasstem Vorher-/Nachher-
   Stand, separater Bestätigung und Besitzer-/Revision-/Weltgrenzen; ID,
   Listenplatz und Zielwahl bleiben erhalten, auch bei voller64-Punkte-Liste.
3. **Dimension leeren:** paginierte erfasste Löschliste in der vorhandenen
   Transfervorschau, separater destruktiver Button; umfasst auch durch Suche
   ausgeblendete Punkte dieser Dimension, fremde Punkte bleiben unverändert.

Weiter **19 Module**, **64 RAM-Punkte**, **31 bekannte additive Profilfelder**;
keine neuen Settings/Persistenzdateien/Renderer, kein Teleport oder Auto-Export.
Revision-ABA, Feldänderung, Resize, Back, Welt-/PLAY-Wechsel verwerfen alte Aufträge.
Die Bestätigung verbraucht einen Plan einmalig; kein Undo/automatisches Backup.

**Gemeinsam SUCCESS:** [50832189268](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50832189268),
alle **9 ausgewählten Jobs**: beide Builds, je **44 native Screens × 30 Frames /
902 Welt-Assertions**, beide Linux-Launcher-Weltpfade samt isoliertem Offline-
Neustart. **45.583 View-/Wegpunktverträge** ausgeführt; andere neun Core-Suiten
nicht erneut ausgeführt, unbetroffene Distribution übersprungen, nicht neu gezählt.
Lokal **111 Quell-/42 CI-Auswahltests**. Keine physische Eingabe-/Fokus-/GPU- oder
Windows/macOS-/Account-/Signatur-/Releaseabnahme; Gesamtclient/Launcher weiter offen.
[Bedienung und Grenzen](unknown-nova/WAYPOINT-MANAGEMENT.md), [genaue Job-Nachweise](provenance/waypoint-management.json).

---

# Neuer Diagnose-Dreierblock: Zielblock, Überlebenswerte und Lichtextrema

1. **World Info:** optional Registry-ID/Position des vorhandenen Vanilla-
   Blocktreffers; Fokus-/Screen-/Pause-/Lebens-/Zuschauer-/Reichweiten-Guards,
   Bauhöhe und geladener Chunk vor Zugriff. Keine eigene Suche/Strahlverfolgung.
2. **Status HUD:** optionale eigene Luft-/lokale Feuerticks und separate
   inklusive Hungerwarnschwelle (0 = aus). Keine Statusänderung/Serverprognose.
3. **Lichtraster:** optionale Positionen des kleinsten/größten gemessenen
   Blocklichts, deterministische Gleichstände, **derselbe 27-Positionen/Tick-Scan**;
   keine zweite Suche, Lichtquellen- oder Spawnprognose.

Weiter **19 kanonische Teileinträge** und dieselben Karten/Privacy-/F1-Pfade.
Vier neue Settings standardmäßig aus; ausdrücklich ergänzbare Profilfelder nun
**31**. Striktes Laden/Importieren/Vergleichen, Quelle und Sitzung bleiben geschützt.

**Gemeinsam grün:** [50662666436](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50662666436),
8 ausgewählte Jobs: beide Builds, je **44 native Screens × 30 Frames / 884 Welt-
Assertions**, beide Linux-Launcher-Weltpfade samt isoliertem Offline-Neustart.
Vier betroffene Core-Suiten im Erstlauf grün: **39.856 View / 33.211 Milestone /
673 Profil / 369.134 Environment**. Erstlauf scheiterte danach am exakten
Lichtvergleich nach neuer Block-Fixture; nur Testreihenfolge korrigiert, keine
Produktprüfung gelockert. Unveränderte Core-Suiten und unbetroffene Distribution
im Folgelauf übersprungen, nicht neu gezählt. Lokal **107 Quell-/42 CI-Auswahltests**.
Keine physische Eingabe-/Fokus-/GPU-/Windows/macOS-/Account-/Releaseabnahme;
Gesamtclient und Launcher weiter unvollständig.
[Bedienung und Grenzen](unknown-nova/DIAGNOSTIC-DISPLAYS.md), [genauer Nachweis](provenance/diagnostic-displays.json).

---

# Neuer Gameplay-Dreierblock: Zoom, Ausrüstung und TNT-Priorität

1. **Zoom:** optionale 0–1000-ms-Einfahrt im bestehenden FOV-Hook; Loslassen,
   Screen/Fokus/Pause und Disable geben sofort Vanilla zurück. Standard 0 bleibt sofort.
2. **Status HUD:** optionale eigene Rüstungs-/Nebenhand-Haltbarkeit, exakte
   Warnschwelle mit vorderem `!`; kein Itemname, kein Inventarzugriff auf andere Spieler.
3. **TNT Timer:** optional Restzündzeit zuerst und Warnmarkierung, weiterhin
   höchstens 256 besuchte Entities/Tick und 1–8 Zeilen; keine Serverzeitprognose.

Weiter **19 kanonische Teileinträge**. Fünf neue Settings mit konservativen Defaults;
explizite eigene Profilergänzung jetzt **27 bekannte additive Felder**. Kein neuer
Formatheader, kein automatisches Upgrade/Laden oder Aktivieren. Alle 31 nichtleeren
Kombinationen der fünf Ergänzungen geprüft; Quelle und Sitzung bleiben unverändert.

**Gemeinsam grün:** [50610084990](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50610084990),
8 ausgewählte Jobs: beide Builds, je **44 native Screens × 30 Frames / 838 Welt-
Assertions**, beide Linux-Launcher-Weltpfade und isolierte Offline-Neustarts.
Alle zehn Core-Suiten bereits im Erstlauf grün (**38.803 View-/580 Profilverträge**).
Zwei neue TNT-Fixtureprobleme korrigiert, keine Produktprüfung gelockert; Core im
finalen Lauf unverändert und Distribution unbetroffen übersprungen, nicht neu gezählt.
Lokal **103 Quell-/42 CI-Auswahltests** grün. Keine physische Eingabe-/Fokus-/GPU-
oder Windows/macOS-/Account-/Releaseabnahme; Gesamtclient/Launcher weiterhin unvollständig.
[Bedienung und Grenzen](unknown-nova/GAMEPLAY-DISPLAYS.md), [vollständiger Nachweis](provenance/gameplay-displays.json).

---

# Neuer Dreierblock: Standardwerte, Profilvergleich und sichere Dateiaufgaben

1. **Modul-Standardwerte:** erfasste Vorschau der Abweichungen, separate einmalige
   Bestätigung nur bei ausgeschaltetem/fehlerfreiem Modul; keine Aktivierung.
2. **Gespeicherte Profile vergleichen:** zwei streng validierte eingefrorene
   Dateisnapshots mit paginierten Differenzen – ohne Laden oder Schreibbutton.
3. **Speichern/Löschen:** eigene Bestätigung mit Dateiaufgabe/Bytegrößen und
   erfasster Dateirevision; Änderung/Ersetzung blockiert den Auftrag. Bestehende
   sichere Directory-/NOFOLLOW-/Kapazitätsgrenzen und advisory Schreibsperre bleiben.

**Verifiziert:** [50538258659](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50538258659),
8 ausgewählte Jobs grün; beide Builds und je **44 native Screens × 30 Frames /
822 Welt-Assertions**, beide Linux-Launcher-Weltpfade und isolierte Offline-
Neustarts. **10.282 Framework-/387 Profilverträge** und alle übrigen Core-Suiten
bereits im Erstlauf grün; dieser scheiterte am fehlenden checked-IO-`throws`
des neuen Test-Helfers. Nur Testdeklaration korrigiert; unveränderte Core-Suiten
im finalen Lauf und Distribution übersprungen, nicht als neue Passes gezählt.
Lokal **100 Quell-/42 CI-Auswahltests** bestanden. Keine neuen Module/Profilfelder,
weiter 19 kanonische Teileinträge/22 bekannte additive Felder. Kein OS-atomarer
Compare-and-Swap gegen fremde Prozesse; keine Hardware-/Account-/Releasefreigabe.
Gesamtzusammenführung/Launcher bleiben unvollständig.
[Bedienung und Grenzen](unknown-nova/PROFILE-REVIEWS.md), [genaue Nachweise](provenance/value-tools.json).

---

# Neuer gemeinsamer Dreierblock: Modul-Tasten, Workspace und Profil-Ladeprüfung

1. **Modul-Tasten:** 19 standardmäßig unbelegte Vanilla-Umschaltbelegungen,
   native Steuerungsseite, Konflikt-/Repeat-/Gameplay-Guards; nicht in Nova-Profilen.
2. **Workspace:** kombinierbarer Statusfilter und stabile Listen-/Namens-/
   Favoritensortierung zusätzlich zu Suche, Kategorie und Favoritenansicht.
3. **Profilprüfung:** eigene paginierte Differenzansicht, eingefrorene Dateibytes,
   separate einmalige Bestätigung; Revisionen verwerfen auch zurückgeänderte
   Werte. Kein automatisches Deaktivieren/Pausieren/Aktivieren oder Schemawechsel.

**Gemeinsam grün:** [50494838492](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50494838492)
mit 9 ausgewählten Jobs, beiden Builds, je **40 nativen Screens × 30 Frames /
796 Welt-Assertions** sowie beiden Linux-Launcher-Weltpfaden und isolierten
Offline-Neustarts. Reiner Test-Folgelauf
[50495360794](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50495360794)
mit 7 ausgewählten Jobs: **10.264 Framework-/344 Profilverträge**, beide Builds
und je 40 × 30 native Frames. Unveränderte Welt-/Launcherprüfungen im Folgelauf
und Distribution in beiden Läufen übersprungen, nicht als neue Passes gezählt.
Lokal **97 Quell-/42 CI-Auswahltests** bestanden. Weiter 19 kanonische Teileinträge,
22 bekannte additive Profilfelder; Gesamtclient/Launcher bleiben unvollständig.
Keine physische Tastatur-/Fokus-/GPU-Abnahme oder Windows/macOS-/Account-/Releasefreigabe.
[Bedienung und Grenzen](unknown-nova/WORKSPACE-TOOLS.md), [genaue Herkunft/Nachweise](provenance/workspace-tools.json).

---

# Gemeinsamer Dreierblock: Sound-Regeln und Beobachtungslisten

Drei vollständige Erweiterungen vor der gemeinsamen Testserie:

1. **Sound-Regeln bearbeiten/priorisieren:** Muster, Route, Abstand 0–30000 ms
   und Priorität ändern; stabile Regel-ID, Entwurf → Prüfen → Bestätigen.
2. **Sound-Regeln importieren/exportieren:** eigenes geordnetes Nova-v1-Format,
   maximal 16 Regeln / 8 KiB, eingefrorene Vorschau und nur atomar anhängen.
3. **Staff-Beobachtungsliste importieren/exportieren:** maximal 32 ursprüngliche
   Namen/UUIDs / 8 KiB; keine kopierten Profil-/Anwesenheits-/Staff-Behauptungen.

Kein neues Modul, weiter **19 kanonische Teileinträge**, **keine neuen
Profileinstellungen** und kein automatisches Speichern, Laden oder Aktivieren.
Bestätigungen sind an Liste/Welt/Verbindung gebunden; Entwurfsänderung,
Fokusverlust, Resize und Verlassen verwerfen sie. Gleiche RAM-Lebensdauer wie
bisher; bewusst kopierte Clipboardtexte müssen selbst verwaltet werden.

**Verifiziert:** [CI 50461700741](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50461700741)
**alle 8 ausgewählten Jobs grün**: beide Zielbuilds/JAR-Grenzen, je **38 native
Screens × 30 Frames / 785 Welt-Assertions** sowie beide Linux-Launcher→
Produktionsclient-Weltpfade und netzwerkisolierte Offline-Neustarts. Echte
Wiedergabe vor/nach Prioritätsänderung, volle 160-Zeichen-Muster im paginierten
320px-Review, eingefrorene Importe/Exporte, veraltete Callback-/Listen-/Welt-/
Disconnect-Guards und unveränderte Profilbytes geprüft.
**Reine Core-Verträge:** 222.595 Soundprüfungen im dokumentierten Wrap-Folgelauf;
368.104 Environment-/316 Profilprüfungen bereits im Erstlauf grün. Unveränderte
Core-Suiten im letzten Fixturelauf und unbetroffene Distribution übersprungen,
nicht als neue Passes gezählt. Lokal **95 Client-Quell-/42 CI-Auswahltests** grün.
Die anfängliche 26.3-Button-Testansteuerung wurde auf echte native Callbacks
korrigiert; zufällige Blockticks nur im alten festen Amethyst-Testaufbau
abgestellt. Keine Produktschutzprüfungen oder exakten Scannererwartungen gelockert;
fehlgeschlagene und korrigierte Läufe sind im Nachweis erhalten.
[Bedienung, Formate und Grenzen](unknown-nova/SESSION-TOOLS.md),
[Herkunft und Nachweise](provenance/session-tools.json).
Gesamtzusammenführung/Launcher bleiben unvollständig, keine Produktionsfreigabe.

---

# Auto Respawn: lokaler Versuchsverlauf und optionaler Tod-Wegpunkt

**`-` → Auto Respawn → Details → Respawn-Verlauf**. Weiterhin **19 kanonische
Teileinträge**; kein zweites Respawn-/Wegpunktframework. Die bestehende Wartezeit
(0–200 Ticks, Standard 20), DeathScreen-/Hardcore-/Spectator- und Fokus-Guards
bleiben erhalten. **Nur ein lokaler automatischer Versuch pro beobachtetem Tod**,
keine Chatbefehle und kein Wiederholungsversprechen bei Serverablehnung.

- **RAM-Verlauf mit höchstens 16 Einträgen**, neueste zuerst und paginiert:
  lokale Anforderung, eingefrorene erste empfangene Totposition und Ergebnis der
  optionalen Wegpunktanlage. **Kein Servererfolgsnachweis**, keine Todesursache,
  kein Killernachweis und nicht zwingend die exakte Position des tödlichen Treffers.
  Manuelles Respawnen vor Ablauf legt weder Verlaufseintrag noch Tod-Wegpunkt an.
- **Tod-Wegpunkt vor Auto-Respawn** ist **standardmäßig false**. Nur bei einem
  tatsächlich anstehenden automatischen Versuch: eingefrorene Blockkoordinaten
  (auch negative Werte abgerundet), eigene Namen `Tod <ID>` mit kollisionsfreiem
  Suffix, normale 64er-Buchgrenze. Kein Überschreiben und **keine Zielwahl**.
  Volles Buch/fehlende Position überspringt nur den Punkt, nicht das Respawnen.
- **Kopieren** und **Wegpunkt …** sind ausdrückliche Aktionen auf dem erfassten
  Eintrag, keine wandernden Zeilenindizes. Die zweite Aktion öffnet die vorhandene
  Fünf-Feld-Eingabe: **Prüfen → Bestätigen**, nur anhängen, kein Teleport oder
  Navigationswechsel. Ein vorher gelöschter/verdrängter Eintrag darf nichts mehr
  kopieren/vorbereiten; nach Erfassung gilt die bestehende Welt-/Sitzungsbindung.
- Modul-Aus erhält den Verlauf; **Verlauf leeren**, Welt-/Dimensionswechsel,
  Disconnect und Clientende verwerfen ihn. Leeren entfernt **keine** bereits
  unabhängig angelegten Wegpunkte. Diese bleiben nach den bestehenden Regeln bis
  zum Verbindungsende im RAM. **Koordinaten auf diesen Screens sichtbar** –
  HUD Privacy verdeckt sie nicht. Keine automatische Datei-/Clipboard-/Chat-Ausgabe.
- Nur `setting.auto-respawn.death-waypoint` wird ausdrücklich im Profil gespeichert,
  nie Verlauf oder Koordinaten. Normales Laden/Import bleibt strikt. Ältere eigene
  Profile über den bestehenden **Kopie prüfen**-Upgradeweg prüfen und unter neuem
  Namen speichern: jetzt **22 bekannte optionale Ergänzungen**, neuer Wert immer
  eingebautes `false`, selbst wenn live `true`. Kein Auto-Upgrade/Aktivieren.

**Verifiziert:** [CI 50396525086](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50396525086)
**alle 9 ausgewählten Jobs grün**: 3.405 reine Combined-/316 Profilverträge,
beide Zielbuilds/JAR-Grenzen, je **35 native Screens × 30 Frames / 746
Welt-Assertions** sowie beide Linux-Launcher→Produktionsclient-Weltpfade und
netzwerkisolierte Offline-Neustarts. Fünf echte Tode im gemeinsamen Fixture:
manueller Abbruch ohne Eintrag, default-off und eingeschalteter Todpunkt,
Namenskollision/volles Buch, explizites Kopieren/bestätigte Wegpunktübernahme,
alte Widgets nach Leeren gesperrt und tatsächlicher Disconnect-Cleanup.
RAM-Limit/Eviction/Threadbindung werden separat in reinen Verträgen geprüft;
Server-Lebendigbestätigung ist eine unabhängige Testassertion, **kein Logstatus**.
Lokal **91 Client-Quell-/41 CI-Auswahltests** grün. Unbetroffene Distribution und
andere Core-Suiten nicht erneut gestartet; Skips nicht als bestanden gezählt.
[Herkunft, genaue Semantik und Nachweisstatus](provenance/respawn-history.json).
Die Gesamtzusammenführung und der Launcher sind **weiter unfertig**; keine
Produktionsfreigabe, kein Windows-/macOS-/Konto-/Hardware-/Anti-Cheat-Versprechen.

---

# Auto Replenish: Offhand-Stapel und ausdrücklich gewählte Hotbar-Vorlagen

**`-` → Auto Replenish → Details** (bei kleinen Fenstern `<` / `>`).
Zwei neue, unabhängig wählbare Optionen im **bestehenden** Modul, beide
**standardmäßig false**; weiterhin **19 kanonische Teileinträge**, kein zweiter
Inventar-/SWAP-Manager und keine automatischen Tastendrücke oder eigene Pakete.

## Vorhandene Offhand-Stapel

**Vorhandene Offhand-Stapel** tauscht einen noch vorhandenen kleinen,
stapelbaren Offhand-Stapel gegen eine größere exakt passende Reserve aus dem
Hauptinventar **9–35**. Dieselbe Restmengen-Schwelle **1–63** (Standard 8),
Reserve muss zusätzlich über dieser Schwelle liegen. Items **und sämtliche
Datenkomponenten** müssen übereinstimmen, nicht nur Item-ID/Anzeigename.
Der kleine Stapel verbleibt im Quellslot; keine Merge-/Cursor-Klickfolge.
**Keine leere Offhand auffüllen/merken**, keine Schilde/Totems/Werkzeuge als
Stapel behandeln und keine Hotbar als Reserve nehmen. Bestehende geeignete
Hotbar-Ziele gehen vor, **Auto Totem behält erste Budgetpriorität**. Ein durch
Totem ersetztes Offhand-Ziel darf keinen alten Stack-Nachfüllklick auslösen.

## Leere Hotbar aus RAM-Vorlage

Diese Option merkt nur **während des aktivierten Moduls tatsächlich beobachtete
nichtleere stapelbare Hotbar-Items**, höchstens **9 private Kopien mit Count 1**,
einschließlich ihrer Komponenten. Wird ein solcher Slot später leer, darf eine
exakt passende größere Hauptinventarreserve dort per normalem SWAP hinein.
Auch hier muss die Reserve über der Restmengenschwelle liegen; unbekannte leere
Slots werden **nie** aus Reserveinhalten erraten. Keine Werkzeug-/Rüstungs-
Vorlagen; beobachteter nichtstapelbarer Ersatz verwirft den alten Slottyp.
Beobachteter anderer stapelbarer Ersatz ersetzt die Vorlage bewusst.

- **Aktiven Hotbar-Slot auslassen** bleibt standardmäßig true und gilt auch für
  leere Slots. Nach letztem Verbrauch im aktiven Slot zunächst selbst einen
  anderen Slot wählen oder diese vorhandene Schutzoption bewusst ausschalten;
  Nova wechselt niemals automatisch den ausgewählten Slot.
- **GUI öffnen** (auch nicht pausierendes Nova-UI), fremdes Menü, belegter Cursor,
  Fokusverlust, Pause, Tod/Spectator/fehlender Spielkontext, Spielerwechsel,
  Modul-Aus/Fault/Weltwechsel verwerfen alle Vorlagen. Nach GUI-Schließen nur
  die dann vorhandenen Stapel neu lernen, keine vormals manuell geleerten Slots
  wiederherstellen. Ausschalten der Option leert den Cache beim nächsten Tick.
- Halten von **Drop/Q** oder **Handtausch/F** verwirft Vorlagen und blockiert
  **beide** gemeinsamen Inventarautomatiken. Die konfigurierte Vanilla-Belegung
  wird gelesen, keine festen Tasten simuliert. Das ist kein Beweis, dass jeder
  kurze physische Tastendruck oder jede fremde Mod-Inventaraktion erkannt wird.
- Normale Use-/Attack-/Platzierungseingabe darf Vorlagen erhalten, blockiert aber
  weiterhin **jede automatische Aktion**. Erst nach Freigabe und frischer
  ununterbrochener Wartezeit darf nachgefüllt werden. Kein Hintergrund-Countdown
  über Kontextunterbrechungen hinweg.

**Keine Ursachenerkennung:** Ein leerer Slot kann durch Verbrauch, serverseitige
Änderung oder eine außerhalb der erkannten GUI-/Tasten-Guards ausgeführte Aktion
entstehen. Bei eingeschalteter Option zählt der beobachtete Slotzustand, kein
angeblich belegter Verbrauchsvorgang. Wer dies nicht möchte, lässt sie aus.
Keine Vorlagen-/Item-/Komponentendaten in Profilen, Dateien oder Clipboard,
keine Wiederherstellung nach Disconnect. Nur die zwei booleschen Optionen sind
über den bestehenden ausdrücklichen Profilweg speicherbar.

## Gemeinsame Grenzen und Profilkompatibilität

Weiter **höchstens ein versuchter Vanilla-SWAP pro Clienttick insgesamt**, reserviert
vor dem Klick. Eigene normale Inventarmenü-ID 0, leerer Cursor, lebender Nicht-
Spectator, kein Screen/Use/Attack/Use-Key, Fokus und unpausiertes Spiel; Quelle und
Ziel mit exakten Counts/Komponenten in Inventar **und** Menü unmittelbar erneut
prüfen. Verzögerung **1–100 aufeinanderfolgende erlaubte Ticks**, Standard 10.
Gesperrtes Budget erhält bereite Kandidaten, nächste Ticks planen erneut; kein
Bypass-/Transaktions-/Serverakzeptanzversprechen und kein Totem-Pop-Modus.

Neue Keys `setting.auto-replenish.empty-hotbar` und
`setting.auto-replenish.offhand-stacks`. Normales Laden/Importieren alter Layouts
bleibt exakt/abweisend ohne Teilanwendung. Über **Profile → Transfer → Nova ergänzen
→ Vorschau → Neu speichern** können bekannte fehlende Felder mit eingebautem
**false** ausdrücklich unter neuem Namen ergänzt werden, unabhängig von aktuell
true gewählten Optionen. Enge Positivliste jetzt **21 bekannte optionale Felder**,
keine beliebigen neuen Modul-/Favoriten-/Donorkeys, kein Auto-Load oder Aktivieren.

**Nachgewiesen:** **88 Client-Quellprüfungen** grün. Unveränderte Core-
Verträge aus [Lauf 50384525542](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50384525542)
bei `5ab0730`: **22.556 Inventar-Regelprüfungen und 312 Profilverträge** bestanden
(generierte Planer-/Guardfälle sind nicht entsprechend viele Gameplay-Szenarien).
[Weltlauf 50385767962](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50385767962)
für Fixturekorrektur `c08f8d5`: **alle 8 ausgewählten Jobs erfolgreich**, beide
Fabric-/JAR-Builds, je **34 native Screens à 30 Frames und 731 Weltassertionen**,
beide **Launcher-Welt-/Offline-Neustartpfade**. Neue PASS-Marker pro Ziel bestätigen
native Moduswahl/21-Feld-Upgrade-UI und echte akzeptierte Offhand-/Leerslot-SWAPs,
Komponenten-/Count-/Erhaltungsschutz, keine unbekannten Vorlagen, aktive Slot-
Sperre, GUI-Verwerfen, Use-Retention ohne Aktion bis Freigabe, Drop-Eingabe,
nichtstapelbaren Ersatz, Profilisolierung, Totem-Priorität und Dimensions-Cleanup.

Der erste Lauf scheiterte nach bestandenem Core/Build/No-World-UI in allen
Weltverbrauchern am GUI-Test: Die serverseitige Slot-Leerung war beim vorzeitigen
GUI-Schließen noch nicht am Client angekommen, daher wurde der noch sichtbare
alte Stapel neu gelernt. Die Fixture wartet jetzt bei weiterhin geöffnetem GUI
auf den empfangenen leeren Slot und prüft dort erneut Null-Vorlagen, bevor sie
schließt; die anschließende Nicht-Nachfüllprüfung bleibt unverändert. Keine
Prüfung entfernt/abgeschwächt und keine Produktionslogik geändert. Unveränderte
Core-Verträge wurden für diese Synchronisationskorrektur bewusst nicht erneut
ausgeführt. Distribution und unbetroffene Launcher-Frontend-/Drei-OS-/CDN-Pfade
wurden nicht neu abgenommen; ausgelassene Jobs sind kein Erfolgsnachweis.
[Herkunft/Nachweise/Grenzen](provenance/replenish-modes.json).
Die neuen Leerslot-Welttests entfernen Items gezielt als Fixture auf dem echten
integrierten Server; **kein Nachweis natürlichen Essens/Blockplatzierens/Totem-Pops,
externer Server oder physischer Eingabe**. Windows/macOS/Konten/Signierung/GPU-
Pixel-/Gesamtproduktfreigabe und übriger Donor-/Launcherumfang bleiben offen.

---

# Block ESP und Amethyst: ein gemeinsamer begrenzter Scanner

**`-` → Suche „Block ESP“ oder „Amethyst“ → Details.** Der bisherige Eintrag
heißt jetzt **Block ESP / Amethyst**, behält aber seine kanonische ID
`amethyst-scanner`, Favoriten und vorhandenen Einstellungen. Kein paralleles
Block-ESP-Modul: **weiterhin 19 kanonische Teileinträge**, genau ein Scanner,
ein Lesebudget, eine gemeinsame nächste-32-Liste und der vorhandene Renderer.
Das gesamte Modul startet weiter aus; die drei neuen Familien sind zusätzlich
**standardmäßig aus** und über die paginierten Details einzeln wählbar.

## Gemeinsam verfügbare Blockgruppen

- **Amethyst unverändert:** knospender Amethyst, volle Cluster, optional kleine,
  mittlere und große Knospen. Erstere zwei weiterhin vorausgewählt, Knospen aus.
- **Lagerblöcke:** normale/gefangene Truhen (gemeinsame Fundart), Endertruhen,
  Fässer, ungefärbte und alle gefärbten Shulkerkisten (gemeinsame Fundart), Trichter.
  **Keine Inhalte**, Füllstände, Besitzer oder gespeicherte Itemdaten lesen.
- **Ausgewählte Erze:** Diamant- und Smaragderz jeweils einschließlich Tiefenschiefer-
  Variante sowie Antiker Schrott. Kein beliebiger Block-ID-/Tag-/Donorlistenimport.
- **Spawner:** nur der empfangene normale Spawnerblock. Keine Trial-Spawner,
  Mobtypen, Timer, Loot-/Spawn-NBT oder Serveridentität ableiten.

Zusammen **14 Fundarten** mit Farben im vorhandenen Einheitswürfel-Konturpfad.
Ein Block hat genau eine Fundart; Varianten werden bewusst zusammengefasst.
Konturen benutzen weiterhin Vanilla-Tiefentest: **keine Zusage, verdeckte Blöcke
sichtbar zu machen**, keine eigenen Durch-Wand-Shader oder Tracer. Form-/Inventar-
Modelle werden nicht rekonstruiert; Doppeltruhen bleiben zwei Blockwürfel.

## Ein Scan, eine Liste, ein bewusster Wegpunktpfad

Radius **1–16** (Standard 4), höchstens **128 Positionen pro Clienttick insgesamt**,
einschließlich nicht verfügbarer Positionen; nicht je aktivierter Familie.
Bauhöhen- und `hasChunkAt`-Guard vor Blockzustandszugriff. Keine Chunkanfragen,
Palette-/Region-/Serverabfragen, Worker oder Netzwerk-Probes. Der abgeschlossene
zeitversetzte Würfelscan hält gemeinsam nur die **nächsten 32** Funde aller
gewählten Familien; deshalb können häufige Lagerfunde fernere Erze verdrängen.
Anzeige-Filter ändern weder Quellliste noch Scanauswahl oder Priorität.

**Beobachtungen → Block-Funde** ersetzt den bisherigen Tab „Amethyst-Funde“.
Suche nach Fundart/Koordinaten und sieben **Art**-Ansichten: alle, knospend,
Cluster, Knospen, Lager, Erze, Spawner. Der Knospenfilter enthält weiter nur die
**drei Amethyst-Wachstumsstufen**, keine neuen Blockarten. Kopieren und
**Wegpunkt … → Prüfen → Bestätigen** bleiben erfasste, gegen Scanersetzung
geprüfte Einzelaktionen. Nicht-Amethyst-Funde bekommen als editierbaren
Wegpunktvorschlag ihre Fundart, etwa „Antiker Schrott“; keine automatische
Zielwahl, Profil-/Clipboardänderung beim Öffnen oder Blockaktion.

Familienwechsel startet den gemeinsamen Scan neu und verwirft alte Ergebnis-/
Markergenerationen. Alle sechs Familien aus → keine weiteren Positionen lesen,
Liste/Konturen leeren. Bewegung/Radiuswechsel, F1, Disable und Welt-/Disconnect-
Cleanup bleiben im vorhandenen Pfad. Empfangene Serverdaten können fehlen,
veraltet oder durch Anti-Xray ersetzt sein. Ein Fund ist **kein Basis-, Eigentums-,
Geoden- oder Echtheitsnachweis**. Koordinaten in geöffneten Screens sind privat
und werden von HUD Privacy nicht redigiert.

## Bestehende Profile bewusst ergänzen

Drei neue boolesche Profilfelder unter `setting.amethyst-scanner`:
`storage`, `ores`, `spawners`, jeweils eingebauter Standard **false**.
Das normale exakte Laden/Importieren alter unvollständiger Layouts bleibt strikt
abweisend, ohne Teilanwendung oder Dateiumschreiben. **Profile → Transfer →
Nova ergänzen → Vorschau → Neu speichern** darf diese bekannten fehlenden
Felder ausdrücklich unter neuem Namen ergänzen – selbst wenn die aktuellen
selektierten Familien true sind, bleiben Ergänzungsdefaults false.
Die bestehende enge Kompatibilitäts-Positivliste enthält jetzt **19 bekannte
optionale Felder**, keine beliebigen unbekannten/mangelnden Keys. Keine neuen
Modul-/Favoritenkeys, Quellpositionen, Inhalte oder aktiven Modulzustände speichern.

**Nachgewiesen:** lokal **85 Client-Quellprüfungen** grün. [Gemeinsamer Lauf
50361510914](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50361510914)
für `3d7eb20`: **alle 9 ausgewählten Jobs erfolgreich**, **295 Profilverträge**
und **367.822 Umwelt-/Scanner-Regelassertionen** (überwiegend generierte
synthetische Samples, nicht so viele Gameplayfälle), beide Fabric-/JAR-Builds,
je **34 native UI-Screens à 30 Frames und 616 Weltassertionen**, beide
**Launcher-Welt-/Offline-Neustartpfade**. Neue PASS-Marker pro Ziel bestätigen
native paginierte Default-off-Familienwahl/19-Feld-Profilergänzung und tatsächliche
14 Fundarten aus 18 platzierten Blöcken, Varianten, ein Budget/einen Submit,
sieben paginierte Listenfilter, Nicht-Amethyst-Kopieren und bestätigten Wegpunkt,
Null-Lesen bei allen Familien aus sowie unveränderte Server-Erz-/Truhenblöcke.
Gezielt Environment-/Profilverträge und abhängige Verbraucher gewählt; keine
Wiederholung unbetroffener Inventar-/Sound-Coreverträge. Distribution und
unveränderte Launcher-Frontend-/Drei-OS-/CDN-Pfade sind kein neuer Abnahmebeleg.
[Herkunft/Nachweise/Grenzen](provenance/block-esp.json).
Keine physische Eingabe-/Pixel-/GPU-/Windows/macOS-/Konto-/Releasefreigabe und
kein vollständiger Donut-/Meteor-/LiquidBounce-Port.

---

# Fundlisten → Wegpunkte: Amethyst und Sound ohne Abschreiben

In **`-` → Beobachtungen → Amethyst-Funde** und **Sound-Verlauf** hat jede
passende Ergebniszeile jetzt **Wegpunkt …** neben dem bisherigen Kopieren.
Such-/Artfilter bleiben erhalten, Seiten werden weiter begrenzt paginiert; der Rückweg führt zur konkreten
Fundliste, nicht zu einem neu erzeugten Workspace.

- Der Klick erfasst **genau den angezeigten Fund** (nicht Listenindex oder
  Spielerposition) und öffnet die vorhandene **Koordinaten**-Maske mit fünf
  vorausgefüllten, weiterhin editierbaren Feldern. Vorschlagsnamen sind
  `Amethyst` bzw. `Sound`; bei mehrfachen gleichnamigen Funden bewusst umbenennen.
- Sound übernimmt ausschließlich die bereits empfangene **positionierte lokale
  Wiedergabe**. Relative/unpositionierte Sounds gelangen weiterhin nicht in den
  bestehenden Sound-Verlauf; es wird keine Position ergänzt/geraten. Fließwerte
  werden **abgerundet wie Blockpositionen**, auch bei negativen Zahlen
  (`-0,1 → -1`, nicht `0`). Kein Verursacher-/Spieler-/Basisnachweis.
- Amethyst übernimmt vorhandene geladene Scannerfunde, ohne weiteren Scan oder
  Block-/Chunkzugriff. Ein zeitversetzter Fund beweist nicht, dass der Block
  noch vorhanden ist. Keine neue Such-/Röntgen-/Geodenfunktion.
- **Noch kein Punkt beim Öffnen.** Name/Dimension/XYZ prüfen bzw. bearbeiten,
  anschließend **Prüfen → Bestätigen**. Erst dann ausschließlich anhängen mit
  frischer ID; bestehendes Navigationsziel, Module und Spielerposition bleiben
  unverändert. Abbrechen/Zurück legt nichts an. Kein Clipboardlesen/-schreiben,
  Serverbefehl, Profil-/Dateispeichern oder automatische World-Info-Aktivierung.
- Die Ergebnis-Buttons prüfen vor dem Öffnen ihre **erfasste Quelle**: gelöschter,
  abgelaufener, gruppierter/ersetzter Sound oder neuer/gelöschter Scan darf keinen
  anderen Eintrag unter derselben Zeile auswählen. Eine **nach dem Klick**
  aktualisierte/geleerte Quellliste verwirft die bewusst erfassten Koordinaten
  dagegen nicht: Diese Momentaufnahme bleibt in derselben Welt bearbeitbar.
- Erfasste Fundvorschläge sind an **Service, PLAY-Sitzung und konkrete Clientwelt**
  gebunden. Dimension-/Welt-/Verbindungswechsel macht sie unbrauchbar, auch wenn
  das Sitzung-Wegpunktbuch bei Dimensionwechsel bestehen bleibt. Nicht still in
  die neue Dimension umetikettieren: Fundliste dort erneut öffnen. Die bisherigen
  Edit-/Resize-/Screen-/Fokus-/Buchrevisions-Guards für eine vorbereitete
  Bestätigung gelten unverändert. ±30 Mio. pro Achse, Duplikat-/64-Punkte-Grenzen
  bleiben strikt; weder Abschneiden noch Überschreiben.

**Privat:** Fundmasken zeigen Koordinaten. HUD Privacy redigiert diese geöffneten
Screens nicht. Keine dauerhaften Quell-IDs, Soundereignisse oder Blockdaten in
Profilen; weiterhin **19 kanonische Teileinträge und keine neuen Profilkeys**.
Unveränderte Session-Wegpunkte werden beim Disconnect vollständig geleert.

**Nachgewiesen:** lokal **82 Client-Quell- und 40 CI-Auswahlprüfungen** grün.
[Welt-/UI-Lauf 50329994051](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50329994051)
für Fixturekorrektur `77259f3`: **alle 8 ausgewählten Jobs erfolgreich**,
beide Fabric-/JAR-Builds, je **34 native Screens à 30 Frames und 581 Weltassertionen**,
beide **Launcher-Welt-/Offline-Neustartpfade**. Per-Ziel-PASS-Marker bestätigen
beide tatsächlichen gefilterten Fundzeilen-Übergaben, fünf Feldwerte, keine Anlage
beim Öffnen, erfasste Daten trotz später gelöschter Quelle, getrennte Bestätigung,
Duplikat-/Stale-Widget-Ablehnung und unveränderte Route/Position/Profile/Clipboard.
Die Weltprüfungen umfassen außerdem echte Dimensions-/Disconnect-Invalidierung.
Unveränderte Core-Verträge aus Lauf `50328463934` bei `bbb9de2`: **23.370 View-
Regelassertionen** bestanden (generierte Regel-/Geometriefälle, nicht Gameplayzahl).
Dieser erste Lauf erreichte beide neuen Fundübergaben, scheiterte anschließend
jedoch in allen Weltverbrauchern beim sofortigen Kopierklick nach absichtlich
geleertem Verlauf und neuem Playback. Die Fixture wartet jetzt auf den tatsächlich
wieder sichtbaren aktiven Zeilenbutton, nicht nur den unabhängigen Vanilla-
Playbacklistener. Keine Prüfung entfernt oder abgeschwächt; Core wurde für diese
reine Fixturesynchronisation korrekt nicht erneut ausgeführt. Distribution und
unveränderte Launcher-Frontend-/Drei-OS-/CDN-Pfade wurden nicht neu abgenommen.
[Nachweise/Grenzen](provenance/observed-waypoints.json).
Keine physische Eingabe-/Fokus-/GPU-/Clipboard-/Pixel- oder Gesamtproduktfreigabe.

---

# Wegpunkte: absolute Koordinaten und bestätigter Sitzungstransfer

**`-` → Wegpunkte** oder **`/nova waypoints`**. Neben **Hier markieren** (aktueller
Block mit bewusster Zielwahl) gibt es jetzt **Koordinaten** und **Transfer**.
Weiterhin **nur RAM pro PLAY-Verbindung**: Dimensionwechsel erhält die Liste,
Disconnect/Spielende löscht sie. Kein Dateispeichern, Backend oder Servermod.

## Koordinaten

Name, explizite Dimension-ID und **absolute ganzzahlige Block-X/Y/Z** eingeben.
Die aktuelle Dimension wird beim Öffnen vorgeschlagen, sonst Overworld; keine
Welt-/Chunk-/Blockprüfung, Netherumrechnung oder Teleportfunktion. Werte müssen
in **±30.000.000** liegen; Y ist eine gespeicherte Koordinate, **keine Zusicherung
von Bauhöhe/Erreichbarkeit**. Keine relativen `~`-/`^`-Werte, Kommazahlen,
Leerzeichen, Pluszeichen oder führenden Nullen. Namen wie bisher 1–32 erlaubte
Buchstaben/Zahlen/Leerzeichen/`_ . -`, ohne Steuerzeichen; außen getrimmt.

**Prüfen → Bestätigen**: Ein neuer Punkt wird angehängt, vorhandenes Navigationsziel
bleibt unverändert. Bearbeiten eines Felds verwirft die Freigabe. Ein Name darf
in derselben Dimension nicht bereits existieren (ohne Beachtung Groß/Klein);
dieselben Namen in unterschiedlichen Dimensionen sind weiterhin erlaubt.

## Transfer

- **Export prüfen** erfasst **alle** Sitzungspunkte, einschließlich anderer
  Dimensionen, als Nova-Wegpunkttext. Noch kein Clipboardschreiben. Die paginierte
  Vorschau zeigt Namen, Dimensionen und Koordinaten. Erst **Bestätigen** ersetzt
  den lokalen Clipboardinhalt ausdrücklich. Keine Chat-/Cloudübertragung.
- **Import prüfen** liest Clipboard einmalig auf diesen Klick. Nur eigenes Format
  `unknown-nova-waypoints` Version 1, UTF-8-kompatibler Text mit LF-Zeilenenden,
  **1–64 Punkte und maximal 32 KiB**. Pro Zeile Dimension, X, Y, Z und Name durch
  Tab getrennt; strikte Typ-/Wert-/Strukturprüfung, keine JSON-/Donor-/Dateiimporte.
  Unicode-Namen bleiben erhalten, kaputte Unicode-Sequenzen werden abgewiesen.
- Separate **Bestätigung** übernimmt nur die erfassten Daten, nicht später
  geändertes Clipboard. **Nur anhängen**, nie vorhandene Punkte/Koordinaten
  ersetzen, kein Import vorhandener IDs, keine automatische Zielwahl und keine
  Aktivierung von World Info. Neue monoton vergebene IDs, bisheriges Ziel bleibt.
- Doppelte Namen in gleicher Dimension (auch innerhalb des Imports), nicht
  passende Werte oder Überschreiten von **64 Punkten insgesamt** lehnen die
  gesamte Übernahme ab. Keine Teilanwendung, Zahlenkorrektur oder stilles Kürzen.
- Größen-/Screen-/Fokusänderung, Zurück/Esc, Sessionwechsel und jede Änderung der
  Buchrevision (auch Zielwahl) verwerfen die Vorschau. Anfügepläne sind zudem an
  die konkrete Buchinstanz gebunden und können nur einmal erfolgreich gelten.
  Vor Bestätigung werden Session/Fokus/Revision erneut geprüft. Keine automatische
  Wiederholung und kein Autotransfer beim Öffnen, Rendern, Tick oder Beenden.

**Koordinaten sind private Daten.** HUD Privacy redigiert keine geöffneten
Wegpunkt-/Transfer-/Clipboard-Screens oder Texte; Clipboard kann anderen Anwendungen
zugänglich sein. Nicht als sichere Speicherung/Ende-zu-Ende-Austausch oder
vollständigen Datenschutzmodus behandeln. Der bestehende Einzelpunkt-Button
**Ziel kopieren** bleibt unverändert ein direkt bestätigter lokaler Kopierklick.

Keine neuen Modul-/Profilfelder, weiterhin **19 kanonische Teileinträge**.
Wegpunkte, Zielwahl und Transfer-Vorschauen werden nie in Einstellungsprofilen
serialisiert. Persistente serverbezogene Bücher, Dateipicker, Teleport, Auto-Walk,
geteilte Servernavigation und fremde Formate bleiben nicht implementiert.

**Nachgewiesen:** lokal **79 Client-Quell- und 40 CI-Auswahlprüfungen** grün.
[Gemeinsamer Lauf 50241176778](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50241176778)
für `aa3d49f`: **alle 9 ausgewählten Jobs erfolgreich**, **23.327 View-Regelassertionen**,
beide Fabric-/JAR-Builds, je **34 native UI-Screens à 30 Frames und 551 Weltassertionen**,
beide abhängigen **Launcher-Welt-/Offline-Neustartpfade**. Neue Prüfungen umfassen
Core-Format-/Kapazitäts-/Stale-/Thread-/Duplikat-/ID-/Unicode-/Atomizitätsverträge,
native fünf Felder und No-world-Guards, tatsächliche absolute Cross-Dimension-
Eingabe/Bestätigung, erfassten Clipboard-Export/-Import mit Unicode, spätere
Clipboardänderung, Duplikat-/Fremdformatablehnung, Resize-/Revisionsabbruch sowie
unverändertes bestehendes Ziel, Spielerposition, Profile und aktiven World-Info-HUD.
View-Zahl enthält generierte Policyfälle, nicht so viele Gameplayfälle. Der separate
Launcher-Workflow `50241176828` prüfte nur die gemeinsame CI-Auswahl; übersprungene
Frontend-/Drei-OS-/Zielverfügbarkeitsjobs sind kein neuer Produktbeleg.
Keine physische Clipboard-/Fokus-/Eingabe-/GPU-/Pixelprüfung und keine
Windows/macOS-/Konto-/Signierungs-/Gesamtfreigabe.
[Nachweise/Grenzen](provenance/waypoint-exchange.json).

---

# HUD Privacy: selektive Vanilla- und Nova-Darstellung

**`-` → HUD Privacy → Einstellungen**. Das bestehende Modul erhält vier weitere
Schalter, insgesamt sieben: **Hotbar + Itemname**, **Scoreboard**, **Spielerliste**,
**Chat-HUD**, **Bossleisten**, **Titel/Untertitel + Aktionsleiste**, **alle sechs
Nova-HUDs**. Das Modul bleibt standardmäßig **aus**; seine sieben ausgewählten
Bereiche sind standardmäßig **an** (werden erst bei aktiviertem Modul verborgen).
Alle Schalter sind über den vorhandenen paginierten Einstellungsdialog erreichbar.

- Vanilla-Bereiche werden über bestehende Fabric-HUD-Layer gewrappt, nicht
  entfernt. Unselektiert oder Modul aus delegiert an die originale Extraktion;
  Layer-IDs, Reihenfolge und übergeordnete Vanilla-/F1-Sichtbarkeit bleiben erhalten.
  Chat kann verborgen bleiben, während Nova-Anzeigen ausdrücklich wieder sichtbar
  sind – die Nova-Gates hängen nicht vom Inhalt der Chat-Extraktion ab.
- Der gemeinsame Nova-Schalter unterdrückt ausschließlich die tatsächlichen
  HUD-Callbacks für **Progress Timers, World Info, Status HUD, TNT Timer,
  Break Progress und Sound Detector**. Keine Aktivierung/Deaktivierung dieser
  Module, kein Timerstart/-pause/-reset, keine Änderung von Koordinaten, manuellen
  Fortschrittswerten, Sound-Routen oder vorhandenen Daten. Normale Ticks und
  Ablaufzeiten laufen weiter; versteckte Sound-Anzeigen sammeln weiterhin lokale
  Wiedergaben, solange ihr eigenes Modul aktiv ist. Wiedergabe selbst bleibt hörbar.
- **Kein Löschen/Redigieren:** Chatverlauf, Chatempfang, Server-Bossereignisse,
  Titelzustände oder lokale Soundhistorie werden nicht bereinigt. Wiederanzeigen
  zeigt noch nicht normal abgelaufene Inhalte. Kein Maskieren von Strings,
  Namensersatz, Blur, fremde HUD-Mods oder Schutz gespeicherter Logs/Screenshots.
- **Kein Vollschutz/NameProtect:** Welt-Namensschilder, Amethyst-Weltkonturen,
  Hände, sichtbare Entities, Inventare/Tooltips, geöffnete Screens (auch Workspace,
  Layout-/Progress-Vorschauen und Verlauf-/Koordinatenlisten), Chat-Eingabe sowie
  sonstige nicht ausgewählte Vanilla-Bereiche können weiterhin Daten zeigen.
  Beispiel: Der Layouteditor bleibt absichtlich als Editor benutzbar. Nicht als
  vollständigen Streamer-/Anonymitäts-/Screenshot-Sicherheitsmodus verwenden.
- Welt-/Verbindungswechsel deaktiviert Privacy wie bisher; danach kehrt normale
  Darstellung zurück. Kein gespeicherter Privacy-Aktivierungszustand, kein
  Schutzversprechen über Reconnect/Spielstart hinweg. Vollständiger F1-Modus
  bleibt eine unabhängige Vanilla-Entscheidung, nicht durch Privacy überschrieben.

Neue normale boolesche Profilfelder: `setting.hud-privacy.chat`, `.boss-bars`,
`.messages`, `.nova-hud`. Speichern nur ausdrücklich im vorhandenen Profilpfad.
Normales Laden bleibt streng: Vorherige Layouts mit fehlenden Feldern werden nicht
still geladen. **Profile → Transfer / Kopie → Nova ergänzen: AN** kann nun auch
fehlende Teilmengen dieser vier bekannten Felder mit eingebauten `true`-Defaults
vorschlagen (insgesamt **16** erlaubte additive Nova-Felder). Eigene paginierte
Vorschau, separate Create-only-Bestätigung, keine Quelle überschreiben/anwenden
oder Module aktivieren. Alle übrigen Format-/Schlüssel-/Wertprüfungen unverändert.

Weiterhin **19 kanonische Module**, kein neuer Mixin, Backend oder Servermod.
NameProtect, Hand-/Inventar-/Welt-Redaktion, Blur und fremde Renderflächen bleiben
nicht implementiert. Profil-Sicherheitszugriff bleibt plattformabhängig/fail-closed.

**Nachgewiesen:** lokal **76 Client-Quell- und 39 CI-Auswahlprüfungen** grün.
[Gemeinsamer Lauf 50239453374](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50239453374)
für `9afb60b`: **alle 9 ausgewählten Jobs erfolgreich**, **262 Profil-/Dateisystem-
verträge**, beide Fabric-/JAR-Builds, je **32 native UI-Screens à 30 Frames und
537 Weltassertionen**, beide abhängigen **Launcher-Welt-/Offline-Neustartpfade**.
Sieben native paginierte Schalter in **128 booleschen Masken × sieben Flächen**
geprüft (synthetische Callbackfälle, nicht 896 Gameplayfälle); 16-Feld-Ergänzung
mit unveränderten strikten Pfaden. Im Spiel tatsächliche Vanilla-Extraktionsgates
für Chat/Bossleisten/Titel-Aktionsgruppe, selektive Delegation, Nova-HUD-Stop/
Wiederaufnahme unabhängig von Chat, weiterlaufender echter Timer/Soundempfang,
Status-/WorldInfo-Snapshots und unveränderter eigener Chat-Historyeintrag.
TNT/Break hängen am selben vorgezogenen Telemetrie-Gate; keine zusätzliche
aktive TNT-/Mining-Privacyfixture behauptet. Kein Pixel-/Leak-/Anonymitätsaudit,
physischer Eingabe-/Audio-/GPU-Nachweis oder Windows/macOS-/Konto-/Signierungs-/
Gesamtproduktpass. [Nachweise/Grenzen](provenance/privacy-expansion.json).

---

# Gemeinsames HUD Layout: jetzt sechs vorhandene Anzeigen

**`-` → HUD Layout** oder **`/nova hud`** enthält nun zusätzlich **Progress Timers**
und **Sound Detector**. Über **Anzeige: …** durch alle sechs Karten wechseln:
World Info → Status HUD → TNT Timer → Break Progress → Progress Timers → Sound
Detector. Bestehende Einzel-Editoren und Timer-/Soundfunktionen bleiben erhalten.

- Alle sechs Karten verwenden dieselbe transaktionale Positionsbearbeitung mit
  lokalem **8/16/32-Raster**, magnetischen Kartenankern/Hilfslinien, Pfeilen,
  Zentrieren, exaktem Rückgängig und unveränderter Shift-Rand-/Mittelausrichtung.
  Raster und Kartenmodus bleiben standardmäßig aus und ohne Profilpersistenz.
- Progress verwendet ausschließlich bestehende `setting.progress-timers.hud-x/y`,
  Sound ausschließlich `setting.sound-detector.x-percent/y-percent` – **kein neues
  Feld, Format oder Modul**, weiterhin **19 kanonische Teileinträge**.
- Progress-Muster hat dieselbe **216 × 124 GUI-Pixel**-Geometrie und denselben
  geklippten Renderer wie der Live-HUD; seine Daten sind klar gekennzeichnete
  feste Musterwerte (Stufe 1, Funde 7, 45/30/15 Minuten), keine laufenden Timer.
  Der Editor liest oder startet keine echten Timer, Fortschritts-/Funddaten.
- Sound-Muster ist wie der Live-HUD **320 GUI-Pixel breit**, an kleinen Viewports
  begrenzt, mit ausdrücklich beispielhaftem lokalen Chest-Ereignis. Es registriert
  keinen Listener und erzeugt keine Geräusche oder Verlaufseinträge. Die Livehöhe
  hängt weiterhin von tatsächlichen Ereignissen/Zeilen ab. Auch andere variable
  Karten bleiben repräsentativ, keine pixelgenaue Live-/Kollisionsvorschau.
- Änderungen werden weiterhin erst beim Loslassen in Positionsprozente übernommen;
  kein Datei-Autosave, Aktivieren/Deaktivieren, Timerstart/-pause/-reset oder Ändern
  von Sound-Routen. Normale Spielticks/Expiry/GUI-Gates laufen unverändert weiter.
  Bereits aktive HUDs verwenden ihre echten aktuellen Daten und neuen Positionen.

**Ältere Progress-Einzelvorschau ebenfalls korrigiert:** `Fortschritt → Vorschau`
verwendet jetzt dieselbe `HudPlacement`-Transaktion statt während des Ziehens
live Settings zu verändern und beim Abbruch alte Werte zurückzuschreiben. Eigene
Vorschaugeometrie bis zum Loslassen, unveränderte exakte Klick-/Shift-/Pfeilsemantik,
Abbruch bei Resize/Entfernen/Back/Fokusverlust. Andere zwischenzeitliche Positions-
änderungen gewinnen: weder Cancel noch späteres Release überschreibt sie. Die
Vorschau prüft Fokus auch direkt in Maus-/Tastenhandlers. Dadurch kann ein während
einer angefangenen Bewegung gespeichertes Profil keine pending Position erfassen.

Die Konfiguration bleibt explizit lokal; nur vorhandene fertige Positionswerte
können später bewusst über Profile gespeichert werden. Keine automatische
Welt-/Basiserkennung, freie HUD-Skalierung, Schrift-/Farbkonfiguration,
Kollisionsvermeidung oder weiteren fremden HUDs in diesem Block.

**Nachgewiesen:** lokal **73 Client-Quell- und 39 CI-Auswahlprüfungen** grün.
Ein erster Core-Lauf `50134811925` fing einen echten vorhandenen gemeinsamen
Drag-Randfall ab: Bei nur einem Bewegungspixel konnte ein angeklemmter Randpunkt
den alten gerundeten Prozentwert behalten. Fix `b438b12` unterscheidet rohe
stationäre Achse von angeklemmter/gesnappter Bewegung; zusätzliche Tiny-Viewport-
Regressionen, keine Abschwächung bestehender Tests. [Core-Lauf 50135332547](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50135332547):
**23.266 View-Assertions, 33.211 Milestone-/Layoutassertionen und 246 Profilverträge**,
beide damaligen UI-/Weltläufe ebenfalls erfolgreich. Unveränderte Countdownregeln:
45 individuelle Timerverträge im ersten, insgesamt fehlgeschlagenen Lauf.

[Finaler gemeinsamer Lauf 50136155216](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50136155216)
für `ec04587`: **alle 8 ausgewählten Jobs erfolgreich** – beide Fabric-/JAR-Builds,
je **32 native UI-Screens à 30 Frames und 525 Weltassertionen**, beide abhängigen
**Launcher-Welt-/Offline-Neustartpfade**. Tatsächliche sechs Kartenauswahlen,
Progress-/Sound-Dragvorschau und Release/Undo, echte Rendererpositionen, kein
pending Profilschreiben, weiterlaufender Timer und echter Sound-Listener/-Verlauf;
zusätzlich alte Einzelvorschau mit laufendem Timer und externer Positionsänderung.
Core ist seit dem genannten bestandenen Lauf unverändert, nicht aus einem
übersprungenen Job abgeleitet. Assertionzahlen enthalten generierte Policyfälle,
nicht so viele Gameplayfälle. Der separate Launcher-Workflow prüfte nur die
betroffene CI-Auswahl, keine unveränderte Frontend-/Drei-OS-Matrix.
Kein physischer Eingabe-/Fokus-/GPU-/Pixelpass und keine Windows/macOS-/Konto-/
Signierungs-/Gesamtproduktfreigabe. [Nachweise/Grenzen](provenance/unified-hud.json).

---

# HUD Layout: Raster, Kartenausrichtung und Hilfslinien

**`-` → HUD Layout** oder **`/nova hud`**. Der bestehende Editor für **World Info,
Status HUD, TNT Timer und Break Progress** erhält zusätzliche, ausdrücklich lokale
Ausrichthilfen. Weiterhin **19 Module**, keine neuen Profil-/Settingfelder.

- **Raster: AUS / 8 / 16 / 32** zyklisch umschalten: Die linke obere Musterecke
  wird beim Ziehen auf GUI-Pixelraster gelegt. AUS ist Standard. Grenzfälle bleiben
  innerhalb der vorhandenen Bildschirmränder; ein nicht erreichbarer Rasterpunkt
  wird nicht erzwungen. Pfeiltasten bleiben bewusst präzise: 1 GUI-Pixel, Shift 10.
- **Karten: AUS / AN**, ebenfalls standardmäßig AUS: Bei Bewegung maximal sechs
  GUI-Pixel magnetisch an Ränder/Mitten der drei anderen Musterkarten ausrichten.
  Eigene linke/Mitte/rechte bzw. obere/Mitte/untere Anker werden mit deren Ankern
  verglichen. Nächster erreichbarer Kandidat gewinnt; Gleichstand folgt stabiler
  Karten-/Ankerreihenfolge. X und Y werden unabhängig gewählt. Überlappung bleibt
  zulässig – keine Kollisionsvermeidung, Stapelautomatik oder automatische Abstände.
- **Shift-Ziehen** behält ausschließlich die bisherige Bildschirm-Rand-/Mittehilfe
  und übersteuert Raster **und** Karten. Ohne Shift haben passende Kartenanker
  Vorrang vor Raster, sonst Raster oder freie Bewegung. Kleine Bewegungsbereiche
  reduzieren die Magnetdistanz; angeklemmte Karten bleiben erreichbar.
- Raster wird im Vorschauhintergrund angezeigt, passende Kartenanker als goldene
  Hilfslinien während des Ziehens. Höchstens 256 Rasterlinien je Achse; auf extrem
  großen logischen Bildschirmen nur eine ausgedünnte Rasterdarstellung. Das tatsächliche
  Positionierungsraster bleibt unverändert. Marker sind keine Pixel-/Farbfreigabe.
- **Bis Loslassen keine Settingänderung**; bloßes Anklicken quantisiert auch mit
  aktiven Hilfen nichts. Rückgängig stellt die exakten vorherigen Prozentwerte
  wieder her. Abbrechen, Resize, Fokusverlust, Kartenauswahl und Moduswechsel
  verwerfen unvollständige Bewegungen ohne Rückschreibzugriff. Ändert sich eine
  als Anker erfasste andere Mustergeometrie, wird die angefangene Kartengeste
  ebenfalls verworfen, statt fremde Änderungen zu überschreiben.
- Raster-/Kartenmodus gelten nur für diese Editorinstanz, werden nicht gespeichert
  oder auf andere Screens/Profiles übertragen. Ausschließlich die bestehenden
  Positionsprozente einer abgeschlossenen Bearbeitung können später ausdrücklich
  im normalen Profil gespeichert werden. Kein Auto-Save oder Modul-Toggle.

Die **Mustergrößen sind keine exakte Live-Inhaltsvorschau**: variable Effektzeilen,
Koordinaten oder TNT-Daten können später eine andere Panelgröße ergeben. Der echte
HUD-Renderer verwendet dieselben Prozentpositionen mit seiner eigenen aktuellen
Größe. Progress-Timer und Sound-HUD bleiben in ihren bisherigen Editoren; deren
Raster/Karten-Snapping, gemeinsame Skalierung, Schrift/Farben und Voll-HUD-Composer
sind mit diesem Block **nicht** implementiert.

**Nachgewiesen:** lokal **70 Quelltests und 39 CI-Auswahltests** grün.
Gemeinsamer [Lauf 50128900756](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50128900756)
für `a674624`: **alle 9 ausgewählten Jobs erfolgreich**, **23.218 View-Regelassertionen
und 245 Profilverträge**, beide Fabric-/JAR-Builds, jeweils **32 native UI-Screens à
30 Frames und 506 Weltassertionen**, beide abhängigen **Launcher-Welt-/Offline-
Neustartpfade**. Die neuen Prüfungen umfassen native Raster-/Kartenmodusbuttons,
Rastervorschau/-Release/-Undo, Klickpräzision, magnetische Hilfslinien,
Ankeränderungs-/Moduswechsel-Abbruch, keine pending Profiländerung, echten
Live-HUD-Verbrauch der übernommenen Prozente und exakte Rücknahme im Spiel.
Generierte View-Assertions sind keine 23.218 Gameplayfälle. Der separate Launcher-
Workflow `50128900953` prüfte nur die betroffene CI-Auswahl; übersprungene Frontend-/
Plattformjobs sind kein neuer Produktnachweis. Kein physischer Eingabe-/Fokus-/
GPU-/Pixelpass, keine Windows/macOS-/Konto-/Signierungs- oder Gesamtfreigabe.
[Nachweise/Grenzen](provenance/hud-alignment.json).

---

# Eigene ältere Nova-Profile ausdrücklich ergänzen

**`-` → Profile → Transfer / Kopie → Nova ergänzen: AN**. Bestehende exakte
Import-/Kopie-/Export-/Ladepfade bleiben unverändert streng. Der neue Modus ist
**kein automatischer Versionsmigrator und kein Donor-Konverter**: Er kann nur
fehlende bekannte Felder in ansonsten vollständig passenden eigenen Nova-Text-
profilen ergänzen, mit Vorschau und Speicherung unter einem neuen Namen.

- Quelle als gespeicherten Profilnamen wählen und **Kopie prüfen** oder nach
  ausdrücklichem Clipboard-Import **Import prüfen**. Name des **neuen Zielprofils**
  ist Pflicht. Kein Dateipicker, beliebiger Dateipfad, Netzwerk- oder Cloudimport.
- Ergänzbar sind ausschließlich diese **zwölf vorhandenen Setting-Schlüssel**:
  Sound Detector `hud`, `x-percent`, `y-percent`, `hud-rows`, `direction`,
  `coordinates`; Amethyst Scanner `budding`, `clusters`, `buds`, `outlines`;
  Auto Tool `creative`; Auto Respawn `only-focused`.
  Beliebige Teilmengen davon sind zulässig; das ist keine Herkunfts-/Signatur-
  oder historische Versionsbestätigung. Ohne fehlende Felder exakt prüfen.
- Fehlende andere Settings, Favoriten/Modulidentitäten oder Timerdauern,
  unbekannte/entfernte Schlüssel (auch Aktivierungen/Konten/Befehle), ungültige
  Typen/Werte und fremde Formate bleiben **vollständig abgelehnt**. Keine stillen
  Entfernungen, Umbenennungen, Zahlenkorrekturen oder Teilanwendung.
- Fehlende Felder erhalten die **eingebauten Anfangswerte der installierten
  Settings**, ausdrücklich nicht aktuelle Sitzungswerte. Alle vorhandenen Werte
  bleiben erhalten und werden vor der Vorschau noch einmal vollständig validiert.
  Das Lesen von Standardwerten setzt keine lebende Einstellung zurück.
- Eine eigene **UNKNOWN NOVA / PROFIL ERGÄNZEN**-Vorschau zeigt jeden ergänzten
  Schlüssel und seinen typisierten Standardwert, mit Seiten und festgehaltenem
  Zielnamen. Noch kein Schreibzugriff. Clipboard-/Quelldateiänderungen nach dem
  Prüfen ersetzen nicht die bereits erfassten Bytes.
- **Neu speichern** ist eine separate, einmalige Bestätigung: ausschließlich
  **neue** Zieldatei, niemals Überschreiben. Kein Anwenden der Profilwerte,
  Aktivieren/Deaktivieren von Modulen oder Anhalten/Zurücksetzen von Timern;
  normale Spielticks und GUI-Gates laufen weiter. Das neue Profil
  kann später separat über den normalen, strikt bewachten Ladepfad geladen werden.
- Zurück/Esc, Screenwechsel/Entfernen, Resize oder erkannter Fokusverlust
  verwirft die Schreibfreigabe; Wiederöffnen belebt sie nicht wieder. Auch beim
  Klick wird Fokus erneut geprüft. Existiert das Ziel inzwischen oder schlägt IO
  fehl, keine automatische Wiederholung; zurück, prüfen und bewusst bestätigen.
- Normale Prüfung ist weiterhin der Standard (**Nova ergänzen: AUS**). Auch
  Export bleibt exakt; für eine alte gespeicherte Quelle den neuen Kopie-Prüfpfad
  benutzen. Keine automatische Dateisuche/-änderung beim Start oder Ende.

Format v1 und bestehende Grenzen bleiben: **64 KiB, 1.024 Werte, 32 lokale
Profile**, sichere ordnerrelative NOFOLLOW-/Create-only-Zugriffe und bestehende
Plattform-Fail-closed-Politik. Kein neues Setting-/Profilfeld, kein neues Modul;
weiterhin **19 kanonische Teileinträge**. Alte anders strukturierte Nova-Stände,
Donorprofile, Metadaten, Direktdateiimport und Keybindprofile bleiben offen.

**Nachgewiesen:** lokal **68 Client-Quell- und 38 CI-Auswahlprüfungen** grün.
Core in `50120715141`: **44 Framework-Verträge und 245 Profil-/Dateisystemverträge**.
Der erste Lauf `50120470314` fand eine falsch zugeordnete Exception in der neuen
Immutabilitäts-Testassertion (Liste korrekt unveränderlich); danach fehlte im
Welt-Testhelfer die checked-IO-Deklaration. Beide Testkorrekturen sind dokumentiert,
kein Erfolg aus fehlgeschlagenen oder übersprungenen Weltjobs abgeleitet.

[Korrigierter gemeinsamer Lauf 50121992657](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50121992657)
für `584d88b`: **alle 8 ausgewählten Jobs erfolgreich**, beide Fabric-/JAR-Builds,
jeweils **32 native UI-Screens à 30 Frames und 499 Weltassertionen**, beide
abhängigen **Launcher-Welt-/Offline-Neustartpfade**. Neue Nachweise: zwölf konkrete
Ergänzungen, Vorschauseiten, Standard- statt Sitzungswerte, erfasste statt später
geänderte Clipboarddaten, Create-only-/Quellschutz, Resize-/Screen-/Wiederöffnungs-
abbruch und unveränderte Settings/alle 19 Modulzustände bei weiterlaufendem HUD
und Timer. Unveränderte Core-Verträge stammen aus dem genannten vorigen Lauf.
Kein physischer Clipboard-/Fokus-/Eingabe-/GPU-/Fremdservernachweis;
Windows/macOS/Konto/Signierung und Gesamtproduktfreigabe bleiben offen.
[Nachweise und Grenzen](provenance/profile-upgrade.json).

---

# Auto Tool + Auto Respawn: sichere Zustände und echte Spielprüfungen

Bestehende konsolidierte Meteor-/LiquidBounce-Module erweitert, **weiterhin 19
kanonische Einträge**, keine neue Framework-/Paketebene. Über **`-` → Auto Tool**
beziehungsweise **Auto Respawn** bewusst einschalten; Einstellungen separat öffnen.

## Auto Tool

- Nur bei tatsächlichem **Blocktreffer** (`BLOCK`, nicht bloß BlockHitResult/MISS),
  lebendem Nicht-Spectator-Spieler, aktivem Fenster, ungepaustem Spiel, ohne Screen,
  aktive Itembenutzung oder Fahrzeug und bei gehaltener Angriffstaste neu wählen.
  **Kreativmodus standardmäßig aus**, über **Auch im Kreativmodus** explizit wählbar.
- Ziel muss bereits geladen, innerhalb Bauhöhe/normaler Blockinteraktionsreichweite
  und mit positiver endlicher Abbauhärte sein. Kein Chunk-Nachladen, kein Wechsel
  für Luft, unzerstörbare oder sofort abbaubare Blöcke.
- Höchstens neun Hotbarslots nach **Basis-Abbautempo** vergleichen. Erforderliche
  Werkzeugstufe und Mindesthaltbarkeit bleiben bindend; unplausible, aufgebrauchte
  oder zu stark abgenutzte Werkzeuge ausgeschlossen. Gleichstand behält die
  aktuelle Auswahl; sonst erste passende höhere Bewertung. Keine Vorhersage von
  Effizienzverzauberungen, Effekten, Wasser-/Luft-Abbautempo oder tatsächlicher Restzeit.
- Eine Auswahl-Lease merkt den ursprünglichen Slot. Loslassen, ungültiger Kontext,
  GUI oder Disable kann ausschließlich die noch eigene Auswahl zurücknehmen;
  **Nach Abbau zurückwechseln** bleibt optional. Manuelles Umwählen hat Vorrang
  und sperrt erneute Auswahl **bis zum Loslassen der Angriffstaste**, auch über
  vorübergehende Fehlziele hinweg. Kein Zurückwechseln über einen manuell gewählten
  anderen Slot. Identische Slotwechsel zwischen zwei Ticks sind nicht erkennbar.
- Nur ausgewählten Hotbarslot setzen; Vanilla synchronisiert ihn normal. Kein
  Inventartransport, eigenes Mining, Angriff-/Abbaupaket oder Anti-Break-Input-
  Abfangen. Bereits in der Hand gehaltene schwache Werkzeuge werden nicht vor
  Vanilla-Schaden geschützt; kein allgemeines Unzerstörbarkeitsversprechen.

## Auto Respawn

- **0–200 konfigurierte Verzögerungsticks**, wie bisher gerundet, Standard 20.
  Erst nach zusammenhängend erfülltem Tod-/DeathScreen-/Weltkontext anfordern.
  **Nur bei aktivem Spielfenster** standardmäßig an; Fokusverlust oder anderer
  Screen setzt den noch nicht gesendeten Countdown zurück.
- Ein automatischer Vanilla-Respawnversuch pro beobachtetem Tod desselben
  lokalen Playerobjekts, nicht mehr pro neu erzeugtem DeathScreen. Screen-/Fokus-
  wechsel nach dem Senden geben keinen weiteren Versuch frei. Bestätigtes Leben,
  neues Playerobjekt oder bewusstes Disable setzt den Gate zurück. Kein Timeout-
  Retry, wenn der Server nicht antwortet; bewusstes Aus-/Einschalten ist ein neuer Versuch.
- Manueller Respawn vor Ablauf verwirft die ungesendete Anforderung. Kein Respawn
  in Hardcore oder Spectator; keine Tod-Wegpunkte, Chat-/Serverbefehle oder Eingabe-
  simulation. Nur der normale `LocalPlayer.respawn()`-Pfad, kein eigener Backenddienst.

Zwei neue normale Profilfelder: `setting.auto-tool.creative` und
`setting.auto-respawn.only-focused`. Nur über bestehende explizite Profile speichern;
keine Aktivierung, Lease-/Todesidentität oder Countdownstände im Profil. Ältere
abweichende Setting-Layouts werden weiterhin strikt abgewiesen, nicht still migriert.
Weltwechsel/Disconnect deaktiviert die Module und verwirft ihre Laufzustände.

**Nachgewiesen:** lokal **65 Client-Quell- und 38 CI-Auswahlprüfungen** grün.
Core im [ersten Lauf 50090532820](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50090532820):
**3.394 Combined-Policyassertionen und 170 Profilverträge**, nicht so viele
Gameplayfälle. Der erste Weltlauf scheiterte an einer zu kurzen synthetischen
Loslassen-/Neu-Drücken-Sequenz: zwei Eingaben innerhalb desselben Spielticks
waren für die tickbasierte Lease keine beobachtete Freigabe. Fixturekorrektur
`32260f1` wartet zwei echte Clientticks; keine Lockerung der Produktionssperre.

[Korrigierter gemeinsamer Lauf 50091968040](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50091968040):
**alle 8 ausgewählten Jobs erfolgreich**. Beide Fabric-/JAR-Builds, jeweils
**31 native UI-Screens à 30 Frames und 472 Weltassertionen**, beide abhängigen
**Launcher-Welt-/Offline-Neustartpfade** grün. Neue Gameplayprüfungen: gehaltener
Angriff, tatsächliche Werkzeugwahl und Vanilla-Serversynchronisierung,
Rückwechsel/kein Rückwechsel, manuelle Priorität auch über Fehlziele, GUI-/Disable-
Bereinigung, zwei echte Tode, manuell vorzeitig abgebrochener und anschließend
verzögerter einzelner automatischer Respawn mit unabhängiger Server-Lebensprüfung.
Unveränderte Core-Tests stammen aus dem ersten Lauf, kein Beweis aus übersprungenen
Jobs. Kein tatsächlicher Hardcore-Welt-/physischer OS-Fokus-/Eingabe-/Fremdserver-
nachweis; Windows/macOS/Konto/Signierung und Gesamtproduktfreigabe bleiben offen.
[Nachweise/Grenzen](provenance/utility-safety.json).

---

# Amethyst Scanner: Wachstumsstufen, stabile Ergebnisliste und Weltkonturen

Vorhandenes Modul erweitert, weiterhin **19 kanonische Einträge**, kein neuer
Donor-Renderer. **`-` → Amethyst Scanner → Einstellungen → Beobachtungen →
Amethyst-Funde** oder **`/nova observe` → Amethyst-Funde**.

- Drei ausdrückliche Scan-Auswahlen: **Knospender Amethyst**, **volle Cluster**
  (beide wie bisher standardmäßig an) und **kleine/mittlere/große Knospen**
  (standardmäßig aus). Veränderte Auswahl startet eine frische Stichprobe.
  Sind alle drei aus, werden **keine weiteren Blockpositionen gelesen**;
  Ergebnis und Konturen werden entfernt, ohne andere Module anzufassen.
- **Würfelradius 1–16**, Standard weiterhin 4. Maximal **128 Positionen pro
  Clienttick**, einschließlich unbekannter/nicht geladener Positionen, maximal
  **32 nächste Funde** mit stabiler Distanz-/Koordinatensortierung. Bei Radius 16
  sind es 35.937 Positionen, mindestens **281 aktive Scanticks** (nominal ca. 14 s
  bei 20 TPS), danach konfigurierbare Pause. Pause im pausierten Einzelspieler.
  Bewegung in einen anderen Block oder Radius-/Auswahlwechsel verwirft unfertige
  Arbeit; große Radien können bei ständiger Bewegung deshalb nie fertig werden.
- Keine Chunk-Anfrage/Generierung: außerhalb Bauhöhe oder nicht empfangener
  Chunk bleibt **unbekannt**, niemals stillschweigend „Luft/kein Fund“.
  Abgeschlossene Ergebnisse sind **zeitversetzte Stichproben**, keine atomaren
  Weltzustände. Später veränderte/entladene Blöcke können bis zur nächsten
  Stichprobe noch in Liste/Konturen stehen. Kein permanenter Block-Tracker.
- Ergebnisliste mit **Suche nach Fundart/Koordinaten** (64 Zeichen), Seiten und
  **Art: alle / knospend / Cluster / Knospen**. Der Listenfilter ändert nicht die
  Scan-Auswahl oder die Weltkonturen. Nur Klick auf **Kopieren** übernimmt die
  erfassten Koordinaten lokal; ein zwischenzeitlich ersetztes/gelöschtes Ergebnis
  wird abgewiesen statt einen anderen Listenindex zu kopieren. Auch Entfernen
  aus der Spielerbeobachtungsliste ist nun an den erfassten Eintrag gebunden.
- **Farbige Weltkonturen** separat schaltbar, bei aktiviertem Modul standardmäßig
  an: knospend lila, Cluster türkis, kleine Knospen amber, mittlere rosa, große
  violett. Je Fund **zwölf Kanten eines ganzen Blockwürfels**, bewusst keine
  tatsächliche Voxel-/Knospenform. Höchstens **384 Linien / 768 Vertices**.
  Vanilla-Linienpipeline mit Tiefentest: **kein Durch-Wände-/X-Ray-Modus**.
  F1 blendet die Konturen aus; Ausschalten der Konturen lässt die Liste bestehen.
- Render-Extraktion überträgt nur unveränderliche Linienprimitive in Fabric-
  Renderzustände. Der Zeichencallback liest **keine Welt/Spieler/Registry**.
  Kameraabzug in Double vor Floatkonvertierung; keine globalen GL-/Shader- oder
  Vanilla-Blockoutline-Ersatzhooks. Generationen verwerfen bereits extrahierte
  Daten nach Neustart/Abbruch/Disable/Weltwechsel/Clientende.

Welt-/Dimensionswechsel und Disconnect deaktivieren wie bisher die passiven
Beobachtungsmodule und leeren Ergebnisse, Koordinaten und Geometrie. Keine
Netzwerk-/Backend-, Chat-, Bewegungs- oder automatische Wegpunktaktion. Vier
zusätzliche gewöhnliche Einstellungen (`budding`, `clusters`, `buds`, `outlines`)
können nur über explizite bestehende Nova-Profile gespeichert werden; Ergebnisse,
Filter und Koordinaten nie. Abweichende alte Profil-Schlüsselsätze werden wie
bisher strikt abgelehnt, nicht stillschweigend migriert.

**Nachgewiesen:** lokal **62 Client-Quell- und 38 CI-Auswahlprüfungen** grün.
Core im ersten Lauf: **367.489 Environment-/Raster-/Geometrieassertionen und 165
Profilverträge**, überwiegend erzeugte Kombinationen, nicht so viele Gameplayfälle.
Der erste Lauf `50000671028` scheiterte am veralteten `Options.hideGui`-Zugriff;
Korrektur `19767d1` nutzt das für beide Ziele geprüfte **`gui.hud.isHidden()`**.

[Korrigierter gemeinsamer Lauf 50001139426](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/50001139426):
**alle 8 ausgewählten Jobs erfolgreich**, beide Fabric-/JAR-Builds, jeweils
**30 native UI-Screens à 30 Frames und 458 echte Weltassertionen**, beide
abhängigen **Launcher-Welt-/Offline-Neustartpfade**. Neue Fälle: fünf tatsächliche
Blockarten, Auswahlwechsel/Null-Lesebudget bei leerer Auswahl, Suche/Artfilter,
stabile und veraltete Clipboardziele, tatsächlicher Linien-/Vertex-Callback,
separates Abschalten der Konturen/F1, Disable-/Dimensions-/Disconnect-Bereinigung.
Unveränderte Core-Verträge stammen aus dem ersten Lauf; keine Beweise aus
übersprungenen Jobs ableiten. Keine Pixel-/physische GPU-/Eingabe-/Fremdserver-
abnahme; Windows/macOS/Konto/Signierung und Gesamtproduktfreigabe bleiben offen.
[Nachweise/Grenzen](provenance/amethyst-expansion.json). Chunk-/Palette-/Licht-
verfahren, Tracer, allgemeines Block ESP und Geoden-/Basiserkennung bleiben offen.

---

# Sound Detector: lokale Regeln, getrennte Routen und HUD-Ausbau

Bestehendes Modul erweitert, **weiterhin 19 kanonische Einträge**, kein neues
Donor-Framework. **`-` → Sound Detector → Einstellungen → Sound-Verlauf →
Sound-Regeln**. Die Regeln ändern ausschließlich Novas Beobachtungen; sie schalten
kein Modul ein und beeinflussen nicht Lautstärke, Abspielen oder Serverpakete.

- Maximal **16 Regeln**: exakte Sound-ID oder ein Präfix mit genau einem
  abschließenden `*`, z. B. `minecraft:block.chest.*`. Kein Regex, kein `*` mitten
  im Muster und kein globales `*`. Muster maximal 160 Zeichen; Duplikate abgelehnt.
- **Erste passende Regel gewinnt**, in sichtbarer Reihenfolge. Neue Regeln kommen
  ans Ende; zum Ändern alte Regel entfernen und bewusst neu hinzufügen. Routen:
  **HUD + Verlauf**, **Nur Verlauf**, **Nur HUD**, **Ignorieren**. Nicht passend:
  weiterhin beide Routen. Regeln umgehen niemals vorhandene Reichweiten-,
  Kategorie-, Welt-/Thread-, räumliche oder Audible-Range-Prüfungen.
- Optionaler Mindestabstand pro Regel: **0 / 250 / 1.000 / 5.000 / 30.000 ms**.
  Alle Sound-IDs und Positionen derselben Regel teilen ihn. Unterdrückte Ereignisse
  fallen nicht zur nächsten Regel durch und verlängern die Sperre nicht.
  Gruppierung nach Sound-ID/Blockposition innerhalb 250 ms bleibt separat bestehen.
- Zwei unabhängig begrenzte RAM-Listen, **je maximal 32 Ereignisse**, gleicher
  bestehender Ablauf 1–30 s. Nur-Verlauf-Ereignisse erscheinen nicht im HUD und
  umgekehrt. Regeländerungen wirken auf **zukünftige** Wiedergabe; alte Einträge
  laufen aus oder können über **Verlauf leeren** in beiden Routen gelöscht werden.
- Verlaufsuche nach ID oder Blockkoordinaten, maximal 64 Suchzeichen. **Kopieren**
  kopiert nur auf Klick die erfasste Sound-ID und abgerundete Wiedergabeposition;
  veraltete/gelöschte Zeilen kopieren nicht plötzlich einen anderen Listeneintrag.
  Kein automatischer Chat, Wegpunkt oder Datentransfer.
- HUD in den normalen Moduleinstellungen separat ausblendbar, X/Y in Prozent,
  1–6 Ereignisse, Blickrichtung links/rechts/vorne und optional sichtbare
  Koordinaten. Gemeinsame geclippte `HudCards`-/`HudRules.panel`-Darstellung;
  auch kleine Viewports bleiben begrenzt. F1 weiterhin von Vanilla delegiert.
  Der vorhandene Vier-Karten-Drag-Editor wird hier **nicht** um eine fünfte Karte
  erweitert; Sound-Positionierung erfolgt über seine eigenen X/Y-Felder.

**Lebensdauer:** manuelles Ausschalten leert beide Verläufe und entfernt den
Listener; Regeln bleiben innerhalb derselben Welt erhalten. Wiedereinschalten
setzt Regelabstände zurück. **Jeder ClientLevel-/Weltwechsel (auch Nether),
Disconnect und Neustart** leert Regeln und Verläufe. Anders als die Wegpunkte
sind Soundregeln bewusst weltbezogen, nicht verbindungsübergreifend.
Kein Dateispeicher, Backend oder automatisches Aktivieren.

**Profile:** sechs zusätzliche normale Sound-Einstellungen (`hud`, `x-percent`,
`y-percent`, `hud-rows`, `direction`, `coordinates`) können nur über bestehende
explizite Nova-Profile gespeichert werden. Sound-IDs, Regeln, Koordinaten,
Sperrzeiten, Suchtext und Verläufe werden nie ins Profil aufgenommen.
Ältere Profile mit anderem Setting-Schlüsselsatz bleiben strikt abgelehnt;
keine stille Teilmigration/Überschreibung. Kein Vollport des Donut-Detektors:
kein Verursacher-/Spieler-/Basisnachweis, keine Soundunterdrückung,
logischen stummen Ereignisse, Zonen/Vertrauenslisten/Chimes oder dauerhaften Logs.

**Nachgewiesen:** lokal **59 Client-Quell- und 37 CI-Auswahlprüfungen** grün.
Gemeinsamer [Lauf 49997045877](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49997045877)
für `3fdb1cc`: **alle 9 ausgewählten Jobs erfolgreich**. Core: **217.132 Sound-
Policy-/Rechenassertionen und 165 Profilverträge** (nicht so viele Gameplayfälle).
Beide Fabric-/JAR-Builds, jeweils **30 native UI-Screens à 30 Frames und 438 echte
Weltassertionen** grün. Die neuen Weltprüfungen verwenden echte Vanilla-Wiedergabe
und einen unabhängigen Listener: Regel-UI, Nur-Verlauf/Nur-HUD/Ignorieren,
Cooldown, Suche, ausdrücklich kopierte/stale abgewiesene Clipboardziele,
Profilisolation, separate HUD-Abschaltung und Listener-/Weltwechselbereinigung.
Beide abhängigen **Launcher-Welt- und Offline-Neustartpfade** ebenfalls erfolgreich;
kein Ergebnis aus übersprungenen Jobs abgeleitet. Kein physischer Audiogeräte-/
Eingabe-/Clipboard-/GPU-/Fremdservernachweis. Windows/macOS/Konto/Signierung und
Gesamtproduktfreigabe bleiben offen.
[Nachweise und Grenzen](provenance/sound-routing.json).

---

# Eigene Sitzungs-Wegpunkte und World-Info-Navigation

Über **`-` → Wegpunkte** oder **`/nova waypoints`**. Größerer eigener
Nicht-Modulblock, kein weiteres Donor-Framework: weiterhin **19 kanonische
Teileinträge**, keine neuen Profil-/Setting-Schlüssel.

- Namen eingeben und **Hier markieren**: den eigenen aktuell empfangenen
  **Blockstandort mit Dimension** ausdrücklich festhalten und als Ziel wählen.
  Maximal **64 Punkte pro Spielverbindung**, Namen mit 1–32 Buchstaben/Zahlen,
  Leerzeichen, `_ . -`; Namen innerhalb derselben Dimension eindeutig.
- Über die Liste Ziele auswählen, **Umbenennen** oder **Ziel aus**. Ziel aus
  beendet nur die Navigationsanzeige, löscht aber keinen Punkt. Stabile IDs statt
  wechselnder Listenindizes; entfernte IDs werden auch nach Sitzungsreset nicht
  wiederverwendet.
- Suche nach Name, Dimensions-ID oder Koordinaten (max. 64 Filterzeichen),
  Seiten und **Dimension: alle / hier**. Filter beeinflussen nur die Liste;
  ein verborgenes gewähltes Ziel bleibt gewählt, bis es ausdrücklich abgewählt wird.
- **Ziel kopieren** kopiert Dimension, Blockkoordinaten und Namen ausschließlich
  auf ausdrücklichen Klick lokal in die Zwischenablage. Kein Chat-, Teleport-
  oder anderer Serverbefehl. Clipboardtext kann von anderen lokalen Apps gelesen werden.
- **Ziel löschen … → Bestätigen**: separate, an Ziel-ID und Listenrevision gebundene
  Bestätigung. Eingabe-/Filter-/Auswahländerung, Resize, Screenwechsel/Entfernen,
  Zurück/Esc oder erkannter Fokus-/Verbindungsverlust verwirft sie. Zwischenzeitliche
  Änderungen führen nie zum Löschen eines anderen Listenplatzes.

**Navigation im vorhandenen World Info:** das Modul separat bewusst einschalten.
Markieren/Auswählen schaltet weder World Info noch andere Module ein. Für Ziele
in derselben Dimension zwei zusätzliche geclippte Zeilen: Name, horizontale
XZ-Luftlinie, direkte 3D-Luftlinie, Höhenunterschied und notwendige Drehung
links/rechts/geradeaus. Horizontales Ziel ist die Blockmitte, Y der Fuß-/Blockwert.
„XZ erreicht“ bedeutet nicht dieselbe Höhe oder sichere Erreichbarkeit.
Kein Wegfinder, keine Hindernis-/Gefahrenprüfung, keine Bewegung oder Kameradrehung.
**Andere Dimension** wird ausdrücklich benannt; keine erfundene Entfernung und
keine automatische 8:1-Nether-Umrechnung des Ziels.

**Sitzungsgrenze:** Fabric-PLAY-Verbindung, nicht einzelne ClientLevel-Objekte.
Punkte bleiben beim Nether-/Overworld-Wechsel derselben Verbindung erhalten.
Ein tatsächlicher Disconnect, neuer JOIN oder Clientende leert Liste und Ziel.
Kein Serveradress-/Kontospeicher, kein Backend, keine Dateien, kein automatisches
Speichern/Laden/Exportieren. In einer Verbindung unsichtbar umgeschaltete Proxy-
Unterserver sind technisch **keine erkennbare neue Sitzung**; vor solchen Wechseln
Ziel abwählen oder Verbindung trennen. Kein Schutzversprechen gegen alle Proxy-
Weltenwechsel. Persistente serverbezogene Wegpunkte, Todes-/Fund-Automatik,
Weltmarker/Tracer und Karten bleiben offen.

**Profilkompatibilität:** bestehendes Layout unverändert. Namen, Dimensionen,
Koordinaten, Zielwahl und Listenfilter werden nicht in Nova-Profilen gespeichert.

**Nachgewiesen:** lokal 56 Client-Quell- und 36 CI-Auswahlprüfungen bestanden.
Core im ersten Lauf: **15.372 View-Policy-/Rechenassertionen und 163 Profilverträge**;
keine entsprechende Zahl Gameplayfälle. Der erste Lauf `49992493768` deckte einen
Disconnect-Aufräumfehler auf und ist insgesamt **fehlgeschlagen**. Korrektur `991144e`
beobachtet zusätzlich den tatsächlich getrennten Transport am Tickende, ohne bei
ClientLevel-/Spielerwechseln während Dimensionsreisen zu löschen.

[Gemeinsamer korrigierter Lauf 49993574795](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49993574795)
für `b0ab154`: **alle 8 ausgewählten Jobs erfolgreich**, beide Fabric-/JAR-Builds,
je **29 native Screens à 30 Frames und 418 echte Weltassertionen**, einschließlich
Markieren/Umbenennen/Filter/Clipboard/Bestätigung, World-Info-Route, unveränderte
Profilbytes, zwei echte Dimensionswechsel und vollständiger Disconnect-Löschung.
Beide abhängigen **Launcher-Welt-/Offline-Neustartjobs** ebenfalls grün.
Unveränderte Core-Verträge stammen aus dem genannten ersten Lauf, kein Grün aus
übersprungenen Jobs ableiten. Kein Fremdserver-/physischer Eingabe-/GPU-Nachweis;
Windows/macOS/Konto/Signierung und Gesamtproduktfreigabe bleiben offen.
[Nachweise und Grenzen](provenance/waypoints.json).

---

# Gemeinsamer HUD-Layouteditor für vier vorhandene Anzeigen

Über **`-` → HUD Layout** oder **`/nova hud`**: **World Info**, **Status HUD**,
**TNT Timer** und **Break Progress** gemeinsam positionieren. Kein neues Modul;
weiterhin **19 kanonische Teileinträge**, kein fremdes HUD-Framework.

- Karte anklicken oder mit **Anzeige: …** durch alle vier Karten wechseln. Die
  gewählte Karte wird zuletzt gezeichnet und farbig umrandet; die Schaltflächen
  haben bei Überschneidungen Vorrang. Verdeckt liegende Karten bleiben über den
  Auswahlknopf erreichbar. **MUSTER** kennzeichnet die repräsentativen Beispieldaten.
- Mit links ziehen, Griffpunkt bleibt erhalten. Loslassen übernimmt ausschließlich
  die X/Y-Position für diese Sitzung. **Während des Zuges keine Settings-/Profil-
  Änderungen.** Klicken ohne Bewegung erhält selbst nicht-runde Prozentwerte exakt.
- **Pfeile:** ein logischer GUI-Pixel, **Shift+Pfeile:** zehn. Kein Tastatur-Mauseingriff
  während eines laufenden Zuges. **Shift+Ziehen** rastet an Bildschirmrand/-mitte
  ein (höchstens sechs GUI-Pixel, bei kurzem Bewegungsraum weniger).
- **Zentrieren** verschiebt nur die ausgewählte Karte. **Rückgängig** nimmt die
  letzte abgeschlossene Änderung dieser Editorinstanz zurück (maximal 64 Einträge,
  auch über Kartenauswahlwechsel). Zwischenzeitlich extern veränderte Werte werden
  dabei nicht überschrieben. Kein automatisches Zurücksetzen anderer HUDs.
- **Zurück/Esc**, Screenwechsel/Entfernen, Resize, erkannter Fokusverlust oder
  Kartenauswahlwechsel verwerfen nur den unfertigen Zug. Abgeschlossene Änderungen
  bleiben in der Sitzung. Verlust des Fokus wird auch vor Drag-/Release-Ereignissen
  geprüft; keine Behauptung einer physischen OS-Fokusabnahme.

Vorschau und die vier echten Anzeigen teilen **denselben Kartenzeichner**, dieselben
Rand-/Clip-/Zeilenhöhenregeln. Live-Inhalte können die Kartengröße verändern: Der
Editor zeigt repräsentative Muster, keine exakte Vorschau jeder wechselnden TNT-/
Effekt-/Lichtzeilenzahl. Nur Positionen, keine Skalierung, kein Kollisionsschutz oder
Einrasten an anderen HUDs. Fortschritts-Timer behalten ihren bestehenden eigenen
Editor; Sound- und andere HUDs sind noch nicht Teil dieser Mehrkartenansicht.

Kein automatisches Einschalten, Timerstart, Weltlesen, Speichern oder Laden durch
den Editor. Bereits aktive Anzeigen bleiben aktiv. Bestehende **hud-x/hud-y**-
Settingfelder werden verwendet: **kein neues Profilschema, keine neuen Schlüssel**
gegenüber dem unmittelbar vorherigen Kamera-/HUD-Stand. Zum dauerhaften Übernehmen
unter **Profile** ausdrücklich speichern. Keine neue Migration älterer Layouts.

**Gemeinsam bestanden:** [CI 49988765946](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49988765946),
UI-/Produktstand `a043d60`: **alle 6 ausgewählten Jobs erfolgreich**, beide Builds/
JAR-Grenzen, 19 Suchen/28 native Screens, je **391 Assertions der gemeinsamen
Standalone-Weltsuite**. Eigene HUD-Layout-Screen-/World-PASS-Marker und Foundation-/
World-Abschlussmarker für beide Ziele separat gelesen. Darunter echte native
Maus-/Button-/Pfeilhandler, keine Settings-/Profiländerung während eines Zuges,
Undo/Resize/Zurück/Auswahlwechsel, sowie tatsächliches Zentrieren/Undo am aktiven
World-Info-Zeichner ohne andere HUDs einzuschalten.

Die seit dem ersten Implementierungsstand unveränderten Platzierungs-/Profilregeln
bestehen bereits in `49988574710` **12.449 View-/Layout- und 160 Profilprüfungen**.
Beide Linux-Launcher→Welt-Jobs für denselben gemeinsamen Zeichner/Welt-Teststand
`a88d2ba` einschließlich Install-/Start-/Testupdate- und netzwerkisoliertem Offline-
Neustartschritt erfolgreich geprüft; die nachfolgenden Sidebar-/Fokus-UI-Korrekturen
wurden durch die neueren nativen/Standalone-Checks geprüft, nicht als erneuter
Launcher-Komplettlauf ausgegeben. Keine Distributionstests gewählt, da keine neue
Metadaten-/JAR-Grenzdefinition oder Installeränderung. Keine unbetroffene Drei-OS-/
Frontend-/CDN-Matrix wiederholt.

Ein erster 26.2-No-World-Start erreichte vor dem letzten Screen das alte 60s-
Ticklimit (kein Gesamt-PASS für diesen Lauf). Für 28 Screens bleibt jeder Screen
bei **30 echten Renderframes**, das begrenzte Tickbudget wächst auf 120s zusätzlich
zur unveränderten CI-Wallclockgrenze. [Nur betroffene Startpfade 49989597281](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49989597281)
für `c2de216`: **alle 6 ausgewählten Jobs erfolgreich**, 28 Screens und neuer
HUD-Layout-/Foundation-PASS jeweils für 26.2/26.3 separat gelesen. Die integrierten
Weltschritte wurden nachweislich übersprungen; bereits grüne Welt-/Core-/
Launcherpfade nicht wiederholt und nicht als neue Tests ausgegeben.

Lokal **53 Client-Quell- und 35 CI-Auswahlprüfungen** bestanden. Nur virtuelle
Linux-Anzeige/Software-Rendering und synthetische Eingaben/Einzelspielerwelten;
keine physische Maus-/Fokus-/GPU-/Windows-/macOS-/Konto-/Multiplayer-/Release- oder
Gesamtfreigabe. [Details](provenance/hud-layout.json).

---

# Raven-Referenz abgeschlossen; eigener Kamera-/HUD-Block

Auf Nutzerwunsch ist **`raven-bS-master.zip` aus dem aktuellen Projektbaum entfernt**.
Keine automatische Wiederherstellung, kein weiterer vollständiger Raven-Port als
Projektziel. Die nützlichen, bereits eigenständig umgesetzten Konzepte bleiben:
ein gemeinsamer ESP-Hook mit Kategorien und kleine begrenzte Status-/Zündtick-/
Abbaustufenanzeigen. Keine Raven-Quelltexte, Assets oder Dienste eingebettet.
Die historischen Hash-/Herkunftsnachweise bleiben erhalten; die Git-Historie ist
nicht umgeschrieben. [Abschluss der Referenz](provenance/raven-retirement.json).
Ältere Abschnitte darunter beschreiben historische Stände und ihre damalige Planung.

## Fortsetzung auf eigener Nova-Basis: 19 kanonische Teileinträge

- **Camera Comfort** unter `-` → Suche → Details: Schadens-/Todestaumeln und
  Geh-/Handwackeln getrennt ausblenden. Ein Modul statt mehrerer gleichartiger
  NoHurtCam-/NoBob-Schaltermodule. Nur die beiden Rendertransformationen werden
  bei ausdrücklicher Aktivierung übersprungen, einschließlich der First-Person-
  Hände. Keine Kamera-/Spielerposition, gespeicherten Optionen, Gesundheit oder
  Pakete ändern; insbesondere **kein Schadensschutz**. Kein Nausea-/Portal-/FOV-
  Effektfilter oder physischer Motion-Sickness-Wirksamkeitsnachweis.
- **World Info** erweitert statt neuer HUD-Duplikate: acht Himmelsrichtungen mit
  normalisiertem Blickwinkel; optional lokale horizontale Bewegung in Blöcken
  pro Tick und nominalen Blöcken/Sekunde sowie Biom-ID aus dem bereits geladenen
  Spielerchunk. Kein TPS-/Ping-/Servergeschwindigkeitsversprechen, keine Chunk-
  Anforderung. Eigene X/Y-Prozentposition, begrenzte Kartenbreite und Scissor-
  Clipping auch für kleine Viewports/lange Dimensions-/Biomnamen.
- **Status HUD:** Effekte nach kürzester lokaler Restdauer sortieren, unendliche
  zuletzt, danach Name/Stufe zur stabilen Reihenfolge. Umgebungseffekte optional
  aus der Anzeige ausfiltern, nicht aus dem Spieler entfernen. Bestehende maximale
  Zeilenzahl, lokale Tickdauer und begrenzte/geclippte Nova-Karte bleiben erhalten.

Alles standardmäßig ausgeschaltet; Weltobjektwechsel/Disconnect deaktiviert
Camera Comfort wie die vorhandenen View-Module. F1-/HUD-Sichtbarkeit bleibt an
Vanilla delegiert. Keine Backend-/Servermod-Abhängigkeit.

**Profile:** neue exakte Settings-/Favoritenschlüssel. Ältere Layouts werden atomar
abgelehnt; unter neuem Namen ausdrücklich neue Profile speichern. Kein Auto-
Laden/-Aktivieren/-Migrieren; keine Bewegungs-/Biom-/Effektbeobachtungen speichern.

**Gemeinsam geprüft:** [CI 49911544693](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49911544693),
Teststand `7c0b69c`, **alle 8 ausgewählten Jobs erfolgreich**: beide Builds/JAR-
Grenzen, 19 Suchen/27 native Screens und je **385 Standalone-Welt-Assertions**.
Das sind Assertions der gemeinsamen Suite einschließlich UI-Seitengrenzen, nicht
385 neue Spielmodi. Neue Comfort-Screen-/World-PASS-Marker und Foundation-/World-
Abschlussmarker in beiden Zielchecks separat gelesen. Beide Linux-Launcher→Welt-
Jobs samt Install-/Start-/Testupdate- und netzwerkisoliertem Offline-Neustartschritt
einzeln erfolgreich geprüft. Keine erfundenen Launcher-Assertionzahlen oder dort
nicht ausgelesenen PASS-Annotationen.

Für die seit `10742f1` unveränderte Produktimplementierung bereits im Erstlauf
`49910220073` bestanden: **11.889 View-/Layout-/Richtungsregeln, 150 Profilprüfungen
und beide Distributionstests**. Diese nach reinen Testkorrekturen nicht wiederholt.
Das native Testgerüst an die tatsächliche gruppierte Modulreihenfolge angepasst,
neue World-Info-Optionen/-Seiten berücksichtigt und den Vanilla-Schadensbefehl
auf einen erlaubten Einzelzielselektor korrigiert. Frühere fehlgeschlagene Läufe
sind keine Gesamt-/Gameplayfreigabe. Zusätzlicher lokaler Quellvertrag schützt
jetzt die erwartete View-Modulgruppe und den Einzelziel-Schadensbefehl.

Lokal **50 Client-Quell-, 6 Release-Builder- und 34 CI-Auswahlprüfungen** bestanden.
Nur virtuelle Linux-Anzeige/Software-Rendering, synthetische Eingaben und neue
Einzelspielerwelten. Keine neue Drei-OS-/CDN-/physische Motion-/Eingabe-/GPU-/Konto-/
Multiplayer-/Signierungs-/Release- oder vollständige Donor-Abnahme.
[Details](provenance/camera-comfort.json).

---

# Größerer Raven-Vergleichsblock auf eigener Nova-Basis

Die in **diesen Arbeitsbranch** hochgeladene `raven-bS-master.zip` ist jetzt
berücksichtigt: 493 ZIP-Einträge, 120 Java-Dateien im Modulverzeichnis, ursprüngliches
Ziel Forge 1.8.9/Java 8. **Keine Lizenzdatei gefunden, keine Übernahmerechte belegt**;
deshalb kein Raven-Code, keine Assets, Skripte, Abhängigkeiten oder Dienste übernommen.
[Reproduzierbares Offline-Inventar](provenance/raven-audit.json) mit SHA-256 je
Moduldatei; nicht zugeordnete Einträge bleiben ausdrücklich offen.

## Gemeinsam implementiert: 18 begrenzte kanonische Einträge

Über **`-` → Suche → Details** konfigurieren und bewusst aktivieren; standardmäßig aus:

- **Entity ESP** erweitert **denselben** bisherigen `player-esp`-Eintrag, statt vier
  ESP-Engines einzubauen. Spieler bleiben vorausgewählt; **Mobs**, **gedroppte Items**
  und **gezündetes TNT** sind einzeln zuschaltbar. Ein vorhandener Vanilla-Glow-Hook,
  keine veränderten Entity-/Serverflags. Keine Rüstungsständer, Boxen, Shader oder
  nicht empfangenen Serverentities; Selbst-/Lebens-/Spectator-/Unsichtbarkeits-
  und Distanzschutz bleibt. Vanilla-/Fremdmod-Glow wird nicht unterdrückt.
- **Status HUD:** eigene Leben/Maximum/Absorption, Hunger/**Nahrungssättigung**,
  Rüstung, optionale Haupthand-Haltbarkeit und bis zu acht aktive Effekte mit Stufe
  und lokaler Restdauer. Nahrungssättigung ist **nicht** Ravens gleichnamiger
  Farbshader; jener ist weiterhin offen. Keine fremden Gesundheitswerte.
- **TNT Timer:** lokale Zündticks und nominale Sekunden für nahe geladene gezündete
  TNTs. Höchstens **256 Entities pro Tick**, maximal acht nächste Funde innerhalb
  der geprüften Teilmenge, Reichweite 1–128 Blöcke. Bei größerer Entitymenge steht
  sichtbar **„Suchlimit 256 · Liste unvollständig“**. Keine Server-/Lag-/BedWars-
  oder genaue reale Explosionszeitprognose.
- **Break Progress:** echte lokale Vanilla-Abbaustufe als **10%-Band**, nicht als
  erfundene exakte Fertigstellung oder Restzeit. Nur beim eigenen manuellen Abbau,
  kein FastMine, kein Creative-/Spectatorwert, keine Servererfolgsbestätigung.

Drei neue HUD-Karten im eigenen dunklen/violetten Nova-Stil; unabhängige X/Y-
Prozentpositionen über Details, an den Bildschirm begrenzt und geclippt. **F1**
blendet sie über die vorhandene Vanilla-HUD-Bedingung aus. Weltwechsel/Disconnect
schaltet die drei neuen Module aus und leert ihre Beobachtungen. Kein eigener
Server oder Backend. Freies Mehr-HUD-Drag-/Skalierungs-/Layoutwerkzeug noch offen.

**Profilgrenze:** neue Modul-/Favoriten-/Setting-Schlüssel ändern das exakte Layout.
Ältere Profile werden vor jeder Änderung vollständig abgelehnt, nicht automatisch
migriert. Unter neuem Namen ausdrücklich speichern. Kein automatisches Laden oder
Aktivieren; Entity-, Effekt-, TNT- und Abbaubeobachtungen bleiben nur im RAM.

**Gemeinsam geprüft:** [CI 49906075810](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49906075810),
Quellstand `387bcce`: **alle 8 ausgewählten Jobs erfolgreich**. Beide 26.2/26.3-
Builds/JAR-Grenzen, 18 Suchen/26 native Screens und je **307 Standalone-Welt-
Assertions**; neue eigene Screen-/World-PASS-Marker sowie Foundation-/World-
Abschlussmarker in beiden Checks separat gelesen. Beide Linux-Launcher→Welt-
Jobs samt nativem Install-/Start-/Testupdate- und netzwerkisoliertem Offline-
Neustartschritt einzeln erfolgreich geprüft. Die unveränderte Produktimplementierung
bestand bereits im Erstlauf `49904260677` die gezielten Core-Verträge
(217 ESP-/Funktions-, 11.697 Anzeige-/Layout-, 146 Profilprüfungen) und beide
Distributionstests; diese nicht noch einmal gestartet. Lokal **47 Client-Quell-,
6 Release-Builder- und 33 CI-Auswahlprüfungen** bestanden.

Anfangs zu nahen Test-Drop gegen Aufsammeln gesichert. Der dazwischenliegende Lauf
`49905636668` ließ ausgewählte Weltjobs wegen eines transitiv übersprungenen
Core-Jobs aus: ausdrücklich **kein Weltnachweis**. Diese CI-Lücke ist behoben und
für alle nachgelagerten Verbraucher mit Graphverträgen abgesichert; erst der
obige Endlauf belegt die tatsächlich gelaufenen Weltpfade.

Nur virtuelle Linux-Anzeige/Software-Rendering, synthetische Eingaben und frische
Einzelspielerwelten. Keine neue Drei-OS-/CDN-/physische Hardware-/Konto-/Multiplayer-/
Anti-Cheat-/gespeicherte-Welt-Migrations-/Signierungs- oder Releaseabnahme. [Genaue Grenzen/Nachweise](provenance/raven-features.json).
Kein vollständiger Vier-Client-Port, kein Produktionsrelease, keine Gesamtfreigabe.

---

# Fortsetzung: Profiltransfer, Kopien und vollständiger Rückweg

- Drei zusammengehörige eigene Erweiterungen: gespeicherte Nova-Profile ausdrücklich als Text kopieren, geprüften Clipboardtext unter neuem Namen importieren und gespeicherte Profile kopieren. Gemeinsamer validierender Plan mit bestehendem Load, kein neuer Serializer/Schema-/Modulschlüssel.
- Prüfung liest Clipboard/Quelldatei einmal; separate Bestätigung schreibt exakt die eingefrorenen Bytes ausschließlich als neue Datei. Nie Überschreiben, kein Auto-Laden/-Aktivieren/-Timerreset. Namen/Typen/Grenzen/exakte Schlüssel, ASCII/64 KiB,32-Profile-/Dateisystemschutz bleiben erhalten.
- Entwurf bei Feldänderung, Resize, Screenwechsel/Schließen/Fokusverlust verwerfen. Export ausdrücklich gespeicherter statt ungespeicherter Einstellungen; kein Clipboardlesen in Render/Tick/Init. Profileliste beim Rückweg neu lesen; destruktive Bestätigungen verwerfen.
- `/nova timers` bekommt vollständigen Workspace als Elternscreen; Zurück/Esc nutzen denselben Rückweg statt Funktionen im Teil-Workspace zu verlieren.
- Gemeinsam bestanden: 43 lokale Client-Quellprüfungen; [CI 49897926663](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49897926663), Quellstand `fd00683`, 7 ausgewählte Jobs erfolgreich. Nur 132 Profil-Core-Prüfungen,26.2/26.3-Builds/JAR-Grenzen, 22 native Screens, tatsächliche synthetische Clipboard-/Button-Händler und vorhandene abhängige Profil-Load-Welttests mit je 274 Assertions. Neuer Transfer-PASS-Marker und Foundation-/World-PASS in beiden Checks separat gelesen. Keine neue Launcher-/Installer-/Distributions-/CDN-Matrix oder physische Eingabe-/OS-/Produktions-/Gesamtfreigabe.

---

# Fortsetzung: gemeinsamer passiver Donut-Beobachtungsblock

- Zwei neue begrenzte kanonische Einträge: `staff-detector` (manuelle UUID-gebundene RAM-Liste, empfangene Profile) und `amethyst-scanner` (geladener Blockwürfel, Radius 1–8, max. 128 Positionen/Tick, nächste 32 Funde).
- Eigene gemeinsame Nova-Ansicht: Liste, Profiländerungen, Amethyst-Koordinaten, Blättern/Entfernen/Verlauf leeren und ausdrückliches lokales Kopieren. Erreichbar über Details → Beobachtungen oder `/nova observe`. Kein automatisches Einschalten, Speichern, Chatten oder externe Abfragen.
- Donut-Staff-/Amethyst-Quellen geprüft und gehasht. Spectre-abgeleiteter Donut-Scanner ausdrücklich NICHT integriert; eigene feste geladene Blocksuche, kein Palette-/Licht-/Bypass-/ANBS+-/Vanish-/Geoden-/Basisnachweis.
- Profile erhalten nur drei neue Integer-Settings und Favoritenschlüssel; keine Namen/UUIDs/Koordinaten/Verläufe. Alte exakte Layouts werden atomar abgelehnt; neue Profile ausdrücklich speichern. Weltobjektwechsel/Disconnect leert auch die Liste.
- Gemeinsam bestanden: [CI 49882564782](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49882564782), Quellstand `3df7e04`, 11/11 ausgewählte Jobs. Nur Environment-/Profilverträge (58673/97 Assertions), beide Builds/JAR-Grenzen, 15 Suchen/21 Screens und je 274 Standalone-Welt-Assertions. Neue Profil-/Block-/Cleanup-Marker separat in beiden Standalone-Checks gelesen; beide Distributionen und Linux-Launcher→Welt-/netzwerkisolierte Offline-Neustartschritte erfolgreich. Lokal 40 Client-Quell-, 6 Release-Builder- und 31 CI-Auswahlprüfungen bestanden. Keine neue Drei-OS-/CDN-/physische Eingabe-/GPU-/Konto-/Produktions- oder Gesamtfreigabe.
- Größere zusammenhängende Blöcke wie vom Nutzer gewünscht bündeln und anschließend gemeinsam testen; nicht nach jedem Teilfeature auf neue Freigabe warten.

---

# Fortsetzung: präzise HUD-Positionierung im vorhandenen Modul

- Pfeiltasten verschieben die Vorschau um 1 logischen GUI-Pixel, Shift+Pfeile um 10. Während eines laufenden Mauszuges keine vermischten Tastatureingriffe; Ctrl/Alt bleiben delegiert.
- Shift+Ziehen rastet an Rand/Mitte ein: maximal 6 GUI-Pixel Magnetband, bei sehr kurzen Achsen proportional kleiner; gleiche Distanz deterministisch zur kleineren Prozentposition. Keine implizite Magnetwirkung ohne Shift.
- Shift-Klick ohne Zug bleibt wirkungslos; Mitte wird exakt als 50 % gespeichert. Keine neuen Settings-/Profilfelder, automatische Speicherung oder Timeraktivierung.
- Gezielt bestanden: 7 Progress-/Profil-Quellprüfungen; [CI 49879372789](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49879372789), Quellstand `3cc10a1`: 7 ausgewählte Jobs erfolgreich. Nur Timer-/Milestone-/Profilverträge (45/33204/89 Assertions), beide Builds/JAR-Grenzen und beide nativen No-World-UI-Pfade. Precision- und Drag-PASS-Marker jeweils für 26.2 und 26.3 separat gelesen. Synthetische Handleraufrufe, keine physische Tastatur-/Maus-/DPI-Abnahme. Keine erneuten Inventar-/Server-Welten, Launcher-, Installer- oder CDN-Tests.
- Skalierung, freie Gestaltung und Raster-/Mehr-HUD-Layout bleiben offen. Weiterhin 13 kanonische begrenzte Einträge, kein vollständiger Donorport.

---

# Fortsetzung: Fortschritts-HUD direkt positionieren

- Eigener Drag-Controller im vorhandenen `progress-timers`-Eintrag; keine neue Modul-ID, kein Donor-HUD-Framework.
- Linksklick innerhalb der Vorschaukarte, Griffpunkt bleibt erhalten; Bewegung begrenzt die vorhandenen X/Y-Prozentwerte auf den verfügbaren Bildschirmbereich.
- Loslassen übernimmt für die Sitzung. Esc/Schließen, Screenwechsel, Resize und Fokusverlust verwerfen den unfertigen Zug; abgeschlossene Züge bleiben erhalten.
- Profile bleiben beim bestehenden Layout: keine neuen Schlüssel, kein automatisches Speichern, keine Modulaktivierung oder Timerstarts.
- Gezielt bestanden: 6 Progress-/Profil-Quellprüfungen, 30 CI-Auswahl-/Graphprüfungen; [CI 49874857018](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49874857018), Quellstand `232f933`: 7 ausgewählte Jobs erfolgreich, nur Timer-/Milestone-/Profilverträge (45/33071/86 Assertions), beide Builds und beide nativen No-World-UI-Pfade. Beide eigenen Drag-PASS-Marker gelesen. Synthetische Handleraufrufe, keine physische Maus-/Fokus-/DPI-Abnahme.
- Für diesen reinen Positions-/Vorschaublock keine erneuten Inventar-/Server-Welten, Installer oder Launcher-Spieltests; der reale HUD-Zeichner wird bereits von der Vorschau verwendet. Änderungen an tatsächlichen HUD-Layer-/F1-Hooks behalten ihre Welttests.

---

# Aktuelle Arbeitsregel: betroffene Pfade gezielt prüfen

Nutzerkorrektur: Bei einzelnen Änderungen nicht erneut alle bereits mehrfach
geprüften Systeme starten. CI-Auswahl und transitive Abhängigkeiten sind jetzt
in [`.github/TESTING.md`](.github/TESTING.md) beschrieben. Core-Verträge laufen
nur einmal über Gradle. Ein übersprungener Job ist kein neuer Erfolgsnachweis;
manuelle/releasebezogene Vollprüfungen bleiben ausdrücklich möglich.
Dieses Inkrement ändert Testorchestrierung, keine Clientmodule oder Spielregeln.

---

# Fortsetzung: neuer Client durch den echten Launcher bis in die Welt

- [x] Beide Minecraft-Ziele mit getrennten Installationen/Profilen/Welten; keine 26.2-Packs im 26.3-Pfad.
- [x] Unverändertes Standard-JAR mit nativer Installations-/Start-IPC, verwaltetem Java 25 und separater Testbegleitmod bis in echte integrierte Einzelspieler-Welttests starten.
- [x] Explizites unveröffentlichtes Testupdate (gleiche Clientbytes, höhere Sequenz) installieren; neuer Launcherprozess startet die aktualisierte Distribution ohne externe Netzwerkschnittstelle erneut in eine Wegwerf-Welt. Fremde Weltsentinels erhalten.
- [x] Testcode aus normalem Client fernhalten; Fabric-dev-only-Test-APIs ausschließlich im Testbegleiter. Tatsächliche Codequelle/Hashes/Ziel/JVM prüfen; Einstellungsseiten am echten Viewport statt fester Seitenannahme prüfen.
- [x] [CI 49869170470](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49869170470), Quellstand `cbbbb0ab4068352c8dbad22edb3ae35cf3ce81cc`: 10/10 Jobs grün, beide echten Linux-Launcher→Welt-/Offline-Neustartpfade; zusätzliche Drei-OS-Launcher-Matrix 49866798150 4/4 grün. Lokal 153 Node, 134 Launcher-Python, 34 Client-Python und UI-Build grün.
- [ ] Neue Windows-/macOS-Spielstarts, erneutes Laden derselben echten gespeicherten Welt, 26.3-Modpacks, veröffentlichter Download-/Releasepfad, Microsoft-Konten, physische Hardware/Signierung. Keine Gesamtfreigabe.
- [ ] Weiterhin vollständigen Donut-/Meteor-/LiquidBounce-Funktionsumfang auf eigener Nova-Basis ausbauen; diese Testintegration fügt keine Module hinzu.

---

# Fortsetzung: visueller Zeit-/Lichtblock und gemeinsame Einstellungsseiten

- [x] Ein Time-Changer-Eintrag aus Donut-/Meteor-/LiquidBounce-Vergleich: separate Kameraumgebung statt globaler Clock-/Paketmanipulation, zwei eigene Clock-API-Adapter; Default off, Cache-/Weltwechselgrenzen.
- [x] Begrenztes geladenes Lichtraster als Ausbau von World Info statt doppeltem Modul/HUD. Maximal 27 Positionen/Tick, Radius 1–4, keine Quellen-/Spawn-/Basisinferenz oder Chunk-Ladevorgänge.
- [x] Native gemeinsame Einstellungsseiten/Blättern, Widget-Bounds/Überlappungsprüfungen am CI-Viewport. Quellen/Hashes/Donorgrenzen in `provenance/environment-features.json`.
- [x] Vorhandene AGPL-Lizenzdateien unverändert lassen, widersprüchliche Paketmetadaten/-aussage korrigieren, Donorhinweise/Lizenzen behalten; JAR-Grenztest ergänzt.
- [x] [CI 49837657019](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49837657019), Quellstand `c6f2852efa52a42bb3d01ea2b09c8a4011794759`: 6/6 Jobs, beide Builds/JARs, 13 Suchen/16 Screens, je 215 Welt-Assertions einschließlich echter Kamera-/Uhren-/Licht-/Nether-/Rückkehr-/Disconnect-Prüfungen. 32.365 neue synthetische Core-Assertions, lokal 34 Client-Python + 124 Launcher-Python grün.
- [ ] Light Debug: erweiterte Quellen-/Geometrie-/Denoise-Funktionen und übrige Donut-Module, danach weitere Meteor-/LiquidBounce-Konsolidierung. Kein Komplettport behauptet.
- [ ] Physische Eingabe, Pixel-/GPU-/Fremdmod-/Datapack-/alle GUI-Skalen-/Plattform-/externer Server-/Anti-Cheat-/Releaseabnahme. Alte Profilfelder nicht migriert; neue Profile explizit speichern.

---

# Fortsetzung: begrenzter Sound-Detector auf eigener Nova-Basis

- [x] Vanilla-Listener statt zusätzlichem Mixin-/Packet-/Donorframework, begrenzte lokale räumliche Beobachtungen mit Range-/Kategorieguard.
- [x] RAM-Verlauf/Grouping/Ablauf, native Verlauf-UI/leeren und eigene Nova-HUD-Karte/F1; Listener und Verlauf bei Disable/Weltwechsel aufräumen.
- [x] Quellen/Hashes/Lizenzen/Teilumfang in `provenance/sound-detector.json`; kein Spieler-/Basisnachweis behauptet.
- [x] Beide Minecraft-Ziele 26.2/26.3: Builds/JAR-Grenzen, 12 Suchen, 15 Screens und je 182 Welt-Assertions grün; echte Sounddispatches mit unabhängigem Listener. [CI 49831778642](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49831778642), Quellstand `58c1f839386007ee7e221c70abde3de304fbb7b1`, 6/6 Jobs.
- [x] 215.655 generierte Core-Sound-/History-Assertions, 30 Client-Python + 124 Launcher-Python; alte exakte Profillayouts bewusst ablehnen und dokumentieren, keine Teilmigration.
- [ ] Erweiterte Soundregeln/logische Routen/Evidence/Attribution und übrige Donut-Module; anschließend weitere Meteor-/LiquidBounce-Konsolidierung. Kein vollständiger Donorport.
- [ ] Physische Eingabe/Audio, visuelle/Hardware-/Fremdmod-/Plattform-/externer Server-/Releaseabnahme; keine Gesamtfreigabe aus CI-Smoke ableiten.

---

# Fortsetzung: ein gemeinsamer expliziter lokaler Profilweg

- [x] Donut-/Meteor-/LiquidBounce-Konfigfunktionen vergleichen, eigene begrenzte Nova-Snapshots für Settings/Favoriten/Timerdauern; keine Aktivierungen, Rest-/Laufzeiten oder automatischen Start-/Shutdown-Aktionen.
- [x] Eigene native Profiloberfläche mit zweiter Bestätigung für Speichern/Laden/Löschen/Alle aus, Ladeguard für aktive/fehlerhafte Module, vollständige Validierung vor Änderungen.
- [x] Dateizugriff auf sicheren Verzeichnishandles, NOFOLLOW/Dateityp-/Verzeichnisidentität, Namens-/Größen-/Anzahlgrenzen, kooperierende Schreibsperre und gestagte atomare Umbenennung; unsupported Provider explizit ablehnen.
- [x] Lokal 28 Client-Python + 124 Launcher-Python; 81 neue Core-Profil-/Dateisystemprüfungen und beide Builds/JARs/13 Screens/je 167 Welt-Assertions grün: [CI 49827400171](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49827400171), Quellstand `8e27428b6f5d728ad29acfd28bd9d9e21b7f209d`, **6/6**.
- [ ] Native Windows-/macOS-/Dateisystem-/tatsächliche Neustart-/physische Eingabe-/Bildabnahme; weiter offene Donut-/Meteor-/LiquidBounce-Module und erweiterte Profilfunktionen. Keine Gesamt-/Releasefreigabe aus diesen Teiltests ableiten.

---

# Fortsetzung: Donut-Progress-Erweiterung ohne doppeltes Modul

- [x] ProgressBarSettings-Herkunft prüfen/hashpinnen und manuelle Stufen/Zähler/normalisierte Position in bestehende progress-timers-ID integrieren; keine Donor-Shader/-Assets/-Frameworks.
- [x] Eigene Editor-/Vorschau-Oberfläche und gebrandetes HUD, strikte Grenzen, keine implizite Aktivierung/Timerstarts/-resets, F1-Delegation und Sitzungskonzept.
- [x] Lokal 26 Client-Python + 124 Launcher-Python; neue 32.720 reine Core-Assertions, beide Builds/JAR-Grenzen, zwölf native Screens und je 146 Welt-Assertions erfolgreich: [CI 49818290460](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49818290460), Quellstand `7daa1553424b91a81a7b7361af6ab0bd0820e187`, **6/6 grün**. Keine einzelnen Spielszenarien aus generierten Layoutfällen behaupten.
- [ ] Progress-Profile/Persistenz und weitere Donut-/Meteor-/LiquidBounce-Module weiterentwickeln. Physische Eingabe, vollständige visuelle/GUI-Größen-/Hardware-/Releaseabnahme bleiben offen; kein automatischer Basisscanner aus manueller Fundzahl ableiten.

---

# Fortsetzung: Kamera-Zoom und World-Info-HUD

- [x] Meteor-/LiquidBounce-Zoom als einen kanonischen begrenzten Kamerahook zusammenführen; Haltebindung C mit getrennten GLFW-/SDL-Adaptern, keine gespeicherten FOV-/Mausoptionen ändern.
- [x] Eigenes World-Info-HUD für Koordinaten, dimensionbegrenzte Umrechnung und lokale Lichtwerte bereits geladener Chunks; F1-Delegation und sichtbare Koordinatenwarnung. Kein Donut-Scanner-Port behaupten.
- [x] Elf kanonische Einträge, genaue JAR-/Mixin-Grenzen und Quellen-/Hash-/Lizenzmanifest pflegen; Standard aus, Abschalt-/Welt-/Disconnect-Cleanup.
- [x] Lokal 24 Client-Python + 124 Launcher-Python; 8.873 neue reine View-Assertions, beide Builds und erweiterte No-World-/Einzelspielertests erfolgreich: [CI 49799811838](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49799811838), Quellstand `6da0cc7b61b7dd9329d16836d9e1930b1fbb7f3c`, **6/6**, je **136 Welt-Assertions** inklusive bisheriger Inventarregressionen.
- [ ] Tatsächliche physische/rebindete Tasten, Bildvergleich/Fremdmod-/GUI-Skalierungen sowie Nether-/Dimensions-/Fokusübergänge prüfen. Übrige Donut-/Meteor-/LiquidBounce-Module weiter portieren; keine Gesamt-/Releasefreigabe aus diesen Teilnachweisen.

---

# Fortsetzung: verbundene Einzelspieler-Inventarprüfung

- [x] Opt-in-Test mit frischer entbehrlicher Welt, isolierten Pfaden/Metadaten und Ausschluss der Testklassen aus dem Default-JAR ergänzen.
- [x] Beide Zielversionen: echte normale SWAPs, Totem-Quellen/Offhandschutz, komponentensicheres Replenish/Itemerhalt serverseitig, GUI-/Benutzen-Sperre, gemeinsames Tickbudget/Priorität testen.
- [x] Synthetisches Minus im Titel und im Spiel, tatsächlicher Disconnect samt Inventar-/Fullbright-Deaktivierung und Timerpause prüfen.
- [x] Je 116 Welt-Assertions plus bestehende Core-/No-World-/Build-/Paketprüfungen: [CI 49743898567](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/49743898567), Quellstand `977c6471e3291d730809bc27e950407b687c30eb`, alle 6 Jobs erfolgreich. Lokal 22 Client-Python + 124 Launcher-Python grün.
- [ ] Totem-Pops/Schaden, offene Container/nichtleerer Cursor/Fokus-/Dimensionswechsel/zweite Welt, weitere Module/Modi und visuelle/physische Abnahme ergänzen. Externe Server und Release ausdrücklich noch nicht freigegeben.

---

# Fortsetzung: gemeinsamer Inventarblock

- [x] Auto Totem aus Donut/Meteor/LiquidBounce zu einem vorsichtigen SWAP-Teilmodul zusammenführen.
- [x] Meteor-/LiquidBounce-Replenish als einen kanonischen Teilumfang ergänzen.
- [x] Einen eigenen gemeinsamen Inventar-Aktionskoordinator mit Quell-/Ziel-, Cursor-/Menü-/Input-/Fokusprüfung, Ein-Versuch-Budget und aufeinanderfolgenden Warte-Ticks implementieren.
- [x] Ganze Zahlen für Tick-/Itemmengen validieren; Quellen/Hashes/Lizenzen und Grenzen dokumentieren. Bestehende zwei Render-Mixins unverändert lassen.
- [x] 20 lokale Python-Clientverträge und 124 Launcher-Tests erfolgreich ausführen.
- [x] Frische Java-Regelprüfungen (9.878 neue Planer-/Guard-/Budget-Assertions), 26.2-/26.3-Builds/JAR-Grenzen und echte Acht-Screen-Start-/Leerstapel-Prüfungen ohne Welt erfolgreich: CI 49740535806, Quellstand 7af452b, 6/6 Jobs.
- [ ] Tatsächliche Inventaraktionen/Serverbestätigung, Totem-Pops, offene Container/Cursor-/GUI-/Weltwechsel in einer entbehrlichen Welt prüfen; übrige Module weiter portieren.

---

# Fortsetzung: visueller Donut-/Meteor-/LiquidBounce-Block

- [x] Fullbright als einen Gamma-only-Eintrag zusammenführen, keine gespeicherten Optionen/Trankeffekte verändern.
- [x] HUD-Privacy-Teilfunktionen bündeln, Original-Layer erhalten und Grenzen im Einstellungsfenster sichtbar machen.
- [x] Herkunfts-/Lizenz-/Hashmanifest, sieben kanonische IDs und genau zwei erlaubte Render-Mixins pflegen.
- [x] 16 Python-Verträge und 124 Launcher-Tests lokal prüfen; beide Zielversionen bauen/JAR-Grenzen prüfen.
- [x] Erweiterte reale Starttests ohne Welt (sechs Screens, Gamma-Publikation/Optionserhalt, selektive HUD-Delegation an Test-Zeichenfunktionen) auf beiden Zielversionen abschließen: CI 49736044719, Quellstand 3ef0e16, alle 6 Jobs erfolgreich.
- [ ] In-World-Lichtmap-/F1-/Privacy-Bildausgabe und tatsächliche Übergänge nachweisen; übrige Donut-/Meteor-/LiquidBounce-Module weiter portieren.

---

# Aktueller Auftrag: Batch-Integration und Minus-Taste

- [x] Minus-HUD/Workspace-Keymapping, pro Zielversion passender Eingabeadapter, Vanilla-Rebinding.
- [x] Größeren Block implementieren: Sprint, Auto Tool, Auto Respawn und Vanilla-Player-Outline neben bestehenden Timern; doppelte Funktionen als kanonische Einträge statt mehrfacher Frameworks.
- [x] Donut-inspirierte Panels/Karten, Favoriten und gemeinsame Einstellungen implementieren.
- [x] Frische 26.2-/26.3-Kompilierung, Herkunft-/Paket-/Regel- und native UI-Startprüfungen (ohne Welt) erfolgreich: CI 49732211602, Quellstand 477d350; 6/6 Jobs. Physische Eingabe/visuelle Gesamtabnahme bleiben offen.
- [ ] Reale Welt-/Dimensions-/Disconnect-/Hardcore-/Inventar-/Renderprüfungen und tatsächliche Minus-Tastaturereignisse nachweisen.
- [ ] Alle übrigen Donut-Module sowie Meteor-/LiquidBounce-Funktionen weiter portieren. Teilumfang und offene Liste in `provenance/module-worklist.json`; vorhandene Referenzdateien oder ähnliche Namen zählen nicht als fertige Integration.

---

# Aktuelle Präzisierung und erster Port

Der Nutzer erlaubt begrenzte abgeleitete Donor-Komponenten, aber keinen Spectre-Unterbau als Basis. Eigener Core/Fabric-Adapter bleiben die Basis; Lizenzen/Herkunft nicht als gegenstandslos behandeln. Der erneute Donut-Upload aus `main` ist inhaltsgleich zum früheren Stand. Archiv als Referenz behalten, keinen kompletten Donor-Baum an Gradle anbinden.

- [x] Ersten überschaubaren Funktionsport implementieren: **Progress Timers**, drei Echtzeit-Countdowns, eigene Controls und eigenes HUD, MIT-Hinweis erhalten.
- [x] 45 neue Core-Timer-Prüfungen neben den 42 Framework-Prüfungen, beide Zielkompilierungen/JAR-Prüfungen und erweiterte echte UI-Smokes erfolgreich: Lauf `49727816538`, Quellstand `5a282da`. Kein In-World-HUD-/Weltwechselnachweis daraus abgeleitet.
- [ ] In-World-HUD, F1, Disconnect-/Dimensions-/Weltwechsel und tatsächliche Command-/Tastatureingabe für diesen Port nachweisen.
- [ ] Weitere Donut-Funktionen einzeln prüfen/portieren, dann Meteor/LiquidBounce sinnvoll vereinigen. Noch keine vollständige Donut-/Drei-Client-Portierung.

---

# Unknown Nova – verbindlicher Neustartplan

## Neueste Nutzerentscheidung

Die bisherige Clientbasis wird vollständig aus der aktiven Entwicklung entfernt, einschließlich abgeleiteter Implementierungen, Ressourcen und Integrationen. Eigenes, gut strukturiertes modulares Grundgerüst zuerst; danach herkunftsgeprüfte Donut-Ports für **26.2 und 26.3**, anschließend Meteor-/LiquidBounce-Funktionen vergleichen und sinnvoll zusammenführen. Durchsuchbare Donut-inspirierte, aber eigenständig implementierte UI. Keine Annahme, bereits alle Clients portiert zu haben, und keine Bypass-Garantie.

Die alte Forderung „nur Launcher, noch keine Clientmodule“ wird durch diesen ausdrücklich gewünschten Grundgerüst-Neustart präzisiert: Launcher-Restabnahme parallel weiterführen, neue Basis jetzt aufbauen; keine fertige Launcherfreigabe erfinden.

## Entfernungen und Herkunft

- [x] Bisheriges Clientprojekt samt Assets, Integrationstests, Dokumentationsgenerator und Altarchiv aus Checkout entfernen.
- [x] Gemischten Donut-Baum/Archiv entfernen: laut eigenen Herkunftshinweisen sind auch Workspace/Widgets/HUD und weitere Komponenten abgeleitet. Keine indirekte Wiederverwendung durch bloßes Umbenennen.
- [x] Nur per-Datei-Pfad-/Hash-/Herkunftsstatus als Audit aufbewahren. **Keine Donor-Datei freigegeben**. Git-Geschichte/öffentliche Releases nicht umschreiben.
- [x] Neue Launcher-Distribution von alten Clients trennen: Schema 2, neue Foundation-Identität, Veröffentlichung blockiert. Benutzerwelten/-daten nicht löschen.

## Eigenes Grundgerüst

- [x] Plattformfreier Java-Core mit stabilen Modul-IDs, eindeutiger Registrierung, Lifecycle/Fehlerisolierung, Client-thread-Prüfungen und LIFO-Cleanup.
- [x] Typisierte validierte Settings und Metadatensuche ohne Werte-/Kontenindex.
- [x] Eigener Eventhub mit deterministischer Reihenfolge, abmeldbaren Listenern, Rekursionsgrenze und isolierten Callbackfehlern.
- [x] Dünner Fabric-Adapter, exakte getrennte Zielbuilds, eigener nativer Sidebar-/Kategorie-/Such-/Seiten-Screen unter `/nova`.
- [x] 42 neue Core-Verträge unter JDK 25 sowie beide Adapter und JAR-Grenzen durch CI erfolgreich geprüft. Build ist kein Spielnachweis.
- [x] Frische echte Minecraft-Starts und eigene native UI mit 30 Extraktionsframes und programmatischem Suchwert für beide Versionen unter Linux-Softwaregrafik erfolgreich (Foundation-CI `49645377736`, Stand `8fdf050`). Keine Welt-/Hardwarefreigabe.
- [ ] Echte Tastatur-/DPI-/Screenreader-/Weltwechseltests und `/nova` im Spiel für beide Versionen. Right-Shift-Bindung, Settingeditoren, sichere Profile später ergänzen; derzeit **0 Donor-Module**.

## Donut zuerst, anschließend Zusammenführung

1. Donor-Datei und transitive Abhängigkeiten prüfen. Fehlender Namensstring allein ist keine Herkunftsfreigabe. Abgeleitete Teile nicht übernehmen; erforderliche Funktionen selbst implementieren.
2. Eigenständige Donut-Funktionen einzeln portieren, MIT-/sonstige Lizenzhinweise tatsächlich übernommener Teile erhalten. Pro Version separat bauen und im Spiel testen.
3. Danach Meteor und LiquidBounce: Funktions-/Setting-/Event-/Mixinvergleich pro Modul, eindeutige kanonische ID und geordnete Modi statt konkurrierender Dreifachimplementierung. Keine pauschale Übernahme aller Renderer/Mixins.
4. Größere kombinierte Module erst nach Default-aus-, Fehler-, World-/Dimension-/Disconnect-, Bedien- und Versionsprüfungen freigeben. Serverautorität bleibt maßgeblich; kein universeller Bypass.

## Launcher und Veröffentlichung

Vorheriger Launcher-Funktionsstand ist implementiert, aber nicht vollständig freigegeben. Quellen-/Pack-/ZIP-CDN-/Proxy-/Produktionsfehlerfälle sowie echtes Konto, echte Mac-Grafik, physische Bedienung und eigene Signierung bleiben getrennt nachzuweisen. Frühere Client-/Weltabnahmen sind für den unabhängigen Neubau ungültig. [Launcherstatus](launcher/STATUS.md), [Eigentümerprüfungen](launcher/ACCEPTANCE.md).

Kein neuer öffentlicher Release, bis neue unabhängige JARs, beide gewünschten Zielversionen und deren tatsächlicher Start-/Spielpfad akzeptiert sind. Keine privaten Schlüssel, Passwörter oder Tokens an den Agenten senden.

### Reference-parity batch: Aim Assist + Fly (validated standalone scope)
- Actual Donut dcbb34b modules, not additional HUD counters; six substantive areas
  implemented before combined checks: acquisition/retention; geometry/smoothing;
  weapon/visibility/context guards; client/hosted flight; permission/save/disconnect
  hooks; full settings/UI/profiles.
-52registrations /36HUD cards /191 explicit additive keys. Code3ae5e98,
  run52305306384 SUCCESS8/8selected: both26.2/26.3 builds,138screens×30frames and
  1893world assertions each, both native install-world/update-restart PASS.
- Core/distribution jobs skipped, not new passes. Identical core tree all10 suites
  PASS at07b8cde/run52303152810 (earlier run failed overall on fixed GLFW/SDL import).
  Local216source/59policy/27affected launcher-release tests PASS.
- Exact source checklist, iterations and limits: unknown-nova/AIM-FLY-PARITY.md and
  provenance/aim-fly.json. Missing donor builders/Triggerbot integrations, physical
  input/pixels/GPU, remote permissions/combat and saved-world reload acceptance
  remain open; other partial modules/full-client coverage remain unfinished.

### Active reference parity: Triggerbot + Anchor Macro
- Port all14 settings per pinned Donut module, full controller branches and support
  hooks; shared named friends implemented independently of absent CrystalAura automation.
- Six substantive areas before combined checking: acquisition/timing; crit/shield/item
  decisions;14-state macro; safe guard geometry/ownership; input/confirmation/coordination;
  settings/friends/profiles. No HUD substitutes.
-54 registrations /36HUD cards /222 additive keys; local221 source checks PASS.
  JVM compilation and both target game/native tests pending. See COMBAT-PARITY.md
  and provenance/combat-modules.json; old Aim/Fly evidence is not a new-module pass.

### Combat batch executed evidence — d3aa852
- [Run52319411614](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52319411614) SUCCESS8/8 selected: both26.2/26.3
  builds (actual349/350entries, cap350),140native screens×30softwareframes and1934
  disposable-world assertions each; both native production install/world, explicit
  fixture update and network-isolated offline restart/world PASS.
- Both actual combat world markers observed: Triggerbot Vanilla attack/server mob
  damage and Anchor Single/Double/fast-refill/confirmed guard/cancel/ownership paths.
- Final core/distribution skipped, not fresh passes. All10core suites PASS a286784 /
  52315413472, unchanged core tree9cc92443; both distribution probes PASS64b1ea3 /
  52316929084 (that run overall failed on fixture APIs). Local221source/27affected
  launcher/59policy PASS. No claim of physical input, external-server combat or
  explosion survival. Full settings/integration limits: unknown-nova/COMBAT-PARITY.md.

### User correction: no blanket three-client completeness claims
- User asks to continue real full-feature modules AND whether EVERY imported module
  is fully functional/combined. Answer: NO. Registration and a passing test subset
  are not exhaustive source/mode/setting/renderer/addon integration acceptance.
- Inventory every54 ID explicitly:30 original instruments,17 partial/unreviewed
  donor adaptations,5 validated Donut checklists,2 active expansions. Do not count
  original HUD instruments as full donor ports or conditional hooks as integrations.
- New six-area batch: full Donut AutoTotem inventory sequence; real hotbar sequence;
  shared inventory/GUI/slot/lifecycle priority and all8 donor settings; fixed/ramped
  gamma; both actual local potion policies with leased authoritative cleanup;
  real Vanilla block/sky/entity luminance hooks.234 additive keys,54 registrations.
- All six implemented before combined checks.226sourcePASS, JVM/game/native pending.
  Full explicit missing scope in unknown-nova/MODULE-PARITY-AUDIT.md and machine
  inventory provenance/module-parity-audit.json. Never call this all-three complete.

### Totem / Fullbright scoped validation recorded
- Code35b1c1d /[run52334095490](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52334095490) SUCCESS8/8 selected.
  Both builds357/358entries (cap358),140native screens×30softwareframes and1954
  real disposable-world assertions per target, both native install/world/update/
  network-isolated offline restart PASS. Real lethal-damage totem pop/refill and
  same-duration authoritative effect replacement retained, not just method tokens.
- Final core/distribution skipped. Two affected core suites PASS702e7cb: Visual4510,
  Profile2349; identical core tree c53bf3fa. First run52330540871 overallFAILURE:
  premature server assertion fixed via bounded authoritative wait; standalone26.3
  preparation failure remains unknown (targeted gh rerun refused),26.2 PASS.
- Intermediate3647544/run52332521226 SUCCESS8/8selected; superseded by stronger
  replacement ownership test. Local226source/27affected launcher PASS.
- Still NO all-three-client completeness certification.54IDs explicitly classified,
  exact remaining GPU/Sodium/offhand-policy/builder and physical/external-server
  limits retained in module-parity-audit.json and MODULE-PARITY-AUDIT.md.

### Full-source migration continuation: Zoom / Respawn batch
- Existing partial modules first; no registry-name or catalogue-as-parity claim.
- Implemented six Zoom extensions together (model union, source easing/exit, two
  scroll models, cinematic/sensitivity, HUD gating, hand gating), plus shared-gate
  immediate screen-open respawn. Legacy defaults retained.13 additive fields.
- Deterministic429-entry source catalogue:20Donut/170Meteor/239LiquidBounce,
 38candidate existing-ID overlaps; all feature-completeness flags false.
- Source contracts initial230tests:3stale exact-mixin-list expectations, corrected.
  Combined source/core/native/dual-target validation follows; no pending pass claim.
- Limits: bounded Meteor factor/sensitivity; full Meteor Waypoints integration
  remains unported; broader source modules still outstanding.

### Zoom / Respawn combined verification complete for selected scope
- Final codeb81c054/run52381716191 SUCCESS8/8selected: dual production builds
 360/361 and361/361 entries,140native screens×30frames and1971world assertions
  each, both native install/world/update/network-isolated restart paths PASS.
- View285525 PASS9df7099/run52381302186; final core tree identicalcf8a043d.
  Profile2423 PASS7d7289a/run52379878750; profile inputs unchanged. Final core
  and distribution SKIPPED. Both standalone distribution probes PASS7d7289a.
- Initial7d7289a world paths correctly failed screen-hook-specific assertion:
  death announcement could precede observed health0. Corrected authoritative
  screen-signal lifecycle9df7099 (SUCCESS9selected); final b81 also preserves
  source raw vs accumulated hotbar scroll. Kotlin ties-to-even rounding retained.
- Local230source/60policy/27affected launcher PASS; required hashes/catalogue
  verified; no physical/GPU/external-server or all-module completion claim.
- Still unfinished: every-source mode/setting union, Meteor Waypoints and LB
  NoFov integrations, remaining391unported/unmapped source entries and further
  existing partial-ID checklists. See ZOOM-RESPAWN-PARITY.md and source catalogue.

### Existing-module continuation: Auto Tool
- Six substantive areas implemented together before combined checks: selection
  models, enchant scoring, required-enchantment candidate policies, item/block/
  silk filters, per-block/quiet-return timing, real anti-break hooks/context gates.
- Same canonical ID, legacy defaults retained;19 new fields/22 settings,266 total
  additive keys,27 required mixins, finite archive cap364 (+3 support classes).
- Native controls/profile/core and real enchanted-tool world fixtures included.
  First234source run caught invalid broad damage selector in new fixture; corrected
  to single-target selector. Hosted JVM/dual-target/native results pending.
- Full LB inventory/silent-hotbar/near-bed and Meteor InfinityMiner integrations
  remain explicitly absent, not represented by no-op settings or complete flags.

### Auto Tool selected-scope verification recorded
- Final fixturecd1c506/[run52392022749](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52392022749)
  SUCCESS8/8selected. Production unchanged fromc0cf8e7; archives363/364 and364/364,
  140native screens×30softwareframes and1985disposable-world assertions each;
  both native install/world/update and network-isolated restart/world steps PASS.
- Combined282583 PASSb31c1f8/job162051365429 (job later failed Profile); scoring/
  timing unchanged. Profile2535 PASS33717fd/job162052416252, final core tree
  675014c5761e57547ed40dfb9ff6301de6e3ec09 identical. Final core/distribution SKIP.
- Real enchanted tools, preferences, Dynamic/Static, whitelist/blacklist allow/
  deny, Ancient Debris exclusion, delay/return/manual priority/sneak/received-hurt
  and actual first/continued protected-mining entrypoints covered in world body.
- Fixed and retained initial failures: friend-only profile strings (strict scoped
  resource-ID r: codec), removed ore tags (explicit pinned18-block membership).
- Local234source/61policy/27affected-release PASS. Evidence/source fingerprints:
  provenance/auto-tool-expansion.json; full report unknown-nova/AUTO-TOOL-PARITY.md.
- Still missing: LB inventory/constraints/silent-hotbar/near-bed, Meteor
  InfinityMiner, full every-module/mode/setting union and physical/GPU/external-
  server acceptance. No no-op options or all-three completion claims.

### Auto Tool remaining integrations: six-area implementation batch
- Full36-slot Dynamic candidate scoring, fixed first-empty/selected hotbar anchor,
  chained first-source restoration and guarded ownership, millisecond start/click
  ranges plus movement/rotation/breaking requirements, last-priority shared SWAP
  arbitration, and bounded loaded-only near-bed gating implemented before tests.
- Ten additive fields,32 tool settings,276 total additive keys,27 mixins, four
  support classfiles and finite archive cap368. Legacy/Meteor/Static defaults
  do not borrow from main inventory. GUI/focus/world/manual/setting changes cancel
  pending ownership, never promise unsafe restoration after loss of context.
- Includes core/profile/native and real server-backed inventory/bed fixtures.
  Combined affected-path validation pending; pending is not a pass.
- Still absent: SilentHotbar, InfinityMiner, full donor inventory scheduler/
  close/miss/travel-delay settings and layer-aware global BedBlockTracker.

### Auto Tool inventory/near-bed selected verification complete
- Final fixture0eee203/[run52410988777](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52410988777)
  SUCCESS8/8selected: builds367/368 and368/368 entries,140native screens×30frames,
  2005world assertions per target, both native install/world/update and separate
  network-isolated restart/world paths PASS. Production unchanged since0bea724.
- Three affected core suites at0bea724/run52408631151/job162115043560 PASS:
  Combined1336371,Inventory26653,Profile2585; complete core tree unchanged
  c324090df373071f32c457a40a4640605acd1303. Final core SKIP, not new pass.
- Both standalone distribution probes PASS072f485/run52410438394;
  final standalone SKIP. Initial removed RED_BED fixture constant fixed4e4a2ba;
  authoritative client-prediction race fixed with bounded exact server wait0eee203;
  native API403 rate limit fixed with exact-origin/nonforwarded CI header072f485.
  Failed intermediate overall runs retained in metadata, not silently erased.
- Local238source/62policy PASS;155 launcher Python at initial combined batch,
  then28 affected release-builder PASS after auth fix. Full hashes/job IDs/limits:
  provenance/auto-tool-inventory-expansion.json; AUTO-TOOL-INVENTORY.md.
- Still NO every-module/mode/setting union, SilentHotbar/InfinityMiner/full donor
  inventory scheduler/global bed tracker or physical/GPU/external-server claim.

### Existing partial-module continuation: Sprint six-area batch
- Implemented before combined tests: named Legacy/Meteor/LB models; Rage stationary/
  water policy; real start/continue ignore conditions; use/sneak/lifecycle gates;
  directional/vertical Vanilla jump hooks; local KeepSprint plus actual ordered
  Unsprint/restore around real attacks.10 fields/12 controls/286 additive keys,
  31 required mixins; six net support classes/cap374. Same Sprint ID, Legacy default.
- Combined local242-source/62-policy/28-release boundaries PASS. Exact unchanged
  core tree01d7e539534158043e7569703352fb4817da6501: Combined6,059,732/
  Profile2,644 PASS atadf2782/run52505421141. Both builds/native no-world controls
  pass. Final selected5bfc308/run52523741273 SUCCESS8:2035 world assertions/target,
  140 native screens×30 software frames,12 Sprint controls and explicit10-field
  upgrade; both native install/update/world and separate network-isolated restart
  world steps PASS. Core/distribution skipped there, not fresh passes. Earlier
  fixture failures and corrected teleport/normal-tick sampling are recorded in
  provenance/sprint-expansion.json; selected-scope report SPRINT-PARITY.md.
- Explicit missing RotationManager/Omnirotational/rotation-aware StopOn/Scaffold/
  GUIMove/vehicle and LB arbitrary KeepSprint Motion integrations, not no-op choices.
