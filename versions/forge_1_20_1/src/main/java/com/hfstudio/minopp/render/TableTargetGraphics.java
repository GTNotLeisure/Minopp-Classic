package com.hfstudio.minopp.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;

public class TableTargetGraphics {
    private TableTargetGraphics() {
    }

    public static void line(PoseStack pose, MultiBufferSource buffers, float x0, float y0, float z0,
                            float x1, float y1, float z1, int color, float width) {
        VertexConsumer out = buffers.getBuffer(width == 1 ? ColorPickerPipeline.TARGET_OUTLINE : ColorPickerPipeline.TARGET_HOVER);
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        vertex(out, pose, x0, y0, z0, color, dx / length, dy / length, dz / length);
        vertex(out, pose, x1, y1, z1, color, dx / length, dy / length, dz / length);
    }

    private static void vertex(VertexConsumer out, PoseStack pose, float x, float y, float z, int color,
                               float nx, float ny, float nz) {
        out.vertex(pose.last().pose(), x, y, z).color(color).normal(pose.last().normal(), nx, ny, nz).endVertex();
    }
}
