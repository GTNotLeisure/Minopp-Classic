package com.hfstudio.minopp.render;

import com.hfstudio.minopp.block.MinoTableEntity;
import com.hfstudio.minopp.gui.CardModels;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class TableRenderer implements BlockEntityRenderer<MinoTableEntity> {

    private final ItemRenderer items;

    public TableRenderer(Context context) {
        items = context.getItemRenderer();
    }

    @Override
    public void render(MinoTableEntity table, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (table.topModel() == 0) return;
        DisplayConfig config = DisplayConfig.FILE.instance();
        ItemStack card = CardModels.stack(CardModels.themedId(table.topModel(), config.cardTheme.ordinal()));
        int layers = config.tableEffects ? table.deckLayers() : 0;
        for (int i = 0; i <= layers; i++) {
            boolean discard = i == 0;
            pose.pushPose();
            pose.translate(discard ? 1.75 : 1.25, 0.946 + i * 0.005, 1.5);
            pose.mulPose(Axis.XP.rotationDegrees(discard ? -90 : 90));
            pose.scale(0.55F, 0.55F, 0.55F);
            items.renderStatic(card, ItemDisplayContext.FIXED, light, overlay, pose, buffers, table.getLevel(), 0);
            pose.popPose();
        }
    }
}
