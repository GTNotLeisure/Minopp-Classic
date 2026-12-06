package com.hfstudio.minopp.render;

import com.hfstudio.minopp.gui.ui.RoundedRect;
import com.hfstudio.minopp.gui.ui.Ring;
import com.hfstudio.minopp.gui.ui.TableBackdrop;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

public class TableGraphics {
    public static final RenderPipeline GUI_UNCULLED_PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("minopp", "pipeline/gui_unculled"))
            .withCull(false).build();

    private TableGraphics() {
    }

    public static void roundRect(GuiGraphicsExtractor graphics, int x, int y, int right, int bottom, int radius, int topColor, int bottomColor) {
        if (right <= x || bottom <= y) return;
        var pose = new Matrix3x2f(graphics.pose());
        var scissor = graphics.scissorStack.peek();
        var bounds = new ScreenRectangle(x, y, right - x, bottom - y).transformMaxBounds(pose);
        graphics.guiRenderState.addGuiElement(new Frame(pose, x, y, right, bottom, radius, topColor, bottomColor,
                scissor,
                scissor == null ? bounds : bounds.intersection(scissor)));
    }

    private record Frame(Matrix3x2f pose, int x, int y, int right, int bottom, int radius, int topColor,
                         int bottomColor,
                         ScreenRectangle scissorArea,
                         ScreenRectangle bounds) implements GuiElementRenderState {
        @Override
        public RenderPipeline pipeline() {
            return RenderPipelines.GUI;
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }

        @Override
        public void buildVertices(VertexConsumer out) {
            RoundedRect.draw((px, py, color) -> out.addVertexWith2DPose(pose, px, py).setColor(color),
                    x, y, right, bottom, radius, topColor, bottomColor);
        }
    }

    public static void ring(GuiGraphicsExtractor graphics, float x, float y, float inner, float outer, int color) {
        if ((color >>> 24) == 0) return;
        var pose = new Matrix3x2f(graphics.pose());
        var scissor = graphics.scissorStack.peek();
        int left = (int) Math.floor(x - outer), top = (int) Math.floor(y - outer);
        int size = (int) Math.ceil(outer * 2) + 2;
        var bounds = new ScreenRectangle(left, top, size, size).transformMaxBounds(pose);
        graphics.guiRenderState.addGuiElement(new Halo(pose, x, y, inner, outer, color, scissor,
                scissor == null ? bounds : bounds.intersection(scissor)));
    }

    private record Halo(Matrix3x2f pose, float x, float y, float inner, float outer, int color,
                        ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
        @Override
        public RenderPipeline pipeline() {
            return GUI_UNCULLED_PIPELINE;
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }

        @Override
        public void buildVertices(VertexConsumer out) {
            Ring.draw((px, py, tint) -> out.addVertexWith2DPose(pose, px, py).setColor(tint), x, y, inner, outer, color);
        }
    }

    public static void backdrop(GuiGraphicsExtractor graphics, int width, int height, int mouseX, int mouseY) {
        var pose = new Matrix3x2f(graphics.pose());
        var bounds = new ScreenRectangle(0, 0, width, height).transformMaxBounds(pose);
        var scissor = graphics.scissorStack.peek();
        graphics.guiRenderState.addGuiElement(new Background(pose, width, height, mouseX, mouseY, System.currentTimeMillis(),
                scissor, scissor == null ? bounds : bounds.intersection(scissor)));
    }

    private record Background(Matrix3x2f pose, int width, int height, int mouseX, int mouseY, long time,
                              ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
        @Override
        public RenderPipeline pipeline() {
            return GUI_UNCULLED_PIPELINE;
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }

        @Override
        public void buildVertices(VertexConsumer out) {
            TableBackdrop.draw((x, y, color) -> out.addVertexWith2DPose(pose, x, y).setColor(color), width, height, mouseX, mouseY, time);
        }
    }
}
