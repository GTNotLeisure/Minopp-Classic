package com.hfstudio.minopp.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class TableCardGraphics {
    private TableCardGraphics() {
    }

    public static void draw(CardMesh mesh) {
        GlStateManager.enableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        for (CardMesh.Batch batch : mesh.batches()) {
            Minecraft.getMinecraft().getTextureManager().bindTexture(new ResourceLocation(batch.texture()));
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
            batch.emit((x, y, z, u, v, color, nx, ny, nz) -> buffer.pos(x, y, z).tex(u, v)
                    .color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).normal(nx, ny, nz).endVertex());
            Tessellator.getInstance().draw();
        }
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
    }
}
