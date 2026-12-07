package net.spectre.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class ClientBrand {
   public static final String NAME = "Unknown Nova";
   public static final String UPPER_NAME = "UNKNOWN NOVA";
   public static final String WINDOW_TITLE = "Unknown Nova Client";
   public static final String LOGGER_NAME = "Unknown Nova";

   private ClientBrand() {
   }
}
