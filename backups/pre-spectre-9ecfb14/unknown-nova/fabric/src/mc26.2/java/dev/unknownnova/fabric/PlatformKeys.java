package dev.unknownnova.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/** 26.2 GLFW adapter, never compiled for the SDL target. */
final class PlatformKeys {
    private PlatformKeys() {}
    static boolean rightMouseDown(net.minecraft.client.Minecraft client){return GLFW.glfwGetMouseButton(client.getWindow().handle(),GLFW.GLFW_MOUSE_BUTTON_RIGHT)==GLFW.GLFW_PRESS;}
    static KeyMapping moduleToggle(String id) { return new KeyMapping("key.unknown-nova.module."+id, InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), KeyMapping.Category.MISC); }
    static InputConstants.Key bindingKey(int code) { return InputConstants.Type.KEYSYM.getOrCreate(code); }
    static KeyMapping workspace() { return new KeyMapping("key.unknown-nova.workspace", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_MINUS, KeyMapping.Category.MISC); }
    static KeyMapping zoom() { return new KeyMapping("key.unknown-nova.zoom", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, KeyMapping.Category.MISC); }
}
