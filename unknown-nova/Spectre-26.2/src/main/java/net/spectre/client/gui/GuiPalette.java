package net.spectre.client.gui;

import net.spectre.client.config.Surface;
import net.spectre.client.config.ThemeStore;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class GuiPalette {
   private static int accent = 0xfff278a4;
   private static int accentHover = 0xfff593b6;
   private static int panelBg = 0xeb2f1921;
   private static int cardBg = 0xf7211117;
   private static int tabBarBg = 0xf7211117;
   private static float rounding = 10.0F;
   private static float animationSpeed = 1.0F;

   private GuiPalette() {
   }

   public static void refresh() {
      ThemeStore theme = ThemeStore.get();
      accent = abgr(theme.accent.argbWithAlpha(255));
      accentHover = SpectreTheme.lerpColor(accent, -1, 0.2F);
      panelBg = fill(theme.panels);
      cardBg = fill(theme.cards);
      tabBarBg = fill(theme.tabBar);
      rounding = theme.rounding.get();
      animationSpeed = theme.animationSpeed.get();
   }

   public static int accent() {
      return accent;
   }

   public static int accentHover() {
      return accentHover;
   }

   public static int panelBg() {
      return panelBg;
   }

   public static int cardBg() {
      return cardBg;
   }

   public static int tabBarBg() {
      return tabBarBg;
   }

   public static int fill(Surface surface) {
      return abgr(surface.color.argbWithAlpha(Math.round(surface.opacity.get() * 255.0F)));
   }

   public static float rounding() {
      return rounding;
   }

   public static float animationSpeed() {
      return animationSpeed;
   }

   public static int abgr(int argb) {
      return argb & -16711936 | argb >> 16 & 0xFF | (argb & 0xFF) << 16;
   }
}
