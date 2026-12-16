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
    enum Surface { HOTBAR, SIDEBAR, PLAYER_LIST }
    static final List<String> IDS = List.of("fullbright", "hud-privacy");
    private final ModuleRegistry registry;
    private final Brightness brightness = new Brightness();
    private final Privacy privacy = new Privacy();
    private static volatile VisualModules owner;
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
    }
    HudElement wrap(Surface surface,HudElement original) {
        return gate(original,switch(surface) {
            case HOTBAR -> privacy::hotbar;
            case SIDEBAR -> privacy::sidebar;
            case PLAYER_LIST -> privacy::playerList;
        });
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
        private final Setting<Boolean> bar,board,tab;
        private volatile boolean hideBar=true,hideBoard=true,hideTab=true;
        Privacy(){this(Setting.flag("hotbar","Hotbar + Itemname ausblenden",true),Setting.flag("sidebar","Scoreboard ausblenden",true),Setting.flag("player-list","Spielerliste ausblenden",true));}
        Privacy(Setting<Boolean> bar,Setting<Boolean> board,Setting<Boolean> tab){
            super("hud-privacy","HUD Privacy","Donut-Privacy + Meteor NoRender: ganze HUD-Bereiche ausblenden, kein Blur/NameProtect. Hände, Chat, Inventar bleiben sichtbar!",bar,board,tab);
            this.bar=bar;this.board=board;this.tab=tab;
        }
        public void onEnable(ModuleScope scope){onTick();super.onEnable(scope);}
        public void onTick(){hideBar=bar.value();hideBoard=board.value();hideTab=tab.value();}
        boolean hotbar(){return VisualRules.hide(enabled,hideBar);}
        boolean sidebar(){return VisualRules.hide(enabled,hideBoard);}
        boolean playerList(){return VisualRules.hide(enabled,hideTab);}
    }
}
