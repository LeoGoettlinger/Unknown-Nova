package net.spectre.client.module.impl.misc;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.spectre.client.event.Stage;
import net.spectre.client.event.impl.PacketAppliedEvent;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.gui.ChallengeToast;
import net.spectre.client.module.ClientModule;
import net.spectre.client.module.ModuleCategory;
import net.spectre.client.module.setting.*;
import net.spectre.client.module.impl.misc.sound.*;

/** Donut's bounded incident engine, integrated with Spectre's lifecycle/settings/toasts. */
@Environment(EnvType.CLIENT)
public final class SoundDetectorModule extends ClientModule {
    private static SoundDetectorModule instance;
    private final SoundDetectorSettings settings = new SoundDetectorSettings();
    private final SoundEngine engine = new SoundEngine(settings);
    private final NumberSetting range = addSetting("range", new NumberSetting("Range",128,0,512));
    private final NumberSetting warning = addSetting("warning", new NumberSetting("Warning Score",50,1,100).step(1));
    private final NumberSetting critical = addSetting("critical", new NumberSetting("Critical Score",85,1,100).step(1));
    private final NumberSetting cooldown = addSetting("cooldown", new NumberSetting("Cooldown Seconds",5,.1f,300));
    private final BooleanSetting players = addSetting("players-only", new BooleanSetting("Confirmed Players Only",false));
    private final BooleanSetting suppressSelf = addSetting("suppress-self", new BooleanSetting("Suppress Own Activity",true));
    private final BooleanSetting popup = addSetting("popup", new BooleanSetting("Popup",true));
    private final BooleanSetting chime = addSetting("chime", new BooleanSetting("Popup Sound",true));
    private final BooleanSetting chat = addSetting("chat", new BooleanSetting("Chat",false));
    private final BooleanSetting names = addSetting("hide-names", new BooleanSetting("Hide Actor Names",true));
    private final BooleanSetting coordinates = addSetting("coordinates", new BooleanSetting("Show Coordinates",false));
    private final BooleanSetting[] categories = new BooleanSetting[SoundDetectorSettings.CATEGORIES.size()];
    private ClientLevel level;

    public SoundDetectorModule() {
        super("sound-detector", "Sound Detector", "Groups received activity evidence; unknown actors remain unknown. No extra server requests.", ModuleCategory.MISC);
        instance = this;
        for (int i=0; i<categories.length; i++) {
            String category = SoundDetectorSettings.CATEGORIES.get(i);
            categories[i] = addSetting("category-"+category, new BooleanSetting(SoundCatalog.humanize(category), settings.categoryEnabled(category)));
        }
        addSetting("mute-minute", new ActionSetting("Mute For One Minute", () -> engine.mute(60)));
        addSetting("clear", new ActionSetting("Clear Incidents", engine::reset));
    }

    public static SoundDetectorModule get() { return instance; }
    public static boolean enabled() { return instance != null && instance.isEnabled(); }
    public SoundDetectorSettings detectorSettings() { return settings; }
    public static void observe(SoundObservation observation) {
        var module=instance;
        var mc=Minecraft.getInstance();
        if (module==null || !module.isEnabled() || mc.player==null || mc.level==null || module.level!=mc.level) return;
        module.engine.accept(observation,mc.player.getX(),mc.player.getY(),mc.player.getZ(),mc.level.dimension().identifier().toString());
    }

    private void syncSettings() {
        settings.enabled=isEnabled();
        settings.range=range.get(); settings.warningThreshold=warning.getInt(); settings.criticalThreshold=critical.getInt();
        settings.cooldownSeconds=cooldown.get(); settings.playersOnly=players.get();
        settings.suppressSelf=suppressSelf.get(); settings.suppressProbableSelf=suppressSelf.get();
        settings.popup=popup.get(); settings.chime=chime.get(); settings.chat=chat.get();
        settings.hideNames=names.get(); settings.hideCoordinates=!coordinates.get();
        // Client-derived sound interception and advanced rule/profile editing are not wired yet.
        settings.includeClientDerived=false;
        for (int i=0;i<categories.length;i++) settings.categories.put(SoundDetectorSettings.CATEGORIES.get(i),categories[i].get());
        settings.sanitize();
    }

    @Override protected void onEnable() {
        syncSettings(); SoundCatalog.rebuild(); engine.reset(); SoundCapture.clear(); level=null;
        on(PacketAppliedEvent.TYPE, Stage.PRE, this::packet);
        on(TickEvent.TYPE, Stage.POST, this::tick);
    }
    @Override protected void onDisable() { settings.enabled=false; engine.reset(); SoundCapture.clear(); level=null; }

    private void packet(PacketAppliedEvent event) {
        if (level!=Minecraft.getInstance().level) return;
        if (event.packet instanceof ClientboundSoundPacket p) SoundCapture.sound(p);
        else if (event.packet instanceof ClientboundSoundEntityPacket p) SoundCapture.sound(p);
        else if (event.packet instanceof ClientboundBlockEventPacket p) SoundCapture.block(p);
        else if (event.packet instanceof ClientboundLevelEventPacket p) SoundCapture.level(p);
        else if (event.packet instanceof ClientboundBlockDestructionPacket p) SoundCapture.mining(p);
        else if (event.packet instanceof ClientboundEntityEventPacket p) SoundCapture.entityEvent(p);
        else if (event.packet instanceof ClientboundDamageEventPacket p) SoundCapture.damage(p);
        else if (event.packet instanceof ClientboundExplodePacket p) SoundCapture.explosion(p);
        else if (event.packet instanceof ClientboundStopSoundPacket p) SoundCapture.stop(p);
        else if (event.packet instanceof ClientboundForgetLevelChunkPacket p) SoundCapture.forgetChunk(p.pos().x(),p.pos().z());
    }

    private void tick(TickEvent event) {
        var mc=Minecraft.getInstance();
        syncSettings();
        if (level!=mc.level) { level=mc.level; engine.reset(); SoundCapture.clear(); }
        if (level==null || mc.player==null) return;
        engine.tick();
        for (var incident:engine.drainNotifications()) {
            var output=engine.outputs(incident.id());
            String actor=settings.hideNames || incident.actorName().isBlank() ? incident.actor().name() : incident.actorName();
            String detail=incident.label()+" · "+actor+" · score "+incident.score();
            if (!settings.hideCoordinates && Double.isFinite(incident.x())) detail += " · "+(int)incident.x()+", "+(int)incident.y()+", "+(int)incident.z();
            if (mc.gui.hud.isHidden() || mc.gui.screen()!=null) continue;
            if (output.popup()) ChallengeToast.addOrUpdate(new ItemStack(Items.NOTE_BLOCK),"Activity detected",Component.literal(detail),output.chime());
            if (output.chat()) mc.gui.hud.getChat().addClientSystemMessage(Component.literal("[Unknown Nova] "+detail));
        }
    }
}
