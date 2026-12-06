package com.hfstudio.minopp.fabric.mixin;

import com.hfstudio.minopp.gui.WorldHandClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class UseItemMixin {
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void minopp$use(CallbackInfo callback) {
        if (Minecraft.getInstance().gui.screen() == null && WorldHandClient.use()) callback.cancel();
    }
}
