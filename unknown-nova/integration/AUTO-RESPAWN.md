# Auto Respawn: optional LiquidBounce delay in the existing module

Status: implementation/helper/game fixtures added; new Java/game CI result pending. Not a complete Meteor/LiquidBounce certification.

## Behavior

- Existing `auto-respawn` ID and ordinary enabled-state persistence retained. No second module/eventbus or new service. Existing immediate behavior remains the default: `delay` = 0, range 0..20, step 1, measured in eligible client POST ticks, not wall-clock seconds.
- A delay of zero requests respawn on the first eligible POST observation of a real dead player and DeathScreen. A value of 20 skips 20 eligible POST observations and requests on the 21st (20 additional ticks after the initial observation). This uses existing POST polling, not LiquidBounce's screen-event coroutine; rendering/frame timing and pause behavior differ from upstream.
- Missing/mismatched player/world or connection, non-death screen, overlay, pause, inactive window or spectator state prevents a request. A DeathScreen shown over a healthy player does not trigger a respawn.
- Pending wait starts over on player/world/screen identity change, guard, delay edit or disable/re-enable. It is not an asynchronous task; manual respawn or menu departure cannot leave a queued callback. A guard restarts the full delay rather than merely pausing it.
- One vanilla `player.respawn()` request per continuously observed dead life/activation. A persistent or reopened death screen cannot repeat it. The latch clears on an observed living player, player/world identity change or explicit module reset. Deliberate disable/re-enable can therefore re-arm a still-dead player; this is not a global packet deduplication service.
- The currently observed DeathScreen is closed after the request, but a synchronously replaced screen is not closed. The latch is set before calling vanilla. If another module cancels the request or the server rejects it, this module does not keep retrying; manual intervention or deliberate reactivation may be required.
- Server rules, including Hardcore behavior, remain authoritative. This is not a Hardcore bypass or item/death-protection feature. Death waypoints from Meteor remain unported.

## Evidence design and limitations

`RespawnCycleChecks` tests all 0..20 delay boundaries, one-shot behavior through repeated/replaced death screens, alive-to-dead reuse, null contexts, screen dismissal, focus/guard eligibility, setting edits, player/world identity change, reset and extreme input clamping. No Minecraft or timing service is involved.

The external `AutoRespawnGameChecks` driver first shows a synthetic DeathScreen over a genuinely healthy local player and requires no request. It then uses vanilla `/kill` targeted at the disposable player's UUID on the integrated server, twice. These are real deaths, DeathScreens and server respawns with replaced LocalPlayer objects, not synthetic health flags. A passive outgoing packet listener counts only vanilla PERFORM_RESPAWN requests, without cancelling/injecting them. A passive highest-priority POST observer counts eligible observations. The first death checks disabled waiting, partial delay, screen dismissal/reopening, disable/re-enable cancellation and a full 20-tick restarted wait (request on observation 21). After at least 100 actual server ticks following the first respawn (leaving vanilla respawn protection intact), the second checks zero delay (request on observation 1), followed by no extra requests over ten live ticks. No manual button click or extra event dispatch during those two death sequences.

Both network-isolated development and unchanged production-JAR jobs require `auto-respawn-game-pass.txt`, in their existing evidence artifacts. The general pass marker is written only after this phase too. Normal packaging excludes the driver.

Not covered: real OS focus/device input, disconnect/dimension changes during a pending death, actual pause/overlay states, Hardcore/spectator death behavior, Survival inventory/drop outcomes, every mod cancelling or changing packets/screens, other operating systems or multiplayer latency/rejections. Pure identity tests do not certify those real lifecycle transitions. `/kill` in disposable Creative is not a natural combat/fall death test. No companion Nova server or real account is needed; vanilla integrated singleplayer is used.
