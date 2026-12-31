# Experimental renderer command / pipeline port

This is an exact-target source adaptation, not accepted graphics support. No changes to26.2 production sources/resources and no module or GUI exclusions. The same636 inherited Java paths plus seven declared helpers remain (643 total per newer target).

## API evidence

`6d581b6` / [52886501646](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52886501646) inspected actual resolved target jars with `javap -public`, including nested builders/cache keys/pending types. Both whole builds still failed at that revision. Renderer contracts differ structurally:

| Contract |26.3|26.4.1|
|---|---|---|
| Pipeline description |`com.mojang.renderpearl.api.pipeline.RenderPipeline`|`com.mojang.blaze3d.pipeline.RenderPipeline`|
| Compiled lookup |`RenderSystem.getCompiledPipeline(pipeline)`|`RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass())`|
| Optional effect readiness |`getCompiledPipelineNullable(pipeline)`|`getCompiledPipelineNullable(pipeline, RenderPassLayouts.COLOR_ONLY.subpass(0))` for these color-only fullscreen effects|
| `ColorTargetState` explicit write mask |`(Optional<BlendFunction>, GpuFormat, int)`|`(Optional<BlendFunction>, int)`; render-pass layout supplies format|
| Low-level `GpuDevice.compilePipeline` |`(RenderPipeline, ShaderSource, Executor)` returns a future|`(CompiledRenderPipeline.CreateInfo)` returns a pending pipeline|

The port uses Minecraft's current/fallback pipeline cache, not a parallel custom compilation cache or reflective access to private renderer state. Resource reload/lifetime ownership of compiled pipelines stays with Minecraft. The shaders remain under the inherited `spectre` compatibility namespace. Public cache lookup is also used by the updated donor render integrations; target jar signatures, not donor assumptions, decide the generated calls.

## Integrated source changes

- **Aura spread/blur:** sampler uniforms use `setUniform`; color-only targets have no depth format; intermediate passes retain their caller-owned encoder so horizontal/vertical spread precedes final composition in one submission.
- **Color grading:** pipeline lookup/readiness uses the target cache, existing settings/config math is retained, texture-copy/config/draw commands are submitted after the pass closes. Explicit color attachment zero prevents a redundant earlier default state from adding an unintended second color attachment.
- **Motion blur:** history copy and blend use one explicit submission; history is marked primed only after submission. Existing level-change, resize and frame-gap invalidation/retention math is retained.
- **Hand aura composition:** pipeline, target formats, uniforms and fullscreen draw use current APIs; clearing and composition submit explicitly. **Hand capture still references removed output-override hooks and is not a completed capture port.**
- **Shader ESP composition:** same pipeline/uniform/command adaptations, without deleting entity-state collection, outline rendering or blur behavior. **Outline target routing / PreparedFrame invocation still require a proper renderer integration.**
- **Sky meshes:** compiled pipeline uses the active pass where required; combined legacy transform layout becomes separate dynamic-transform and projection layouts; both upload and draw encoders submit explicitly. Vertex/index count, alpha, pose and default uniform bindings remain. No shader resource rewrite or replacement GUI.

All five fullscreen effects use `draw(3, 1, 0, 0)` (vertex count, instance count, first vertex, first instance), not the inherited invocation that requests zero vertices under the newer API. Indexed sky draws retain `(indexCount, 1, 0, 0, 0)`. Explicit attachment slots, formats and draw parameters are independently asserted in source contracts; this does not prove a correct visible result on any GPU.

## Validation boundaries

Local35 migration/source contracts and15 CI-policy tests pass; unchanged input/media fixtures pass253 /2074 assertions. New source contracts verify target-specific subpass selection, color/depth distinction, unchanged effect uniform values/config sizes, draw counts, split transform layouts and command submission ownership. These are source/CPU tests, not shader compilation, GPU synchronization, rendering correctness or real-game acceptance.

`compilePostEffects` compiles the real AuraBlur, ColorGradingPass and MotionBlurPass against exact game dependencies with no stubs. It is an additional diagnostic; every full production source remains in the mandatory whole build, including the still-unported capture/UI/worldgen paths. Native window/input, mixin application, actual shader resource lookup/compilation, image quality, real frame timing, resource reload and renderer/backend/gameplay checks remain release gates.

## Measured source build —59b54a1

- [Baseline52887943363](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52887943363) **SUCCESS**: full26.2, Atlas and55 /31 /37 /26 storage fixture totals.
- [Ports52887943300](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52887943300) **FAIL151 /321 errors** on26.3 /26.4.1, versus203 /379 previously. `compilePostEffects`, `compileSdlPlatform` and `compileMediaIntegration` **PASS on both targets**; input253 /media2074 checks also pass. No attributed errors for AuraBlur, ColorGradingPass, MotionBlurPass or SkyMesh, but full newer builds remain failed.
- 26.4.1 additionally supplies explicit COLOR_ONLY/COLOR_DEPTH layouts when creating render passes; samplers are declared as `COMBINED_IMAGE_SAMPLER` uniforms on both targets, not nonexistent builder convenience methods.
- Local35 migration/source and15 CI-policy checks **PASS** after recording these results. No native GPU/shader/game acceptance and no release.
