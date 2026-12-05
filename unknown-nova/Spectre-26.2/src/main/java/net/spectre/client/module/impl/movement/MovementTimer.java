package net.spectre.client.module.impl.movement;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.spectre.client.module.impl.misc.FreecamModule;

/** Live arbitration at the existing frame-timer hook; no persistent overrides to leak. */
public final class MovementTimer {
    private MovementTimer() { }

    public static boolean canUpdate(Minecraft mc, LocalPlayer player) {
        return mc != null && player != null && mc.player == player && mc.level != null && player.level() == mc.level
                && mc.gui.screen() == null && mc.gui.overlay() == null && !mc.isPaused() && mc.isWindowActive()
                && FreecamModule.active == null && FlyModule.active == null && player.isAlive()
                && !player.isPassenger() && !player.isSpectator() && !player.getAbilities().flying && !player.isFallFlying();
    }

    public static float multiplier() {
        // advanceGameTime can run before Minecraft has finished initialising.
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc == null ? null : mc.player;
        if (!canUpdate(mc, player)) {
            SpeedModule.timerMultiplier = 1.0F;
            return 1.0F;
        }
        SpeedModule speed = SpeedModule.active;
        float speedValue = speed == null ? 1.0F : speed.requestedTimer(player);
        // Retain the public legacy field as a Speed-only mirror, not an owner.
        SpeedModule.timerMultiplier = MovementTimerPolicy.resolve(true, speedValue, false, 1.0F);
        FastClimbModule climb = FastClimbModule.active;
        boolean climbOwnsTimer = climb != null && climb.usesTimer(mc, player);
        return MovementTimerPolicy.resolve(true, speedValue, climbOwnsTimer, climbOwnsTimer ? climb.timerValue() : 1.0F);
    }
}
