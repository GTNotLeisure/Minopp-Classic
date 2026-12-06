package com.hfstudio.minopp.render;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.render.TableDropLayout.Offset;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class TableItemEntityRendererBase extends EntityRenderer<ItemEntity> {
    private final ItemEntityRenderer nativeRenderer;
    private final ItemRenderer items;

    public TableItemEntityRendererBase(EntityRendererProvider.Context context) {
        super(context);
        nativeRenderer = new ItemEntityRenderer(context);
        items = context.getItemRenderer();
        shadowRadius = .15f;
        shadowStrength = .75f;
    }

    @Override
    public ResourceLocation getTextureLocation(ItemEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(ItemEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        ItemStack stack = entity.getItem();
        boolean table = stack.is(Mino.TABLE_ITEM.get());
        boolean flat = stack.is(Mino.HAND.get()) || stack.is(Mino.COUPON.get());
        if (!table && !flat) {
            nativeRenderer.render(entity, yaw, partialTick, pose, buffers, light);
            return;
        }
        BakedModel model = items.getModel(stack, entity.level(), null, entity.getId());
        boolean fast = flat && FlatIconGraphics.isFast();
        float bob = Mth.sin((entity.getAge() + partialTick) / 10 + entity.bobOffs) * .1f + .1f;
        pose.pushPose();
        pose.translate(0, bob + (fast ? 0 : .25f * model.getTransforms().getTransform(ItemDisplayContext.GROUND).scale.y()), 0);
        if (!fast) pose.mulPose(Axis.YP.rotation(entity.getSpin(partialTick)));
        float billboard = fast ? 180 - Minecraft.getInstance().gameRenderer.getMainCamera().getYRot() : 0;
        int copies = fast ? FlatDropLayout.fastCopies(stack.getCount())
                : table ? TableDropLayout.copies(stack.getCount()) : FlatDropLayout.copies(stack.getCount());
        for (int copy = 0; copy < copies; copy++) {
            pose.pushPose();
            if (fast) {
                var offset = FlatDropLayout.fastOffset(copy);
                pose.translate(offset.x(), offset.y(), offset.z());
                pose.mulPose(Axis.YP.rotationDegrees(billboard));
                FlatIconGraphics.draw(stack, model, ItemDisplayContext.GROUND, pose, buffers, light);
            } else if (table) {
                Offset offset = TableDropLayout.offset(copy);
                pose.translate(offset.x(), offset.y(), offset.z());
            } else {
                var offset = FlatDropLayout.offset(copies, copy);
                pose.translate(offset.x(), offset.y(), offset.z());
            }
            if (!fast)
                items.render(stack, ItemDisplayContext.GROUND, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, model);
            pose.popPose();
        }
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }
}
