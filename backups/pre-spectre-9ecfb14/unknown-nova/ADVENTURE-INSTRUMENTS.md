> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Six original passive adventure instruments

Implementation batch: **31 canonical modules**, of which these six are new. These are Nova code, not donor source ports or claims of donor equivalence. All six start **disabled and unbound**. The minus-key workspace offers independent toggles and ordinary settings screens. No new dependency, mixin, command execution, packet sender, automated input or gameplay action was added.

| Module | Observation and controls | Deliberate limits |
| --- | --- | --- |
| Item Counter | Select one registry type: 0 Totem, 1 Ender Pearl, 2 Firework Rocket, 3 Experience Bottle, 4 Obsidian, 5 End Crystal. Toggle offhand inclusion. Separate hotbar/main/offhand totals. | Exactly36 own inventory reads, plus one optional offhand read per active tick. Counts by item type, including renamed/component variants. No equipment, nested containers, arbitrary item search or component matching. Uses long totals. |
| XP HUD | Received own level and progress; optional approximate points earned/remaining in the current level. | Float-derived points are rounded estimates, not lifetime XP, server-authoritative totals or a next-level time prediction. |
| Weather HUD | Current Vanilla client rain and thunder signals and skylight qualification. | Not local precipitation, biome classification, a forecast or server weather timers. Does not read chunks or alter weather. |
| Mount HUD | Only the player's current vehicle registry type; health/max if living. Optional horizontal client velocity in blocks/tick and nominal20-tick blocks/second. | Hidden when unmounted. No names, other animals, entity iteration, jumping/steering automation or wall-clock speed guarantee. |
| Bow Charge | During manual ordinary bow use: local draw ticks and nominal Vanilla bow curve. Optional inclusive percent warning, 0 disables. | Not crossbows/tridents, projectile damage, actual velocity, target accuracy or server readiness. No aiming, charging, release or attacks initiated by Nova. Hidden outside eligible gameplay/ordinary bow use. |
| Movement Odometer | Horizontal/up/down distances between eligible client position observations; accepted/rejected interval counts; configurable0.5..64-block maximum interval, default8. | Not step count or official travel statistics. Excludes menus, focus loss, pause, death, spectator and mounted contexts; rebases across gaps, player replacement and threshold changes. Rejects large corrections and nonfinite positions. Smaller corrections/knockback can count. Per-axis totals cap at1billion blocks and counters saturate. Disable/re-enable resets; world/dimension changes disable and clear. No persistence/export. |

## Shared UI and lifecycle

Each module has bounded X/Y percentage settings. All six are in the shared **18-card HUD editor**, with explicit fabricated `MUSTER` content, shared clipped geometry, drag/revision cancellation, position review/copy/reset and undo/redo. The editor has an exact18-card capacity and at most17 other magnetic anchors; over-limit inputs remain rejected. Its64-entry undo bound and the independent320-entry JAR guard are unchanged. Samples never activate or sample runtime instruments. Defaults are starting locations, not automatic overlap avoidance.

HUD drawing inherits Vanilla F1 and the existing Nova HUD privacy wrapper. Hiding drawing is not disabling collection; disable the module to stop observation. Each disabled module clears its displayed snapshot. The odometer and item snapshots also reset on disable; no observation goes into profiles. Level replacement (join, disconnect, dimension change) disables all six through the bootstrap lifecycle. Registry shutdown clears enabled instruments as before.

Profiles contain settings/favorites only: **24 explicitly allowlisted new keys** (six favorites, twelve positions, six options), taking the cumulative additive allowlist from65 to89. Strict existing imports remain strict. Older profiles need the existing explicit upgrade review; previews do not apply/write/activate anything. Added favorites always use built-in false, independent of live favorites. No bindings or enabled states are imported.

## Validation status

Combined deterministic JVM, source/package boundary, native screen and actual disposable-world fixtures accompany the implementation. The world fixture sets up its own inventory/platform/weather/XP/pig, holds/releases normal Vanilla input synthetically, compares live observations, checks read caps, drawing suppression and disconnect cleanup, and restores the profile. Fixture-only server commands/input are not production module behavior.

**Both26.2 and26.3 standalone builds and runtime jobs passed** in [51766858101](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51766858101), exact fixture revision `582d9395078bd36365735f4a2c708c24d2066d23`: default JAR boundary verification within unchanged320 entries, **66 screens ×30 extracted frames and1338 disposable-world assertions per target**, including the new adventure screen/world markers. Both exact-target job results and markers were read. Production core/Fabric-main trees are unchanged from `a12dd58`.

Four relevant JVM suites passed across two exact revisions: Combined159060 and Profile2130 on `fcd3490`; View219681, Milestone274248 and Profile2130 on `a12dd58`. These were selected suites, **not a fresh all-ten-suite core check**. Adventure rules/profile implementation and their executable contract inputs are unchanged from the earlier successful core run. Final fixture-only run intentionally skips core/distribution.

Local combined validation: **174 client-source,155 launcher-Python and53 CI-policy tests PASS**. These are source/fixture checks, not substitute game execution.

**Native launcher-to-world follow-up is now SUCCESS on both targets**, including actual production singleplayer and the updated-descriptor restart without an external network interface. Run51766858101 is **SUCCESS, all8 selected jobs**. These exact job/step conclusions were read separately; the final core and standalone distribution jobs remain intentionally skipped. Earlier overall failures remain recorded:16-card editor capacity (`51765135002`), a stale17-anchor rejection fixture (`51765747645`), and multi-rider syntax in the disposable `/ride` fixture (`51765880175`). The production capacity and exact overflow tests were corrected; the last fixture now uses `@a[limit=1]`. No failed run was relabeled successful.

Exact jobs, source continuity and pending scope: [provenance/adventure-instruments.json](../provenance/adventure-instruments.json).

No physical keyboard, account, hardware GPU, external-server, projectile damage, natural travel-statistic, release signing or publication acceptance is implied. Historical25-module/60-screen evidence does not validate these six additions.
