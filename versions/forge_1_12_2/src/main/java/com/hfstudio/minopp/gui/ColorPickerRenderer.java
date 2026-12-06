package com.hfstudio.minopp.gui;

import java.nio.FloatBuffer;
import java.util.Map;
import java.util.WeakHashMap;

import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.render.ColorPickerGeometry;
import com.hfstudio.minopp.render.ColorPickerMesh;
import com.hfstudio.minopp.render.ColorPickerMesh.Projection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

public class ColorPickerRenderer {
    private static final Map<BlockEntityMinoTable, ColorPickerGeometry> PICKERS = new WeakHashMap<>();
    private static final FloatBuffer MODEL = BufferUtils.createFloatBuffer(16);
    private static final FloatBuffer PROJECTION = BufferUtils.createFloatBuffer(16);

    private ColorPickerRenderer() {
    }

    public static void draw(BlockEntityMinoTable table, double x, double y, double z) {
        Minecraft mc = Minecraft.getMinecraft();
        ColorPickerInput input = ColorPickerInput.activeAt(table.getPos().toLong());
        ColorChoice choice = input == null || mc.player == null ? table.colorChoice() : input.choice(mc.player.getUniqueID());
        ColorPickerMesh mesh = PICKERS.computeIfAbsent(table, key -> new ColorPickerGeometry())
                .update(choice, input == null ? table.colorChoiceSince() : input.openedAt());
        if (mesh == null) return;
        float lightX = OpenGlHelper.lastBrightnessX, lightY = OpenGlHelper.lastBrightnessY;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        if (input != null) mesh.project(input, projection(mc));
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        mesh.quads((px, py, pz, color) -> vertex(buffer, px, py, pz, color));
        Tessellator.getInstance().draw();
        if (mesh.hasOutline()) {
            GlStateManager.glLineWidth(2);
            buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
            mesh.lines((x0, y0, z0, x1, y1, z1, color) -> {
                vertex(buffer, x0, y0, z0, color);
                vertex(buffer, x1, y1, z1, color);
            });
            Tessellator.getInstance().draw();
            GlStateManager.glLineWidth(1);
        }
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
        GlStateManager.enableTexture2D();
        GlStateManager.enableLighting();
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.popMatrix();
    }

    private static void vertex(BufferBuilder out, float x, float y, float z, int color) {
        out.pos(x, y, z).color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).endVertex();
    }

    public static void projectPile(BlockEntityMinoTable table, double x, double y, double z) {
        TablePileInput input = TablePileInput.activeAt(table.getPos().toLong());
        if (input == null || !table.tableCards().active()) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        input.project(projection(Minecraft.getMinecraft()));
        GlStateManager.popMatrix();
    }

    public static Projection projection(Minecraft mc) {
        MODEL.clear();
        PROJECTION.clear();
        GlStateManager.getFloat(GL11.GL_MODELVIEW_MATRIX, MODEL);
        GlStateManager.getFloat(GL11.GL_PROJECTION_MATRIX, PROJECTION);
        ScaledResolution size = new ScaledResolution(mc);
        return (x, y, z) -> {
            float vx = MODEL.get(0) * x + MODEL.get(4) * y + MODEL.get(8) * z + MODEL.get(12);
            float vy = MODEL.get(1) * x + MODEL.get(5) * y + MODEL.get(9) * z + MODEL.get(13);
            float vz = MODEL.get(2) * x + MODEL.get(6) * y + MODEL.get(10) * z + MODEL.get(14);
            float vw = MODEL.get(3) * x + MODEL.get(7) * y + MODEL.get(11) * z + MODEL.get(15);
            float px = PROJECTION.get(0) * vx + PROJECTION.get(4) * vy + PROJECTION.get(8) * vz + PROJECTION.get(12) * vw;
            float py = PROJECTION.get(1) * vx + PROJECTION.get(5) * vy + PROJECTION.get(9) * vz + PROJECTION.get(13) * vw;
            float pz = PROJECTION.get(2) * vx + PROJECTION.get(6) * vy + PROJECTION.get(10) * vz + PROJECTION.get(14) * vw;
            float pw = PROJECTION.get(3) * vx + PROJECTION.get(7) * vy + PROJECTION.get(11) * vz + PROJECTION.get(15) * vw;
            if (pw <= 0 || pz < -pw || pz > pw) return null;
            return new ColorPickerMesh.ScreenPoint((px / pw + 1) * mc.displayWidth / (2 * size.getScaleFactor()),
                    (1 - py / pw) * mc.displayHeight / (2 * size.getScaleFactor()));
        };
    }
}
