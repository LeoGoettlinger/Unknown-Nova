> **Latest request:** [OS-backed encrypted persistence and release gates](../../migration/PROTECTED-STORAGE.md). The previous plaintext design is superseded. Release is requested, but unfinished target/runtime gates still block publication.

> **Current development · 2026-12-05:** [Persistent credentials, Nova mod branding and exact-target port status](../../migration/PERSISTENCE-REBRAND.md). Spectre GUI layout is retained; 26.3/26.4.1 remain unaccepted. Historical beta/upstream evidence below is not a new release.

# Experimental source ports — NOT supported builds yet

The entire active Spectre implementation remains the shared source at `../Spectre-26.2/src/main`. No modules or rendering code are silently omitted to manufacture a passing newer-target build. Each candidate compiles that full source, plus explicit target-specific replacements for existing classes, against its **own** Minecraft/Fabric API/Loader inputs. There is no fallback to a26.2 binary.

| Target | Minecraft | Fabric API | Loader | Current state |
|---|---|---|---|---|
|26.3|26.3|0.170.0+26.3|0.20.1|Source compile/RenderPearl/SDL/mixin port in progress; not accepted|
|26.4.1|26.4.1|0.170.1+26.4.1|0.20.1|Source compile/RenderPearl/SDL/mixin port in progress; not accepted|

Independent Gradle9.9.0/Loom1.20.2 build avoids changing the accepted26.2 project's Loom toolchain. Java25 is required. Use the explicit experimental switch:

```sh
python3 unknown-nova/tools/build-target.py --target 26.3 --experimental
python3 unknown-nova/tools/build-target.py --target 26.4.1 --experimental
```

Without `--experimental`, the target helper still rejects these targets as unsupported. Artifact names/metadata mark candidates unaccepted. CI records actual failures and diagnostic logs, not green skipped builds; no candidate JAR publication.

## Browser dependency source

`vendor/SOURCE.json` pins original revisions, original source digests, adapted digests and licenses for MCEF Modern26.2/26.3/26.4 source.26.4 source is **recompiled against26.4.1**, not included as a26.4 binary. Each browser subproject has exact-target Minecraft/API dependencies and generated exact Minecraft metadata, including the26.2 browser subproject used by the baseline. Copyright/license files remain in source and nested JARs; sources JAR tasks are retained.

Local adaptations isolate writable state, honor an explicit browser-disable switch without requiring an extra opt-in JVM flag and remove unsafe web-security argument overrides. See `../NOVA-SECURITY.md`. This does not certify the embedded native Chromium runtime.

Known upstream API changes include SDL input and `com.mojang.renderpearl` rendering. Shared source must actually be adapted and mixins/runtime validated before any target state changes to supported. A metadata rewrite alone does not count as support.

The first real compile attempts on009285d reported652 compiler errors for26.3 and773 for26.4.1. The next step applies an explicit namespace migration map for moved RenderPearl buffer/texture/command types to a generated complete copy of all634Java sources. Original26.2 source and GUI draw code are not rewritten or excluded. SDL/input and changed GPU method contracts still require real adaptations.

Previous measured baseline 0b68f87/[52863270738](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52863270738): real full-source compilation still fails, now394errors for26.3 and576for26.4.1 after the RenderPearl type migrations. Both exact-target browser source subprojects compile. The resolved native stacks are LWJGL3.4.3 (26.3) and3.4.3-mojang (26.4.1); neither includes GLFW/TinyFD by default. Do not add GLFW and feed it an SDL window handle to fake compatibility. Next work must adapt the actual input/window/ImGui backend, GPU-native texture access and remaining changed Minecraft method contracts while retaining GUI drawing/layout.


## Current incremental SDL/API changes

`bb938df` adds evidenced `PrimitiveTopology` / `UniformType` RenderPearl moves and an SDL-native `WindowIcon` override. `shared/src/main/java` replaces only existing source paths during generation; all 634 production Java sources are still emitted. Gradle tracks those overrides as build inputs. Baseline 26.2 keeps its own GLFW implementation. SDL surface and pixel-memory lifetimes are managed explicitly; no GLFW dependency is added to consume SDL handles.

This is **not** a complete ImGui/input/GPU texture/mixin port. The previous 394/576 errors belong to the preceding revision; current compiler results must be recorded separately in `../../migration/VALIDATION.md`, not assumed to have decreased. No version is promoted to supported by these changes.

Fresh `bb938df` / [52867562481](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52867562481): both full-source candidates still **FAIL**, now **361 / 543 compiler errors** for 26.3 / 26.4.1. The per-file compiler summaries report no errors for the new SDL `WindowIcon`. This is diagnostic source/API evidence, not whole-client/native-window runtime acceptance. Baseline 26.2 passed separately in [52867562453](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52867562453).


## Evidence-driven target splits

Actual resolved APIs, not donor imports, are recorded in `API-EVIDENCE.json`. On `cb5aa70` / [52872629249](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52872629249) compiler errors reduce further to **347 / 507**, but builds still **FAIL**. RenderPipeline and authlib discovery factory signatures differ between 26.3 and 26.4.1. GlTexture is public in 26.3, package-private in 26.4.1: do not apply the same direct backend import to both. KeyEvent now uses key/keycode, with a repeat constructor argument on 26.4.1.

Follow-up code ports the inherited account session to authlib services discovery with the exact factory per target, keeps account/friend-list lifecycle intact, adapts key-event construction, and obtains the Windows overlay's HWND from SDL properties rather than calling GLFW on an SDL handle. These changes still do not supply a complete ImGui/renderer/input/mixin implementation; release gates remain false.


Latest `875bf86` / [52873096374](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52873096374): both newer builds **still FAIL**, with **321 / 499 errors** (26.3 / 26.4.1). No errors attributed to the new GameSession / OverlayWindow replacements in per-file summaries. Full ImGui/SDL, graphics backend and remaining method/mixin contracts still block support and the requested release. All 636 production paths remain in generated trees; zero exclusions.

## SDL input continuation (new source work, not yet measured target acceptance)

See [INPUT-PORT.md](INPUT-PORT.md). A coherent input/platform batch now supplies real SDL state queries, stable-config/scancode conversion, a required game-thread event-routing mixin and an imgui-java1.90.0-compatible platform backend (text, focus, wheel, clipboard, scaling and cursor lifecycle). All636 inherited production paths remain, plus four explicitly declared helpers. Local CPU checks pass171 assertions; migration/source22 and CI policy15 pass. Whole-target compile, private input/window contracts, RenderPearl/Vulkan rendering and real-game behavior are still pending. No release is produced.

Measured SDL batch `a2b2c30` / [52876804670](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52876804670): full newer builds still **FAIL267 /443**; baseline [52876804738](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52876804738) **passes**. Follow-up fixes explicit native-Minecraft vs legacy-config mouse/modifier conversions from actual bytecode, corrects the SDL GL-context API owner to `SDLVideo`, and adds isolated real-classpath platform compilation plus compact complete compiler annotations. Local current237 input assertions,24 migration/source and15 policy checks pass. Rendering/mixins/runtime still block release.

`0f12a7d` / [52877409902](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52877409902): isolated SDL platform actual-classpath type-check **PASS both targets**; whole-source candidates still **FAIL266 /442**. Baseline [52877409869](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52877409869) **SUCCESS**. Follow-up source ports the NoInvLeak borderless mixin through Minecraft's SDL transitions and tests event ownership (pre-held auto-repeat, GUI closure, Ctrl+Tab, focus loss). Current local253 input assertions,25 migration/source and15 policy checks pass; new full-target/native/mixin acceptance remains required.

## Previous SDL/window batch result —543a33b

- Baseline 543a33b / [52877969007](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52877969007): **SUCCESS** (full26.2, Atlas, source/policy,55 security /31 codec /37 persistence /26 protected-file checks).
- Newer targets 543a33b / [52877969037](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52877969037): SDL platform actual-classpath type-check and253 CPU assertions **PASS on both**; whole builds **FAIL256 (26.3) /432 (26.4.1)**.
- No compiler errors attributed to the SDL manager/platform/input helpers, event-routing mixin or new native-borderless override. That does not prove required mixin application or native rendering/input behavior.
- All636 baseline production source paths retained, plus four declared helpers; zero module/GUI exclusions. Current local migration/source25 and policy15 checks pass.
- RenderPearl/Vulkan, texture/present/render pipelines, dialogs, remaining Minecraft contracts and real-game acceptance still block support and release. Complete compact diagnostics are available for the next port batch. No release published.

## Previous media/dialog batch result —2408764

- Baseline [52881960817](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52881960817): **SUCCESS** (full26.2, Atlas, source/policy and55 security /31 codec /37 persistence /26 protected-file fixtures). Protected storage is unchanged.
- Newer targets [52881960815](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52881960815): **FAIL203 (26.3) /379 (26.4.1)**. Both actual-classpath SDL platform and media/dialog integration compilations **PASS on both**;253 input and2074 pixel/puffer CPU assertions pass. Full builds are not accepted.
- All636 inherited production source paths retained, plus seven declared helpers (643 total); no GUI/module exclusions. Local30 migration/source and15 CI-policy checks pass.
- [Media/dialog implementation](MEDIA-INTEGRATION.md) retains existing profile/image/proxy UI and behavior at the integration boundary. GPU/native-dialog/game/mixin acceptance remains pending. Fresh exact-target public renderer API inspection also passes, as evidence for subsequent adapters, not functional renderer acceptance.
- No release created/published. Still blocked on full newer builds, real gameplay/GUI/native/browser/account/proxy acceptance and artifact/signing controls.

## Latest pipeline/encoder batch result —59b54a1

- Baseline [52887943363](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52887943363): **SUCCESS** (full26.2, Atlas, source/policy and55 security /31 codec /37 persistence /26 protected-file fixtures). Storage and26.2 sources/resources are unchanged.
- Full newer builds [52887943300](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52887943300): **FAIL151 (26.3) /321 (26.4.1)**, previously203 /379. Actual-classpath `compilePostEffects` (AuraBlur, ColorGradingPass, MotionBlurPass), SDL platform and media/dialog compilations **PASS on both**. CPU input/media checks253 /2074 also pass. Whole builds are not accepted.
- Pipeline-cache/subpass/layout/uniform/format adaptations and explicit encoder submission are described in [the renderer port](PIPELINE-PORT.md). No errors are attributed to AuraBlur, ColorGradingPass, MotionBlurPass or SkyMesh in either full-target report. This is not shader compilation, GPU, native or visual/game acceptance.
- All636 inherited production Java paths plus seven declared helpers retained (643 total), no module/GUI exclusions. Local35 migration/source and15 CI-policy contracts pass.
- First55cf9e8 run52887181008:26.3 stopped on a dependency HTTP429 (not a compiler acceptance result);26.4.1 compiled with335 remaining errors but failed the isolated effect check. Rerun requests were rejected by GitHub; corrected source has the separate fresh run above. Earlier inventory steps are now manual-dispatch only to keep routine compiler reports within GitHub's aggregate annotation budget. Mandatory tests/full builds are not made optional.
- Remaining gates: complete source builds, hand/outline capture and other Minecraft APIs, actual native/GPU/game/mixin/provider/proxy/browser tests, packaging and signing. No release created/published.
