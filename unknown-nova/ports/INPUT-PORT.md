# Experimental SDL input / ImGui port

This is source work for **26.3 / 26.4.1**, not accepted version support. Baseline 26.2 remains byte-for-byte unchanged by this batch. The measured continuation build at `a2b2c30` / run52876804670 still fails: **267 / 443** errors (previously321 /499). Baseline26.2 passed in run52876804738. Further changes require their own measurement.

## Implemented together

1. Stable Spectre config-key IDs are translated explicitly to SDL scancodes; old module keybind files are not silently reinterpreted. Unknown keys are unbound, not mapped to a different key. Minecraft's own key mappings use their native IDs separately. The GUI default uses `InputConstants.KEY_RSHIFT`.
2. Mouse queries use SDL focus/state and explicitly convert right/middle and extra button numbering. No SDL handle is passed to GLFW. Module/hold polling, bind capture, key labels, schematic placement and map Escape use these real queries.
3. The required `MixinSdlEvents` wraps Minecraft's `SDL_PollEvent` on the game thread; it does not install an event watcher or steal an independent native event pump. Only GUI-captured key/text events are consumed. Other events keep normal dispatch, including window/quit events. Captured key releases are paired after the GUI closes; Ctrl+Tab remains a game shortcut.
4. A single-window platform backend feeds named keys supported by the **pinned imgui-java1.90.0**, native UTF-8 text, modifiers, wheel direction, pointer motion and focus. Foreign-window events are ignored. Framebuffer-pixel coordinates retain the existing Spectre GUI layout on scaled displays.
5. SDL clipboard callbacks and text-input activation are wired. Text-input activation is only stopped when this backend started it; existing Minecraft ownership is not blindly stopped.
6. SDL cursors have explicit creation/destruction, focus/GUI ownership and restoration. No unsupported gamepad, platform-viewports or mouse-warp capability is advertised. All six inherited renderer layers, fonts, scaling and `gui.ini` handling are retained.

The source generator preserves **all636** production paths and explicitly adds **four** port-only helper/mixin paths (640 total); additions must be declared in `namespace-migrations.json`. This is not a module exclusion mechanism. Required mixin registration is added only to generated newer-target resources. The original Spectre resource files are unchanged.

## Validation boundaries

Local CPU checks: **237 assertions / 118 mapped keys PASS**; migration/source contracts **24 PASS**, CI policy **15 PASS**. Those do not validate native input, actual target bytecode, mixin application or rendering. CI now records input/window bytecode contracts in addition to compiling the whole targets. The actual bytecode confirms Minecraft mouse KeyMappings/events use raw SDL one-based buttons and SDL modifier masks. Follow-up source separates native mapping queries from persisted legacy bind queries and converts both event boundaries accordingly. The SDL platform files have no errors attributed in the a2b2c30 per-file summaries, but the full builds fail. An isolated real-classpath platform compilation is added for explicit API evidence; it is not a replacement for the full build.

The graphics port is **not finished**: the current draw path is OpenGL-only. SDL Vulkan windows are explicitly rejected instead of making invalid GL calls or claiming invisible GUI rendering is success. The RenderPearl/Vulkan renderer, texture uploads/handles, present hook, borderless-window mixin, file dialogs and remaining game API changes still block release. The GL branch now restores native framebuffer bindings and viewport after overlay rendering, but this is not backend/render integration acceptance.

Required follow-up: compile both exact targets; inspect the SDL handler/window bytecode evidence; complete renderer and remaining mixins; then real-game GUI, focus/text/clipboard/HiDPI/keybind/borderless and backend checks. No release promotion from these CPU checks.

## References and attribution

The SDL platform design was checked against SpaiR/imgui-java's GLFW backend at `v1.90.0` (the actual pinned binding API), its newer SDL3 backend (reference only, not copied wholesale), and LWJGL's generated SDL3 declarations. imgui-java is MIT, copyright Ilya “SpaiR” Prymshyts; the notice is retained in `IMGUI-JAVA-LICENSE.txt`. SDL routing was compared to the uploaded LiquidBounce SDL event integration (GPL-3.0-or-later, CCBlueX), but uses a poll-operation wrapper rather than copied donor file-drop hooks. All upstream attribution/licenses in the foundation remain intact.
