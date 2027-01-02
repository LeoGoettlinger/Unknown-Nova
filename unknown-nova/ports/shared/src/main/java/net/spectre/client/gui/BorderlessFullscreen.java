package net.spectre.client.gui;

import com.sun.jna.Platform;
import net.minecraft.client.Minecraft;
import net.spectre.client.module.impl.misc.NoInvLeakModule;

/** Preserve the NoInvLeak borderless setting using the SDL window's real requested-mode state. */
public final class BorderlessFullscreen {
    private BorderlessFullscreen() {}
    public static boolean wanted() { return Platform.isWindows() && NoInvLeakModule.wantsBorderless(); }
    public static void tick() {
        Switchable window = (Switchable) (Object) Minecraft.getInstance().getWindow();
        if (window.spectre$isFullscreenRequested() && wanted() != window.spectre$isBorderless())
            window.spectre$reapplyMode();
    }
    public interface Switchable {
        boolean spectre$isBorderless();
        boolean spectre$isFullscreenRequested();
        void spectre$reapplyMode();
    }
}
