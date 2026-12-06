package com.hfstudio.minopp.render;

import com.hfstudio.minopp.render.EffectScene.Mesh;
import com.hfstudio.minopp.render.EffectScene.Text;
import com.hfstudio.minopp.render.EffectScene.Facing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class EffectGraphics implements EffectScene.Canvas {
    private EffectGraphics() {
    }

    public static void draw(EffectScene scene) {
        GlStateManager.enableAlpha();
        scene.draw(new EffectGraphics());
    }

    @Override
    public void mesh(Mesh mesh) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(mesh.x(), mesh.y(), mesh.z());
        if (mesh.facing() == Facing.CAMERA) billboard();
        else if (mesh.facing() == Facing.HORIZONTAL)
            GlStateManager.rotate(-Minecraft.getMinecraft().getRenderManager().playerViewY, 0, 1, 0);
        for (EffectMesh.Batch batch : mesh.geometry().batches()) {
            GlStateManager.depthMask(batch.depthWrite());
            if (batch.texture() == null) GlStateManager.disableTexture2D();
            else {
                GlStateManager.enableTexture2D();
                Minecraft.getMinecraft().getTextureManager().bindTexture(new ResourceLocation(batch.texture()));
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            }
            BufferBuilder out = Tessellator.getInstance().getBuffer();
            out.begin(GL11.GL_QUADS, batch.texture() == null ? DefaultVertexFormats.POSITION_COLOR : DefaultVertexFormats.POSITION_TEX_COLOR);
            batch.emit((x, y, z, u, v, color) -> {
                out.pos(x, y, z);
                if (batch.texture() != null) out.tex(u, v);
                out.color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).endVertex();
            });
            Tessellator.getInstance().draw();
        }
        GlStateManager.depthMask(true);
        GlStateManager.disableTexture2D();
        GlStateManager.popMatrix();
    }

    @Override
    public void text(Text text) {
        var font = Minecraft.getMinecraft().fontRenderer;
        GlStateManager.pushMatrix();
        GlStateManager.translate(text.x(), text.y(), text.z());
        billboard();
        GlStateManager.rotate(text.tilt(), 0, 0, 1);
        GlStateManager.scale(text.scale(), -text.scale(), text.scale());
        GlStateManager.enableTexture2D();
        int left = -font.getStringWidth(text.value()) / 2;
        GlStateManager.pushMatrix();
        GlStateManager.translate(.9f, .9f, .3f);
        font.drawString(text.value(), left, -4, text.color() & 0xFF000000 | 0x2A1000);
        GlStateManager.popMatrix();
        font.drawString(text.value(), left, -4, text.color());
        GlStateManager.disableTexture2D();
        GlStateManager.popMatrix();
    }

    private static void billboard() {
        var camera = Minecraft.getMinecraft().getRenderManager();
        GlStateManager.rotate(-camera.playerViewY, 0, 1, 0);
        GlStateManager.rotate(camera.playerViewX, 1, 0, 0);
        GlStateManager.scale(-1, 1, 1);
    }
}
