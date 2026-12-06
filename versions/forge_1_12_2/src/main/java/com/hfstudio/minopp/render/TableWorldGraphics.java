package com.hfstudio.minopp.render;

import java.nio.FloatBuffer;

import com.hfstudio.minopp.gui.RevealedWorldTargets;
import com.hfstudio.minopp.gui.ColorPickerRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.text.ITextComponent;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.vector.Matrix4f;

public class TableWorldGraphics {
    private static final FloatBuffer CAMERA = BufferUtils.createFloatBuffer(16);
    private static final Matrix4f VIEW = new Matrix4f(), INVERSE = new Matrix4f();

    private TableWorldGraphics() {
    }

    public static void draw(TableWorldView view, double x, double y, double z) {
        if (view == TableWorldView.EMPTY) return;
        if (!captureCamera()) return;
        float lightX = OpenGlHelper.lastBrightnessX, lightY = OpenGlHelper.lastBrightnessY;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        begin();
        revealed(view.revealed());
        label(view.topLabel(), 1.5f, 1.11f, 1.5f, .009f, 0xFFFFFFFF, true);
        EffectGraphics.draw(view.effects());
        GlStateManager.depthMask(false);
        mesh(view.scene().trail());
        GlStateManager.depthMask(true);
        mesh(view.scene().arrows());
        end(lightX, lightY);
        GlStateManager.popMatrix();
    }

    public static void markers(float partialTick) {
        var markers = TableWorldView.markers(partialTick);
        if (markers.isEmpty() || !captureCamera()) return;
        var camera = Minecraft.getMinecraft().getRenderManager();
        float lightX = OpenGlHelper.lastBrightnessX, lightY = OpenGlHelper.lastBrightnessY;
        begin();
        for (var marker : markers) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(marker.x() - camera.viewerPosX, marker.y() - camera.viewerPosY, marker.z() - camera.viewerPosZ);
            var scene = marker.scene();
            GlStateManager.depthMask(true);
            mesh(scene.arrows());
            if (scene.flash() > 0) {
                var head = scene.head();
                int color = (int) (255 * scene.flash()) << 24 | marker.color() & 0xFFFFFF;
                float scale = Math.min(.018f, 1.8f / Math.max(1, Minecraft.getMinecraft().fontRenderer.getStringWidth(marker.label().getFormattedText())));
                label(marker.label(), head.x(), head.y() + .8f, head.z(), scale, color, false);
            }
            GlStateManager.popMatrix();
        }
        end(lightX, lightY);
    }

    private static boolean captureCamera() {
        CAMERA.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, CAMERA);
        VIEW.load(CAMERA);
        if (Matrix4f.invert(VIEW, INVERSE) == null) return false;
        INVERSE.m30 = INVERSE.m31 = INVERSE.m32 = 0;
        CAMERA.clear();
        INVERSE.store(CAMERA);
        CAMERA.flip();
        return true;
    }

    private static void begin() {
        GlStateManager.enableDepth();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
    }

    private static void end(float lightX, float lightY) {
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
        GlStateManager.enableTexture2D();
        GlStateManager.enableLighting();
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
        GlStateManager.color(1, 1, 1, 1);
    }

    private static void mesh(WorldMesh mesh) {
        BufferBuilder out = Tessellator.getInstance().getBuffer();
        out.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        mesh.emit((x, y, z, color) -> out.pos(x, y, z).color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).endVertex());
        Tessellator.getInstance().draw();
    }

    private static void revealed(RevealedWorldTargets.Scene scene) {
        RevealedWorldTargets.Scene visible = RevealedWorldTargets.LOCAL.project(scene, ColorPickerRenderer.projection(Minecraft.getMinecraft()));
        if (visible.markers().isEmpty()) return;
        GlStateManager.depthMask(false);
        BufferBuilder out = Tessellator.getInstance().getBuffer();
        for (float lineWidth : new float[]{1, 2}) {
            GlStateManager.glLineWidth(lineWidth);
            out.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
            RevealedWorldTargets.LOCAL.lines(visible, (x0, y0, z0, x1, y1, z1, color, width) -> {
                if (width != lineWidth) return;
                out.pos(x0, y0, z0).color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).endVertex();
                out.pos(x1, y1, z1).color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).endVertex();
            });
            Tessellator.getInstance().draw();
        }
        GlStateManager.glLineWidth(1);
        GlStateManager.depthMask(true);
    }

    private static void label(ITextComponent component, float x, float y, float z, float scale, int color, boolean layered) {
        Minecraft mc = Minecraft.getMinecraft();
        String text = component.getFormattedText();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.multMatrix(CAMERA);
        GlStateManager.scale(scale, -scale, layered ? -scale : scale);
        int half = mc.fontRenderer.getStringWidth(text) / 2;
        GlStateManager.depthMask(false);
        GlStateManager.disableDepth();
        BufferBuilder out = Tessellator.getInstance().getBuffer();
        out.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        int alpha = layered ? (int) ((mc.gameSettings.chatOpacity * .25f + .1f) * 255) : (int) ((color >>> 24) * .4f);
        int border = layered ? 1 : 2, top = layered ? -1 : 0, bottom = layered ? 8 : mc.fontRenderer.FONT_HEIGHT;
        out.pos(-half - border, top, 0).color(0, 0, 0, alpha).endVertex();
        out.pos(-half - border, bottom, 0).color(0, 0, 0, alpha).endVertex();
        int right = layered ? half + border : -half + mc.fontRenderer.getStringWidth(text) + border;
        out.pos(right, bottom, 0).color(0, 0, 0, alpha).endVertex();
        out.pos(right, top, 0).color(0, 0, 0, alpha).endVertex();
        Tessellator.getInstance().draw();
        GlStateManager.enableTexture2D();
        if (layered) mc.fontRenderer.drawString(text, -half, 0, 0x20FFFFFF);
        else mc.fontRenderer.drawStringWithShadow(text, -half, 0, color);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        if (layered) mc.fontRenderer.drawString(text, -half, 0, color);
        GlStateManager.disableTexture2D();
        GlStateManager.popMatrix();
    }
}
