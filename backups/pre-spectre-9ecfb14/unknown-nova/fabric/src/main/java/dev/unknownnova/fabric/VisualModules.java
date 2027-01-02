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
    // Fixed scalar diagnostics at the six ordinary HUD methods, never retained render/player state.
    private final long[] detailSuppressed=new long[6],detailDelegated=new long[6];
    long detailSuppressed(int surface){return detailSuppressed[surface];}
    long detailDelegated(int surface){return detailDelegated[surface];}
    static boolean hideDetail(int surface){
        var active=owner;if(active==null)return false;var mc=net.minecraft.client.Minecraft.getInstance();if(!mc.isSameThread())return false;
        boolean world=mc.level!=null,player=mc.player!=null;
        boolean result=VisualRules.hideDetail(active.privacy.enabled,world,player,active.privacy.detailMask,surface);
        if(world && player){if(result)active.detailSuppressed[surface]++;else active.detailDelegated[surface]++;}
        return result;
    }
    private final long[] suppressed=new long[Surface.values().length],delegated=new long[Surface.values().length];
    long suppressed(Surface surface){return suppressed[surface.ordinal()];}long delegated(Surface surface){return delegated[surface.ordinal()];}
    private boolean hidden(Surface surface){boolean hide=privacy.hidden(surface);if(hide)suppressed[surface.ordinal()]++;else delegated[surface.ordinal()]++;return hide;}
    /** Only actual in-world HUD extraction; editor/screen previews deliberately remain visible. */
    static HudElement novaHud(HudElement original){return gate(original,()->{var active=owner;return ViewModules.hideZoomHud() || active!=null && active.hidden(Surface.NOVA);});}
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
    private long lightReads;
    long lightReads(){return lightReads;}
    static float gamma(float vanilla) {
        VisualModules active=owner;
        if(active==null||!active.brightness.enabled)return vanilla;
        if(active.brightness.publishedMode==3)return Math.max(vanilla,(float)active.brightness.publishedGamma);
        return VisualRules.gamma(vanilla,active.brightness.publishedMode==0,active.brightness.publishedGamma);
    }
    static int luminance(net.minecraft.world.level.LightLayer layer,int original){
        var active=owner;if(active==null)return original;active.lightReads++;
        return VisualRules.luminance(original,active.brightness.enabled&&active.brightness.publishedMode==2,
            active.brightness.publishedLayer,layer==net.minecraft.world.level.LightLayer.BLOCK?0:1,active.brightness.publishedFloor);
    }
    void worldChanged() { for(String id:IDS) if(registry.state(id)==ModuleRegistry.State.ENABLED) registry.disable(id); }
    void closeRendering() { brightness.onDisable();if(owner==this) owner=null; }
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
        private final Setting<Integer> mode,layer,floor,brightness;
        private final NightVisionLease potion=new NightVisionLease();
        volatile double publishedGamma=16;
        volatile int publishedMode,publishedLayer,publishedFloor=8;
        private float ramp;
        private net.minecraft.client.player.LocalPlayer player;
        Brightness(){this(Setting.decimal("gamma","Visuelle Helligkeit",16,1,1000),
            Setting.choice("mode","Helligkeitsmodus",0,List.of("Gamma","Potion (420)","Luminance","Gamma-Rampe","Night Vision (1337)")),
            Setting.choice("light-type","Lichtkanal",0,List.of("Block","Himmel")),
            Setting.integer("minimum-light-level","Minimales Renderlicht",8,0,15),
            Setting.integer("brightness","Rampen-Zielhelligkeit",15,1,15));}
        Brightness(Setting<Double> strength,Setting<Integer> mode,Setting<Integer> layer,Setting<Integer> floor,Setting<Integer> brightness){
            super("fullbright","Fullbright","Donut-Gamma, LiquidBounce-Rampe/Night Vision und Meteor Potion/Luminance. Nur lokales Renderlicht bzw. Client-Effekte; echte Lichtwerte, Optionen und Server bleiben unverändert. Vanilla-Renderer, kein Sodium-Adapter.",strength,mode,layer,floor,brightness);
            this.strength=strength;this.mode=mode;this.layer=layer;this.floor=floor;this.brightness=brightness;
        }
        private void refresh(){var mc=net.minecraft.client.Minecraft.getInstance();if(mc.level!=null)mc.levelExtractor.allChanged();}
        private void publish(boolean starting){
            var mc=net.minecraft.client.Minecraft.getInstance();
            boolean changed=starting||mode.value()!=publishedMode||layer.value()!=publishedLayer||floor.value()!=publishedFloor;
            if(changed){potion.close();ramp=mc.options.gamma().get().floatValue();}
            publishedMode=mode.value();publishedLayer=layer.value();publishedFloor=floor.value();
            publishedGamma=publishedMode==3?(ramp=VisualRules.ramp(ramp,brightness.value())):strength.value();
            if(changed)refresh();
            if(publishedMode==1||publishedMode==4)potion.tick(mc.player,publishedMode==1?420:1337);
            else potion.close();
        }
        public void onEnable(ModuleScope scope){super.onEnable(scope);player=net.minecraft.client.Minecraft.getInstance().player;publish(true);}
        public void onTick(){var current=net.minecraft.client.Minecraft.getInstance().player;if(player!=current){potion.close();player=current;publish(true);}else publish(false);}
        public void onDisable(){super.onDisable();potion.close();player=null;refresh();}
    }
    private static final class Privacy extends Base {
        private final Setting<Boolean> bar,board,tab,chat,boss,messages,nova;
        private volatile int detailMask;
        private volatile boolean hideBar=true,hideBoard=true,hideTab=true,hideChat=true,hideBoss=true,hideMessages=true,hideNova=true;
        Privacy(){this(Setting.flag("hotbar","Hotbar + Itemname ausblenden",true),Setting.flag("sidebar","Scoreboard ausblenden",true),Setting.flag("player-list","Spielerliste ausblenden",true),
            Setting.flag("chat","Chat-HUD ausblenden (Verlauf bleibt)",true),Setting.flag("boss-bars","Bossleisten ausblenden",true),Setting.flag("messages","Titel/Untertitel + Aktionsleiste aus",true),Setting.flag("nova-hud","Alle sechs Nova-HUDs ausblenden",true),
            Setting.flag("crosshair","Meteor: Fadenkreuz ausblenden",false),Setting.flag("potion-icons","Meteor: Effekt-Symbole ausblenden",false),
            Setting.flag("vignette","Meteor: Vignette ausblenden",false),Setting.flag("spyglass-overlay","Meteor: Fernglas-Rand ausblenden",false),
            Setting.flag("titles-only","Meteor: nur Titel/Untertitel ausblenden",false),Setting.flag("held-item-name","Meteor: nur Itemname ausblenden",false));}
        @SafeVarargs Privacy(Setting<Boolean>... options){
            super("hud-privacy","HUD Privacy","Nur gewählte HUD-Darstellung aus. Kein NameProtect/Blur/Vollschutz: Hände, Welt-Namen, Inventar und geöffnete Screens bleiben sichtbar! Chatverlauf, Sound, Timer und Effekte bleiben unverändert. Sechs zusätzliche Meteor-Einzelfilter sind standardmäßig aus.",options);
            this.bar=options[0];this.board=options[1];this.tab=options[2];this.chat=options[3];this.boss=options[4];this.messages=options[5];this.nova=options[6];
        }
        public void onEnable(ModuleScope scope){onTick();super.onEnable(scope);}
        public void onTick(){hideBar=bar.value();hideBoard=board.value();hideTab=tab.value();hideChat=chat.value();hideBoss=boss.value();hideMessages=messages.value();hideNova=nova.value();int mask=0;for(int i=0;i<6;i++)if(Boolean.TRUE.equals(definition().settings().get(i+7).value()))mask|=1<<i;detailMask=mask;}
        public void onDisable(){super.onDisable();detailMask=0;}
        boolean hidden(Surface surface){return VisualRules.hide(enabled,switch(surface){case HOTBAR->hideBar;case SIDEBAR->hideBoard;case PLAYER_LIST->hideTab;case CHAT->hideChat;case BOSS_BARS->hideBoss;case MESSAGES->hideMessages;case NOVA->hideNova;});}
    }
}
