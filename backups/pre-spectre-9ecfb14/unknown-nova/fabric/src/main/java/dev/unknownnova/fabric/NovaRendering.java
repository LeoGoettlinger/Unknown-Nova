package dev.unknownnova.fabric;

import net.minecraft.world.entity.Entity;

/** Narrow read-only mixin bridge, not a second module registry. */
public final class NovaRendering {
    private NovaRendering() {}
    public static boolean suppressNauseaOverlay(){return ViewModules.nauseaOverlay();}
    public static float nauseaWarp(float original){return ViewModules.nauseaWarp(original);}
    public static boolean suppressRenderEffect(int surface,boolean original){return ViewModules.suppressEffect(surface,original);}
    public static boolean hideHudDetail(int surface){return VisualModules.hideDetail(surface);}
    public static boolean suppressOverlay(int surface){return ViewModules.suppressOverlay(surface);}
    public static boolean suppressOverlayTexture(net.minecraft.resources.Identifier texture){
        int surface=dev.unknownnova.core.features.combined.ViewRules.comfortTexture(texture==null?null:texture.toString());
        return surface>=0 && ViewModules.suppressOverlay(surface);
    }
    public static boolean suppressHurt(){return ViewModules.suppressMotion(true);}
    public static boolean suppressBob(){return FreecamModule.staticBob() || ViewModules.suppressMotion(false);}
    public static float fov(float vanilla) { return ViewModules.fov(vanilla); }
    public static boolean scrollZoom(double vertical){return ViewModules.scrollZoom(vertical);}
    public static boolean scrollHotbarZoom(int steps){return ViewModules.scrollHotbarZoom(steps);}
    public static double zoomMouseScale(){return ViewModules.mouseScale();}
    public static boolean zoomSmoothCamera(boolean original){return ViewModules.smoothCamera(original);}
    public static boolean scopedZoom(){return ViewModules.scopedZoom();}
    public static boolean hideZoomHud(){return ViewModules.hideZoomHud();}
    public static boolean hideZoomHands(){return ViewModules.hideZoomHands();}
    public static boolean protectMining(net.minecraft.core.BlockPos pos){return UtilityModules.protectMining(pos);}
    public static void noteToolCombat(){UtilityModules.noteToolCombat();}
    public static boolean respawnScreen(net.minecraft.client.gui.screens.Screen screen){return UtilityModules.respawnScreen(screen);}
    public static int luminance(net.minecraft.world.level.LightLayer layer,int value){return VisualModules.luminance(layer,value);}
    public static float gamma(float vanilla) { return VisualModules.gamma(vanilla); }
    public static int outlineColor(Entity entity,int original){return UtilityModules.outlineColor(entity,original);}
    public static boolean outline(Entity entity) { return UtilityModules.shouldOutline(entity); }
}
