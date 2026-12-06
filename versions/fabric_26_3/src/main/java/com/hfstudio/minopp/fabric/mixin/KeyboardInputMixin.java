package com.hfstudio.minopp.fabric.mixin;

import com.hfstudio.minopp.gui.ControlBindings;
import com.hfstudio.minopp.gui.WorldHandClient;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardInputMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void minopp$key(long window, int action, KeyEvent event, CallbackInfo callback) {
        boolean shift = InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
        if (Minecraft.getInstance().gui.screen() == null && action != InputConstants.RELEASE
                && WorldHandClient.action(ControlBindings.key(event.key(), event.keycode()), action == InputConstants.REPEAT, shift))
            callback.cancel();
    }
}
