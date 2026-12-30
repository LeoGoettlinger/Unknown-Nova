> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Development changes below do not replace immutable published beta binaries.

# Ambience: six final fog/background controls

**Implemented; local core/source checks pass. Dual-target game validation pending.**
Continues existing `time-changer`, not a new module/HUD. Prior camera-clock and
base-RGB behavior/defaults remain unchanged. Exact pinned references, implementation
fingerprints and evidence: [provenance](../provenance/ambience-fog.json).

| Independent feature | Default values and bounds |
|---|---|
| Environmental fog range | 5–40, each endpoint −16..2048 |
| Render-distance fog range | 230–256, each endpoint 0..1024 |
| Sky fog end | 40, 0..1024 |
| Cloud fog end | 40, 0..4096 |
| Final uploaded fog RGBA | RGB0/125/255, alpha201; channels0..255 |
| World background clear RGBA | RGB0/125/255, alpha201; channels0..255 |

**All six enabling flags default off.** The six features add20 explicit profile
fields, making40 native controls under the existing identity. Strict imports still
reject missing/unknown/wrongly typed values; an explicit reviewed upgrade supplies
built-in defaults without activating a module or modifying current settings.

Ranges follow LiquidBounce CustomAmbience's final fog parameters; final buffer
RGBA follows Meteor Ambience; independent background clear follows LiquidBounce.
Unlike the donor atomic range editor, Nova retains independently entered endpoints
and orders them only at render time. Equal endpoints use a bounded nonzero
1/1024-block span to avoid division by zero. No saved value is silently rewritten.
Background alpha0 delegates the **exact original**; final fog alpha0 is an actual
zero-alpha override. RGBA results are new vectors, never mutated input vectors.

Scope is the current world, client thread and own living local player's camera.
Final fog controls are dimension-independent; the previous visual clock/base-RGB
probe remains restricted to dynamic Overworld sky. Old base fog RGB and new final
uploaded RGBA are distinct pipeline stages. Camera Comfort's fog-buffer suppression
still takes precedence when enabled; this does not turn disabled fog back on.
No world time, weather, effects, health, gameplay lighting, saved Options, player
motion, inventory or outgoing packets are changed. Only detached scalar diagnostics
are retained; no fog objects, render buffers or GPU resources are cached.

## Combined validation

All six implemented before the combined batch:

- Java25 core/test compilation using ECJ3.46.100 on jdk4py25.0.2.1, not a local
  Gradle/Fabric build. Affected EnvironmentContracts **1,435,803** and
  ProfileContracts **4,972** checks pass.
- **276 source/integrity checks and28 distribution-tool tests pass.** Source
  checks are not game execution. Exact finite schema/hook/classfile boundaries
  updated, not replaced with optional hooks or broader namespaces.
- Native fixture exercises all40 controls at320x240, typed numeric bounds,
  reversible flags, no-world identity delegation, explicit39-field legacy upgrade
  and distinct20-field fog upgrade.
- World fixture requires six ordinary final render consumers, independent flags,
  selected scalar values, peer/toggle/disable isolation, reversed/equal ranges,
  alpha-zero semantics, options/clipboard preservation and exact profile cleanup.
  No successful direct calls to the production fog/background bridges substitute
  for these render observations. **New game execution remains pending.**

Current boundary:54 canonical IDs/36HUD cards/**399 additive keys/40 required
mixins/cap384**. Exact growth: two required render mixins and one nested FogRange
record. No new namespace, shader asset or dependency. Cap/cap+1 enforced.

Full donor parity remains incomplete: weather/precipitation/particles, per-dimension
sky palettes, End replacement, lightning, block tint and GPU lightmap editor remain
missing. Not physical-input, GPU pixel/colorimetry, Sodium/Iris, external-server or
release certification. Published beta binaries remain unchanged.
