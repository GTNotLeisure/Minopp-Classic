package com.hfstudio.minopp.render;

import com.hfstudio.minopp.gui.SettingsResources;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class TableCardGraphics {
    private TableCardGraphics() {
    }

    public static void background(PoseStack pose, MultiBufferSource buffers, float x0, float y0, float x1, float y1, int color) {
        var out = buffers.getBuffer(RenderType.textBackgroundSeeThrough());
        var matrix = pose.last().pose();
        out.addVertex(matrix, x0, y0, 0).setColor(color).setLight(0xF000F0);
        out.addVertex(matrix, x0, y1, 0).setColor(color).setLight(0xF000F0);
        out.addVertex(matrix, x1, y1, 0).setColor(color).setLight(0xF000F0);
        out.addVertex(matrix, x1, y0, 0).setColor(color).setLight(0xF000F0);
    }

    public static void draw(WorldMesh mesh, PoseStack pose, MultiBufferSource buffers, boolean depthWrite) {
        var out = buffers.getBuffer(depthWrite ? ColorPickerPipeline.FILL : ColorPickerPipeline.PILE_FRAME);
        mesh.emit((x, y, z, color) -> out.addVertex(pose.last().pose(), x, y, z).setColor(color));
    }

    public static void draw(CardMesh mesh, PoseStack pose, MultiBufferSource buffers, int light) {
        var matrix = pose.last().pose();
        for (CardMesh.Batch batch : mesh.batches()) {
            RenderType type = CardPipeline.type(SettingsResources.id(batch.texture()));
            VertexConsumer out = buffers.getBuffer(type);
            batch.emit((x, y, z, u, v, color, nx, ny, nz) -> {
                out.addVertex(matrix, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose.last(), nx, ny, nz);
            });
            WorldBuffers.flush(buffers, type);
        }
    }

    public static void frame(PoseStack pose, MultiBufferSource buffers, long now) {
        VertexConsumer out = buffers.getBuffer(ColorPickerPipeline.PILE_FRAME);
        TablePileFrame.draw((x, y, z, color) -> out.addVertex(pose.last().pose(), x, y, z).setColor(color), now);
    }
}
