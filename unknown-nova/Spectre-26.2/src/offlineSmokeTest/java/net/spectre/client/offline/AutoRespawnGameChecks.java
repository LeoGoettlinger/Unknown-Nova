package net.spectre.client.offline;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.spectre.client.event.EventPriority;
import net.spectre.client.event.ListenerHandle;
import net.spectre.client.event.Stage;
import net.spectre.client.event.impl.PacketSendEvent;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.module.ModuleRegistry;
import net.spectre.client.module.impl.misc.AutoRespawnModule;
import net.spectre.client.module.setting.NumberSetting;
import org.lwjgl.glfw.GLFW;

/** Two real /kill -> death screen -> server respawn lifecycles in a disposable local world. */
final class AutoRespawnGameChecks implements AutoCloseable {
    private final Minecraft mc;
    private final AutoRespawnModule module;
    private final NumberSetting delay;
    private final float oldDelay;
    private final boolean oldFocus;
    private final AtomicInteger requests = new AtomicInteger();
    private ListenerHandle<PacketSendEvent> packets;
    private ListenerHandle<TickEvent> samples;
    private LocalPlayer firstLife, secondLife;
    private DeathScreen deathScreen;
    private CompletableFuture<?> operation;
    private CompletableFuture<Integer> respawnServerTick;
    private CompletableFuture<Boolean> secondDeathReady;
    private int phase, ticks, held, validPosts;
    private int firstRequestPosts = -1, secondRequestPosts = -1;
    private boolean closed;

    AutoRespawnGameChecks(Minecraft mc) {
        this.mc = mc;
        require(mc.player != null && mc.level != null && mc.getSingleplayerServer() != null && mc.gui.screen() == null, "world missing");
        module = ModuleRegistry.get(AutoRespawnModule.class);
        require(module != null && !module.isEnabled() && mc.player.isAlive(), "expected inactive module and live player");
        delay = (NumberSetting) module.settings().stream().filter(s -> s.id().equals("delay")).findFirst().orElseThrow();
        oldDelay = delay.get(); oldFocus = mc.isWindowActive(); firstLife = mc.player;
    }

    boolean tick() {
        require(++ticks < 600, "timeout phase=" + phase + "; requests=" + requests.get() + "; posts=" + validPosts);
        if (operation != null && operation.isDone()) operation.join();
        switch (phase) {
            case 0 -> {
                focus(true); require(delay.get() == 0, "immediate default changed");
                packets = PacketSendEvent.TYPE.listen(this, EventPriority.HIGHEST, event -> {
                    if (event.packet instanceof ServerboundClientCommandPacket command
                            && command.getAction() == ServerboundClientCommandPacket.Action.PERFORM_RESPAWN) {
                        require(mc.isSameThread(), "respawn send must be observed synchronously on client thread");
                        // Freeze the decision boundary NOW, not several ticks later
                        // while awaiting the server and a possibly reopened death UI.
                        if (requests.get() == 0) firstRequestPosts = validPosts;
                        if (requests.get() == 1) secondRequestPosts = validPosts;
                        int number = requests.incrementAndGet();
                        System.out.println("AUTO_RESPAWN_GAME: request=" + number + "; eligible POST observations at send=" + validPosts);
                    }
                });
                samples = TickEvent.TYPE.listen(this, Stage.POST, EventPriority.HIGHEST, event -> {
                    if (module.isEnabled() && mc.player != null && mc.player.isDeadOrDying()
                            && mc.level != null && mc.player.level() == mc.level && mc.getConnection() != null && !mc.player.isSpectator()
                            && mc.gui.screen() instanceof DeathScreen && mc.gui.overlay() == null
                            && !mc.isPaused() && mc.isWindowActive()) validPosts++;
                });
                // A real DeathScreen object alone must not respawn a healthy player.
                module.setEnabled(true);
                var fake = new DeathScreen(Component.literal("Disposable Nova healthy-player fixture"), false, mc.player);
                mc.gui.setScreen(fake); TickEvent.dispatchPost();
                require(requests.get() == 0 && mc.gui.screen() == fake && mc.player.isAlive(), "healthy fake death screen triggered respawn");
                mc.gui.setScreen(null); module.setEnabled(false); delay.set(20);
                kill(); phase = 1;
            }
            case 1 -> {
                require(requests.get() == 0, "disabled module sent respawn");
                if (!(mc.gui.screen() instanceof DeathScreen screen) || !mc.player.isDeadOrDying()) return false;
                if (++held < 8) return false;
                deathScreen = screen; validPosts = 0; module.setEnabled(true); phase = 2;
            }
            case 2 -> {
                require(requests.get() == 0, "early request before screen cancellation");
                if (validPosts < 5) return false;
                mc.gui.setScreen(null); held = 0; phase = 3;
            }
            case 3 -> {
                require(requests.get() == 0, "dismissed screen left a queued respawn");
                if (++held < 5) return false;
                mc.gui.setScreen(deathScreen); validPosts = 0; phase = 4;
            }
            case 4 -> {
                require(requests.get() == 0, "reopened screen reused partial wait");
                if (validPosts < 5) return false;
                module.setEnabled(false); held = 0; phase = 5;
            }
            case 5 -> {
                require(requests.get() == 0, "disable left a queued respawn");
                if (++held < 5) return false;
                validPosts = 0; module.setEnabled(true); phase = 6;
            }
            case 6 -> {
                if (requests.get() == 0) { require(validPosts <= 20, "delay expired without vanilla request"); return false; }
                require(requests.get() == 1 && firstRequestPosts == 21, "expected exactly 20 skipped POST samples then one request; at send=" + firstRequestPosts + "; now=" + validPosts);
                phase = 7;
            }
            case 7 -> {
                require(requests.get() == 1, "duplicate request while awaiting first server respawn");
                if (mc.player == firstLife || !mc.player.isAlive() || mc.gui.screen() instanceof DeathScreen) return false;
                var server = mc.getSingleplayerServer();
                if (respawnServerTick == null) {
                    secondLife = mc.player;
                    respawnServerTick = server.submit(server::getTickCount);
                    return false;
                }
                if (!respawnServerTick.isDone()) return false;
                int baseline = respawnServerTick.join();
                if (secondDeathReady == null) {
                    var id = mc.player.getUUID();
                    secondDeathReady = server.submit(() -> server.getTickCount() - baseline >= 100
                            && server.getPlayerList().getPlayer(id).isAlive());
                    return false;
                }
                if (!secondDeathReady.isDone()) return false;
                if (!secondDeathReady.join()) { secondDeathReady = null; return false; }
                // Vanilla respawn protection can ignore an immediate second /kill.
                // Wait for actual SERVER ticks rather than assuming client frame time.
                delay.set(0); validPosts = 0; kill(); phase = 8;
            }
            case 8 -> {
                require(requests.get() <= 2, "duplicate request during second death");
                if (requests.get() < 2) return false;
                require(secondRequestPosts == 1, "zero delay did not request on first eligible POST; at send=" + secondRequestPosts + "; now=" + validPosts);
                if (mc.player == secondLife || !mc.player.isAlive() || mc.gui.screen() instanceof DeathScreen) return false;
                held = 0; phase = 9;
            }
            case 9 -> {
                require(requests.get() == 2 && mc.player.isAlive(), "extra request after second server respawn");
                if (++held < 10) return false;
                close();
                System.out.println("AUTO_RESPAWN_GAME: PASS two actual server death/respawn lifecycles, 0/20 tick delays, screen/disable cancellation and one request per death");
                return true;
            }
            default -> throw new AssertionError("Unexpected Auto Respawn phase");
        }
        return false;
    }

    private void kill() {
        var server = mc.getSingleplayerServer(); var id = mc.player.getUUID();
        operation = server.submit(() -> {
            // Vanilla kill bypasses Creative invulnerability. Only the disposable player's UUID is targeted.
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "kill " + id);
            require(!server.getPlayerList().getPlayer(id).isAlive(), "vanilla kill did not produce server death");
            return true;
        });
    }
    private void focus(boolean value) {
        long handle = mc.getWindow().handle(); var callback = GLFW.glfwSetWindowFocusCallback(handle, null);
        require(callback != null, "registered focus callback missing");
        try { callback.invoke(handle, value); } finally { GLFW.glfwSetWindowFocusCallback(handle, callback); }
        require(mc.isWindowActive() == value, "focus callback state");
    }
    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError("AUTO_RESPAWN_GAME: " + message); }
    @Override public void close() {
        if (closed) return; closed = true;
        module.setEnabled(false); delay.set(oldDelay);
        if (samples != null) { samples.unregister(); samples = null; }
        if (packets != null) { packets.unregister(); packets = null; }
        focus(oldFocus);
    }
}
