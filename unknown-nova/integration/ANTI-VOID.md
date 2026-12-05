# Anti Void: guarded Jump mode

Status: controlled matrix and natural Creative fall/impulse passed in [CI 47566786094](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47566786094), exact code `94aa3572bb909e1f2a06d39e78e3f31412eb60aa`; all four jobs successful. 68 Python checks, Java 25 build/helper checks and production packaging passed. Java/game execution was in CI, not local. Flight mode is still not ported. No guarantee of survival or server acceptance.

## Behavior and upstream differences

- Existing `anti-void` ID retained, no new settings. Activation is still not persisted.
- Existing height window retained: world minimum Y through minimum Y minus 15, both inclusive. It uses the current dimension's minimum, not a fixed Overworld constant.
- Now acts only **airborne and descending** with a finite vertical velocity and position. Stationary or rising players no longer repeatedly receive vanilla jump/sprint impulses. This deliberately differs from the prior Nova implementation and Meteor's repeated in-range jump.
- No action with missing/mismatched player/world, a screen/overlay, pause/inactive window, Freecam/Fly, dead/passenger/spectator player, vanilla flight or elytra flight. Guards are stateless: no pending impulse is queued during a menu or carried into a different world.
- Calls vanilla `jumpFromGround()` on the existing PRE event. Does not teleport, reset fall distance, claim a Fly activation, send custom movement packets or introduce a service. Vanilla jump semantics (including sprint/potion effects and normal movement synchronization) still apply.
- It cannot promise to reach solid ground, prevent fall/void damage, survive a correction, handle every module conflict or work through a pause/focus guard. The 15-block lower limit intentionally does nothing after that window. A client-side impulse is not proof of server-authoritative rescue.

## Test design and limitations

Pure `AntiVoidRangeChecks` cover both height boundaries, above/below exclusions, descending versus stationary/rising, signed zero, NaN/infinity and extreme dimension minima without integer overflow.

The separate `AntiVoidGameChecks` driver has two parts:

1. Controlled public PRE-event matrix on the live registered module: inclusive/exclusive boundaries; stationary/ascent/ground guards; screen; simulated registered GLFW focus callback; dead-player and vanilla-flying flags; actual Fly activation; synthetic Freecam active sentinel; disable/re-enable. Horizontal movement is checked only with sprint disabled. Position/velocity/health/ground/key flags in this part are explicitly synthetic.
2. A new 5x5 air column is carved on the integrated vanilla server in the disposable flat Creative world. The server teleports the player seven blocks above the dimension minimum; the client waits for the teleport and cleared column. Thereafter passive HIGHEST/LOWEST PRE observers record natural falling above the boundary, the real registered module's upward impulse at/below the boundary, and its survival through the following vanilla physics step. No manual physics tick, jump, velocity/ground/position rewrite or event dispatch is performed during this fall. Observers are unregistered and the server teleports the player back afterward.

Both network-isolated development and unchanged production-JAR jobs require `anti-void-game-pass.txt`. The general pass marker is only written after this phase too. The test driver remains outside the production mod.

Not tested: Survival damage/outcome, real OS focus or input, actual Freecam camera operation, real riding/spectator/elytra states, explicit paused/overlay screens, real death/respawn, disconnect/world replacement, all status effects and module combinations, multiplayer anti-cheat/server corrections or other operating systems. The synthetic health flag is not a real death test; the natural Creative fall is not a survival rescue test. No companion Nova server is required; vanilla integrated singleplayer remains in use.
