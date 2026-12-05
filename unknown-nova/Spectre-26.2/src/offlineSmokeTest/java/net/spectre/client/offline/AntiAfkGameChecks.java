package net.spectre.client.offline;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import net.minecraft.world.phys.Vec3;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.gui.ImGuiScreen;
import net.spectre.client.module.ModuleRegistry;
import net.spectre.client.module.impl.misc.AntiAfkModule;
import net.spectre.client.module.impl.movement.FlyModule;
import net.spectre.client.module.setting.BooleanSetting;
import net.spectre.client.module.setting.NumberSetting;

/** Controlled live-object/event fixtures plus one real PRE tick; not OS focus automation. */
final class AntiAfkGameChecks implements AutoCloseable {
    private final Minecraft mc;
    private final AntiAfkModule module;
    private final FlyModule fly;
    private final BooleanSetting jump, swing, spin;
    private final NumberSetting interval, speed;
    private final boolean oldJump, oldSwing, oldSpin, oldFocus, oldAttack, oldUse, oldGround, oldFlying;
    private final float oldInterval, oldSpeed, oldYaw, oldPitch;
    private final Vec3 oldVelocity;
    private int phase;
    private float expectedYaw;
    private boolean closed;

    AntiAfkGameChecks(Minecraft mc) {
        this.mc = mc;
        module = ModuleRegistry.get(AntiAfkModule.class);
        fly = ModuleRegistry.get(FlyModule.class);
        require(mc.player != null && mc.gui.screen() == null && module != null && !module.isEnabled(), "fresh world/module fixture");
        require(fly != null && !fly.isEnabled(), "Fly must start inactive");
        jump = bool("jump"); swing = bool("swing"); spin = bool("spin");
        interval = number("interval"); speed = number("spin-speed");
        oldJump = jump.get(); oldSwing = swing.get(); oldSpin = spin.get();
        oldInterval = interval.get(); oldSpeed = speed.get();
        oldFocus = mc.isWindowActive(); oldAttack = mc.options.keyAttack.isDown(); oldUse = mc.options.keyUse.isDown();
        oldYaw = mc.player.getYRot(); oldPitch = mc.player.getXRot();
        oldVelocity = mc.player.getDeltaMovement(); oldGround = mc.player.onGround(); oldFlying = mc.player.getAbilities().flying;
    }

    boolean tick() {
        if (phase++ == 0) {
            matrix();
            jump.set(false); spin.set(true); speed.set(7);
            expectedYaw = mc.player.getYRot() + 7;
            return false;
        }
        yaw(expectedYaw, "registered PRE listener did not rotate on next actual game tick");
        require(Math.abs(mc.player.getXRot() - oldPitch) < .001, "spin changed pitch");
        close();
        System.out.println("ANTI_AFK_GAME: PASS client spin/default/guard/timer matrix and real PRE tick");
        return true;
    }

    private void matrix() {
        require(!spin.get() && !speed.isVisible(), "new client spin must default off and hide speed");
        focus(true);
        mc.options.keyAttack.setDown(false); mc.options.keyUse.setDown(false);
        mc.player.getAbilities().flying = false;
        jump.set(false); swing.set(false); interval.set(5);
        module.setEnabled(true); require(module.isEnabled(), "activation rolled back");
        float yaw = mc.player.getYRot(); ticks(100); yaw(yaw, "default spin rotates");
        spin.set(true); require(speed.isVisible(), "spin speed not exposed");
        speed.set(7); ticks(1); yaw(yaw + 7, "positive spin");
        mc.player.setYRot(90); ticks(1); yaw(97, "spin returned to a cached pre-user angle");
        speed.set(-7); ticks(1); yaw(90, "negative spin");
        speed.set(0); ticks(1); yaw(90, "zero speed"); speed.set(7);

        mc.gui.setScreen(new ImGuiScreen()); ticks(100); yaw(90, "menu guard"); mc.gui.setScreen(null);
        focus(false); ticks(100); yaw(90, "focus guard"); focus(true);
        mc.options.keyAttack.setDown(true); ticks(100); yaw(90, "attack guard"); mc.options.keyAttack.setDown(false);
        mc.options.keyUse.setDown(true); ticks(100); yaw(90, "use guard"); mc.options.keyUse.setDown(false);
        mc.player.getAbilities().flying = true; ticks(1); yaw(90, "flying guard"); mc.player.getAbilities().flying = false;
        fly.setEnabled(true); require(FlyModule.active == fly, "Fly activation missing");
        ticks(1); yaw(90, "Fly guard"); fly.setEnabled(false); mc.player.getAbilities().flying = false;

        // The blocked ticks above must not count down or cause a catch-up burst.
        spin.set(false); jump.set(true); grounded();
        ticks(99); velocity(-.125, "jump occurred before full interval after guard");
        ticks(1); require(mc.player.getDeltaMovement().y > .3, "jump missing at exact interval");
        grounded(); ticks(99);
        interval.set(6); ticks(119); velocity(-.125, "interval edit did not reset timer");
        ticks(1); require(mc.player.getDeltaMovement().y > .3, "edited interval boundary");
        grounded(); ticks(119); module.setEnabled(false); module.setEnabled(true);
        ticks(119); velocity(-.125, "reenable reused old countdown");
        ticks(1); require(mc.player.getDeltaMovement().y > .3, "reenable boundary");
        jump.set(false); spin.set(true); module.setEnabled(false);
        ticks(1); yaw(90, "disabled listener still rotates");
        module.setEnabled(true);
        mc.player.setDeltaMovement(oldVelocity); mc.player.setOnGround(oldGround);
    }

    private void focus(boolean focused) {
        long handle = mc.getWindow().handle();
        // Invoke the existing platform callback, not a version-specific private
        // Minecraft focus field/setter. Restore registration even if it fails.
        var callback = GLFW.glfwSetWindowFocusCallback(handle, null);
        require(callback != null, "missing registered GLFW focus callback");
        try {
            callback.invoke(handle, focused);
        } finally {
            GLFW.glfwSetWindowFocusCallback(handle, callback);
        }
        // The callback belongs to the window; never free it here.
        require(mc.isWindowActive() == focused, "focus callback did not update client state");
    }

    private BooleanSetting bool(String id) { return (BooleanSetting) module.settings().stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow(); }
    private NumberSetting number(String id) { return (NumberSetting) module.settings().stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow(); }
    private void ticks(int count) { for (int i = 0; i < count; i++) TickEvent.dispatch(); }
    private void grounded() { mc.player.setOnGround(true); mc.player.setDeltaMovement(0, -.125, 0); }
    private void yaw(float expected, String message) { require(Math.abs(mc.player.getYRot() - expected) < .001, message + "; yaw=" + mc.player.getYRot()); }
    private void velocity(double expected, String message) { require(Math.abs(mc.player.getDeltaMovement().y - expected) < 1e-8, message); }
    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError("ANTI_AFK_GAME: " + message); }

    @Override public void close() {
        if (closed) return;
        closed = true;
        fly.setEnabled(false); module.setEnabled(false);
        if (mc.gui.screen() != null) mc.gui.setScreen(null);
        jump.set(oldJump); swing.set(oldSwing); spin.set(oldSpin); interval.set(oldInterval); speed.set(oldSpeed);
        mc.options.keyAttack.setDown(oldAttack); mc.options.keyUse.setDown(oldUse); focus(oldFocus);
        if (mc.player != null) {
            mc.player.setYRot(oldYaw); mc.player.setXRot(oldPitch);
            mc.player.setDeltaMovement(oldVelocity); mc.player.setOnGround(oldGround);
            mc.player.getAbilities().flying = oldFlying;
        }
    }
}
