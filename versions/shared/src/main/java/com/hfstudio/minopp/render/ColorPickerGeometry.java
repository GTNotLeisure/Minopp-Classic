package com.hfstudio.minopp.render;

import java.util.Objects;

import com.hfstudio.minopp.gui.ColorChoice;

public class ColorPickerGeometry {
    private static final double[][] CORNERS = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
    private static final float[] SHADES = {.85f, .7f, .85f, .7f};
    private ColorChoice previous = ColorChoice.NONE;
    private long openedAt, lastNanos;
    private float[] heights = new float[0];

    public ColorPickerMesh update(ColorChoice choice, long since) {
        if (choice.player() == null || choice.colors().isEmpty()) {
            previous = ColorChoice.NONE;
            return null;
        }
        if (!Objects.equals(previous.player(), choice.player()) || previous.ring() != choice.ring()
                || !previous.colors().equals(choice.colors()) || openedAt != since) {
            heights = new float[choice.colors().size()];
            openedAt = since;
        }
        previous = choice;
        long now = System.nanoTime();
        float dt = lastNanos == 0 ? .1f : Math.min(.1f, (now - lastNanos) / 1e9f);
        lastNanos = now;
        float ease = 1 - (float) Math.exp(-dt * 12);
        float appear = Math.min(1, Math.max(0, (System.currentTimeMillis() - openedAt) / 250f));
        Builder mesh = new Builder(choice.colors().size(), choice.ring());
        double seatAngle = choice.seat() * Math.PI * 2 / Math.max(1, choice.seats());
        double fx = Math.sin(seatAngle), fz = -Math.cos(seatAngle);
        double rx = fz, rz = -fx;
        double spread = choice.colors().size() > 4 ? .58 : .44;
        for (int i = 0; i < heights.length; i++) {
            boolean hot = i == choice.hovered();
            heights[i] += ((hot ? .55f : .24f) * appear - heights[i]) * ease;
            double angle = Math.PI * 2 * i / heights.length;
            double dx = (fx * Math.cos(angle) + rx * Math.sin(angle)) * spread;
            double dz = (fz * Math.cos(angle) + rz * Math.sin(angle)) * spread;
            double mid = Math.atan2(dz, dx);
            float y0 = .945f, y1 = y0 + Math.max(.01f, heights[i]);
            int rgb = choice.colors().get(i).rgb;
            float red = (rgb >> 16 & 255) / 255f, green = (rgb >> 8 & 255) / 255f, blue = (rgb & 255) / 255f;
            if (hot) {
                red = Math.min(1, red * 1.15f + .08f);
                green = Math.min(1, green * 1.15f + .08f);
                blue = Math.min(1, blue * 1.15f + .08f);
            }
            if (choice.ring()) {
                double ox = 1.5 + Math.cos(mid) * .05, oz = 1.5 + Math.sin(mid) * .05;
                double a0 = mid - Math.PI / heights.length, a1 = mid + Math.PI / heights.length;
                double radius = .56 * (hot ? 1.16 : 1.04);
                float alpha = hot ? .9f : .7f;
                mesh.sector(ox, oz, a0, a1, radius, y0, y1, red, green, blue, alpha, hot);
                mesh.arrow(ox, oz, mid, .18, .36, .085, y1 + .004, hot ? .95f : .8f);
                float[] points = new float[42];
                for (int k = 0; k < 6; k++) {
                    double a = a0 + (a1 - a0) * k / 5;
                    point(points, k, ox + Math.cos(a) * radius, y0, oz + Math.sin(a) * radius);
                    point(points, k + 6, ox + Math.cos(a) * radius, y1, oz + Math.sin(a) * radius);
                }
                point(points, 12, ox, y0, oz);
                point(points, 13, ox, y1, oz);
                mesh.hitPoints[i] = points;
            } else {
                double cx = 1.5 + dx, cz = 1.5 + dz;
                double half = hot ? .21 : .18;
                float alpha = hot ? .95f : .78f;
                mesh.pillar(cx, cz, half, y0, y1, red, green, blue, alpha, hot);
                mesh.arrow(cx, cz, mid, -.07, .09, .07, y1 + .004, alpha);
                float[] points = new float[24];
                for (int k = 0; k < 8; k++)
                    point(points, k,
                            cx + ((k & 1) == 0 ? -half : half), (k & 2) == 0 ? y0 : y1,
                            cz + ((k & 4) == 0 ? -half : half));
                mesh.hitPoints[i] = points;
            }
        }
        return mesh.build();
    }

    private static void point(float[] points, int index, double x, double y, double z) {
        points[index * 3] = (float) x;
        points[index * 3 + 1] = (float) y;
        points[index * 3 + 2] = (float) z;
    }

    private static class Builder {
        private final float[] positions, outlines = new float[28 * 3];
        private final int[] colors;
        private final float[][] hitPoints;
        private final boolean ring;
        private int vertices, lineVertices, color;

        private Builder(int count, boolean ring) {
            positions = new float[count * (ring ? 108 : 24) * 3];
            colors = new int[positions.length / 3];
            hitPoints = new float[count][];
            this.ring = ring;
        }

        private void tint(float r, float g, float b, float alpha) {
            color = (int) (alpha * 255) << 24 | (int) (r * 255) << 16 | (int) (g * 255) << 8 | (int) (b * 255);
        }

        private void top(float r, float g, float b, float alpha) {
            tint(Math.min(1, r * 1.2f + .1f), Math.min(1, g * 1.2f + .1f), Math.min(1, b * 1.2f + .1f), alpha);
        }

        private void vertex(double x, double y, double z) {
            point(positions, vertices, x, y, z);
            colors[vertices++] = color;
        }

        private void line(double x0, double y0, double z0, double x1, double y1, double z1) {
            point(outlines, lineVertices++, x0, y0, z0);
            point(outlines, lineVertices++, x1, y1, z1);
        }

        private void sector(double ox, double oz, double a0, double a1, double radius, double y0, double y1,
                            float r, float g, float b, float alpha, boolean hot) {
            for (int k = 0; k < 12; k++) {
                double u = a0 + (a1 - a0) * k / 12, v = a0 + (a1 - a0) * (k + 1) / 12;
                double cu = Math.cos(u), su = Math.sin(u), cv = Math.cos(v), sv = Math.sin(v);
                top(r, g, b, alpha);
                vertex(ox, y1, oz);
                vertex(ox + cu * radius, y1, oz + su * radius);
                vertex(ox + cv * radius, y1, oz + sv * radius);
                vertex(ox, y1, oz);
                tint(r * .85f, g * .85f, b * .85f, alpha);
                vertex(ox + cu * radius, y1, oz + su * radius);
                vertex(ox + cv * radius, y1, oz + sv * radius);
                tint(r * .65f, g * .65f, b * .65f, alpha * .45f);
                vertex(ox + cv * .5, y0, oz + sv * .5);
                vertex(ox + cu * .5, y0, oz + su * .5);
                if (hot) line(ox + cu * radius, y1 + .004, oz + su * radius,
                        ox + cv * radius, y1 + .004, oz + sv * radius);
            }
            for (int end = 0; end < 2; end++) {
                double a = end == 0 ? a0 : a1;
                double c = Math.cos(a), s = Math.sin(a);
                tint(r * .7f, g * .7f, b * .7f, alpha);
                vertex(ox, y1, oz);
                vertex(ox + c * radius, y1, oz + s * radius);
                tint(r * .55f, g * .55f, b * .55f, alpha * .45f);
                vertex(ox + c * .5, y0, oz + s * .5);
                vertex(ox, y0, oz);
                if (hot) line(ox, y1 + .004, oz, ox + c * radius, y1 + .004, oz + s * radius);
            }
        }

        private void pillar(double cx, double cz, double half, double y0, double y1,
                            float r, float g, float b, float alpha, boolean hot) {
            top(r, g, b, alpha);
            vertex(cx - half, y1, cz - half);
            vertex(cx - half, y1, cz + half);
            vertex(cx + half, y1, cz + half);
            vertex(cx + half, y1, cz - half);
            for (int k = 0; k < 4; k++) {
                double[] p = CORNERS[k], q = CORNERS[(k + 1) % 4];
                tint(r * SHADES[k], g * SHADES[k], b * SHADES[k], alpha);
                vertex(cx + p[0] * half, y1, cz + p[1] * half);
                vertex(cx + q[0] * half, y1, cz + q[1] * half);
                tint(r * SHADES[k] * .8f, g * SHADES[k] * .8f, b * SHADES[k] * .8f, alpha * .45f);
                vertex(cx + q[0] * .15, y0, cz + q[1] * .15);
                vertex(cx + p[0] * .15, y0, cz + p[1] * .15);
                if (hot) line(cx + p[0] * (half + .004), y1 + .004, cz + p[1] * (half + .004),
                        cx + q[0] * (half + .004), y1 + .004, cz + q[1] * (half + .004));
            }
        }

        private void arrow(double cx, double cz, double angle, double from, double to, double half, double y, float alpha) {
            double nx = Math.cos(angle), nz = Math.sin(angle), px = -nz, pz = nx;
            tint(1, .55f, .12f, alpha);
            vertex(cx + nx * to, y, cz + nz * to);
            vertex(cx + nx * from + px * half, y, cz + nz * from + pz * half);
            vertex(cx + nx * from - px * half, y, cz + nz * from - pz * half);
            vertex(cx + nx * from - px * half, y, cz + nz * from - pz * half);
        }

        private ColorPickerMesh build() {
            return new ColorPickerMesh(positions, colors, vertices, outlines, lineVertices, hitPoints, ring);
        }
    }
}
