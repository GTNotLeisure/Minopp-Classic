package com.hfstudio.minopp.gui.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class TableBackdrop {
    private static final long SEED = 1425;

    private static final long START = System.currentTimeMillis();

    private static final int[] CARD_TINTS = {0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0xFFE27A, 0xFFC2B0};

    private static final int[][] CARD_LAYERS = {{16, 5, 9, 14, 22}, {12, 12, 20, 18, 30}, {6, 28, 42, 12, 18}};

    public interface Vertex {
        void emit(float x, float y, int color);
    }

    private TableBackdrop() {
    }

    public static void draw(Vertex vertex, int width, int height, int mouseX, int mouseY, long time) {
        Mesh t = new Mesh(vertex);
        double el = time - START;
        float cx = width * 0.5F, cy = height * 0.45F;
        float radius = (float) Math.hypot(width, height) * 0.62F;
        float mx = Math.max(-0.5F, Math.min(0.5F, mouseX / (float) width - 0.5F));
        float my = Math.max(-0.5F, Math.min(0.5F, mouseY / (float) height - 0.5F));
        fill(t, 0, 0, width, height, 0xFF9A0E14, 0xFF4C0306);
        float breathe = 0.5f + 0.5f * (float) Math.sin(time / 2600.0 * Math.PI * 2);
        radial(t, cx, cy, radius, TableStyle.mix(0xFFE8401C, 0xFFF4602A, breathe), 0x00A0141A, BACKGROUND_CIRCLE);
        vortex(t, cx - mx * 8, cy - my * 6, radius * 1.15f, (float) ((el * 0.0045) % 360));
        sweep(t, width, height, el);
        cards(t, width, height, el, mx, my);
        sparkles(t, width, height, el);
        vignette(t, cx, cy, width, height);
        fill(t, 0, 0, width, height * 0.16f, 0x40000000, 0x00000000);
    }

    private static class Mesh {
        private final Vertex output;
        private int color;
        private boolean triangles;
        private int corners;

        private Mesh(Vertex output) {
            this.output = output;
        }

        private void vertex(double x, double y) {
            output.emit((float) x, (float) y, color);
            if (triangles && ++corners == 3) {
                output.emit((float) x, (float) y, color);
                corners = 0;
            }
        }

        private void rgba(int r, int g, int b, int a) {
            color = a << 24 | r << 16 | g << 8 | b;
        }
    }

    private static void fill(Mesh t, float x1, float y1, float x2, float y2, int top, int bottom) {
        t.triangles = false;
        t.color = top;
        t.vertex(x2, y1);
        t.vertex(x1, y1);
        t.color = bottom;
        t.vertex(x1, y2);
        t.vertex(x2, y2);
    }

    private static void vortex(Mesh t, float cx, float cy, float reach, float rotDeg) {
        int arms = 3, steps = 56;
        double turns = Math.PI * 2.4, start = 12;
        double grow = Math.log(reach / start) / turns;
        double base0 = Math.toRadians(rotDeg);
        t.triangles = false;
        for (int k = 0; k < arms; k++) {
            double base = base0 + k * Math.PI * 2 / arms;
            for (int s = 0; s < steps; s++) {
                double u0 = (double) s / steps, u1 = (double) (s + 1) / steps;
                double th0 = u0 * turns, th1 = u1 * turns;
                double r0 = start * Math.exp(grow * th0), r1 = start * Math.exp(grow * th1);
                double h0 = r0 * 0.24, h1 = r1 * 0.24;
                int a0 = (int) (24 * Math.sin(Math.PI * u0)), a1 = (int) (24 * Math.sin(Math.PI * u1));
                double c0 = Math.cos(base + th0), s0 = Math.sin(base + th0);
                double c1 = Math.cos(base + th1), s1 = Math.sin(base + th1);
                for (int side = -1; side <= 1; side += 2) {
                    t.rgba(255, 206, 176, a0);
                    t.vertex(cx + c0 * r0, cy + s0 * r0);
                    t.rgba(255, 206, 176, 0);
                    t.vertex(cx + c0 * (r0 + side * h0), cy + s0 * (r0 + side * h0));
                    t.vertex(cx + c1 * (r1 + side * h1), cy + s1 * (r1 + side * h1));
                    t.rgba(255, 206, 176, a1);
                    t.vertex(cx + c1 * r1, cy + s1 * r1);
                }
            }
        }
    }

    private static void sweep(Mesh t, int width, int height, double el) {
        double u = (el % 11000) / 11000 / 0.45;
        if (u > 1) return;
        float half = 70, slant = height * 0.55f;
        float x = (float) (-half + u * (width + slant + half * 2));
        int a = (int) (26 * Math.sin(Math.PI * u));
        t.triangles = false;
        for (int side = -1; side <= 1; side += 2) {
            t.rgba(255, 236, 214, 0);
            t.vertex(x + side * half - slant, height);
            t.vertex(x + side * half, 0);
            t.rgba(255, 236, 214, a);
            t.vertex(x, 0);
            t.vertex(x - slant, height);
        }
    }

    private static double wrap(double v, double m) {
        return ((v % m) + m) % m;
    }

    private static final List<BackgroundCard> BACKGROUND_CARDS = backgroundCards();

    private static List<BackgroundCard> backgroundCards() {
        Random random = new Random(SEED);
        List<BackgroundCard> cards = new ArrayList<>();
        for (int layer = 0; layer < CARD_LAYERS.length; layer++) {
            int[] spec = CARD_LAYERS[layer];
            for (int i = 0; i < spec[0]; i++) cards.add(new BackgroundCard(random, spec, 0.45f + layer * 0.55f));
        }
        return cards;
    }

    private static class BackgroundCard {

        private final float depth, size, alpha, bx, by, initialAngle;
        private final int tint;
        private final double vy, vx, spin, flipPhase, flipSpeed, swayPhase;
        private final float[] px = new float[16], py = new float[16];
        private final double[][] ring = new double[120][2];

        private BackgroundCard(Random rnd, int[] spec, float depth) {
            this.depth = depth;
            size = spec[1] + rnd.nextFloat() * (spec[2] - spec[1]);
            alpha = spec[3] + rnd.nextFloat() * (spec[4] - spec[3]);
            tint = CARD_TINTS[rnd.nextInt(CARD_TINTS.length)];
            vy = (0.004 + rnd.nextFloat() * 0.005) * depth;
            vx = (rnd.nextFloat() - 0.35) * 0.004 * depth;
            bx = rnd.nextFloat();
            by = rnd.nextFloat();
            spin = (rnd.nextBoolean() ? 1 : -1) * (0.002 + rnd.nextFloat() * 0.004);
            initialAngle = rnd.nextFloat() * 360;
            flipPhase = rnd.nextFloat() * Math.PI * 2;
            flipSpeed = 0.0004 + rnd.nextFloat() * 0.0007;
            swayPhase = rnd.nextFloat() * Math.PI * 2;
            float w = size * 0.66f, h = size;
            float hw = w / 2, hh = h / 2, rr = Math.min(w, h) * 0.16f;
            int corner = 4;
            for (int q = 0; q < 4; q++) {
                float ox = q == 0 || q == 3 ? hw - rr : -hw + rr, oy = q < 2 ? hh - rr : -hh + rr;
                for (int j = 0; j < corner; j++) {
                    double a = Math.PI / 2 * (q + (double) j / (corner - 1));
                    px[q * corner + j] = ox + (float) Math.cos(a) * rr;
                    py[q * corner + j] = oy + (float) Math.sin(a) * rr;
                }
            }
            double tilt = Math.toRadians(-32), tc = Math.cos(tilt), ts = Math.sin(tilt);
            float ax = w * 0.40f, ay = h * 0.26f, inner = 1 - Math.max(0.12f, 2.2f / Math.min(ax, ay));
            int steps = 20;
            int[] order = {0, 1, 2, 0, 2, 3};
            for (int i = 0; i < steps; i++) {
                double e0 = Math.PI * 2 * i / steps, e1 = Math.PI * 2 * (i + 1) / steps;
                double ox0 = Math.cos(e0) * ax, oy0 = Math.sin(e0) * ay, ox1 = Math.cos(e1) * ax,
                        oy1 = Math.sin(e1) * ay;
                double lx0 = ox0 * tc - oy0 * ts, ly0 = ox0 * ts + oy0 * tc, lx1 = ox1 * tc - oy1 * ts,
                        ly1 = ox1 * ts + oy1 * tc;
                double[][] quad = {{lx0, ly0}, {lx1, ly1}, {lx1 * inner, ly1 * inner},
                        {lx0 * inner, ly0 * inner}};
                for (int j = 0; j < order.length; j++) {
                    ring[i * 6 + j][0] = quad[order[j]][0];
                    ring[i * 6 + j][1] = quad[order[j]][1];
                }
            }
        }
    }

    private static void cards(Mesh t, int width, int height, double el, float mx, float my) {
        t.triangles = true;
        for (BackgroundCard card : BACKGROUND_CARDS) {
            float depth = card.depth, margin = card.size + 24;
            double bx = card.bx * (width + margin * 2), by = card.by * (height + margin * 2);
            double angle = Math.toRadians(card.initialAngle + el * card.spin);
            double flip = card.flipPhase + el * card.flipSpeed;
            float x = (float) (wrap(bx + el * card.vx, width + margin * 2) - margin
                    + Math.sin(el / 1900.0 + card.swayPhase) * 6 * depth) - mx * 16 * depth;
            float y = (float) (height + margin - wrap(by + el * card.vy, height + margin * 2)) - my * 10 * depth;
            card(t, card, x, y, angle, (float) Math.cos(flip));
        }
    }

    private static void card(Mesh t, BackgroundCard card, float x, float y, double angle, float sx) {
        double c = Math.cos(angle), s = Math.sin(angle);
        int r = card.tint >> 16 & 255, g = card.tint >> 8 & 255, b = card.tint & 255;
        int fill = (int) (sx < 0 ? card.alpha * 0.7f : card.alpha);
        float[] px = card.px, py = card.py;
        int n = px.length;
        t.rgba(r, g, b, fill);
        for (int i = 0; i < n; i++) {
            int k = (i + 1) % n;
            t.vertex(x, y);
            t.vertex(x + c * px[i] * sx - s * py[i], y + s * px[i] * sx + c * py[i]);
            t.vertex(x + c * px[k] * sx - s * py[k], y + s * px[k] * sx + c * py[k]);
        }
        if (sx <= 0.15f) return;
        t.rgba(r, g, b, Math.min(255, (int) (card.alpha * 1.8f)));
        for (double[] vertex : card.ring) {
            double lx = vertex[0] * sx, ly = vertex[1];
            t.vertex(x + c * lx - s * ly, y + s * lx + c * ly);
        }
    }

    private record Sparkle(double rise, float x, float y, double period, float arm) {
    }

    private static final Sparkle[] SPARKLES = sparkles();

    private static Sparkle[] sparkles() {
        Random rnd = new Random(SEED * 31);
        Sparkle[] out = new Sparkle[22];
        for (int i = 0; i < out.length; i++) {
            out[i] = new Sparkle(
                    0.006 + rnd.nextFloat() * 0.01,
                    rnd.nextFloat(),
                    rnd.nextFloat(),
                    700.0 + rnd.nextFloat() * 900,
                    1.4f + rnd.nextFloat() * 1.6f);
        }
        return out;
    }

    private static void sparkles(Mesh t, int width, int height, double el) {
        t.triangles = true;
        for (int i = 0; i < 22; i++) {
            Sparkle sparkle = SPARKLES[i];
            float x = sparkle.x * width + (float) Math.sin(el / 1300.0 + i * 1.7) * 8;
            float y = height + 10 - (float) wrap(sparkle.y * (height + 20) + el * sparkle.rise, height + 20);
            float twinkle = (float) Math.pow(0.5 + 0.5 * Math.sin(el / sparkle.period + i * 2.3), 3);
            float arm = sparkle.arm + twinkle * 3f, thin = 0.7f;
            int alpha = (int) (40 + 150 * twinkle);
            t.rgba(255, 238, 206, alpha);
            for (int d = 0; d < 4; d++) {
                float dx = d == 0 ? arm : d == 2 ? -arm : 0, dy = d == 1 ? arm : d == 3 ? -arm : 0;
                float nx = dy != 0 ? thin : 0, ny = dx != 0 ? thin : 0;
                t.vertex(x + dx, y + dy);
                t.vertex(x + nx, y + ny);
                t.vertex(x - nx, y - ny);
            }
        }
    }

    private record Circle(double[] cos, double[] sin) {

        private static Circle of(int segments) {
            double[] cos = new double[segments + 1], sin = new double[segments + 1];
            for (int i = 0; i <= segments; i++) {
                double angle = Math.PI * 2 * i / segments;
                cos[i] = Math.cos(angle);
                sin[i] = Math.sin(angle);
            }
            return new Circle(cos, sin);
        }
    }

    private static final Circle BACKGROUND_CIRCLE = Circle.of(48);

    private static void vignette(Mesh t, float cx, float cy, int width, int height) {
        float ix = width * 0.30f, iy = height * 0.30f, ox = width * 0.80f, oy = height * 0.88f;
        Circle circle = BACKGROUND_CIRCLE;
        int segments = circle.cos.length - 1;
        t.triangles = false;
        for (int i = 0; i < segments; i++) {
            double c0 = circle.cos[i], s0 = circle.sin[i], c1 = circle.cos[i + 1], s1 = circle.sin[i + 1];
            t.rgba(20, 0, 2, 0);
            t.vertex(cx + c0 * ix, cy + s0 * iy);
            t.vertex(cx + c1 * ix, cy + s1 * iy);
            t.rgba(20, 0, 2, 150);
            t.vertex(cx + c1 * ox, cy + s1 * oy);
            t.vertex(cx + c0 * ox, cy + s0 * oy);
        }
    }

    private static void radial(Mesh t, float cx, float cy, float r, int inner, int outer, Circle circle) {
        t.triangles = true;
        for (int i = 0; i < circle.cos.length - 1; i++) {
            t.rgba(inner >> 16 & 255, inner >> 8 & 255, inner & 255, inner >>> 24);
            t.vertex(cx, cy);
            t.rgba(outer >> 16 & 255, outer >> 8 & 255, outer & 255, outer >>> 24);
            t.vertex(cx + circle.cos[i + 1] * r, cy + circle.sin[i + 1] * r);
            t.vertex(cx + circle.cos[i] * r, cy + circle.sin[i] * r);
        }
    }
}
