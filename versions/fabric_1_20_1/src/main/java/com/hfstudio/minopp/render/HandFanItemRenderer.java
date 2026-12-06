package com.hfstudio.minopp.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class HandFanItemRenderer extends BlockEntityWithoutLevelRenderer {
    public HandFanItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }


    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND && context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
            Minecraft client = Minecraft.getInstance();
            TableItemModel model = (TableItemModel) client.getItemRenderer().getItemModelShaper().getItemModel(stack);
            pose.pushPose();
            pose.translate(.5f, .5f, .5f);
            client.getItemRenderer().render(stack, context, false, pose, buffers, light, overlay, model.original());
            pose.popPose();
            return;
        }
        CardMesh mesh = HandFanRenderer.capture(stack, context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND);
        if (mesh.batches().isEmpty()) return;
        if (buffers instanceof WorldBuffers) {
            TableCardGraphics.draw(mesh, pose, buffers, light);
            return;
        }
        BufferSource source = buffers instanceof BufferSource nativeSource ? nativeSource
                : Minecraft.getInstance().renderBuffers().bufferSource();
        try (WorldBuffers ordered = new WorldBuffers(buffers, source)) {
            TableCardGraphics.draw(mesh, pose, ordered, light);
        }
    }
}
