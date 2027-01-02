package com.example.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.SDLEventHandler;
import net.spectre.client.imgui.ImGuiManager;
import org.lwjgl.sdl.SDL_Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Route polled events on the game thread, not an SDL event-watch callback on arbitrary threads. */
@Mixin(SDLEventHandler.class)
public abstract class MixinSdlEvents {
    @WrapOperation(method = "pollEvents", at = @At(value = "INVOKE",
        target = "Lorg/lwjgl/sdl/SDLEvents;SDL_PollEvent(Lorg/lwjgl/sdl/SDL_Event;)Z"))
    private boolean nova$pollEvent(SDL_Event event, Operation<Boolean> original) {
        while (original.call(event)) {
            // Only captured GUI key/text events are consumed. Window, mouse, display, quit,
            // and Ctrl+Tab events retain the normal Minecraft dispatch path and ordering.
            if (!ImGuiManager.getInstance().processSdlEvent(event)) return true;
        }
        return false;
    }
}
