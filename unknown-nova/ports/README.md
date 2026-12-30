# Experimental source ports — NOT supported builds yet

The entire active Spectre implementation remains the shared source at `../Spectre-26.2/src/main`. No modules or rendering code are silently omitted to manufacture a passing newer-target build. Each candidate compiles that actual source against its **own** Minecraft/Fabric API/Loader inputs. There is no fallback to a26.2 binary.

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

Local adaptations isolate writable state, require explicit browser opt-in before library initialization and remove unsafe web-security argument overrides. See `../NOVA-SECURITY.md`. This does not certify the embedded native Chromium runtime.

Known upstream API changes include SDL input and `com.mojang.renderpearl` rendering. Shared source must actually be adapted and mixins/runtime validated before any target state changes to supported. A metadata rewrite alone does not count as support.

The first real compile attempts on009285d reported652 compiler errors for26.3 and773 for26.4.1. The next step applies an explicit namespace migration map for moved RenderPearl buffer/texture/command types to a generated complete copy of all634Java sources. Original26.2 source and GUI draw code are not rewritten or excluded. SDL/input and changed GPU method contracts still require real adaptations.

Latest0b68f87/[52863270738](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52863270738): real full-source compilation still fails, now394errors for26.3 and576for26.4.1 after the RenderPearl type migrations. Both exact-target browser source subprojects compile. The resolved native stacks are LWJGL3.4.3 (26.3) and3.4.3-mojang (26.4.1); neither includes GLFW/TinyFD by default. Do not add GLFW and feed it an SDL window handle to fake compatibility. Next work must adapt the actual input/window/ImGui backend, GPU-native texture access and remaining changed Minecraft method contracts while retaining GUI drawing/layout.
