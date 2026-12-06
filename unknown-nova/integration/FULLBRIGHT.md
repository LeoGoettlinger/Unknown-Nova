# Fullbright: bounded Donut preset in the existing module

Status: code `88d1d7b984f61f14b4124f4b45dd1f26edbbad16` verified by [CI 47653689745](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47653689745): all four jobs passed (97 Python tests, Java 25 build/policies/package checks, network-isolated development and unchanged production-JAR game suites). Not a complete Donut UI or pixel/platform parity claim.

## Use

Right Shift → **Visuals → Fullbright** (`fullbright`) → **Mode**:

- **Custom** (default): existing Gamma control, default 8, range 1…16, step .5. Existing `gamma` setting ID and accessor retained; old configurations need no migration.
- **Donut**: Donut's exact lightmap-gamma preset **1000**. Custom Gamma is hidden, not overwritten; returning to Custom restores the chosen value. No second module/keybind or automatic activation.

Only the extracted client lightmap brightness is projected. Minecraft's ordinary brightness preference remains editable/saveable while Fullbright is active. Disable releases to the **current** ordinary value at the next vanilla scheduled full extraction, not an old cached brightness. No forced extra extractor tick is added to production code. No writing/restoring `options.gamma`, potion effects, world/server lighting, packets or commands by production code. No new network source/backend/server mod.

The existing `LightmapRenderStateExtractor.extract` tail hook remains the only lightmap hook. **Xray still wins**: white ambient color, brightness 1, darkness scale 0. Releasing Xray reveals active Fullbright or vanilla. Existing **No Render → Blindness & Darkness** suppression remains and can coexist; Fullbright itself does not remove blindness/darkness. No light-engine/luminance override, Night Vision potion mode or LiquidBounce fade is ported.

The extractor remembers whether the previous extraction used Fullbright/Xray projection. At the existing tail (the completed vanilla extraction path), it marks active extractions **and the first released completed extraction** dirty to request a vanilla lightmap upload. It does not bypass vanilla's clean early return or fill a partial state on that path. This is an extraction-local flag, not a saved brightness cache or player/world state. The flag applies to Xray-only release too. Other existing No Render behavior is not redesigned.

## Verification design and boundaries

- Pure `FullbrightChecks` in `renderPolicyChecks`: exact Donut 1000 regardless of hidden custom, legacy custom values, finite bounds/fallback 8, null/unknown fallback to custom and active/release update matrix.
- Python contracts: sole module/mixin registration, default/retained controls, mandatory injection, Xray priority, no option/effect writes in the hook, packaging and mandatory markers. Source checks alone are not game semantics.
- External `FullbrightGameChecks`: isolated **actual transformed LightmapRenderStateExtractor**, no direct policy substitution. Each probe follows the normal extractor `tick` → `extract` lifecycle; the mandatory named tick method is invoked reflectively and missing signatures fail. A fresh unticked extractor can return without filling a fresh state. Exercises Custom/edit/Donut/visibility/retained values/disable/reenable, Xray-enabled priority and both shared and Xray-only release update flags, No Render coexistence. Tests edit/save ordinary options .35→.65 while active and inspect `options.txt`; release must use current .65, not cached .35. Original option/settings are restored by test cleanup.
- The fixture starts with no effects, checks the client remains effect-free and two read-only integrated-server player effect samples remain empty. It never adds/removes potion effects. This does not certify preservation of every existing real potion effect or its duration.
- Both network-isolated development and unchanged production-JAR jobs require `fullbright-game-pass.txt` before the general pass marker. The actual 26.2 constructor/signature is compiled directly; state assumptions must pass, not be skipped. Production packaging excludes helper/game check entrypoints and includes policy/module/mixin.

The checks above passed in both Linux/Xvfb/software-renderer game suites. An extraction/parameter check is **not** a GPU texture-upload/screenshot/dark-room brightness/detail/readability or whole-frame certification. No natural blindness/darkness/potion transitions, actual world/dimension changes, complete Xray/Sodium/renderer compatibility, real UI/input, restart, all monitors/DPI/platforms or full Donut settings/HUD acceptance. Xray is enabled through its real module in the disposable test, rebuilding its snapshot/chunks; this does not certify Xray geometry. The extractor is isolated rather than the live GameRenderer instance. [Exact results](VALIDATION.md).

Donut gamma concept adapted from `FullbrightController` (Copyright (c) 2026 Donut Client contributors, MIT; packaged `LICENSE_donut`). Existing Spectre lightmap integration and Xray precedence retained; no upstream event/config registry loaded.
