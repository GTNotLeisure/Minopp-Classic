package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.gui.ui.RoundedRect;
import com.hfstudio.minopp.gui.ui.Ring;
import com.hfstudio.minopp.gui.ui.TableBackdrop;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

public class TableGraphics {

    private TableGraphics() {
    }

    public static void roundRect(int x, int y, int right, int bottom, int radius, int topColor, int bottomColor) {
        begin();
        GlStateManager.disableTexture2D();
        var tessellator = Tessellator.getInstance();
        var buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        RoundedRect.draw((px, py, c) -> buffer.pos(px, py, 0)
                .color(c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24).endVertex(), x, y, right, bottom, radius, topColor, bottomColor);
        tessellator.draw();
        GlStateManager.enableTexture2D();
        end();
    }

    public static void ring(float x, float y, float inner, float outer, int color) {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        var buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        Ring.draw((px, py, tint) -> buffer.pos(px, py, 0).color(tint >> 16 & 255, tint >> 8 & 255, tint & 255, tint >>> 24).endVertex(),
                x, y, inner, outer, color);
        Tessellator.getInstance().draw();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    public static void backdrop(int width, int height, int mouseX, int mouseY) {
        begin();
        GlStateManager.disableCull();
        GlStateManager.disableTexture2D();
        var tessellator = Tessellator.getInstance();
        var buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        TableBackdrop.draw((px, py, c) -> buffer.pos(px, py, 0)
                .color(c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24).endVertex(), width, height, mouseX, mouseY, System.currentTimeMillis());
        tessellator.draw();
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
        end();
    }

    private static void begin() {
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
    }

    private static void end() {
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
    }
}
