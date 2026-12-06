package com.hfstudio.minopp.fabric.mixin;

import com.hfstudio.minopp.config.Prefs;
import com.hfstudio.minopp.render.TableScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class HudMixin {
    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
    private void minopp$hotbar(CallbackInfo callback) {
        if (Prefs.get("classicInteraction").value() == 0
                && Minecraft.getInstance().screen instanceof TableScreen screen && screen.isHandPanel())
            callback.cancel();
    }
}
