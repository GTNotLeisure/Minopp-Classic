package com.hfstudio.minopp.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;

public class EffectVertices {
    private EffectVertices() {
    }

    public static void draw(EffectMesh mesh, PoseStack pose, MultiBufferSource buffers) {
        for (EffectMesh.Batch batch : mesh.batches()) {
            var type = EffectPipeline.type(batch);
            var out = buffers.getBuffer(type);
            batch.emit((x, y, z, u, v, color) -> {
                out.vertex(pose.last().pose(), x, y, z).color(color);
                if (batch.texture() != null) out.uv(u, v);
                out.endVertex();
            });
            WorldBuffers.flush(buffers, type);
        }
    }
}
