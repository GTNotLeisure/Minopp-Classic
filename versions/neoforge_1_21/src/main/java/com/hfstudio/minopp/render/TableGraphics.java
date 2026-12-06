package com.hfstudio.minopp.render;

import com.hfstudio.minopp.gui.ui.RoundedRect;
import com.hfstudio.minopp.gui.ui.Ring;
import com.hfstudio.minopp.gui.ui.TableBackdrop;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;

public class TableGraphics {

    private TableGraphics() {
    }

    public static void roundRect(GuiGraphics graphics, int x, int y, int right, int bottom, int radius, int topColor, int bottomColor) {
        if (right <= x || bottom <= y) return;
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        var matrix = graphics.pose().last().pose();
        var buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        RoundedRect.draw((px, py, color) -> buffer.addVertex(matrix, px, py, 0).setColor(color), x, y, right, bottom, radius, topColor, bottomColor);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.disableBlend();
    }

    public static void ring(GuiGraphics graphics, float x, float y, float inner, float outer, int color) {
        if ((color >>> 24) == 0) return;
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        var matrix = graphics.pose().last().pose();
        var buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Ring.draw((px, py, tint) -> buffer.addVertex(matrix, px, py, 0).setColor(tint), x, y, inner, outer, color);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    public static void backdrop(GuiGraphics graphics, int width, int height, int mouseX, int mouseY) {
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        var matrix = graphics.pose().last().pose();
        var buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        TableBackdrop.draw((x, y, color) -> buffer.addVertex(matrix, x, y, 0).setColor(color), width, height, mouseX, mouseY, System.currentTimeMillis());
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
}
