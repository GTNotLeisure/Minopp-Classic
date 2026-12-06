package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class EffectMesh {
    @FunctionalInterface
    public interface VertexSink {
        void vertex(float x, float y, float z, float u, float v, int color);
    }

    public static class Batch {
        private final String texture;
        private final boolean depthWrite;
        private final float[] vertices;

        private Batch(String texture, boolean depthWrite, float[] vertices) {
            this.texture = texture;
            this.depthWrite = depthWrite;
            this.vertices = vertices;
        }

        public String texture() {
            return texture;
        }

        public boolean depthWrite() {
            return depthWrite;
        }

        public void emit(VertexSink sink) {
            for (int i = 0; i < vertices.length; i += 6)
                sink.vertex(vertices[i], vertices[i + 1], vertices[i + 2], vertices[i + 3], vertices[i + 4],
                        Float.floatToRawIntBits(vertices[i + 5]));
        }
    }

    public static final EffectMesh EMPTY = new EffectMesh(List.of());
    private final List<Batch> batches;

    private EffectMesh(List<Batch> batches) {
        this.batches = List.copyOf(batches);
    }

    public List<Batch> batches() {
        return batches;
    }

    public static class Builder {
        private final List<Part> parts = new ArrayList<>();

        public VertexSink vertices(String texture, boolean depthWrite) {
            Part part = new Part(texture, depthWrite);
            parts.add(part);
            return part;
        }

        public EffectMesh build() {
            List<Batch> batches = new ArrayList<>();
            for (Part part : parts)
                if (part.size > 0)
                    batches.add(new Batch(part.texture, part.depthWrite, Arrays.copyOf(part.vertices, part.size)));
            return batches.isEmpty() ? EMPTY : new EffectMesh(batches);
        }
    }

    private static class Part implements VertexSink {
        private final String texture;
        private final boolean depthWrite;
        private float[] vertices = new float[384];
        private int size;

        private Part(String texture, boolean depthWrite) {
            this.texture = texture;
            this.depthWrite = depthWrite;
        }

        @Override
        public void vertex(float x, float y, float z, float u, float v, int color) {
            if (size + 6 > vertices.length) vertices = Arrays.copyOf(vertices, vertices.length * 2);
            vertices[size++] = x;
            vertices[size++] = y;
            vertices[size++] = z;
            vertices[size++] = u;
            vertices[size++] = v;
            vertices[size++] = Float.intBitsToFloat(color);
        }
    }
}
