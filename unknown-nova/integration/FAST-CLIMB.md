# Fast Climb: velocity and client-timer adaptation

Status: controlled development and unchanged production-JAR game fixtures passed in [CI 47552739750](https://github.com/LeoGoettlinger/Unknown-Nova/actions/runs/47552739750), exact code `afa85f2529b09a53988c7d2a9963561df963cfdf` (all four jobs successful). 64 Python checks, Java 25 build/helper checks and production packaging checks passed. Java/game execution was in CI, not local. This is not a complete Meteor certification.

## Behavior

- Existing `climb-speed` ID/default 0.2872 (0..2) retained; velocity mode remains the default. `timer-mode` defaults to false. `timer` defaults to 1.436 (1..5).
- Timer mode leaves Y velocity alone. It changes the client game timer, not a server tick rate; other client simulation is consequently affected too.
- One existing `DeltaTracker.Timer.advanceGameTime` mixin handles both Speed and Fast Climb. Live eligible Fast Climb requests take priority, including 1.0; otherwise Speed applies. Values are never multiplied together. No stored climb override survives a mode change, disable or departure from a climbable block.
- Speed eligibility is recomputed when the timer is sampled, including climbing/vehicle/fluid/sneak/ground checks. Its legacy public `timerMultiplier` field is a Speed-only mirror, no longer an override API.
- Shared timer eligibility: current local player/world, no screen/overlay/pause, window active, alive, not passenger/spectator/flying/elytra, no Freecam/Fly. Fast Climb velocity also uses these safety checks. Fast Climb additionally requires no sneak key/player sneak and either wall collision or jump key. Spider owns horizontal wall climbing while enabled.
- Ladders/vines use vanilla `onClimbable`; powder snow requires vanilla walkability. Fast Climb activation is not persisted. No companion server, network endpoint or custom movement packet is added.

## Evidence and limits

`MovementTimerPolicyChecks` tests pure priority/fallback, neutral ownership, finite/bounded multipliers. Python tests check wiring only.

The external `FastClimbGameChecks` driver builds a disposable ladder on the integrated server and waits for client receipt/teleport. Controlled client-state checks cover velocity/defaults/visibility, timer mode not writing velocity, Speed release on ladder, timer mode switch/disable/re-enable, sneak/intent/Spider/Fly/menu/focus guards, and Speed restoration after leaving the ladder. A new isolated vanilla timer is advanced by 50 ms to check the actual registered mixin, without modifying the engine timer or clock. Focus is simulated through the registered GLFW callback, not genuine OS interaction. Required `fast-climb-game-pass.txt` evidence is collected in both network-isolated development and production-JAR jobs.

Not covered by this fixture: natural sustained climbing/timing at a physical device, vines, powder-snow equipment, all world/respawn/disconnect transitions, every Speed mode, real multiplayer/anti-cheat behavior. Timer ownership is not a blanket verification of Speed. Upstream input semantics and timer ranges differ. The integrated server remains vanilla and does not receive a matching timer-speed modification.
