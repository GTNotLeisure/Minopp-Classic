package com.hfstudio.minopp.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class TableItemRendererBase extends BlockEntityWithoutLevelRenderer {
    public TableItemRendererBase() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft client = Minecraft.getInstance();
        TableItemModel model = (TableItemModel) client.getItemRenderer().getItemModelShaper().getItemModel(stack);
        if (buffers instanceof WorldBuffers ordered) {
            renderWoodAndCards(stack, pose, ordered, light, overlay, model);
            return;
        }
        BufferSource source = buffers instanceof BufferSource nativeSource ? nativeSource : client.renderBuffers().bufferSource();
        try (WorldBuffers ordered = new WorldBuffers(buffers, source)) {
            renderWoodAndCards(stack, pose, ordered, light, overlay, model);
        }
    }

    private static void renderWoodAndCards(ItemStack stack, PoseStack pose, WorldBuffers buffers, int light, int overlay, TableItemModel model) {
        pose.pushPose();
        pose.translate(.5f, .5f, .5f);
        buffers.drawNative(vertices -> Minecraft.getInstance().getItemRenderer()
                .render(stack, ItemDisplayContext.NONE, false, pose, vertices, light, overlay, model.original()));
        pose.popPose();
        TableCardGraphics.draw(TableDecorationRenderer.capture(), pose, buffers, light);
    }
}
