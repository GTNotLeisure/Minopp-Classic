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
                out.addVertex(pose.last().pose(), x, y, z).setColor(color);
                if (batch.texture() != null) out.setUv(u, v);
            });
            WorldBuffers.flush(buffers, type);
        }
    }
}
