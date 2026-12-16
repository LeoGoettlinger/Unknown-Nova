package dev.unknownnova.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

/** 26.3 SDL/scancode adapter; no GLFW dependency. Rebindable in vanilla controls. */
final class PlatformKeys {
    private PlatformKeys() {}
    static KeyMapping workspace() { return new KeyMapping("key.unknown-nova.workspace", InputConstants.Type.KEYBOARD, InputConstants.KEY_MINUS, KeyMapping.Category.MISC); }
}
