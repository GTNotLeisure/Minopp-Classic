package com.hfstudio.minopp.gui;

import java.util.Map;
import java.util.WeakHashMap;

import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.render.TableCardArt;
import com.hfstudio.minopp.render.TableCardMesh;
import com.hfstudio.minopp.render.CardMesh;
import com.hfstudio.minopp.render.TablePileFrame;
import com.hfstudio.minopp.render.TablePileState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class TableCardRenderer {
    private static final Map<BlockEntityMinoTable, TableCardMesh.Cache> CARDS = new WeakHashMap<>();

    private TableCardRenderer() {
    }

    public static void draw(BlockEntityMinoTable table, double x, double y, double z) {
        draw(table, x, y, z, false);
    }

    public static void flights(BlockEntityMinoTable table, double x, double y, double z) {
        draw(table, x, y, z, true);
    }

    private static void draw(BlockEntityMinoTable table, double x, double y, double z, boolean flights) {
        CardThemes themes = CardThemes.INSTANCE;
        CardMesh mesh = flights ? TableCardMesh.flight(table.handMotion().poses(System.currentTimeMillis()),
                themes.selected().id(), TableCardArt.INSTANCE) : CARDS.computeIfAbsent(table, key -> new TableCardMesh.Cache())
                .update(table.tableCards(), themes.selected().id(), themes::themeFor, TableCardArt.INSTANCE, themes.resourceRevision());
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.enableLighting();
        float previousX = OpenGlHelper.lastBrightnessX, previousY = OpenGlHelper.lastBrightnessY;
        int light = table.getWorld().getCombinedLight(table.getPos().up(), 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 65535, light >>> 16);
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        for (CardMesh.Batch batch : mesh.batches()) {
            Minecraft.getMinecraft().getTextureManager().bindTexture(new ResourceLocation(batch.texture()));
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
            batch.emit((px, py, pz, u, v, color, nx, ny, nz) -> buffer.pos(px, py, pz).tex(u, v)
                    .color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).normal(nx, ny, nz).endVertex());
            Tessellator.getInstance().draw();
        }
        if (!flights && TablePileState.highlighted(table, Minecraft.getMinecraft().currentScreen == null)) {
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.depthMask(false);
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            TablePileFrame.draw((px, py, pz, color) -> buffer.pos(px, py, pz)
                    .color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).endVertex(), System.currentTimeMillis());
            Tessellator.getInstance().draw();
            GlStateManager.depthMask(true);
            GlStateManager.enableTexture2D();
        }
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousX, previousY);
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.popMatrix();
    }
}
