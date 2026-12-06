package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.util.EnumFacing;

public class FlatIconQuads {
    private final Entry[] models = new Entry[2];

    public List<BakedQuad> get(boolean hand, IBakedModel source) {
        int slot = hand ? 0 : 1;
        Entry cached = models[slot];
        if (cached == null || cached.source() != source) {
            List<BakedQuad> quads = new ArrayList<>();
            for (EnumFacing side : EnumFacing.values()) collect(source.getQuads(null, side, 0), quads);
            collect(source.getQuads(null, null, 0), quads);
            cached = new Entry(source, List.copyOf(quads));
            models[slot] = cached;
        }
        return cached.quads();
    }

    private static void collect(List<BakedQuad> source, List<BakedQuad> out) {
        for (BakedQuad quad : source) {
            if (quad.getFace() != EnumFacing.SOUTH) continue;
            int[] vertices = quad.getVertexData().clone();
            int stride = quad.getFormat().getIntegerSize();
            int normal = quad.getFormat().getNormalOffset();
            for (int vertex = 0; vertex < 4; vertex++) {
                vertices[vertex * stride + 2] = Float.floatToRawIntBits(.5f);
                if (normal >= 0) vertices[vertex * stride + normal / 4] = 0x007F00;
            }
            out.add(new BakedQuad(vertices, quad.getTintIndex(), EnumFacing.UP, quad.getSprite(),
                    quad.shouldApplyDiffuseLighting(), quad.getFormat()));
        }
    }

    private record Entry(IBakedModel source, List<BakedQuad> quads) {
    }
}
