> **Current beta guidance:** [0.2.0-beta.1 release, installation and limits](../BETA-RELEASE.md).
> Scope/counts and “current” headings below belong to their recorded revisions;
> they are not proof of current publication, complete donor parity or signing.

# Freecam: actual module, full reference checklist

Latest selected Meteor/LiquidBounce continuation: [FREECAM-EXPANSION.md](FREECAM-EXPANSION.md)
and `provenance/freecam-expansion.json`. Evidence/counts below describe the historical
pinned Donut implementation, not the current complete donor union.

The user correction is accepted: **finish reference module features, not inflate
module counts with adjacent HUDs**. This work targets the supplied Donut snapshot
`dcbb34b`, not an unspecified union of every Meteor/LiquidBounce version. Those
clients and the other partial Nova modules are not declared complete.

Freecam is a real default-off/unbound camera module, no HUD card. Registry50,
HUD36 unchanged, additive profile keys178 (only favorite/speed/boost added).
Source hashes and feature checklist: `provenance/freecam.json`. Donut MIT notices
retained in LICENSE_donut/NOTICE_clients; independent Nova framework remains.

## Reference features implemented

| Reference behavior | Nova implementation / acceptance path |
| --- | --- |
| Speed default1,0.1..5; boost default3,1..10 | Typed settings, native numeric controls, explicit profiles; invalid/NaN/infinite rejection |
| Forward follows yaw AND pitch; strafe perpendicular; jump/sneak world Y | Pure FreecamMotion and actual movement mappings |
| Diagonal normalization and sprint boost | Same per-tick scalar distance regardless axis combination; generated math contracts |
| Supported-world clamps | X/Z±29999984,Y-2048..4096; finite-only math |
| Sensitivity-scaled mouse input,0.15 degree scale, yaw wrap and pitch clamp | Required MouseHandler redirect; body rotation delegates unchanged when disabled |
| Previous/current tick camera interpolation | Required Camera.alignWithEntity hook, detached body rendering |
| Neutral player input, including Vanilla auto-jump | Owned ClientInput replacement; makeJump cannot rearm motion |
| Item-use activation refusal | Refuses rather than releasing charged bow/trident; rejected requests reconciled disabled outside registry callbacks |
| Stop existing block breaking | Vanilla stopDestroyBlock on successful entry |
| No attack/use/pick/drop/offhand/hotbar replay | Held states AND queued clicks drained, plus required actual Vanilla action entrypoint cancellations |
| No hotbar scrolling during world view | Mouse scroll cancellation; GUI scroll left available |
| Clear both block/entity crosshair targets | Minecraft.pick cancellation, MISS hit result and null crosshair entity |
| No first-person hand or body overlays | Required ScreenEffectRenderer.submit and hand cancellation hooks adapted to current API |
| Show own body away from camera, hide when inside/too near | EntityRenderer predicate using interpolated render camera coordinates |
| Terrain remains visible while camera enters solid blocks | Spectator signal on Camera render-state extraction; no world/ability gamemode modification |
| GUI/pause gating | Camera holds previous position while screen open or paused; additional focus guard |
| Disable/death/removal/world/camera replacement/disconnect cleanup | Validity checks, module scope, explicit world and shutdown cleanup |
| Do not overwrite another input owner | Extra lease ownership guard; restore only if original lease remains installed |

The reference's AutoBuilder pause is a cross-module dependency: **Nova has no
AutoBuilder yet**. It is not silently claimed implemented. Existing Nova Sprint,
AutoTool, AutoTotem and AutoReplenish are gated while Freecam owns input; a future
builder must obey the same ownership gate. This is explicitly recorded, not a
claim that the missing builder now exists.

## Safety and lifecycle

Only virtual camera transforms are changed. No player transform/velocity,
abilities, gamemode, packet crafting, extra world/chunk/entity scans, clipboard
or persistent camera positions. The body remains vulnerable; ordinary Vanilla
physics/networking continue. This is not fly, teleport, remote chunk loading or
invisibility. Existing loaded-world terrain limitations still apply.

Module requests without a valid world/camera or while using an item are rejected;
there is no latent auto-enable on joining. Default-off/unbound. Three explicit
profile additions; old profiles still require preview/create-only upgrade, never
implicit load or activation. No position/input ownership/activation is persisted.

## Validation status

All reference behaviors above implemented before combined testing. Pure tests
cover all axes/yaw/pitch, normalization, boost, interpolation, clamps and invalid
inputs. Native test covers both option controls, bounds, no-world refusal and
three-field explicit upgrade. Disposable world fixture uses creative stationary mode only
as setup: verifies camera movement versus unchanged local/server body, owned
neutral input/auto-jump, body rotation isolation, actual private Vanilla action
entrypoints (test-only reflection), held+queued drain, GUI hold, near/far body
predicate, hand/overlay bridge probes, actual camera/terrain hook counters,
input-owner replacement, disable and disconnect cleanup.

### Executed evidence

Validated game code: **93d2673262ce728bb87f86614abad0b414102acc**,
[run52296060838](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/52296060838).
**Run FAILURE,10/11 jobs PASS, no skipped jobs.**

- All ten JVM contract suites PASS, including Combined272952 and Profiles2285.
- Both26.2/26.3 builds and strict distribution checks PASS. Prior built archive316
  entries +11 explicitly required Freecam classes =327; reviewed exact cap327,
  boundary test328 rejected. No new assets/namespace/test classes allowed.
- Both runtimes PASS **136 screens ×30 extracted frames and1824 shared world
  assertions each**, with explicit Freecam screen/world PASS markers.
- Native launcher26.2 PASS managed-Java install/production-mod world plus updated
  descriptor restart/world. Native launcher26.3 **blocked before game** by official
  Temurin metadata HTTP403; not accepted and no unchanged rerun/guard weakening.
- Local210 source /155 launcher-tool /59 CI-policy tests PASS; diff check PASS.
- Exact source hashes, API adaptations, prior failed attempts, per-job results,
  and limitations: `provenance/freecam.json`. Required hooks remain fail-closed;
 26.2/26.3 body-render signatures use explicit separate source adapters.

The pinned standalone camera feature set is implemented and exercised within the
scopes above. Missing AutoBuilder integration remains explicitly conditional on
that absent module; **other modules and the whole Donut client are not complete**.

 Direct bridge probes are not pixel-render evidence; synthetic
input is not physical mouse/keyboard approval. No hardware-GPU, account, external
server, signing/publication or whole-project completeness claim.
