package com.hfstudio.minopp.fabric.mixin;

import com.hfstudio.minopp.gui.ControlBindings;
import com.hfstudio.minopp.gui.SettingsKeys;
import com.hfstudio.minopp.gui.WorldHandClient;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseInputMixin {
    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void minopp$button(long window, MouseButtonInfo event, int action, CallbackInfo callback) {
        if (Minecraft.getInstance().gui.screen() != null || action != InputConstants.PRESS) return;
        int button = SettingsKeys.mouseButton(event.button());
        boolean shift = InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
        boolean handled = WorldHandClient.action(ControlBindings.mouse(button), false, shift);
        if (!handled && button == 1) handled = WorldHandClient.rightClick();
        if (handled) callback.cancel();
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void minopp$scroll(long window, double horizontal, double vertical, CallbackInfo callback) {
        if (Minecraft.getInstance().gui.screen() == null && WorldHandClient.scroll(vertical)) callback.cancel();
    }
}
