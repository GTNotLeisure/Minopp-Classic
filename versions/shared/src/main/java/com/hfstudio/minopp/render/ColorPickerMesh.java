package com.hfstudio.minopp.render;

import com.hfstudio.minopp.gui.ColorPickerInput;
import com.hfstudio.minopp.gui.ColorPickerInput.Bounds;

public class ColorPickerMesh {
    @FunctionalInterface
    public interface VertexSink {
        void vertex(float x, float y, float z, int color);
    }

    @FunctionalInterface
    public interface LineSink {
        void segment(float x0, float y0, float z0, float x1, float y1, float z1, int color);
    }

    @FunctionalInterface
    public interface Projection {
        ScreenPoint project(float x, float y, float z);
    }

    public record ScreenPoint(float x, float y) {
    }

    private final float[] positions, outlines;
    private final int[] colors;
    private final float[][] hitPoints;
    private final int vertices, lineVertices;
    private final boolean ring;

    public ColorPickerMesh(float[] positions, int[] colors, int vertices, float[] outlines, int lineVertices,
                           float[][] hitPoints, boolean ring) {
        this.positions = positions;
        this.colors = colors;
        this.vertices = vertices;
        this.outlines = outlines;
        this.lineVertices = lineVertices;
        this.hitPoints = hitPoints;
        this.ring = ring;
    }

    public void quads(VertexSink sink) {
        for (int i = 0; i < vertices; i++)
            sink.vertex(positions[i * 3], positions[i * 3 + 1], positions[i * 3 + 2], colors[i]);
    }

    public boolean hasOutline() {
        return lineVertices > 0;
    }

    public void lines(LineSink sink) {
        for (int i = 0; i < lineVertices; i += 2)
            sink.segment(outlines[i * 3], outlines[i * 3 + 1], outlines[i * 3 + 2],
                    outlines[i * 3 + 3], outlines[i * 3 + 4], outlines[i * 3 + 5], 0xE5FFFFFF);
    }

    public void project(ColorPickerInput input, Projection projection) {
        for (int index = 0; index < hitPoints.length; index++) {
            float[] points = hitPoints[index];
            float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
            float sumX = 0, sumY = 0;
            boolean visible = true;
            for (int i = 0; i < points.length; i += 3) {
                ScreenPoint point = projection.project(points[i], points[i + 1], points[i + 2]);
                if (point == null) {
                    visible = false;
                    break;
                }
                minX = Math.min(minX, point.x());
                minY = Math.min(minY, point.y());
                maxX = Math.max(maxX, point.x());
                maxY = Math.max(maxY, point.y());
                sumX += point.x();
                sumY += point.y();
            }
            int count = points.length / 3;
            input.project(index, visible ? new Bounds(minX, minY, maxX, maxY,
                    ring ? sumX / count : (minX + maxX) / 2,
                    ring ? sumY / count : (minY + maxY) / 2) : null);
        }
    }
}
