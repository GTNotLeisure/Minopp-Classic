package com.hfstudio.minopp.render;

import com.hfstudio.minopp.block.MinoTableEntity;
import com.hfstudio.minopp.gui.CardModels;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

public class TableRenderer implements BlockEntityRenderer<MinoTableEntity, TableRenderer.State> {

    private final ItemModelResolver items;

    public TableRenderer(Context context) {
        items = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        private final ItemStackRenderState card = new ItemStackRenderState();
        private int deckLayers;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MinoTableEntity table, State state, float partialTick, Vec3 camera, CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(table, state, partialTick, camera, breaking);
        state.card.clear();
        DisplayConfig config = DisplayConfig.FILE.instance();
        state.deckLayers = config.tableEffects ? table.deckLayers() : 0;
        if (table.topModel() != 0)
            items.updateForTopItem(state.card, CardModels.stack(CardModels.themedId(table.topModel(), config.cardTheme.ordinal())),
                    ItemDisplayContext.FIXED, table.getLevel(), null, 0);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.card.isEmpty()) return;
        for (int i = 0; i <= state.deckLayers; i++) {
            boolean discard = i == 0;
            pose.pushPose();
            pose.translate(discard ? 1.75 : 1.25, 0.946 + i * 0.005, 1.5);
            pose.rotateDegrees(Axis.XP, discard ? -90 : 90);
            pose.scale(0.55F, 0.55F, 0.55F);
            state.card.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }
}
