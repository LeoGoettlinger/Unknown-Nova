package net.spectre.client.offline;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.phys.Vec3;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.gui.ImGuiScreen;
import net.spectre.client.module.ClientModule;
import net.spectre.client.module.ModuleRegistry;
import net.spectre.client.module.impl.movement.FastClimbModule;
import net.spectre.client.module.impl.movement.FlyModule;
import net.spectre.client.module.impl.movement.MovementTimer;
import net.spectre.client.module.impl.movement.SpeedModule;
import net.spectre.client.module.impl.movement.SpiderModule;
import net.spectre.client.module.setting.BooleanSetting;
import net.spectre.client.module.setting.NumberSetting;
import org.lwjgl.glfw.GLFW;

/** Server-built disposable ladder, controlled client flags and an isolated real timer probe. */
final class FastClimbGameChecks implements AutoCloseable {
    private final Minecraft mc;
    private final FastClimbModule climb;
    private final SpeedModule speed;
    private final SpiderModule spider;
    private final FlyModule fly;
    private final BooleanSetting timerMode;
    private final NumberSetting timer, velocity, speedTimer;
    private final float oldTimer, oldVelocitySetting, oldSpeedTimer, oldForward, oldSideways;
    private final boolean oldMode, oldCollision, oldJump, oldSneak, oldFocus, oldFlying, oldMayfly;
    private final Vec3 oldPosition, oldMovement;
    private final BlockPos ladder;
    private CompletableFuture<?> operation;
    private int phase, ticks;
    private boolean closed;

    FastClimbGameChecks(Minecraft mc) {
        this.mc = mc;
        climb = ModuleRegistry.get(FastClimbModule.class); speed = ModuleRegistry.get(SpeedModule.class);
        spider = ModuleRegistry.get(SpiderModule.class); fly = ModuleRegistry.get(FlyModule.class);
        require(mc.player != null && mc.getSingleplayerServer() != null && mc.gui.screen() == null, "local world missing");
        for (var module : new ClientModule[]{climb, speed, spider, fly}) require(module != null && !module.isEnabled(), "fixture module must start inactive");
        timerMode = (BooleanSetting) setting(climb, "timer-mode");
        timer = (NumberSetting) setting(climb, "timer"); velocity = (NumberSetting) setting(climb, "climb-speed");
        speedTimer = (NumberSetting) setting(speed, "timer");
        oldMode = timerMode.get(); oldTimer = timer.get(); oldVelocitySetting = velocity.get(); oldSpeedTimer = speedTimer.get();
        oldForward = mc.player.zza; oldSideways = mc.player.xxa; oldCollision = mc.player.horizontalCollision;
        oldJump = mc.options.keyJump.isDown(); oldSneak = mc.options.keyShift.isDown(); oldFocus = mc.isWindowActive();
        oldFlying = mc.player.getAbilities().flying; oldMayfly = mc.player.getAbilities().mayfly;
        oldPosition = mc.player.position(); oldMovement = mc.player.getDeltaMovement();
        ladder = mc.player.blockPosition().offset(4, 0, 0);
    }

    boolean tick() throws Exception {
        require(++ticks < 160, "fixture timed out in phase " + phase);
        if (phase == 0) {
            focus(true); mc.player.getAbilities().flying = false;
            mc.options.keyShift.setDown(false); mc.options.keyJump.setDown(false);
            require(!timerMode.get() && velocity.isVisible() && !timer.isVisible(), "velocity mode must remain default");
            speedTimer.set(2); speed.setEnabled(true); mc.player.zza = 1;
            near(2, MovementTimer.multiplier(), "Speed baseline"); probe(2);
            // Real singleplayer-server writes/teleport; wait for the client to see them.
            var server = mc.getSingleplayerServer(); var id = mc.player.getUUID();
            operation = server.submit(() -> {
                var player = server.getPlayerList().getPlayer(id); var level = player.level();
                for (int y = 0; y < 5; y++) {
                    level.setBlock(ladder.above(y).south(), Blocks.STONE.defaultBlockState(), 3);
                    level.setBlock(ladder.above(y), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH), 3);
                }
                player.teleportTo(ladder.getX() + .5, ladder.getY(), ladder.getZ() + .5);
                return true;
            });
            phase = 1; return false;
        }
        if (!operation.isDone()) return false;
        operation.join();
        if (phase == 1) {
            if (mc.player.position().distanceToSqr(Vec3.atBottomCenterOf(ladder)) > .1 || !mc.player.onClimbable()) return false;
            matrix();
            speed.setEnabled(false); climb.setEnabled(false);
            var server = mc.getSingleplayerServer(); var id = mc.player.getUUID();
            operation = server.submit(() -> { server.getPlayerList().getPlayer(id).teleportTo(oldPosition.x, oldPosition.y, oldPosition.z); return true; });
            phase = 2; return false;
        }
        if (mc.player.position().distanceToSqr(oldPosition) > .1 || mc.player.onClimbable()) return false;
        speed.setEnabled(true); mc.player.zza = 1;
        near(2, MovementTimer.multiplier(), "Speed restored after leaving ladder"); probe(2);
        speed.setEnabled(false); near(1, MovementTimer.multiplier(), "all owners released"); probe(1);
        close();
        System.out.println("FAST_CLIMB_GAME: PASS ladder velocity/timer, owner priority/release, guards and real injected timer probe");
        return true;
    }

    private void matrix() throws Exception {
        mc.player.zza = 1; mc.player.horizontalCollision = true;
        velocity.set(.6F); climb.setEnabled(true);
        mc.player.setDeltaMovement(.13, -.2, -.17); TickEvent.dispatchPost();
        near(.6F, (float) mc.player.getDeltaMovement().y, "velocity climb");
        near(.13F, (float) mc.player.getDeltaMovement().x, "horizontal x preserved");
        near(-.17F, (float) mc.player.getDeltaMovement().z, "horizontal z preserved");
        near(1, MovementTimer.multiplier(), "Speed releases stale timer on ladder");
        near(1, SpeedModule.timerMultiplier, "legacy Speed mirror released");
        timerMode.set(true); require(!velocity.isVisible() && timer.isVisible(), "mode visibility");
        mc.player.setDeltaMovement(0, -.2, 0); TickEvent.dispatchPost();
        near(-.2F, (float) mc.player.getDeltaMovement().y, "timer mode wrote velocity");
        near(1.436F, MovementTimer.multiplier(), "climb request, not Speed product"); probe(1.436F);
        timer.set(1); near(1, MovementTimer.multiplier(), "neutral climb owner"); probe(1); timer.set(1.436F);
        mc.gui.setScreen(new ImGuiScreen()); near(1, MovementTimer.multiplier(), "menu guard"); probe(1); mc.gui.setScreen(null);
        focus(false); near(1, MovementTimer.multiplier(), "focus guard"); probe(1); focus(true);
        mc.options.keyShift.setDown(true); near(1, MovementTimer.multiplier(), "sneak guard"); mc.options.keyShift.setDown(false);
        mc.player.horizontalCollision = false; near(1, MovementTimer.multiplier(), "no climbing intent");
        mc.options.keyJump.setDown(true); near(1.436F, MovementTimer.multiplier(), "jump intent"); mc.options.keyJump.setDown(false);
        mc.player.horizontalCollision = true;
        spider.setEnabled(true); near(1, MovementTimer.multiplier(), "Spider keeps wall ownership"); spider.setEnabled(false);
        fly.setEnabled(true); near(1, MovementTimer.multiplier(), "Fly guard"); probe(1); fly.setEnabled(false);
        mc.player.getAbilities().flying = false;
        climb.setEnabled(false); near(1, MovementTimer.multiplier(), "disable releases immediately"); probe(1);
        climb.setEnabled(true); near(1.436F, MovementTimer.multiplier(), "reenable recomputes from live state");
        timerMode.set(false); near(1, MovementTimer.multiplier(), "mode switch releases immediately"); probe(1);
    }

    /** Reflect only inside this test, on a NEW timer; never alter the engine's timer/clock. */
    private void probe(float expected) throws Exception {
        var constructor = Arrays.stream(DeltaTracker.Timer.class.getConstructors()).filter(c -> {
            var p = c.getParameterTypes();
            return p.length == 3 && p[0] == float.class && p[1] == long.class && p[2].isInterface() && p[2].getSimpleName().equals("FloatUnaryOperator");
        }).findFirst().orElseThrow(() -> new AssertionError("Unknown timer constructors: " + Arrays.toString(DeltaTracker.Timer.class.getConstructors())));
        Class<?> operator = constructor.getParameterTypes()[2];
        Object identity = Proxy.newProxyInstance(operator.getClassLoader(), new Class<?>[]{operator}, (proxy, method, args) -> {
            if (method.getReturnType() == float.class && args != null && args.length == 1) return args[0];
            throw new UnsupportedOperationException(method.toString());
        });
        Object isolated = constructor.newInstance(20.0F, 0L, identity);
        var advance = DeltaTracker.Timer.class.getDeclaredMethod("advanceGameTime", long.class); advance.setAccessible(true);
        var delta = DeltaTracker.Timer.class.getDeclaredField("deltaTicks"); delta.setAccessible(true);
        advance.invoke(isolated, 50L);
        near(expected, delta.getFloat(isolated), "actual advanceGameTime mixin at 50 ms");
    }

    private void focus(boolean value) {
        long handle = mc.getWindow().handle(); var callback = GLFW.glfwSetWindowFocusCallback(handle, null);
        require(callback != null, "focus callback missing");
        try { callback.invoke(handle, value); } finally { GLFW.glfwSetWindowFocusCallback(handle, callback); }
        require(mc.isWindowActive() == value, "focus callback state");
    }
    private static Object setting(ClientModule module, String id) { return module.settings().stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow(); }
    private static void near(float expected, float actual, String label) { require(Float.isFinite(actual) && Math.abs(expected - actual) < .0001F, label + ": " + actual); }
    private static void require(boolean ok, String label) { if (!ok) throw new AssertionError("FAST_CLIMB_GAME: " + label); }
    @Override public void close() {
        if (closed) return; closed = true;
        climb.setEnabled(false); speed.setEnabled(false); spider.setEnabled(false); fly.setEnabled(false);
        if (mc.gui.screen() != null) mc.gui.setScreen(null);
        timerMode.set(oldMode); timer.set(oldTimer); velocity.set(oldVelocitySetting); speedTimer.set(oldSpeedTimer);
        mc.options.keyJump.setDown(oldJump); mc.options.keyShift.setDown(oldSneak); focus(oldFocus);
        if (mc.player != null) {
            mc.player.zza = oldForward; mc.player.xxa = oldSideways; mc.player.horizontalCollision = oldCollision;
            mc.player.setDeltaMovement(oldMovement); mc.player.getAbilities().flying = oldFlying; mc.player.getAbilities().mayfly = oldMayfly;
        }
    }
}
