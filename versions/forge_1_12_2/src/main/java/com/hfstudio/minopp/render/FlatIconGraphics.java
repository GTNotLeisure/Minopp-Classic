package com.hfstudio.minopp.render;

import com.hfstudio.minopp.Mino;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.ForgeHooksClient;
import org.lwjgl.opengl.GL11;

public class FlatIconGraphics {
    private static final FlatIconQuads MODELS = new FlatIconQuads();

    private FlatIconGraphics() {
    }

    public static boolean isFast() {
        return !Minecraft.getMinecraft().gameSettings.fancyGraphics;
    }

    public static void draw(ItemStack stack, IBakedModel model, TransformType context) {
        GlStateManager.pushMatrix();
        IBakedModel transformed = ForgeHooksClient.handleCameraTransforms(model, context, false);
        GlStateManager.translate(-.5f, -.5f, -.5f);
        if (context == TransformType.GROUND) {
            GlStateManager.translate(1, .25f, 1.0109375f);
            GlStateManager.rotate(180, 0, 1, 0);
        } else GlStateManager.translate(0, 0, .0109375f);
        GlStateManager.disableBlend();
        BufferBuilder vertices = Tessellator.getInstance().getBuffer();
        vertices.begin(GL11.GL_QUADS, DefaultVertexFormats.ITEM);
        Minecraft.getMinecraft().getRenderItem().renderQuads(vertices, MODELS.get(stack.getItem() == Mino.HAND, transformed), -1, stack);
        Tessellator.getInstance().draw();
        GlStateManager.popMatrix();
    }
}
