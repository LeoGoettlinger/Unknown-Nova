> **Newer renderer evidence:** [pipeline port](PIPELINE-PORT.md).59b54a1 / run52887943300: SDL/media/post-effect isolated checks pass, full newer builds still fail151 /321. The media batch results below remain revision-scoped.

# Dialog / media / transform port batch

Experimental26.3/26.4.1 only. This batch does not promote support or authorize artifacts. Latest measured source `2408764` / [run52881960815](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52881960815) still **fails203 /379 errors** (previously256 /432). Both isolated actual-classpath SDL platform and media/dialog compilations pass. Baseline26.2 [run52881960817](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52881960817) passes. No native/GPU/game acceptance.

## Source changes implemented together

- Profile open/save now uses asynchronous SDL native dialogs, retaining the existing busy interface, remembered folder, starting filename and JSON filter.
- Theme-image browsing uses the same native service with SDL's `png;jpg;jpeg;gif` extension syntax. Existing drawing/import logic is retained.
- Proxy-file import uses native completion and clears its busy flag on selection, cancellation, backend failure or an already-open dialog. The existing persistent proxy parser/adapter is unchanged.
- A shared SDL service supplies the actual parent window, title, default location and open/save selection. Calls are scheduled to the game thread; borrowed native result strings are copied in the callback before returning to that thread. Filter structs, UTF-8 names/patterns and properties remain allocated until completion, then are freed. SDL's borrowed result pointers are never freed by Nova. One static callback trampoline deliberately lives for the process; no callback is freed while native code can still call it, and no per-dialog closure is leaked. This is native-lifetime source engineering, not desktop acceptance.
- Removed `Util.OS` folder/browser launch methods are replaced with SDL's platform opener and URI-encoded file paths, not shell commands. Microsoft device-code destination checks and displayed manual sign-in fallback remain. No token/account/proxy format changes.
- Chromium media frames are converted from bounded BGRA into RGBA and uploaded through the public `CommandEncoder.writeToTexture` contract instead of casting textures into an OpenGL backend type. Latest-frame coalescing remains; upload/close are synchronized to protect frame/texture ownership. This is only the upload path, not a completed Vulkan ImGui renderer.
- Existing hand, swing, character and sky quaternion rotations use the newer PoseStack `rotate` contract. Matrix/Transformation `mulPose` calls remain untouched. Existing transform parameters and ordering are not redesigned. The options-screen constructor adaptation keeps the original menu action.

All636 existing production source paths remain. Three new integration helpers extend the seven explicitly listed total port-only helpers:643 generated Java files. No modules/GUI sources are excluded. The26.2 foundation is unchanged. Source tests verify that theme/proxy GUI files differ only at the dialog method/import boundaries, not their drawing/layout code.

## Evidence / tests

The pixel upload contract is present in the pinned, source-built exact-target MCEF backend; it performs the same CEF BGRA-to-RGBA format conversion. LWJGL SDL signatures/lifetimes were checked at its actual `3.4.3` source tag (not the incompatible current-master FFM callback API) and SDL's `SDL_dialog.h` documentation. PoseStack rotations were cross-checked against the updated donor and are subject to exact-target compile/API inspection.

CPU fixtures cover RGBA channels/alpha, heap/direct/read-only-source/sliced buffers, nonzero positions, unchanged byte order/limits and rejected dimensions/short buffers. They do **not** load Chromium, display a dialog, submit GPU work or apply mixins. Source contracts verify retained GUI drawing and native ownership wiring. The workflow adds an isolated real-classpath integration compilation and fresh full-target builds; failures stay failures. Renderer API inventories are recorded from each exact dependency classpath for subsequent work, not guessed from donor imports.

Remaining gates include render passes/pipelines, texture handles, present/mixin hooks, world-generation and other Minecraft APIs, actual native dialogs on each OS, media playback and real-game GUI/backend tests. No release is ready.

Local batch totals:2074 pixel/puffer assertions,253 input/ownership assertions,30 migration/source contracts and15 CI-policy contracts **PASS**. Final source revision also preserves pending image imports when a subsequent browse is cancelled and resets profile busy state for invalid starting paths.
