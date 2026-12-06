package com.hfstudio.minopp.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;

public class ColorPickerGraphics {
    private ColorPickerGraphics() {
    }

    public static void draw(ColorPickerMesh mesh, PoseStack pose, MultiBufferSource buffers) {
        Matrix4f matrix = pose.last().pose();
        VertexConsumer out = buffers.getBuffer(ColorPickerPipeline.FILL);
        mesh.quads((x, y, z, color) -> {
            out.vertex(matrix, x, y, z).color(color).endVertex();
        });
        if (!mesh.hasOutline()) return;
        VertexConsumer lines = buffers.getBuffer(ColorPickerPipeline.OUTLINE);
        mesh.lines((x0, y0, z0, x1, y1, z1, color) -> {
            float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
            float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            emitLine(lines, pose.last(), x0, y0, z0, color, dx / length, dy / length, dz / length);
            emitLine(lines, pose.last(), x1, y1, z1, color, dx / length, dy / length, dz / length);
        });
    }

    private static void emitLine(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, int color,
                                 float nx, float ny, float nz) {
        out.vertex(pose.pose(), x, y, z).color(color).normal(pose.normal(), nx, ny, nz).endVertex();
    }
}
