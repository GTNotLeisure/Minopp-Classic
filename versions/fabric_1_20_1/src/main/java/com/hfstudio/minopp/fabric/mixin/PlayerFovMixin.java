package com.hfstudio.minopp.fabric.mixin;

import com.hfstudio.minopp.gui.TurnAttention;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class PlayerFovMixin {
    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void minopp$fov(CallbackInfoReturnable<Float> callback) {
        callback.setReturnValue(callback.getReturnValueF() * TurnAttention.LOCAL.fov());
    }
}
