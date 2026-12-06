package com.hfstudio.minopp.fabric.mixin;

import com.hfstudio.minopp.Mino;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class HandRenderMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void minopp$hand(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
                             float swing, ItemStack stack, float equip, PoseStack pose, MultiBufferSource buffers,
                             int light, CallbackInfo callback) {
        if (stack.is(Mino.HAND.get())) callback.cancel();
    }
}
