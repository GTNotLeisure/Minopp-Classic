package com.hfstudio.minopp.render;

import com.hfstudio.minopp.render.WorldMesh.VertexSink;

public class TurnArrowMesh {
    private static final float HALF_DEPTH = .07f, BEVEL = .018f;
    private static final float[][] OUTLINE = {{-.08f, .58f}, {.08f, .58f}, {.08f, .24f}, {.24f, .24f}, {0, 0}, {-.24f, .24f}, {-.08f, .24f}};
    private static final float[][] FACE = {{-.062f, .562f}, {.062f, .562f}, {.062f, .222f}, {.196f, .222f}, {0, .026f}, {-.196f, .222f}, {-.062f, .222f}};
    private static final int[] FACE_INDICES = {0, 1, 2, 6, 3, 4, 4, 5};

    private TurnArrowMesh() {
    }

    public static void draw(VertexSink out, int rgb) {
        for (int i = 0; i < OUTLINE.length; i++) {
            int next = (i + 1) % OUTLINE.length;
            float dx = OUTLINE[next][0] - OUTLINE[i][0], dy = OUTLINE[next][1] - OUTLINE[i][1];
            float shade = (float) (.58 + .17 * dx / Math.hypot(dx, dy));
            int color = shade(rgb, shade);
            vertex(out, OUTLINE[i], -HALF_DEPTH + BEVEL, color);
            vertex(out, OUTLINE[next], -HALF_DEPTH + BEVEL, color);
            vertex(out, OUTLINE[next], HALF_DEPTH - BEVEL, color);
            vertex(out, OUTLINE[i], HALF_DEPTH - BEVEL, color);
            for (int side = -1; side <= 1; side += 2) {
                color = shade(rgb, Math.min(1.15f, shade + .3f));
                vertex(out, OUTLINE[i], side * (HALF_DEPTH - BEVEL), color);
                vertex(out, OUTLINE[next], side * (HALF_DEPTH - BEVEL), color);
                vertex(out, FACE[next], side * HALF_DEPTH, color);
                vertex(out, FACE[i], side * HALF_DEPTH, color);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            int color = shade(rgb, side > 0 ? 1 : .88f);
            for (int i : FACE_INDICES) vertex(out, FACE[i], side * HALF_DEPTH, color);
        }
    }

    private static void vertex(VertexSink out, float[] p, float z, int color) {
        out.vertex(p[0], p[1], z, color);
    }

    private static int shade(int rgb, float shade) {
        return 0xFF000000 | Math.min(255, (int) ((rgb >> 16 & 255) * shade)) << 16
                | Math.min(255, (int) ((rgb >> 8 & 255) * shade)) << 8 | Math.min(255, (int) ((rgb & 255) * shade));
    }
}
