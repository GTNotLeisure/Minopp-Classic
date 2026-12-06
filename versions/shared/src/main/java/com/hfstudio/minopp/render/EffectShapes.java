package com.hfstudio.minopp.render;

import java.util.Random;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;

import com.hfstudio.minopp.render.EffectMesh.VertexSink;

public class EffectShapes {
    private EffectShapes() {
    }

    public static EffectMesh cubes(double x, double y, double z, float seconds, long seed, int[] colors,
                                   int count, float size, float speed, float alpha) {
        Random random = new Random(seed);
        EffectMesh.Builder mesh = new EffectMesh.Builder();
        VertexSink out = mesh.vertices(null, true);
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2, outward = (.4 + random.nextDouble() * .6) * speed;
            double vx = Math.cos(angle) * outward, vz = Math.sin(angle) * outward, vy = (.5 + random.nextDouble()) * speed;
            float s = size * (.6f + random.nextFloat() * .7f) * Math.max(0, 1 - seconds / 1.4f);
            if (s <= .002f) continue;
            cube(out, x + vx * seconds, y + vy * seconds - 2.4 * seconds * seconds, z + vz * seconds,
                    s, colors[i % colors.length], alpha);
        }
        return mesh.build();
    }

    public static void cube(VertexSink out, double x, double y, double z, double size, int rgb, float alpha) {
        cube(out, x, y, z, size, rgb, alpha, 63);
    }

    public static int shade(int rgb, float amount) {
        return (int) Math.min(255, (rgb >> 16 & 255) * amount) << 16
                | (int) Math.min(255, (rgb >> 8 & 255) * amount) << 8 | (int) Math.min(255, (rgb & 255) * amount);
    }

    private static int color(int rgb, float alpha) {
        return (int) (alpha * 255) << 24 | rgb & 0xFFFFFF;
    }

    private static void vertex(VertexSink out, double x, double y, double z, int color) {
        out.vertex((float) x, (float) y, (float) z, 0, 0, color);
    }

    private static final int SYMBOL_SEGMENTS = 20;
    private static final double[] SYMBOL_X = symbolCircle(true), SYMBOL_Y = symbolCircle(false);


    public static void cube(VertexSink t, double x, double y, double z, double s, int rgb, float a, int mask) {
        int color;
        double h = s / 2, x0 = x - h, x1 = x + h, y0 = y - h, y1 = y + h, z0 = z - h, z1 = z + h;
        if ((mask & 1) != 0) {
            color = color(rgb, a);
            vertex(t, x0, y1, z0, color);
            vertex(t, x0, y1, z1, color);
            vertex(t, x1, y1, z1, color);
            vertex(t, x1, y1, z0, color);
        }
        if ((mask & 2) != 0) {
            color = color(shade(rgb, 0.5f), a);
            vertex(t, x0, y0, z0, color);
            vertex(t, x1, y0, z0, color);
            vertex(t, x1, y0, z1, color);
            vertex(t, x0, y0, z1, color);
        }
        if ((mask & 4) != 0) {
            color = color(shade(rgb, .8f), a);
            vertex(t, x0, y0, z0, color);
            vertex(t, x0, y1, z0, color);
            vertex(t, x1, y1, z0, color);
            vertex(t, x1, y0, z0, color);
        }
        if ((mask & 8) != 0) {
            color = color(shade(rgb, .8f), a);
            vertex(t, x0, y0, z1, color);
            vertex(t, x1, y0, z1, color);
            vertex(t, x1, y1, z1, color);
            vertex(t, x0, y1, z1, color);
        }
        if ((mask & 16) != 0) {
            color = color(shade(rgb, .6f), a);
            vertex(t, x0, y0, z0, color);
            vertex(t, x0, y0, z1, color);
            vertex(t, x0, y1, z1, color);
            vertex(t, x0, y1, z0, color);
        }
        if ((mask & 32) != 0) {
            color = color(shade(rgb, .6f), a);
            vertex(t, x1, y0, z0, color);
            vertex(t, x1, y1, z0, color);
            vertex(t, x1, y1, z1, color);
            vertex(t, x1, y0, z1, color);
        }
    }

    public static void frustum(VertexSink t, double cx, double cz, double hwBottom, double hwTop, double y0,
                               double y1, int rgb) {
        int color;
        color = color(shade(rgb, 1.1f), 1f);
        vertex(t, cx - hwTop, y1, cz - hwTop, color);
        vertex(t, cx - hwTop, y1, cz + hwTop, color);
        vertex(t, cx + hwTop, y1, cz + hwTop, color);
        vertex(t, cx + hwTop, y1, cz - hwTop, color);
        double[][] c = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        float[] k = {0.85f, 0.7f, 0.85f, 0.7f};
        for (int i = 0; i < 4; i++) {
            double[] p = c[i], q = c[(i + 1) % 4];
            color = color(shade(rgb, k[i]), 1f);
            vertex(t, cx + p[0] * hwTop, y1, cz + p[1] * hwTop, color);
            vertex(t, cx + q[0] * hwTop, y1, cz + q[1] * hwTop, color);
            color = color(shade(rgb, k[i] * 0.75f), 1f);
            vertex(t, cx + q[0] * hwBottom, y0, cz + q[1] * hwBottom, color);
            vertex(t, cx + p[0] * hwBottom, y0, cz + p[1] * hwBottom, color);
        }
    }

    public static void ringPiece(VertexSink t, double ox, double oz, double a0, double a1, double r0, double r1Top,
                                 double r1Bottom, double y0, double y1, int rgb) {
        int color;
        int steps = 12;
        for (int i = 0; i < steps; i++) {
            double u0 = a0 + (a1 - a0) * i / steps, u1 = a0 + (a1 - a0) * (i + 1) / steps;
            double c0 = Math.cos(u0), s0 = Math.sin(u0), c1 = Math.cos(u1), s1 = Math.sin(u1);
            color = color(shade(rgb, 1.1f), 1f);
            vertex(t, ox + c0 * r0, y1, oz + s0 * r0, color);
            vertex(t, ox + c0 * r1Top, y1, oz + s0 * r1Top, color);
            vertex(t, ox + c1 * r1Top, y1, oz + s1 * r1Top, color);
            vertex(t, ox + c1 * r0, y1, oz + s1 * r0, color);
            color = color(shade(rgb, 0.85f), 1f);
            vertex(t, ox + c0 * r1Top, y1, oz + s0 * r1Top, color);
            vertex(t, ox + c1 * r1Top, y1, oz + s1 * r1Top, color);
            color = color(shade(rgb, 0.6f), 1f);
            vertex(t, ox + c1 * r1Bottom, y0, oz + s1 * r1Bottom, color);
            vertex(t, ox + c0 * r1Bottom, y0, oz + s0 * r1Bottom, color);
        }
        color = color(shade(rgb, 0.7f), 1f);
        for (double a : new double[]{a0, a1}) {
            double c = Math.cos(a), s = Math.sin(a);
            vertex(t, ox + c * r0, y1, oz + s * r0, color);
            vertex(t, ox + c * r1Top, y1, oz + s * r1Top, color);
            vertex(t, ox + c * r1Bottom, y0, oz + s * r1Bottom, color);
            vertex(t, ox + c * r0, y0, oz + s * r0, color);
        }
    }

    public static void topArrow(VertexSink t, double cx, double cz, double angle, double from, double to,
                                double halfBase, double y) {
        int color;
        double nx = Math.cos(angle), nz = Math.sin(angle), px = -nz, pz = nx;
        color = color(0xFF8A1E, 1f);
        vertex(t, cx + nx * to, y, cz + nz * to, color);
        vertex(t, cx + nx * from + px * halfBase, y, cz + nz * from + pz * halfBase, color);
        vertex(t, cx + nx * from - px * halfBase, y, cz + nz * from - pz * halfBase, color);
        vertex(t, cx + nx * from - px * halfBase, y, cz + nz * from - pz * halfBase, color);
    }


    public static void prism(VertexSink t, double[] xs, double[] ys, double depth, int rgb, float a) {
        int color;
        int n = xs.length;
        double zf = -depth / 2, zb = depth / 2;
        color = color(rgb, a);
        for (int i = 1; i < n - 1; i++) {
            vertex(t, xs[0], ys[0], zf, color);
            vertex(t, xs[i], ys[i], zf, color);
            vertex(t, xs[i + 1], ys[i + 1], zf, color);
            vertex(t, xs[i + 1], ys[i + 1], zf, color);
        }
        color = color(shade(rgb, 0.45f), a);
        for (int i = 1; i < n - 1; i++) {
            vertex(t, xs[0], ys[0], zb, color);
            vertex(t, xs[i + 1], ys[i + 1], zb, color);
            vertex(t, xs[i], ys[i], zb, color);
            vertex(t, xs[i], ys[i], zb, color);
        }
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double dx = xs[j] - xs[i], dy = ys[j] - ys[i], len = Math.max(1e-6, Math.hypot(dx, dy));
            double ny = -dx / len;
            color = color(shade(rgb, (float) (0.62 + 0.22 * Math.abs(ny) * Math.signum(ny) + 0.1)), a);
            vertex(t, xs[i], ys[i], zf, color);
            vertex(t, xs[i], ys[i], zb, color);
            vertex(t, xs[j], ys[j], zb, color);
            vertex(t, xs[j], ys[j], zf, color);
        }
    }

    public static void box2(VertexSink t, double cx, double cy, double angle, double len, double w, double depth,
                            int rgb, float a) {
        double c = Math.cos(angle), s = Math.sin(angle), hl = len / 2, hw = w / 2;
        double[] xs = {cx - c * hl + s * hw, cx + c * hl + s * hw, cx + c * hl - s * hw, cx - c * hl - s * hw};
        double[] ys = {cy - s * hl - c * hw, cy + s * hl - c * hw, cy + s * hl + c * hw, cy - s * hl + c * hw};
        prism(t, xs, ys, depth, rgb, a);
    }

    public static void arrow(VertexSink t, double ox, double oy, int dir, double depth, int rgb, float a) {
        prism(
                t,
                new double[]{ox - 0.3 * dir, ox + 0.06 * dir, ox + 0.06 * dir, ox - 0.3 * dir},
                new double[]{oy - 0.065, oy - 0.065, oy + 0.065, oy + 0.065},
                depth,
                rgb,
                a);
        prism(
                t,
                new double[]{ox + 0.04 * dir, ox + 0.32 * dir, ox + 0.04 * dir},
                new double[]{oy - 0.18, oy, oy + 0.18},
                depth,
                rgb,
                a);
    }

    private static double[][] roundedRect(double w, double h, double r) {
        int seg = 4, n = seg * 4;
        double[] xs = new double[n], ys = new double[n];
        for (int q = 0; q < 4; q++) {
            double ox = q == 0 || q == 3 ? w / 2 - r : -w / 2 + r, oy = q < 2 ? h / 2 - r : -h / 2 + r;
            for (int j = 0; j < seg; j++) {
                double ang = Math.PI / 2 * (q + j / (double) (seg - 1));
                xs[q * seg + j] = ox + Math.cos(ang) * r;
                ys[q * seg + j] = oy + Math.sin(ang) * r;
            }
        }
        return new double[][]{xs, ys};
    }

    public static void cardSlab(VertexSink t, double w, double h, double depth, int rgb, float a) {
        double[][] outer = roundedRect(w, h, Math.min(w, h) * 0.07);
        prism(t, outer[0], outer[1], depth, 0xF4F4F4, a);
        double[][] inner = roundedRect(w * 0.84, h * 0.88, Math.min(w, h) * 0.05);
        prism(t, inner[0], inner[1], depth + 0.012, rgb, a);
    }

    private static double[] symbolCircle(boolean xAxis) {
        double[] values = new double[SYMBOL_SEGMENTS + 1];
        for (int i = 0; i < SYMBOL_SEGMENTS; i++) {
            double angle = Math.PI * 2 * i / SYMBOL_SEGMENTS;
            values[i] = xAxis ? Math.cos(angle) : Math.sin(angle);
        }
        values[SYMBOL_SEGMENTS] = values[0];
        return values;
    }

    public static void symbolDisc(VertexSink t, int rgb, float alpha) {
        int color;
        color = color(rgb, alpha);
        for (int i = 0; i < SYMBOL_SEGMENTS; i++) {
            vertex(t, 0, 0, -0.04, color);
            vertex(t, SYMBOL_X[i] * 0.62, SYMBOL_Y[i] * 0.62, -0.04, color);
            vertex(t, SYMBOL_X[i + 1] * 0.62, SYMBOL_Y[i + 1] * 0.62, -0.04, color);
            vertex(t, SYMBOL_X[i + 1] * 0.62, SYMBOL_Y[i + 1] * 0.62, -0.04, color);
        }
        color = color(0xFFFFFF, alpha);
        for (int i = 0; i < SYMBOL_SEGMENTS; i++) {
            vertex(t, SYMBOL_X[i] * 0.62, SYMBOL_Y[i] * 0.62, -0.04, color);
            vertex(t, SYMBOL_X[i] * 0.7, SYMBOL_Y[i] * 0.7, -0.045, color);
            vertex(t, SYMBOL_X[i + 1] * 0.7, SYMBOL_Y[i + 1] * 0.7, -0.045, color);
            vertex(t, SYMBOL_X[i + 1] * 0.62, SYMBOL_Y[i + 1] * 0.62, -0.04, color);
        }
        for (int i = 0; i < SYMBOL_SEGMENTS; i++) {
            double dx = SYMBOL_X[i + 1] - SYMBOL_X[i], dy = SYMBOL_Y[i + 1] - SYMBOL_Y[i];
            float shade = (float) (0.72 - 0.22 * dx / Math.hypot(dx, dy));
            color = color(shade(0xFFFFFF, shade), alpha);
            vertex(t, SYMBOL_X[i] * 0.7, SYMBOL_Y[i] * 0.7, -0.045, color);
            vertex(t, SYMBOL_X[i] * 0.7, SYMBOL_Y[i] * 0.7, 0.045, color);
            vertex(t, SYMBOL_X[i + 1] * 0.7, SYMBOL_Y[i + 1] * 0.7, 0.045, color);
            vertex(t, SYMBOL_X[i + 1] * 0.7, SYMBOL_Y[i + 1] * 0.7, -0.045, color);
        }
    }

    public static int[][] balloonVoxels() {
        List<int[]> out = new ArrayList<>();
        Set<Long> in = new HashSet<>();
        for (int x = -3; x <= 3; x++)
            for (int y = -3; y <= 4; y++)
                for (int z = -3; z <= 3; z++) {
                    double ny = (y - 0.5) / 3.9;
                    if (x * x / 9.6 + ny * ny + z * z / 9.6 <= 1) in.add(key(x, y, z));
                }
        for (long k : in) {
            int x = (int) (k >> 16 & 255) - 64, y = (int) (k >> 8 & 255) - 64, z = (int) (k & 255) - 64;
            int mask = 0;
            if (!in.contains(key(x, y + 1, z))) mask |= 1;
            if (!in.contains(key(x, y - 1, z))) mask |= 2;
            if (!in.contains(key(x, y, z - 1))) mask |= 4;
            if (!in.contains(key(x, y, z + 1))) mask |= 8;
            if (!in.contains(key(x - 1, y, z))) mask |= 16;
            if (!in.contains(key(x + 1, y, z))) mask |= 32;
            if (mask != 0) out.add(new int[]{x, y, z, mask});
        }
        return out.toArray(new int[0][]);
    }

    private static long key(int x, int y, int z) {
        return (long) (x + 64) << 16 | (long) (y + 64) << 8 | (z + 64);
    }
}
