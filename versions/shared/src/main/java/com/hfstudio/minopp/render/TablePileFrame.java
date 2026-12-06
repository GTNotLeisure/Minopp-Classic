package com.hfstudio.minopp.render;

public class TablePileFrame {
    @FunctionalInterface
    public interface VertexSink {
        void vertex(float x, float y, float z, int color);
    }

    private TablePileFrame() {
    }

    public static void draw(VertexSink out, long now) {
        float alpha = .65f + .35f * (float) Math.sin(now / 180.0);
        float x0 = .335f, x1 = .665f, z0 = .245f, z1 = .755f, w = .022f;
        float y0 = .94f, y1 = .94f + 20f / 36 * .4f + .03f;
        frame(out, x0, z0, x1, z1, w, y1 + .003f, alpha);
        frame(out, x0, z0, x1, z1, w, y0 + .003f, alpha * .7f);
        int color = color(alpha);
        for (int corner = 0; corner < 4; corner++) {
            float x = corner == 0 || corner == 3 ? x0 : x1, z = corner < 2 ? z0 : z1;
            float ox = x < .5f ? -w : 0, oz = z < .5f ? -w : 0;
            out.vertex(x + ox, y0, z + oz + w / 2, color);
            out.vertex(x + ox + w, y0, z + oz + w / 2, color);
            out.vertex(x + ox + w, y1, z + oz + w / 2, color);
            out.vertex(x + ox, y1, z + oz + w / 2, color);
        }
    }

    private static int color(float alpha) {
        return (int) (alpha * 255) << 24 | 0xFFD83F;
    }

    private static void frame(VertexSink out, float x0, float z0, float x1, float z1, float w, float y, float alpha) {
        int color = color(alpha);
        band(out, x0 - w, z0 - w, x1 + w, z0, y, color);
        band(out, x0 - w, z1, x1 + w, z1 + w, y, color);
        band(out, x0 - w, z0, x0, z1, y, color);
        band(out, x1, z0, x1 + w, z1, y, color);
    }

    private static void band(VertexSink out, float x0, float z0, float x1, float z1, float y, int color) {
        out.vertex(x0, y, z0, color);
        out.vertex(x0, y, z1, color);
        out.vertex(x1, y, z1, color);
        out.vertex(x1, y, z0, color);
    }
}
