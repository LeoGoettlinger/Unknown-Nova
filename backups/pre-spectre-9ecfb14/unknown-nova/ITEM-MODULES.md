> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Six new independently toggleable item/location modules

These are **new module IDs**, not another tools-only batch. They expand the live
registry from37 to **43 canonical modules**, the shared HUD editor from24 to
**30 cards**, and the explicit additive-profile allowlist from127 to **151 keys**.
All six start disabled/unbound. Their only output is a clipped local HUD card;
no input automation, inventory changes, packets, world scans, clipboard or files.
Original Nova implementations, not claims of complete donor-module equivalence.

| Module / ID | Observation and limits | Specific setting |
| --- | --- | --- |
| Food Info / `food-info` | Own main-hand FOOD component: item registry ID, nominal nutrition and optionally saturation. No custom names, effects, actual food gain/healing, eatability or server guarantee. One hand read. | `saturation=true` |
| Enchantment HUD / `enchantment-hud` | Own main-hand enchantment IDs/levels; falls back to stored book enchantments if ordinary enchantments are absent/empty. First32 entries plus one lookahead, sampled entries ID-sorted,1..6 display rows. Does not calculate effects/compatibility or search equipment. | `rows=3` |
| Held Container Summary / `container-summary` | Copies **first27 received CONTAINER component slots** from own main hand. Counts top-level stacks/items, optionally up to4 registry-type totals. Hand +27 copied slot reads. No nested component traversal, remote container opening, world access or complete-capacity guarantee for custom containers with more slots. Absent component is not an empty world container. | `show-types=false` |
| Ammo Reserve / `ammo-reserve` | Normal/spectral/tipped arrows in own36 main/hotbar slots, optionally offhand, maximum37 reads. Counts registry types, not potion components, compatible ammo selection, charged projectiles, Infinity or actual shootability. Does not select/load/shoot. | `offhand=true` |
| Item Use HUD / `item-use-hud` | Own currently active manual item use: registry ID, observed ticks and optional nominal duration/rest from item use duration. Remaining ticks clamp at0 and are not an automatic release/completion prediction. One active-item read; idle is explicit. | `remaining=true` |
| Chunk Position / `chunk-position` | Own block's chunk/section/local coordinates, inclusive chunk bounds and integer block steps to W/E/N/S edges; optional nominal region filename. Negative-safe floor arithmetic, no chunk loads/queries or file reads/writes. Unlike the existing optional World Info chunk row, this dedicated card includes bounds/edge offsets/region naming; both are explicit independent displays, not new scanner engines. | `region=false` |

Coordinates, region names and registry IDs can be visible in recordings when
explicitly enabled. No names/lore, container nesting, accounts or actor attribution
are collected. Arithmetic totals use long. Display lists are immutable; disabling,
actual world-object replacement and disconnect clear displayed data and read counts.
Historical maximum-read/frame diagnostics contain only numbers, not item contents.

## HUD, profiles and lifecycle

Each module has its own existing-style `hud-x`/`hud-y` percent settings and a pure,
explicitly **MUSTER** shared-editor sample. Same clipped card geometry/renderer,
F1 handling and Nova HUD privacy delegation as existing modules. The30-card bound
also fixes the maximum snap-anchor count to29; no unbounded extension allowance.
Editor gestures remain deferred, revision/ABA guarded and undoable; no activation
or implicit profile saving. Runtime defaults do not change earlier modules.

Exactly24 new allowlisted keys: six false-by-default favorites,12 position keys
and the six options above. Ordinary loading/import stays strict. An older Nova
profile missing these fields must use the existing separate preview/create-only
upgrade; built-in defaults, never current edited settings, fill missing keys.
No module enable state, item/player data or active item use is persisted.

## Validation status

All six implemented before combined checks. Added pure food/enchantment/container/
ammo/use/chunk bounds and negative/extreme-coordinate cases; explicit24-key profile
upgrade without activation;30-card/29-anchor limit contracts. Native fixtures
exercise six default-off/unbound registrations, no-world suppression, actual option
controls/invalid values, exact profile preview and representative HUD samples at
320/640/960 widths. Six new settings screens each require30 extracted frames.
World fixtures use authoritative own bread/enchantments/nested-container/arrow
fixtures, manual shield use, current-position arithmetic, read caps, actual HUD
frames/F1/privacy, cursor/slot/clipboard isolation, restored inventory/profile and
actual disconnect cleanup. Inventory writes/input in fixtures are test setup,
not module actions.

### Executed evidence

- Local combined checks: **202 client-source,155 launcher-tools,57 CI-policy**
  tests PASS; diff whitespace check PASS. These are not Java/game evidence.
- Implementation commit **06170e232c887bc7a571f9fde6e3d15acb40633a**,
  [run52137866288](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52137866288):
  core contracts PASS (Combined204031, Profiles2265, View284716,
  Milestone274248), both26.2/26.3 production builds and both distribution-smoke
  jobs PASS. Four world-capable jobs failed from a fixture-only unsupported
  colored-shulker constant; no world acceptance claimed at this commit.
- First fixture correction **117c0c6**, run52138796397:26.3 runtime/native PASS;
  26.2 uncovered a nested client-thread scheduling call in the fixture's final
  counter assertion. Fixed with a direct read on the already correct thread.
- Validated commit **18bc32bee4a28d8b5ffb66cb6b39deff27cba8eb**,
  [run52139599440](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52139599440):
  **SUCCESS,8 selected jobs PASS,2 skipped**. Both production builds, both
  runtime-smoke jobs and both actual native launcher-to-world jobs PASS. Each
  runtime records **129 screens ×30 extracted frames,1705 world assertions**
  and explicit six-item-module screen/world PASS markers. Both native jobs
  complete install/start-world and updated-descriptor restart-world steps.
- Core and distribution jobs were **skipped**, not newly executed, on18bc32b
  because only fixture/diagnostic/source-test changes followed06170e2. No
  production module, pure rule or profile code changed between those commits.
  Full exact-SHA job/step record: `provenance/item-modules.json`.

 No physical-input/hardware-GPU/external-server/
account/platform-wide launcher/signing/publication/full-project acceptance claimed.
Earlier utility-session packaging failures remain scoped to their recorded commit.
