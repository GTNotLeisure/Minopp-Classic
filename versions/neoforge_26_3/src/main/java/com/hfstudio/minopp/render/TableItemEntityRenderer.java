package com.hfstudio.minopp.render;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.render.TableDropLayout.Offset;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

public class TableItemEntityRenderer extends EntityRenderer<ItemEntity, TableItemEntityRenderer.State> {
    private final ItemEntityRenderer nativeRenderer;

    public TableItemEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        nativeRenderer = new ItemEntityRenderer(context);
        shadowRadius = .15f;
        shadowStrength = .75f;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ItemEntity entity, State state, float partialTick) {
        nativeRenderer.extractRenderState(entity, state, partialTick);
        ItemStack stack = entity.getItem();
        if (stack.is(Mino.TABLE_ITEM.get())) state.kind = Kind.TABLE;
        else if (stack.is(Mino.HAND.get()) || stack.is(Mino.COUPON.get()))
            state.kind = FlatIconGraphics.isFast() ? Kind.FLAT_FAST : Kind.FLAT_FANCY;
        else state.kind = Kind.NATIVE;
        state.count = switch (state.kind) {
            case TABLE -> TableDropLayout.copies(stack.getCount());
            case FLAT_FANCY -> FlatDropLayout.copies(stack.getCount());
            case FLAT_FAST -> FlatDropLayout.fastCopies(stack.getCount());
            case NATIVE -> state.count;
        };
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.kind == Kind.NATIVE) {
            nativeRenderer.submit(state, pose, collector, camera);
            return;
        }
        if (state.item.isEmpty()) return;
        float bob = state.shouldBob ? Mth.sin(state.ageInTicks / 10 + state.bobOffset) * .1f + .1f : 0;
        pose.pushPose();
        float lift = switch (state.kind) {
            case TABLE -> .0625f;
            case FLAT_FANCY -> .125f;
            case FLAT_FAST, NATIVE -> 0;
        };
        pose.translate(0, bob + lift, 0);
        if (state.kind != Kind.FLAT_FAST) pose.rotate(Axis.YP, ItemEntity.getSpin(state.ageInTicks, state.bobOffset));
        for (int copy = 0; copy < state.count; copy++) {
            pose.pushPose();
            if (state.kind == Kind.FLAT_FAST) {
                var offset = FlatDropLayout.fastOffset(copy);
                pose.translate(offset.x(), offset.y(), offset.z());
                pose.rotateDegrees(Axis.YP, 180 - camera.yRot);
            } else if (state.kind == Kind.TABLE) {
                Offset offset = TableDropLayout.offset(copy);
                pose.translate(offset.x(), offset.y(), offset.z());
            } else {
                var offset = FlatDropLayout.offset(state.count, copy);
                pose.translate(offset.x(), offset.y(), offset.z());
            }
            state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            pose.popPose();
        }
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    public static class State extends ItemEntityRenderState {
        private Kind kind;
    }

    private enum Kind {
        NATIVE, TABLE, FLAT_FANCY, FLAT_FAST
    }
}
