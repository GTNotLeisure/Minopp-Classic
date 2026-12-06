package com.hfstudio.minopp.render;

import com.hfstudio.minopp.Mino;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class FlatIconGraphics {
    private static final FlatIconQuads MODELS = new FlatIconQuads();

    private FlatIconGraphics() {
    }

    public static boolean isFast() {
        return !Minecraft.useFancyGraphics();
    }

    public static void draw(ItemStack stack, BakedModel model, ItemDisplayContext context,
                            PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        model.getTransforms().getTransform(context).apply(false, pose);
        BakedModel transformed = model;
        pose.translate(-.5f, -.5f, -.5f);
        if (context == ItemDisplayContext.GROUND) {
            pose.translate(1, .25f, 1.0109375f);
            pose.mulPose(Axis.YP.rotationDegrees(180));
        } else pose.translate(0, 0, .0109375f);
        Minecraft.getInstance().getItemRenderer().renderQuadList(pose, buffers.getBuffer(Sheets.cutoutBlockSheet()),
                MODELS.get(stack.is(Mino.HAND.get()), transformed), stack, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
