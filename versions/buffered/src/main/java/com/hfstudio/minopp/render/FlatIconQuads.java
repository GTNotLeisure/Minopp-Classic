package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

public class FlatIconQuads {
    private final Entry[] models = new Entry[2];

    public List<BakedQuad> get(boolean hand, BakedModel source) {
        int slot = hand ? 0 : 1;
        Entry cached = models[slot];
        if (cached == null || cached.source() != source) {
            List<BakedQuad> quads = new ArrayList<>();
            RandomSource random = RandomSource.create(42);
            for (Direction side : Direction.values()) {
                random.setSeed(42);
                collect(source.getQuads(null, side, random), quads);
            }
            random.setSeed(42);
            collect(source.getQuads(null, null, random), quads);
            cached = new Entry(source, List.copyOf(quads));
            models[slot] = cached;
        }
        return cached.quads();
    }

    private static void collect(List<BakedQuad> source, List<BakedQuad> out) {
        for (BakedQuad quad : source) {
            if (quad.getDirection() != Direction.SOUTH) continue;
            int[] vertices = quad.getVertices().clone();
            int stride = vertices.length / 4;
            for (int vertex = 0; vertex < 4; vertex++) {
                vertices[vertex * stride + 2] = Float.floatToRawIntBits(.5f);
                vertices[vertex * stride + 7] = 0x007F00;
            }
            out.add(new BakedQuad(vertices, quad.getTintIndex(), Direction.UP, quad.getSprite(), quad.isShade()));
        }
    }

    private record Entry(BakedModel source, List<BakedQuad> quads) {
    }
}
