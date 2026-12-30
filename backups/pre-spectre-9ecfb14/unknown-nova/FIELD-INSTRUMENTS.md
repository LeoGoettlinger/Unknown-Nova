> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Six original passive field instruments

Implementation batch: **37 canonical modules,24 HUD layout cards,114 explicitly additive profile keys**. These six are independent original Nova modules, not donor ports/equivalence claims. Every module starts disabled and unbound. No new mixin, dependency, packet sender or gameplay action.

| Module | Controls and behavior | Limits |
| --- | --- | --- |
| Target HUD | Current Vanilla entity crosshair hit, registry type and eye-to-hit distance; optional received health/max for living entities. | Only alive, same-level, non-self target within own entity interaction range (also capped128). No names, identities, entity iteration, targeting or attacks. Hidden on miss/ineligible gameplay. |
| Held Cooldowns | Current own main-hand cooldown fraction; optional offhand. | Up to two hand reads, Vanilla local cooldown signal only. Zero does not promise server readiness. No use, swap or network queries. Empty hands have no rows. |
| Fall Monitor | Own local fall distance, vertical motion and ground/water/glide context. Default hidden on ground; optional inclusive0..64-block warning (0 off). | Hidden in vehicles/ineligible gameplay. Not damage, landing or survival prediction; no rescue, teleport or movement changes. |
| Glide HUD | Own active gliding horizontal/vertical/total client velocity and pitch; optional horizontal/descent ratio only for a finite meaningful sink rate. | Hidden outside gliding/inside vehicles/ineligible gameplay. Blocks per local tick, not authoritative wall-clock speed or remaining range. No steering/flight/rocket activation. |
| Inventory Delta | Aggregate registry-type quantity changes in own36 inventory slots; optional exclusion of hotbar (27 reads). Four retained change rows, saturated interval counter. | First observation is a baseline, same-type moves within a coherent observation and component-only changes do not count. Separately received partial slot updates may appear as separate changes. Changes have no pickup/consumption/drop/cause attribution. No offhand/equipment/container contents, names or component reads. Baseline scope/player change, invalid context, disable or level replacement clears RAM state. Disable/re-enable resets. |
| Fishing HUD | Only the player's own alive same-level hook with matching owner, eye-to-hook distance; optional in-water context and local observation ticks. | Hidden without own hook/ineligible gameplay. Observation count restarts after gaps/hook replacement and saturates, not cast age or server timers. No bite detection, fish/loot prediction, casting or reeling. |

Every module has bounded X/Y percentage settings, shared clipped HUD geometry and explicit fabricated `MUSTER` samples in the24-card editor. Reviewed editor capacity is24 cards/23 other magnetic anchors;64 undo entries and the independent320-entry JAR guard remain unchanged. Defaults do not promise overlap avoidance. Settings edits/profile load never activate modules. Drawing inherits F1 and Nova privacy; hiding rendering does not stop observation. Disable modules to stop observation and clear their displayed snapshots.

Profiles add exactly25 allowlisted keys: six false-by-default favorites, twelve positions and seven option values. Strict loads/imports remain strict; older profiles need the existing explicit preview/create-only upgrade. No enabled state, bindings, inventory data, hook/target identities or change history is persisted/exported.

## Validation status

All six implementations precede combined testing. Deterministic JVM contracts, current source/package boundaries, native settings/editor/default-off checks and actual disposable-world fixtures accompany them. Fixtures explicitly create a target pig, local cooldown signal, safe fall and server-initiated Elytra glide, drive normal fishing use synthetically, alter server inventory and compare observed deltas, and exercise privacy/lifecycle. Those fixture actions are not production module behavior.

**Combined validation SUCCESS**: [51776422464](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51776422464), exact implementation `5b7b4809b9218b8c072312a20ae2c285b6e7c94d`, **all11 selected jobs passed, no skipped jobs**:

- Both exact26.2/26.3 default builds and JAR verifiers passed within the unchanged320-entry guard.
- Both standalone runtime jobs passed **72 native screens ×30 extracted frames** and **1399 disposable-world assertions per target**. All four matching field/foundation/world markers were read on both targets, including real disconnect cleanup.
- Four selected JVM suites: **160200 Combined,219681 View,274248 Milestone,2215 Profile** assertions. This is not a new all-ten-suite core check.
- Both real installer/profile/offline distribution probes passed (not themselves game runs).
- Both Linux native launcher→actual production world and network-isolated updated-descriptor offline restarts passed. Exact native job/step conclusions were read separately; this is not fresh Windows/macOS or hardware-GPU acceptance.
- Local combined source/fixture checks: **178 client-source,155 launcher-Python,53 CI-policy tests PASS**; not substitutes for Java/game execution.

A subsequent presentation-only fixture cleanup replaced stale18-card wording with the actual24-card count. [51777939126](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/51777939126), exact `959e6d4cda3b0e60f5f64148d0d2e2bfb24edb43`, is also **SUCCESS, all8 selected jobs**: both builds/verifiers, both complete72-screen/1399-world runtime paths and both native world/offline restarts passed again. Core/distribution were intentionally skipped in this follow-up, not rerun or counted green. Production main trees are identical to the primary all11-job run; actual24-card markers were read for both targets.

Full identities, limits and proof scope: [provenance/field-instruments.json](../provenance/field-instruments.json). Previous31-module/66-screen/1338-world evidence remains historical, not the proof for these additions. No physical-input/hardware-GPU/external-server/release/signing/publication acceptance, server-ready signal, damage prediction, natural pickup attribution or bite/loot prediction is claimed.
