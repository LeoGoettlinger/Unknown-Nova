package dev.unknownnova.fabric;

import dev.unknownnova.core.ModuleRegistry;
import dev.unknownnova.core.features.timers.ProgressTimerModule;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.TitleScreen;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

/** Own bootstrap. Donor source trees are not dependencies and no modules start enabled. */
public final class NovaClient implements ClientModInitializer {
    private final ModuleRegistry modules = new ModuleRegistry();
    private final ProgressTimerModule timers = new ProgressTimerModule();
    private dev.unknownnova.core.profiles.ProfileManager profiles;
    dev.unknownnova.core.profiles.ProfileManager profileFeatures() { return profiles; }
    private WaypointService waypoints;
    WaypointService waypointFeatures(){return waypoints;}
    private FieldHudModules fieldHud;
    FieldHudModules fieldHudFeatures(){return fieldHud;}
    private AdventureHudModules adventureHud;
    AdventureHudModules adventureHudFeatures(){return adventureHud;}
    private SurvivalHudModules survivalHud;
    SurvivalHudModules survivalHudFeatures(){return survivalHud;}
    private ItemHudModules itemHud;
    ItemHudModules itemHudFeatures(){return itemHud;}
    private UtilityHudModules utilityHud;
    UtilityHudModules utilityHudFeatures(){return utilityHud;}
    private TelemetryModules telemetry;
    TelemetryModules telemetryFeatures(){return telemetry;}
    private ObservationModules observations;
    ObservationModules observationFeatures(){return observations;}
    private TimeChangerModule time;
    TimeChangerModule timeFeatures(){return time;}
    private SoundDetectorModule sounds;
    SoundDetectorModule soundFeatures() { return sounds; }
    private Object previousLevel;
    private AnchorMacroModule anchorMacro;
    AnchorMacroModule anchorFeature(){return anchorMacro;}
    private TriggerbotModule triggerbot;
    TriggerbotModule triggerbotFeature(){return triggerbot;}
    private AimAssistModule aimAssist;
    AimAssistModule aimAssistFeature(){return aimAssist;}
    private FlyModule fly;
    FlyModule flyFeature(){return fly;}
    private FreecamModule freecam;
    FreecamModule freecamFeature(){return freecam;}
    private UtilityModules utilities;
    UtilityModules utilityFeatures(){return utilities;}
    private VisualModules visuals;
    private ViewModules views;
    ViewModules viewFeatures() { return views; }
    private InventoryModules inventory;
    InventoryModules inventoryFeatures() { return inventory; }
    private KeyMapping workspaceKey;
    private ModuleBindings bindings;
    ModuleBindings bindingFeatures(){return bindings;}
    VisualModules visualFeatures() { return visuals; }
    ModuleRegistry registry() { return modules; }
    ProgressTimerModule timerFeature() { return timers; }
    TimerScreen timerScreen(){return new TimerScreen(modules,timers,new NovaScreen(modules,timers,profiles,sounds,observations));}
    KeyMapping workspaceBinding() { return workspaceKey; }
    @Override public void onInitializeClient() {
        modules.register(timers);
        TimerHud.register(timers);
        utilities = new UtilityModules(modules); utilities.installRendering();
        visuals = new VisualModules(modules); visuals.installRendering();
        inventory = new InventoryModules(modules);
        waypoints = new WaypointService();
        views = new ViewModules(modules,waypoints); views.installRendering();
        sounds = new SoundDetectorModule(modules); sounds.installHud();
        time = new TimeChangerModule(modules); time.installRendering();
        observations = new ObservationModules(modules);
        telemetry = new TelemetryModules(modules);telemetry.installHud();
        utilityHud = new UtilityHudModules(modules);utilityHud.installHud();
        adventureHud = new AdventureHudModules(modules);adventureHud.installHud();
        fieldHud = new FieldHudModules(modules);fieldHud.installHud();
        itemHud = new ItemHudModules(modules);itemHud.installHud();
        survivalHud=new SurvivalHudModules(modules);survivalHud.installHud();
        freecam=new FreecamModule(modules);
        aimAssist=new AimAssistModule(modules,()->inventory.busyThisTick()||AnchorMacroModule.busy());
        fly=new FlyModule(modules);
        anchorMacro=new AnchorMacroModule(modules,()->inventory.busyThisTick());
        triggerbot=new TriggerbotModule(modules,()->inventory.busyThisTick()||anchorMacro.ownsInteraction(),aimAssist);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.START_SERVER_TICK.register(fly::serverTick);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(fly::serverStopping);
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->fly.serverDisconnected(server,handler.player));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->fly.clientDisconnected(handler,client));
        profiles = new dev.unknownnova.core.profiles.ProfileManager(modules,timers,NovaScreen.favoriteState(),
            new dev.unknownnova.core.profiles.ProfileStore(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("unknown-nova/profiles")));
        workspaceKey = KeyMappingHelper.registerKeyMapping(PlatformKeys.workspace());
        bindings=new ModuleBindings(modules);
        ScreenEvents.AFTER_INIT.register((client,screen,w,h) -> {
            if (screen instanceof TitleScreen) ScreenKeyboardEvents.allowKeyPress(screen).register((s,event) -> {
                if (workspaceKey.matches(event)) { client.gui.setScreen(new NovaScreen(modules,timers,profiles,sounds,observations)); return false; }
                return true;
            });
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (previousLevel != client.level) { timers.timers().pauseAll(); timers.timers().clearCompletions(); profiles.invalidateLoadReviews(); bindings.worldChanged(); utilities.worldChanged(); visuals.worldChanged(); inventory.worldChanged(); views.worldChanged(); sounds.worldChanged(); time.worldChanged(); observations.worldChanged(); telemetry.worldChanged(); utilityHud.worldChanged(); adventureHud.worldChanged(); fieldHud.worldChanged(); itemHud.worldChanged(); survivalHud.worldChanged(); freecam.worldChanged(); aimAssist.worldChanged(); fly.worldChanged(); anchorMacro.worldChanged(); triggerbot.worldChanged(); previousLevel = client.level; }
            // With no world, Vanilla replaces setScreen(null) with TitleScreen immediately.
            // Accept queued bindings there too; the screen event handles physical title input.
            while (workspaceKey.consumeClick()) if (client.gui.screen() == null || client.gui.screen() instanceof TitleScreen) client.gui.setScreen(new NovaScreen(modules,timers,profiles,sounds,observations));
            bindings.tick();
            inventory.beginTick();
            modules.tick();utilities.afterInventoryTick(inventory);freecam.reconcile();aimAssist.reconcile();fly.reconcile();
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> { modules.close(); freecam.close(); aimAssist.close(); fly.close(); anchorMacro.close(); triggerbot.onDisable(); fieldHud.closeSessions(); adventureHud.closeTools(); utilityHud.closeTools(); waypoints.close(); observations.worldChanged(); observations.closeRendering(); utilities.closeRendering(); visuals.closeRendering(); views.closeRendering(); time.closeRendering(); });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(literal("nova").executes(context -> {
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().gui.setScreen(new NovaScreen(modules, timers,profiles,sounds,observations)));
            return 1;
        }).then(literal("timers").executes(context -> {
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().gui.setScreen(timerScreen()));
            return 1;
        })).then(literal("observe").executes(context -> {
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().gui.setScreen(new ObservationScreen(new NovaScreen(modules,timers,profiles,sounds,observations),observations,0)));
            return 1;
        })).then(literal("hud").executes(context -> {
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().gui.setScreen(new HudLayoutScreen(new NovaScreen(modules,timers,profiles,sounds,observations),modules)));
            return 1;
        })).then(literal("waypoints").executes(context -> {
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().gui.setScreen(new WaypointScreen(new NovaScreen(modules,timers,profiles,sounds,observations),waypoints)));
            return 1;
        })).then(literal("profiles").executes(context -> {
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().gui.setScreen(new ProfileScreen(new NovaScreen(modules,timers,profiles,sounds,observations),profiles)));
            return 1;
        }))));
        System.getLogger("UnknownNova").log(System.Logger.Level.INFO, "Independent Nova framework initialized; fifty-four canonical modules; minus opens the workspace. Open /nova or /nova timers.");
    }
}
