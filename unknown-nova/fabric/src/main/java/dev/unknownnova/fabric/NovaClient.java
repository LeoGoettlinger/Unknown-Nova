package dev.unknownnova.fabric;

import dev.unknownnova.core.ModuleRegistry;
import dev.unknownnova.core.features.timers.ProgressTimerModule;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

/** Own bootstrap. Donor source trees are not dependencies and no modules start enabled. */
public final class NovaClient implements ClientModInitializer {
    private final ModuleRegistry modules = new ModuleRegistry();
    private final ProgressTimerModule timers = new ProgressTimerModule();
    private Object previousLevel;
    @Override public void onInitializeClient() {
        modules.register(timers);
        TimerHud.register(timers);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (previousLevel != client.level) { timers.timers().pauseAll(); previousLevel = client.level; }
            modules.tick();
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> modules.close());
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(literal("nova").executes(context -> {
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().gui.setScreen(new NovaScreen(modules, timers)));
            return 1;
        }).then(literal("timers").executes(context -> {
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().gui.setScreen(new TimerScreen(modules, timers)));
            return 1;
        }))));
        System.getLogger("UnknownNova").log(System.Logger.Level.INFO, "Independent Nova framework initialized; first isolated Donut feature: progress-timers. Open /nova or /nova timers.");
    }
}
