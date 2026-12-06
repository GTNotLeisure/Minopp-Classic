package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;

public record WorldMesh(List<Vertex> vertices) {
    public record Vertex(float x, float y, float z, int color) {
    }

    @FunctionalInterface
    public interface VertexSink {
        void vertex(float x, float y, float z, int color);
    }

    public static final WorldMesh EMPTY = new WorldMesh(List.of());

    public WorldMesh {
        vertices = List.copyOf(vertices);
    }

    public void emit(VertexSink out) {
        for (Vertex vertex : vertices) out.vertex(vertex.x(), vertex.y(), vertex.z(), vertex.color());
    }

    public static class Builder implements VertexSink {
        private final List<Vertex> vertices = new ArrayList<>();

        @Override
        public void vertex(float x, float y, float z, int color) {
            vertices.add(new Vertex(x, y, z, color));
        }

        public WorldMesh build() {
            return vertices.isEmpty() ? EMPTY : new WorldMesh(vertices);
        }
    }
}
