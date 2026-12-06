package com.hfstudio.minopp.fabric.mixin;

import com.hfstudio.minopp.gui.ControlBindings;
import com.hfstudio.minopp.gui.WorldHandClient;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardInputMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void minopp$key(long window, int key, int scanCode, int action, int modifiers, CallbackInfo callback) {
        if (Minecraft.getInstance().screen == null && action != GLFW.GLFW_RELEASE
                && WorldHandClient.action(ControlBindings.key(key, scanCode), action == GLFW.GLFW_REPEAT, Screen.hasShiftDown()))
            callback.cancel();
    }
}
