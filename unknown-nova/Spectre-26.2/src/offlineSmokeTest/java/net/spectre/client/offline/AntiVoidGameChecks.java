package net.spectre.client.offline;

import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.spectre.client.event.EventPriority;
import net.spectre.client.event.ListenerHandle;
import net.spectre.client.event.Stage;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.gui.ImGuiScreen;
import net.spectre.client.module.ModuleRegistry;
import net.spectre.client.module.impl.misc.FreecamModule;
import net.spectre.client.module.impl.movement.AntiVoidModule;
import net.spectre.client.module.impl.movement.FlyModule;
import org.lwjgl.glfw.GLFW;

/** Disposable creative-world fixture, not a survival/server-authority or device-input test. */
final class AntiVoidGameChecks implements AutoCloseable {
    private final Minecraft mc;
    private final AntiVoidModule module;
    private final FlyModule fly;
    private final Vec3 oldPosition, oldVelocity;
    private final boolean oldFlying, oldMayfly, oldGround, oldSprint, oldFocus, oldJump, oldSneak;
    private final float oldHealth;
    private final int minY;
    private ListenerHandle<TickEvent> before, after;
    private CompletableFuture<?> operation;
    private Vec3 observedBefore, destination;
    private double observedY;
    private boolean observedGround, sawFallingAbove, sawBoundaryImpulse;
    private int phase, ticks;
    private boolean closed;

    AntiVoidGameChecks(Minecraft mc) {
        this.mc = mc;
        require(mc.player != null && mc.level != null && mc.getSingleplayerServer() != null && mc.gui.screen() == null, "world missing");
        module = ModuleRegistry.get(AntiVoidModule.class); fly = ModuleRegistry.get(FlyModule.class);
        require(module != null && fly != null && !module.isEnabled() && !fly.isEnabled() && FreecamModule.active == null, "expected inactive fixture modules");
        oldPosition = mc.player.position(); oldVelocity = mc.player.getDeltaMovement();
        oldFlying = mc.player.getAbilities().flying; oldMayfly = mc.player.getAbilities().mayfly;
        oldGround = mc.player.onGround(); oldSprint = mc.player.isSprinting(); oldFocus = mc.isWindowActive();
        oldJump = mc.options.keyJump.isDown(); oldSneak = mc.options.keyShift.isDown(); oldHealth = mc.player.getHealth();
        minY = mc.level.getMinY();
    }

    boolean tick() {
        require(++ticks < 220, "timeout in phase " + phase);
        if (phase == 0) {
            matrix();
            module.setEnabled(false);
            mc.player.setPos(oldPosition); mc.player.setDeltaMovement(Vec3.ZERO);
            mc.player.getAbilities().flying = false; mc.player.getAbilities().mayfly = false;
            mc.player.setSprinting(false); mc.options.keyJump.setDown(false); mc.options.keyShift.setDown(false);
            var column = mc.player.blockPosition().offset(12, 0, 8);
            destination = new Vec3(column.getX() + .5, minY + 7, column.getZ() + .5);
            var server = mc.getSingleplayerServer(); var id = mc.player.getUUID();
            operation = server.submit(() -> {
                var player = server.getPlayerList().getPlayer(id); var level = player.level();
                // Remove all floor in a 5x5 column; never modify a user's save.
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = minY; y <= minY + 10; y++) {
                    level.setBlock(new net.minecraft.core.BlockPos(column.getX() + x, y, column.getZ() + z), Blocks.AIR.defaultBlockState(), 3);
                }
                player.setDeltaMovement(Vec3.ZERO);
                player.teleportTo(destination.x, destination.y, destination.z);
                return true;
            });
            phase = 1; return false;
        }
        if (phase == 1) {
            if (!operation.isDone()) return false;
            operation.join();
            // Await receipt of the server teleport, still above the height window.
            if (mc.player.position().distanceToSqr(destination) > 1 || mc.player.onGround()) return false;
            for (int y = minY; y <= minY + 6; y++) {
                if (!mc.level.getBlockState(new net.minecraft.core.BlockPos((int) Math.floor(destination.x), y, (int) Math.floor(destination.z))).isAir()) return false;
            }
            before = TickEvent.TYPE.listen(this, Stage.PRE, EventPriority.HIGHEST, event -> observeBefore());
            after = TickEvent.TYPE.listen(this, Stage.PRE, EventPriority.LOWEST, event -> observeAfter());
            module.setEnabled(true); phase = 2; return false;
        }
        if (phase == 2) {
            require(mc.player.isAlive(), "player lost during natural fall");
            require(mc.player.getY() >= minY - 15, "natural fall passed entire rescue window without an impulse");
            if (!sawBoundaryImpulse) return false;
            require(sawFallingAbove, "did not observe natural descent above boundary");
            require(mc.player.getDeltaMovement().y > 0, "impulse did not survive following vanilla physics");
            before.unregister(); before = null; after.unregister(); after = null;
            module.setEnabled(false);
            // Restore via the server, not a client-only position spoof.
            var server = mc.getSingleplayerServer(); var id = mc.player.getUUID();
            operation = server.submit(() -> { server.getPlayerList().getPlayer(id).teleportTo(oldPosition.x, oldPosition.y, oldPosition.z); return true; });
            phase = 3; return false;
        }
        if (!operation.isDone()) return false;
        operation.join();
        if (mc.player.position().distanceToSqr(oldPosition) > .25) return false;
        close();
        System.out.println("ANTI_VOID_GAME: PASS controlled range/guard/lifecycle matrix and passive PRE observation of natural void-boundary fall/jump");
        return true;
    }

    private void matrix() {
        focus(true); mc.player.getAbilities().flying = false; mc.player.setSprinting(false);
        module.setEnabled(true); require(module.isEnabled() && !module.persistEnabled(), "activation/default persistence");
        for (double y : new double[]{minY, minY - 15.0}) {
            falling(y); TickEvent.dispatch();
            require(mc.player.getDeltaMovement().y > .3, "falling boundary did not jump: " + y);
            near(.125, mc.player.getDeltaMovement().x, "jump changed horizontal X");
            near(-.25, mc.player.getDeltaMovement().z, "jump changed horizontal Z");
        }
        for (double y : new double[]{minY + .001, minY - 15.001}) {
            falling(y); TickEvent.dispatch(); unchanged(-.125, "outside range");
        }
        for (double velocity : new double[]{0, .2, .6}) {
            falling(minY - 1); mc.player.setDeltaMovement(.125, velocity, -.25); TickEvent.dispatch(); unchanged(velocity, "stationary/rising must not reapply jump");
        }
        falling(minY - 1); mc.player.setOnGround(true); TickEvent.dispatch(); unchanged(-.125, "ground guard"); mc.player.setOnGround(false);
        mc.gui.setScreen(new ImGuiScreen()); TickEvent.dispatch(); unchanged(-.125, "menu guard"); mc.gui.setScreen(null);
        focus(false); TickEvent.dispatch(); unchanged(-.125, "focus guard"); focus(true);
        mc.player.getAbilities().flying = true; TickEvent.dispatch(); unchanged(-.125, "flight guard"); mc.player.getAbilities().flying = false;
        mc.player.setHealth(0); TickEvent.dispatch(); unchanged(-.125, "dead-player guard"); mc.player.setHealth(oldHealth);
        fly.setEnabled(true); require(fly.isEnabled(), "Fly fixture activation"); TickEvent.dispatch(); unchanged(-.125, "Fly guard"); fly.setEnabled(false);
        mc.player.getAbilities().flying = false;
        // Synthetic active Freecam sentinel: no detached camera/world mutation in this matrix.
        var freecam = ModuleRegistry.get(FreecamModule.class); require(freecam != null && !freecam.isEnabled(), "Freecam fixture");
        FreecamModule.active = freecam;
        try { TickEvent.dispatch(); unchanged(-.125, "Freecam sentinel guard"); } finally { FreecamModule.active = null; }
        module.setEnabled(false); TickEvent.dispatch(); unchanged(-.125, "disabled listener still jumping");
        module.setEnabled(true); TickEvent.dispatch(); require(mc.player.getDeltaMovement().y > .3, "reenable failed");
        falling(minY - 1); mc.player.setDeltaMovement(.125, .2, -.25); TickEvent.dispatch(); unchanged(.2, "reenable introduced ascent impulse");
    }

    private void observeBefore() {
        if (phase != 2) return;
        observedY = mc.player.getY(); observedBefore = mc.player.getDeltaMovement(); observedGround = mc.player.onGround();
        if (observedY > minY && observedBefore.y < 0 && !observedGround) sawFallingAbove = true;
    }

    private void observeAfter() {
        if (phase != 2 || observedBefore == null) return;
        Vec3 now = mc.player.getDeltaMovement();
        if (observedY <= minY && observedY >= minY - 15 && observedBefore.y < 0 && !observedGround) {
            require(now.y > .3, "registered natural PRE listener did not reverse descent");
            near(observedBefore.x, now.x, "natural jump changed horizontal X");
            near(observedBefore.z, now.z, "natural jump changed horizontal Z");
            sawBoundaryImpulse = true;
            System.out.println("ANTI_VOID_GAME: natural impulse y=" + observedY + "; before=" + observedBefore.y + "; after=" + now.y);
        } else {
            near(observedBefore.y, now.y, "unexpected natural impulse outside falling window");
        }
    }

    private void falling(double y) { mc.player.setPos(oldPosition.x, y, oldPosition.z); mc.player.setOnGround(false); mc.player.setDeltaMovement(.125, -.125, -.25); }
    private void unchanged(double y, String label) { near(y, mc.player.getDeltaMovement().y, label); }
    private void focus(boolean value) {
        long handle = mc.getWindow().handle(); var callback = GLFW.glfwSetWindowFocusCallback(handle, null);
        require(callback != null, "registered focus callback missing");
        try { callback.invoke(handle, value); } finally { GLFW.glfwSetWindowFocusCallback(handle, callback); }
        require(mc.isWindowActive() == value, "focus callback state");
    }
    private static void near(double expected, double actual, String label) { require(Double.isFinite(actual) && Math.abs(expected - actual) < .00001, label + ": " + actual); }
    private static void require(boolean ok, String label) { if (!ok) throw new AssertionError("ANTI_VOID_GAME: " + label); }

    @Override public void close() {
        if (closed) return; closed = true;
        if (before != null) { before.unregister(); before = null; }
        if (after != null) { after.unregister(); after = null; }
        module.setEnabled(false); fly.setEnabled(false);
        if (mc.gui.screen() != null) mc.gui.setScreen(null);
        focus(oldFocus); mc.options.keyJump.setDown(oldJump); mc.options.keyShift.setDown(oldSneak);
        if (mc.player != null) {
            mc.player.setDeltaMovement(oldVelocity); mc.player.setOnGround(oldGround); mc.player.setSprinting(oldSprint);
            mc.player.getAbilities().flying = oldFlying; mc.player.getAbilities().mayfly = oldMayfly; mc.player.setHealth(oldHealth);
        }
    }
}
