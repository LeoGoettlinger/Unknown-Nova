package net.spectre.client.offline;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.spectre.client.event.impl.KeyInputEvent;
import net.spectre.client.event.impl.MouseInputEvent;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.gui.ImGuiScreen;
import net.spectre.client.module.ModuleRegistry;
import net.spectre.client.module.impl.movement.AirJumpModule;
import net.spectre.client.module.impl.movement.FlyModule;
import net.spectre.client.module.setting.BooleanSetting;
import net.spectre.client.module.setting.ModeSetting;
import org.lwjgl.glfw.GLFW;

/** Test-only live-player/event integration checks, NOT OS keyboard/mouse automation. */
final class AirJumpGameChecks implements AutoCloseable {
    private final Minecraft mc;
    private final AirJumpModule air;
    private final FlyModule fly;
    private final ModeSetting mode;
    private final BooleanSetting maintain;
    private final String oldMode, oldKey;
    private final boolean oldMaintain, oldEnabled, oldFlying, oldMayfly, oldGround, oldJumpDown;
    private final Vec3 oldPosition, oldVelocity;
    private boolean closed;
    private int phase, ticks, grounded;
    private double takeoffY, previousVelocity;

    AirJumpGameChecks(Minecraft mc) {
        this.mc = mc;
        require(mc.player != null && mc.level != null && mc.gui.screen() == null, "world fixture missing");
        air = ModuleRegistry.get(AirJumpModule.class);
        fly = ModuleRegistry.get(FlyModule.class);
        require(air != null && fly != null && !fly.isEnabled(), "expected registry / inactive Fly");
        mode = (ModeSetting) air.settings().stream().filter(s -> s.id().equals("mode")).findFirst().orElseThrow();
        maintain = (BooleanSetting) air.settings().stream().filter(s -> s.id().equals("maintain-level")).findFirst().orElseThrow();
        oldMode = mode.get(); oldMaintain = maintain.get(); oldEnabled = air.isEnabled();
        oldKey = mc.options.keyJump.saveString(); oldJumpDown = mc.options.keyJump.isDown();
        oldFlying = mc.player.getAbilities().flying; oldMayfly = mc.player.getAbilities().mayfly;
        oldPosition = mc.player.position(); oldVelocity = mc.player.getDeltaMovement(); oldGround = mc.player.onGround();
    }

    /** Called on real client ticks; the natural arc never forges onGround. */
    boolean tick() {
        require(++ticks < 180, "natural jump/landing timed out in phase " + phase);
        if (phase == 0) {
            matrix();
            restorePlayer();
            mc.player.getAbilities().flying = false;
            mc.player.getAbilities().mayfly = false;
            keyboard(); mc.options.keyJump.setDown(false);
            air.setEnabled(false); mode.set("Double Jump"); maintain.set(true); air.setEnabled(true);
            require(air.isEnabled(), "Air Jump activation rolled back");
            phase = 1;
            return false;
        }
        var player = mc.player;
        require(player != null && player.isAlive(), "player lost during arc");
        double velocity = player.getDeltaMovement().y;
        switch (phase) {
            case 1 -> {
                // Give the actual PRE tick listener two grounded observations.
                if (!player.onGround()) { grounded = 0; break; }
                if (++grounded < 2) break;
                takeoffY = player.getY(); player.jumpFromGround(); phase = 2;
            }
            case 2 -> {
                require(!player.onGround() || player.getY() <= takeoffY + .01, "unexpected ground flag");
                if (player.onGround() || velocity >= 0 || player.getY() <= takeoffY + .1) break;
                press(); require(player.getDeltaMovement().y > .3, "extra jump did not boost live falling player");
                mc.options.keyJump.setDown(true); phase = 3;
            }
            case 3 -> {
                require(!player.onGround() && velocity > 0, "extra jump did not survive physics tick");
                // Current velocity has decayed below the jump impulse: an illicit
                // second jump would now be observable, unlike two same-frame boosts.
                key(GLFW.GLFW_REPEAT); unchanged(velocity, "key repeat grants another jump");
                press(); unchanged(velocity, "second press grants another jump");
                mouse(); mousePress(); unchanged(velocity, "mouse grants a separate budget"); keyboard();
                mc.options.keyJump.setDown(false);
                previousVelocity = velocity; phase = 4;
            }
            case 4 -> {
                if (player.onGround()) {
                    require(Math.abs(player.getY() - takeoffY) < .25, "did not land at takeoff surface");
                    grounded = 0; phase = 5; break;
                }
                require(velocity <= previousVelocity + .001, "unrequested airborne boost");
                previousVelocity = velocity;
            }
            case 5 -> {
                require(player.onGround(), "landing not stable");
                if (++grounded < 2) break;
                player.jumpFromGround(); phase = 6;
            }
            case 6 -> {
                if (player.onGround() || velocity >= 0) break;
                mouse(); mousePress();
                require(player.getDeltaMovement().y > .3, "natural landing did not rearm mouse jump");
                System.out.println("AIR_JUMP_GAME: PASS controlled matrix and natural takeoff / extra jump / landing / mouse rearm");
                close(); return true;
            }
            default -> throw new AssertionError("unknown movement phase");
        }
        return false;
    }

    /** Deliberate synthetic flags/velocity, on a real LocalPlayer and public event bus. */
    private void matrix() {
        try {
            keyboard(); mc.options.keyJump.setDown(false);
            mc.player.getAbilities().flying = false; mc.player.getAbilities().mayfly = false;
            air.setEnabled(false); mode.set("Double Jump"); maintain.set(false); air.setEnabled(true);
            require(air.isEnabled(), "Air Jump not enabled");
            airborne(); press(); unchanged(-.125, "enabling in air grants a jump");
            arm(); key(GLFW.GLFW_RELEASE); unchanged(-.125, "release grants a jump");
            key(GLFW.GLFW_REPEAT); unchanged(-.125, "repeat grants a jump");
            press(); boosted("keyboard first extra");
            airborne(); mouse(); mousePress(); unchanged(-.125, "separate keyboard/mouse budgets");
            arm(); mousePress(); boosted("mouse first extra");
            airborne(); keyboard(); press(); unchanged(-.125, "keyboard bypass after mouse");

            arm(); mc.gui.setScreen(new ImGuiScreen());
            press(); unchanged(-.125, "menu permits jump");
            mc.gui.setScreen(null); press(); boosted("menu consumed budget");

            arm(); mc.player.getAbilities().flying = true;
            press(); unchanged(-.125, "vanilla flight permits jump");
            mc.player.getAbilities().flying = false; press(); boosted("flight guard consumed budget");

            arm(); fly.setEnabled(true);
            require(fly.isEnabled() && FlyModule.active == fly, "Fly fixture inactive");
            press(); unchanged(-.125, "Fly conflict permits jump");
            fly.setEnabled(false); press(); boosted("Fly guard consumed budget");

            arm(); air.setEnabled(false); air.setEnabled(true); press();
            unchanged(-.125, "disable/re-enable in air grants jump");
            mode.set("Free"); press(); boosted("Free mode first jump");
            airborne(); press(); boosted("Free mode repeated jump");
            mode.set("Double Jump"); airborne(); press(); unchanged(-.125, "Free -> Double grants fresh budget");

            arm(); maintain.set(true); mc.options.keyJump.setDown(true);
            TickEvent.dispatch(); unchanged(-.125, "height hold leaks into Double Jump");
            mc.options.keyJump.setDown(false); press(); boosted("height-hold check consumed budget");
            air.setEnabled(false); airborne(); press(); unchanged(-.125, "disabled listener still jumps");
            System.out.println("AIR_JUMP_GAME: PASS keyboard/mouse shared budget, repeat/release, GUI, flying, Fly, reset, Free mode, height hold");
        } finally {
            fly.setEnabled(false);
            if (mc.gui.screen() != null) mc.gui.setScreen(null);
            mc.options.keyJump.setDown(false);
        }
    }

    private void keyboard() { mc.options.keyJump.setKey(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_SPACE)); }
    private void mouse() { mc.options.keyJump.setKey(InputConstants.Type.MOUSE.getOrCreate(GLFW.GLFW_MOUSE_BUTTON_4)); }
    private void key(int action) { KeyInputEvent.dispatch(GLFW.GLFW_KEY_SPACE, 0, action, 0); }
    private void press() { key(GLFW.GLFW_PRESS); }
    private void mousePress() { MouseInputEvent.dispatch(mc.getWindow().handle(), GLFW.GLFW_MOUSE_BUTTON_4, GLFW.GLFW_PRESS, 0); }
    private void airborne() { mc.player.setOnGround(false); mc.player.setDeltaMovement(0, -.125, 0); }
    private void arm() {
        mc.player.setOnGround(true);
        KeyInputEvent.dispatch(GLFW.GLFW_KEY_F24, 0, GLFW.GLFW_PRESS, 0);
        airborne();
    }
    private void boosted(String label) { require(mc.player.getDeltaMovement().y > .3, label); }
    private void unchanged(double expected, String label) {
        require(Math.abs(mc.player.getDeltaMovement().y - expected) < 1e-8, label + "; yVelocity=" + mc.player.getDeltaMovement().y);
    }
    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError("AIR_JUMP_GAME: " + message); }
    private void restorePlayer() {
        mc.player.setPos(oldPosition); mc.player.setDeltaMovement(oldVelocity); mc.player.setOnGround(oldGround);
        mc.player.getAbilities().flying = oldFlying; mc.player.getAbilities().mayfly = oldMayfly;
    }
    @Override public void close() {
        if (closed) return;
        closed = true;
        fly.setEnabled(false); air.setEnabled(false);
        mode.set(oldMode); maintain.set(oldMaintain);
        mc.options.keyJump.setKey(InputConstants.getKey(oldKey)); mc.options.keyJump.setDown(oldJumpDown);
        if (mc.player != null) restorePlayer();
        air.setEnabled(oldEnabled);
    }
}
