package com.hfstudio.minopp.fabric.mixin;

import com.hfstudio.minopp.gui.ControlBindings;
import com.hfstudio.minopp.gui.WorldHandClient;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseInputMixin {
    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void minopp$button(long window, int button, int action, int modifiers, CallbackInfo callback) {
        if (Minecraft.getInstance().screen != null || action != GLFW.GLFW_PRESS) return;
        boolean handled = WorldHandClient.action(ControlBindings.mouse(button), false, Screen.hasShiftDown());
        if (!handled && button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) handled = WorldHandClient.rightClick();
        if (handled) callback.cancel();
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void minopp$scroll(long window, double horizontal, double vertical, CallbackInfo callback) {
        if (Minecraft.getInstance().screen == null && WorldHandClient.scroll(vertical)) callback.cancel();
    }
}
