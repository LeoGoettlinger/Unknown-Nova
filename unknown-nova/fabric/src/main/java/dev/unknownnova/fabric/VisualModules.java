package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.VisualRules;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

/** Selective Donut/Meteor/LiquidBounce visual adaptations; see NOTICE_clients and provenance.
 * Own adapters: no donor renderer, blur pass, account/name service or configuration singleton.
 */
final class VisualModules {
    enum Surface { HOTBAR, SIDEBAR, PLAYER_LIST, CHAT, BOSS_BARS, MESSAGES, NOVA }
    static final List<String> IDS = List.of("fullbright", "hud-privacy");
    private final ModuleRegistry registry;
    private final Brightness brightness = new Brightness();
    private final Privacy privacy = new Privacy();
    private static volatile VisualModules owner;
    private final long[] suppressed=new long[Surface.values().length],delegated=new long[Surface.values().length];
    long suppressed(Surface surface){return suppressed[surface.ordinal()];}long delegated(Surface surface){return delegated[surface.ordinal()];}
    private boolean hidden(Surface surface){boolean hide=privacy.hidden(surface);if(hide)suppressed[surface.ordinal()]++;else delegated[surface.ordinal()]++;return hide;}
    /** Only actual in-world HUD extraction; editor/screen previews deliberately remain visible. */
    static HudElement novaHud(HudElement original){return gate(original,()->{var active=owner;return active!=null && active.hidden(Surface.NOVA);});}
    VisualModules(ModuleRegistry registry) {
        this.registry=registry;
        registry.register(brightness); registry.register(privacy);
    }
    void installRendering() {
        owner=this;
        // Wrap rather than remove vanilla layers: disabled delegates to the exact original.
        // Fabric retains the original layer identifiers, ordering and hidden-HUD conditions.
        HudElementRegistry.replaceElement(VanillaHudElements.HOTBAR, original -> wrap(Surface.HOTBAR,original));
        HudElementRegistry.replaceElement(VanillaHudElements.HELD_ITEM_TOOLTIP, original -> wrap(Surface.HOTBAR,original));
        HudElementRegistry.replaceElement(VanillaHudElements.SPECTATOR_MENU, original -> wrap(Surface.HOTBAR,original));
        HudElementRegistry.replaceElement(VanillaHudElements.SPECTATOR_TOOLTIP, original -> wrap(Surface.HOTBAR,original));
        HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, original -> wrap(Surface.SIDEBAR,original));
        HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST, original -> wrap(Surface.PLAYER_LIST,original));
        HudElementRegistry.replaceElement(VanillaHudElements.CHAT, original -> wrap(Surface.CHAT,original));
        HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, original -> wrap(Surface.BOSS_BARS,original));
        HudElementRegistry.replaceElement(VanillaHudElements.OVERLAY_MESSAGE, original -> wrap(Surface.MESSAGES,original));
        HudElementRegistry.replaceElement(VanillaHudElements.TITLE_AND_SUBTITLE, original -> wrap(Surface.MESSAGES,original));
    }
    HudElement wrap(Surface surface,HudElement original) {
        return gate(original,()->hidden(surface));
    }
    static HudElement gate(HudElement original,BooleanSupplier hide) {
        Objects.requireNonNull(original); Objects.requireNonNull(hide);
        return (graphics,delta) -> { if (!hide.getAsBoolean()) original.extractRenderState(graphics,delta); };
    }
    static float gamma(float vanilla) {
        VisualModules active=owner;
        return active == null ? vanilla : VisualRules.gamma(vanilla,active.brightness.enabled,active.brightness.publishedGamma);
    }
    void worldChanged() { for(String id:IDS) if(registry.state(id)==ModuleRegistry.State.ENABLED) registry.disable(id); }
    void closeRendering() { if(owner==this) owner=null; }
    private abstract static class Base implements ClientModule {
        private final ModuleDefinition definition;
        volatile boolean enabled;
        Base(String id,String title,String description,Setting<?>...settings) {
            definition=new ModuleDefinition(id,title,description,Category.VISUAL,List.of(settings));
        }
        public ModuleDefinition definition(){return definition;}
        public void onEnable(ModuleScope scope){enabled=true;}
        public void onDisable(){enabled=false;}
    }
    private static final class Brightness extends Base {
        private final Setting<Double> strength;
        volatile double publishedGamma=16;
        Brightness(){this(Setting.decimal("gamma","Visuelle Helligkeit",16,1,1000));}
        Brightness(Setting<Double> strength){
            super("fullbright","Fullbright","Donut/Meteor/LiquidBounce: nur Lightmap-Gamma; keine gespeicherten Optionen oder Trankeffekte ändern.",strength);
            this.strength=strength;
        }
        public void onEnable(ModuleScope scope){publishedGamma=strength.value();super.onEnable(scope);}
        public void onTick(){publishedGamma=strength.value();}
    }
    private static final class Privacy extends Base {
        private final Setting<Boolean> bar,board,tab,chat,boss,messages,nova;
        private volatile boolean hideBar=true,hideBoard=true,hideTab=true,hideChat=true,hideBoss=true,hideMessages=true,hideNova=true;
        Privacy(){this(Setting.flag("hotbar","Hotbar + Itemname ausblenden",true),Setting.flag("sidebar","Scoreboard ausblenden",true),Setting.flag("player-list","Spielerliste ausblenden",true),
            Setting.flag("chat","Chat-HUD ausblenden (Verlauf bleibt)",true),Setting.flag("boss-bars","Bossleisten ausblenden",true),Setting.flag("messages","Titel/Untertitel + Aktionsleiste aus",true),Setting.flag("nova-hud","Alle sechs Nova-HUDs ausblenden",true));}
        Privacy(Setting<Boolean> bar,Setting<Boolean> board,Setting<Boolean> tab,Setting<Boolean> chat,Setting<Boolean> boss,Setting<Boolean> messages,Setting<Boolean> nova){
            super("hud-privacy","HUD Privacy","Nur gewählte HUD-Darstellung aus. Kein NameProtect/Blur/Vollschutz: Hände, Welt-Namen, Inventar und geöffnete Screens bleiben sichtbar! Chatverlauf, Sound, Timer bleiben unverändert.",bar,board,tab,chat,boss,messages,nova);
            this.bar=bar;this.board=board;this.tab=tab;this.chat=chat;this.boss=boss;this.messages=messages;this.nova=nova;
        }
        public void onEnable(ModuleScope scope){onTick();super.onEnable(scope);}
        public void onTick(){hideBar=bar.value();hideBoard=board.value();hideTab=tab.value();hideChat=chat.value();hideBoss=boss.value();hideMessages=messages.value();hideNova=nova.value();}
        boolean hidden(Surface surface){return VisualRules.hide(enabled,switch(surface){case HOTBAR->hideBar;case SIDEBAR->hideBoard;case PLAYER_LIST->hideTab;case CHAT->hideChat;case BOSS_BARS->hideBoss;case MESSAGES->hideMessages;case NOVA->hideNova;});}
    }
}
