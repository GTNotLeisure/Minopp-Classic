package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.hfstudio.minopp.game.CardFace;

public class CardMesh {
    public record Artwork(String texture, int tint) {
        // A missing texture retains its source layer's position in the artwork list.
    }

    public interface Art {
        List<Artwork> layers(CardFace face, String theme);

        List<Artwork> back(CardFace face, boolean dark, String theme);

        SpriteContour contour(String texture);

        long revision();
    }

    @FunctionalInterface
    public interface VertexSink {
        void vertex(float x, float y, float z, float u, float v, int color, float nx, float ny, float nz);
    }

    public static class Batch {
        private final String texture;
        private final float[] data;

        private Batch(String texture, float[] data) {
            this.texture = texture;
            this.data = data;
        }

        public String texture() {
            return texture;
        }

        public void emit(VertexSink out) {
            for (int i = 0; i < data.length; i += 9)
                out.vertex(data[i], data[i + 1], data[i + 2], data[i + 3], data[i + 4], Float.floatToRawIntBits(data[i + 5]),
                        data[i + 6], data[i + 7], data[i + 8]);
        }
    }

    public static final CardMesh EMPTY = new CardMesh(List.of());
    private final List<Batch> batches;

    private CardMesh(List<Batch> batches) {
        this.batches = List.copyOf(batches);
    }

    public List<Batch> batches() {
        return batches;
    }

    public static class Builder {
        private final List<Map<String, Part>> levels = new ArrayList<>();

        public VertexSink vertices(int level, String texture) {
            while (levels.size() <= level) levels.add(new LinkedHashMap<>());
            return levels.get(level).computeIfAbsent(texture, Part::new);
        }

        public CardMesh build() {
            List<Batch> batches = new ArrayList<>();
            for (Map<String, Part> level : levels)
                for (Part part : level.values())
                    batches.add(new Batch(part.texture, Arrays.copyOf(part.data, part.size)));
            return batches.isEmpty() ? EMPTY : new CardMesh(batches);
        }
    }

    private static class Part implements VertexSink {
        private final String texture;
        private float[] data = new float[128];
        private int size;

        private Part(String texture) {
            this.texture = texture;
        }

        @Override
        public void vertex(float x, float y, float z, float u, float v, int color, float nx, float ny, float nz) {
            if (size + 9 > data.length) data = Arrays.copyOf(data, data.length * 2);
            data[size++] = x;
            data[size++] = y;
            data[size++] = z;
            data[size++] = u;
            data[size++] = v;
            data[size++] = Float.intBitsToFloat(color);
            data[size++] = nx;
            data[size++] = ny;
            data[size++] = nz;
        }
    }
}
