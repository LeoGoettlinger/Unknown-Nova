package dev.unknownnova.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

/** 26.3 SDL/scancode adapter; no GLFW dependency. Rebindable in vanilla controls. */
final class PlatformKeys {
    private PlatformKeys() {}
    static boolean rightMouseDown(net.minecraft.client.Minecraft client){return (org.lwjgl.sdl.SDLMouse.SDL_GetMouseState((java.nio.FloatBuffer)null,(java.nio.FloatBuffer)null)&org.lwjgl.sdl.SDLMouse.SDL_BUTTON_RMASK)!=0;}
    static KeyMapping moduleToggle(String id) { return new KeyMapping("key.unknown-nova.module."+id, InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KeyMapping.Category.MISC); }
    static InputConstants.Key bindingKey(int code) { return InputConstants.Type.KEYBOARD.getOrCreate(code); }
    static KeyMapping workspace() { return new KeyMapping("key.unknown-nova.workspace", InputConstants.Type.KEYBOARD, InputConstants.KEY_MINUS, KeyMapping.Category.MISC); }
    static KeyMapping zoom() { return new KeyMapping("key.unknown-nova.zoom", InputConstants.Type.KEYBOARD, InputConstants.KEY_C, KeyMapping.Category.MISC); }
}
