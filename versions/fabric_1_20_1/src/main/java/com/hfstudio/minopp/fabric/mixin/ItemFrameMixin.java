package com.hfstudio.minopp.fabric.mixin;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.render.FlatIconGraphics;
import com.hfstudio.minopp.render.TableFramePose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ItemFrameRenderer.class)
public abstract class ItemFrameMixin {
    @Redirect(method = "render(Lnet/minecraft/world/entity/decoration/ItemFrame;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;renderStatic(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;IILcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;I)V"))
    private void minopp$item(ItemRenderer renderer, ItemStack item, ItemDisplayContext context, int light, int overlay,
                             PoseStack pose, MultiBufferSource buffers, Level level, int seed,
                             ItemFrame frame, float yaw, float partialTick, PoseStack framePose, MultiBufferSource frameBuffers, int frameLight) {
        boolean table = item.is(Mino.TABLE_ITEM.get());
        boolean icon = item.is(Mino.HAND.get()) || item.is(Mino.COUPON.get());
        if (!table && !icon) {
            renderer.renderStatic(item, context, light, overlay, pose, buffers, level, seed);
            return;
        }
        pose.pushPose();
        pose.translate(TableFramePose.x(frame.getRotation()) * 2, TableFramePose.y(frame.getRotation()) * 2, 0);
        if (icon && FlatIconGraphics.isFast())
            FlatIconGraphics.draw(item, renderer.getModel(item, level, null, seed), context, pose, buffers, light);
        else renderer.renderStatic(item, context, light, overlay, pose, buffers, level, seed);
        pose.popPose();
    }
}
