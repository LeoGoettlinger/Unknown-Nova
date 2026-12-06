# Spectre Sky: visual precipitation controls adapted from CustomAmbience

Status: code `a68dc3f669c44187925318b2649680d25b183c72` verified by [CI 47651119462](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47651119462): all four jobs passed (93 Python tests, Java 25 build/policies/package checks, network-isolated development and unchanged production-JAR game suites). Bounded precipitation extraction, not a global weather override or complete LiquidBounce CustomAmbience port.

## Use and boundaries

Right Shift → **Visuals → Spectre Sky** (`atmosphere`) → **Precipitation mode**. No new module/keybind. Existing sky controls/defaults and enable persistence remain; enabling Spectre Sky still enables its existing sky features, not only precipitation.

- **Server** (default): keep vanilla precipitation reads.
- **Clear**: no precipitation columns from the weather renderer.
- **Rain / Snow**: force that precipitation type for the weather renderer, including normally dry/warm biomes. **Precipitation strength** 0..1, default .7, step .05, appears only in these modes. Switching modes retains strength; zero emits no columns.
- **No Render → Weather takes priority**, including when Rain/Snow is selected. Turning only No Render's Weather option off allows the selected precipitation again. Existing No Render draw cancellation and rain-particle suppression remain.
- Only extraction for the **current client Overworld level** is projected. Missing/foreign levels and other dimensions pass through. Unknown policy modes preserve the original; invalid forced strengths are bounded/fallback .7.
- Disabled Spectre Sky restores the current vanilla extraction immediately, without writing/restoring cached weather. Server/Clear strength is hidden, not overwritten. No automatic module activation or settings migration/file is added.

The existing `WeatherEffectRenderer` mixin wraps only `getRainLevel` and `getPrecipitationAt` **calls inside `extractRenderState`**, calling the original accessors once first. It does not replace Level/ClientLevel's actual weather methods or write weather state, cancel weather packets, change tick rate, set server commands or require a companion backend/server mod. Existing No Render's render hook still wins. Vanilla integrated singleplayer is sufficient.

This intentionally differs from LiquidBounce's global rain/thunder overrides: logical wetness, Riptide checks, biome precipitation, server weather and other weather consumers remain vanilla. No forced thunder, dimmed sky/clouds, splash particles, precipitation sounds or snowy ground accumulation. Original world weather can still have its own sounds/effects; Clear only removes drawn precipitation columns (No Render Weather separately suppresses weather particles). Other Spectre Sky settings, including Keep In Rain, keep their prior behavior. No whole-weather or gameplay promise.

## Verification design

- Pure `PrecipitationChecks` in existing `renderPolicyChecks`: mode/type selection, exact Server/unknown/null passthrough, finite bounded strength/fallbacks, zero intensity and No Render priority.
- Python contracts: existing registration/defaults, conditional strength, current-level/Overworld scope, mandatory call sites, no state writes, helper/package wiring and required game markers.
- External `PrecipitationGameChecks`: invokes the **actual transformed `WeatherEffectRenderer.extractRenderState`** on an isolated renderer/state in a real loaded Overworld. Binds the unique named method's declared arguments, rejecting unsupported signatures rather than skipping. Reads extracted intensity and collection counts; requires zero geometry for disabled/Server-in-clear/Clear/zero-strength/No Render, nonzero geometry for Rain/Snow, distinct Rain/Snow column-list distributions, edited intensity, No Render option release and disable/reenable. Does not call selection helpers instead of the extractor.
- Direct original client rain/thunder/biome getters stay unchanged after forced modes. Two read-only server-thread weather samples must remain clear. The fixture does not set rain/thunder/world weather or use weather commands. Settings are restored and the isolated renderer closed if closeable. Both development and unchanged production-JAR jobs require `precipitation-game-pass.txt` before the general pass marker.

The actual extraction checks above passed in both Linux/Xvfb/software-renderer game suites; no unsupported signature/state layout was skipped. This is not screenshot/opacity/readability certification or a complete live renderer/GPU/frame ordering test. The fixture starts with clear server weather and samples synthetic extraction above the loaded player area; it does not test a natural server rain/thunder transition, every biome/roof/view distance, actual Nether/End/world switches, physical UI interaction, monitor/DPI/platform combinations or compatibility with every renderer/mod. Other-dimension/foreign-level guards are structural, not a live dimension matrix. Full CustomAmbience fog/lightmap/particles and Donut visual parity remain open. [Exact results/history](VALIDATION.md).

Adapted mode/type/gradient and render-call interception concepts from LiquidBounce `ModuleCustomAmbience.kt` and `MixinWeatherEffectRenderer.java`; Copyright (c) 2015 - 2026 CCBlueX, GPL-3.0-or-later. Nova retains the existing Spectre Sky implementation and packaged `LICENSE_liquidbounce`. No parallel upstream event/module/config registry is loaded.
