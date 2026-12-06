package net.spectre.client.offline;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.spectre.client.event.EventPriority;
import net.spectre.client.event.ListenerHandle;
import net.spectre.client.event.Stage;
import net.spectre.client.event.impl.PacketReceiveEvent;
import net.spectre.client.module.ModuleRegistry;
import net.spectre.client.module.impl.render.TimeChangerModule;
import net.spectre.client.module.setting.ModeSetting;
import net.spectre.client.module.setting.NumberSetting;

/** Actual registered clock mixin, incoming vanilla time packets and read-only server clock samples. */
final class TimeChangerGameChecks implements AutoCloseable {
    private record ServerSample(long game, long clock) { }
    private final Minecraft mc;
    private final TimeChangerModule module;
    private final NumberSetting time;
    private final ModeSetting mode;
    private final float oldTime;
    private final String oldMode;
    private final Holder<WorldClock> clock;
    private final AtomicInteger packets = new AtomicInteger();
    private final AtomicInteger timePackets = new AtomicInteger();
    private final AtomicLong latestPacketGameTime = new AtomicLong(Long.MIN_VALUE);
    private final AtomicInteger clockStates = new AtomicInteger();
    private ListenerHandle<?> observer;
    private CompletableFuture<ServerSample> sample;
    private ServerSample first;
    private volatile boolean watching;
    private boolean closed;
    private int phase, ticks, waitTicks;
    private long releasedClock, firstClientClock, firstClientGame;

    TimeChangerGameChecks(Minecraft mc) {
        this.mc = mc;
        module = ModuleRegistry.get(TimeChangerModule.class);
        require(module != null && !module.isEnabled() && mc.level != null && mc.getSingleplayerServer() != null, "inactive module / integrated world fixture");
        time = (NumberSetting) module.settings().stream().filter(s -> s.id().equals("time")).findFirst().orElseThrow();
        mode = (ModeSetting) module.settings().stream().filter(s -> s.id().equals("time-mode")).findFirst().orElseThrow();
        oldTime = time.get(); oldMode = mode.get();
        clock = mc.level.dimensionType().defaultClock().orElseThrow();
        require(clock.is(WorldClocks.OVERWORLD), "Overworld clock fixture");
    }
    boolean tick() {
        require(++ticks < 200, "timeout phase=" + phase + "; matching packets=" + packets.get() + "; all time packets=" + timePackets.get());
        switch (phase) {
            case 0 -> {
                require(mode.is("Custom") && time.get() == 0 && time.min() == -20000 && time.max() == 20000, "legacy defaults/range changed");
                observer = PacketReceiveEvent.TYPE.listen(this, Stage.POST, EventPriority.LOWEST, event -> observe(event.packet));
                sample = sampleServer(); phase = 1;
            }
            case 1 -> {
                if (!sample.isDone()) return false;
                first = sample.join();
                long original = shown(); firstClientClock = original; firstClientGame = mc.level.getGameTime();
                module.setEnabled(true); require(shown() == 0, "registered legacy custom mixin");
                time.set(-12345); require(shown() == -12345 && time.isVisible(), "signed custom or visibility");
                mode.set("Server"); require(shown() == original && !time.isVisible(), "live passthrough changed clock");
                String[] names = {"Dawn", "Day", "Noon", "Dusk", "Night", "Midnight"};
                long[] expected = {23041, 1000, 6000, 12610, 13000, 18000};
                for (int i = 0; i < names.length; i++) {
                    mode.set(names[i]); require(shown() == expected[i] && !time.isVisible(), "actual clock preset " + names[i]);
                    require(time.get() == -12345, "preset overwrote stored custom");
                }
                time.set(20000); require(shown() == 18000, "hidden Custom edit changed active preset");
                mode.set("Custom"); require(shown() == 20000 && time.isVisible(), "custom not retained on mode return");
                time.set(-12345); mode.set("Night"); watching = true; phase = 2;
            }
            case 2 -> {
                require(module.isEnabled() && shown() == 13000, "fixed projection drifted during real packet updates");
                if (packets.get() < 2) return false;
                mode.set("Server"); phase = 3;
            }
            case 3 -> {
                long live = shown();
                // Packet observation can precede vanilla application on the client queue. Wait, do not alter it.
                if (mc.level.getGameTime() < latestPacketGameTime.get()) return false;
                require(live - firstClientClock == mc.level.getGameTime() - firstClientGame,
                        "underlying client clock did not retain natural rate across synchronized game-time updates");
                require(live != 13000 && live != -12345, "incoming clock state lost under fixed projection");
                module.setEnabled(false); require(shown() == live, "disable rewound cached server time");
                require(TimeChangerModule.active == null, "disable retained active projection");
                releasedClock = live; waitTicks = 0; phase = 4;
            }
            case 4 -> {
                if (++waitTicks < 5) return false;
                long live = shown(); require(live > releasedClock, "synchronized clock stopped after disable");
                module.setEnabled(true); require(shown() == live, "Server mode not retained on reenable");
                mode.set("Night"); require(shown() == 13000, "preset after reenable");
                module.setEnabled(false); require(shown() == live, "second disable restored stale clock");
                watching = false; sample = sampleServer(); phase = 5;
            }
            case 5 -> {
                if (!sample.isDone()) return false;
                var last = sample.join();
                require(last.game() > first.game() && last.clock() - first.clock() == last.game() - first.game(), "integrated server daylight clock did not advance naturally with game time");
                close();
                System.out.println("TIME_CHANGER_GAME: distinct incoming game-time updates=" + packets.get() + "; optional matching clock-state entries=" + clockStates.get());
                System.out.println("TIME_CHANGER_GAME: PASS legacy/custom and six presets through registered clock mixin, live passthrough, incoming vanilla updates, no disable rewind and read-only integrated-server clock samples; not visual certification");
                return true;
            }
            default -> throw new AssertionError("Unexpected Time Changer phase " + phase);
        }
        return false;
    }
    private void observe(Packet<?> packet) {
        if (!watching) return;
        if (packet instanceof ClientboundBundlePacket bundle) {
            for (Packet<?> inner : bundle.subPackets()) observe(inner);
        } else if (packet instanceof ClientboundSetTimePacket update) {
            timePackets.incrementAndGet();
            long previous = latestPacketGameTime.getAndSet(update.gameTime());
            if (update.gameTime() > previous) packets.incrementAndGet();
            // Periodic time packets may contain only gameTime, with no changed clock states.
            // Count actual advancing synchronization, not an assumed full clock-state resend.
            for (var entry : update.clockUpdates().entrySet()) {
                if (entry.getKey().is(WorldClocks.OVERWORLD)) clockStates.incrementAndGet();
            }
        }
    }
    private long shown() { return mc.level.clockManager().getTotalTicks(clock); }
    private CompletableFuture<ServerSample> sampleServer() {
        var server = mc.getSingleplayerServer();
        return server.submit(() -> new ServerSample(server.overworld().getGameTime(), server.overworld().getDefaultClockTime()));
    }
    private static void require(boolean value, String label) { if (!value) throw new AssertionError("TIME_CHANGER_GAME: " + label); }
    @Override public void close() {
        if (closed) return; closed = true; watching = false;
        if (observer != null) { observer.unregister(); observer = null; }
        module.setEnabled(false); mode.set(oldMode); time.set(oldTime);
    }
}
