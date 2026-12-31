# Donut integration and selected Nova branding

Current scope: **26.2 and 26.3 first**. **26.4.1 is deferred**, with an explicit opt-in for its source-port CI. Preserve Spectre's layout and actual LiquidLauncher 0.8 frontend. No new ClickGUI, no duplicate donor registry.

## Implemented in this batch

- Inventoried **all 20 module settings fields** from the uploaded Donut `ClientConfig`. `DONUT-INTEGRATION.json` maps each to real Nova module IDs and records incomplete parity, rather than treating matching names as accepted integration.
- New **Sound Detector**: MIT donor bounded incident engine and immutable observations; category/range/threshold/cooldown controls; cross-route deduplication; unknown actors stay unknown; successful local predictions provide probable-self suppression. Nine post-vanilla main-thread packet routes are actually dispatched, with chunk cleanup, level resets and popup/chat output. Scores are activity points, not probabilities of player presence. Defaults hide actor names and coordinates. No probing/server requests. Advanced follow-up now includes bounded queued capture (256 observations / 1 ms per tick), block-tag rules, exclusion/mute zones, exact trusted UUIDs, per-server save/load/auto-load profiles, transactional private-policy persistence/interchange, redacted JSON history export, client-derived capture with packet-dispatch duplicate suppression, configurable cards/audio and loaded-chunk-only markers. The fresh 26.2 build and CPU tests pass; live game/mixin/visual acceptance remains outstanding; see the follow-up section below.
- New **Progress Bar**: three dimension stages, independent real-time monotonic countdowns, per-timer start/pause/reset/duration, manual base counter and position/scale. Checkpoints use existing module configuration serialization, paused after reload/disconnect/disable. Active clocks never persist; dirty checkpoints at most every 30 seconds, plus normal setting/action changes. No per-tick filesystem writes. Crash recovery can lose the most recent checkpoint interval. Shiny outline/drag editing not ported.
- Enhanced **No Inv Leak**, preserving its ID/settings: optional render-only held-item privacy in first person and on the local third-person avatar/inventory preview. Real inventory and item-use packets remain unchanged. Existing hotbar/name/selection privacy stays in this module; donor variable hotbar blur remains a gap, not a second module.
- Existing **Name Protect** already aliases the vanilla sidebar title and both width/draw paths; Donut-specific self masking also exists. No duplicate Name Hider module. Donor scoreboard-region blur remains a gap.
- Selected **logo option 2** is the sole artwork source. Deterministic `branding/build_assets.py` derives transparent mod/window icons, launcher PNG/ICO/ICNS and a plum backdrop. `branding/ASSETS.json` records hashes. Menu, startup splash, HUD, brand buttons and module-desk header now use the logo texture instead of procedural ghost branding. The dormant character implementation is retained; Spectre layout/hitboxes are not replaced.
- Recolored actual hard-coded workspace, menu pills, menu backdrops and initial palette, not just the default accent. Known untouched old blue-panel default palettes migrate on theme load; custom palettes/backgrounds remain unchanged. Preset/reset controls use the new plum defaults.
- New development mod version: `0.9.2-nova-dev.1+mc26.2`. The published `0.9.1-nova-beta.1` tag/assets are untouched.

This is **not a claim of complete Donut settings parity or six accepted gameplay features**. The inventory explicitly records remaining comparisons for overlapping modules. New engine tests do not prove Minecraft hook/runtime or visual acceptance.

## Validation

- First-batch local source/provenance/backup/branding contracts: 50 tests passed; 17 CI-policy tests pass. Actual launcher UI: 89 tests pass and production frontend build passes.
- Donor JUnit tests: **38 passed, 0 skipped**, reported by the real 26.2 Gradle build (`NOVA_DONUT_CPU_TESTS_PASS=38`): 28 incident-engine, 8 monotonic timer/serialized-state and 2 duration-format tests. Serialized-state tests are not restart/game acceptance of the Spectre module bridge.
- Fresh exact-target 26.2 foundation: **780ced3 / run52948566379 SUCCESS**; build/CPU job163932398913. Build, Atlas and existing security/storage CPU contracts passed. No GPU/game acceptance implied.
- Actual launcher frontend/native checks with the new icons: **ca3c06f / run52947693046 SUCCESS**. UI163929356886, Linux163929566177, Windows163929566079, macOS163929566040 all passed. The launcher tree is unchanged in the subsequent mod-only commits.
- Focused 26.3: **780ced3 / run52948566503 FAILED, 152 errors**, including the new donor capture constant `LevelEvent.PARTICLES_AND_SOUND_WAX_ON` requiring a target adaptation. No supported 26.3 JAR is claimed.
- First fresh 26.2 build `ca3c06f` / `52947693026`: failed on one Java error (getter collided with inherited final `settings()`). Renamed the detector getter; both subsequent full 26.2 builds passed.
- Live game/GUI/mixin/held-item/privacy inspection: **not accepted**.

## Requested launcher release

No new launcher was published by this batch. Historical `launcher-v0.2.0-beta.1` is not a release of the updated LiquidLauncher foundation. Fresh updated-UI/native run `52947693046` passed all three OS tests with the selected icons. This does not establish current installers, signatures, account restart/refresh or game acceptance.

The existing release workflow is explicitly blocked. Windows signing also has an explicit pre-credential acceptance blocker. Repository integration access returned HTTP 403 for secret metadata; signing-identity availability could not be verified, and no secrets were requested, retrieved or changed. Do not infer that signing is configured or absent. No Smart App Control bypass or unsigned-as-trusted claim. Current 26.4.1 deferral does not waive these independent gates.

## Advanced sound follow-up (2026-12-05)

This is one existing-module enhancement, not six newly accepted modules. No duplicate GUI or module was added.

- Existing Spectre setting widgets expose Detection / Presentation / Rules / Zones / Profiles / Evidence. Existing basic setting IDs are retained. Rules support IDs/wildcards, #block tags, category, actor, route, dimension, exact UUID, minimum count/score, priority and per-output flags. Zones can use the current position/dimension, with explicit mute/exclude behavior. No nearest-player identity guesses.
- The adapted donor controller bounds pending observations, per-tick work, audio queue, cards and markers; resets world/teleport state and suppresses its own audio feedback. Live server profiles notify the Spectre setting bridge so loaded settings can persist. No per-tick filesystem writes.
- Rules/zones/trusted UUIDs/server profiles are a hidden **private** Spectre setting, excluded from ordinary module sharing. Explicit policy clipboard export warns about UUIDs/server names/coordinates. Import is transactional, capped at 256 KiB characters / nesting 32; failed imports preserve old policy. History export separately strips names/UUIDs/coordinates according to privacy settings and never serializes raw evidence.
- Cards use Spectre's existing ImGui alert rendering slot, alongside (not instead of) StaffGhost, so menu/HUD preferences are not silently defeated by the generic HUD renderer's screen gate. This preserves Spectre's GUI structure. Markers use existing Gizmos, only for already loaded chunks and only when coordinate privacy permits.
- Exact-target evidence `SOUND-26.3-API.json` confirms the wax event rename and all five ClientLevel sound-hook declarations from run52953876898/job163949887234. Only the 26.3 generated port renames the constant. This API report is **not** a successful 26.3 build.
- Added 11 policy/privacy/profile tests plus 4 adapted donor settings tests. **All 53 donor CPU tests pass, 0 skipped**, in fresh 26.2 run52955541811/job163955673911 at78fd1bc (38 previous + 15 added). Build, Atlas and security/storage CPU contracts also pass. This is not live config-restart/mixin/visual acceptance.
- Local migration contracts: **54 passed**, CI-policy **17 passed** (PyYAML installed in an external temporary directory). First follow-up 26.2 run52955251652 at734247a failed on two card text calls: pinned imgui-java expects an integer font size, not a float. Font size is now rounded to that exact API; rerun52955541811 passed. No live game/mixin/config-restart/GPU/signature/release acceptance.
- Inventory correction: donor BlockEspController predicts original coal/emerald positions from a supplied seed; the existing loaded-block scanner is **not equivalent**. Seed-generation parity remains a real integration gap, not a cosmetic checkbox.

- Fresh 26.3 run52955541924/job163955618412 at78fd1bc still fails: **153 compiler errors**. Wax-name error is gone; the newly added chunk-replacement cleanup exposed `ClientboundLevelChunkWithLightPacket.getX/getZ` -> record `x/z`. Exact API evidence confirms the accessor change; a callsite-specific 26.3 adaptation is added, and rerun52955970984 at6343323 confirms **151 errors**, with no new sound files in the compiler-error file inventory. This does not prove isolated sound/mixin/runtime success. The broader inherited 26.3 failures remain blockers.

### Recorded follow-up result

See [`DONUT-SOUND-FOLLOWUP-RESULT.json`](DONUT-SOUND-FOLLOWUP-RESULT.json). At **6343323**, 26.2 run**52955971014**/job**163957093969** passes the full build, Atlas/security/storage CPU checks and **53 donor JUnit tests, 0 skipped**. 26.3 run**52955970984**/job**163956923422** fails with **151 errors**. Local migration tests **54 pass**, CI-policy tests **17 pass**, diff check passes. Launcher code/assets are unchanged in this follow-up and were not retested; previous UI/native evidence is explicitly historical. No package/signature/runtime acceptance or publication is claimed.
