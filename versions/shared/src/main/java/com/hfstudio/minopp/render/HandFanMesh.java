package com.hfstudio.minopp.render;

import java.util.List;

import com.hfstudio.minopp.render.CardMesh.Art;
import com.hfstudio.minopp.render.CardMesh.Artwork;
import com.hfstudio.minopp.render.CardMesh.VertexSink;
import com.hfstudio.minopp.render.HandFanView.Sides;
import com.hfstudio.minopp.render.SpriteContour.Edge;

public class HandFanMesh {
    @FunctionalInterface
    public interface PointSink {
        void point(float x, float y, float z);
    }

    private HandFanMesh() {
    }

    public static CardMesh build(HandFanView view, String theme, boolean left, Art art) {
        CardMesh.Builder mesh = new CardMesh.Builder();
        for (int i = 0; i < view.cards().size(); i++) {
            Sides sides = view.cards().get(i);
            boolean exposed = view.visible() && !view.own() && sides.front() != null;
            List<Artwork> outer = exposed ? art.layers(sides.front(), theme) : art.back(sides.back(), false, theme);
            List<Artwork> inner = view.visible() && sides.front() != null ? art.layers(sides.front(), theme) : art.back(sides.back(), false, theme);
            Placement place = new Placement(i, view.cards().size(), left);
            for (Artwork layer : outer) {
                if (layer.texture() == null) continue;
                VertexSink out = mesh.vertices(0, layer.texture());
                int color = 0xFF000000 | layer.tint();
                for (Edge edge : art.contour(layer.texture()).edges()) {
                    float x0 = (edge.x0() * 2 - 1) * .32f, y0 = (edge.y0() * 2 - 1) * .5f;
                    float x1 = (edge.x1() * 2 - 1) * .32f, y1 = (edge.y1() * 2 - 1) * .5f;
                    place.vertex(out, x0, y0, -.008f, edge.u0(), edge.v0(), color, edge.nx(), edge.ny(), 0);
                    place.vertex(out, x1, y1, -.008f, edge.u1(), edge.v1(), color, edge.nx(), edge.ny(), 0);
                    place.vertex(out, x1, y1, 0, edge.u1(), edge.v1(), color, edge.nx(), edge.ny(), 0);
                    place.vertex(out, x0, y0, 0, edge.u0(), edge.v0(), color, edge.nx(), edge.ny(), 0);
                }
                break;
            }
            face(mesh, place, outer, .0003f, false);
            face(mesh, place, inner, -.0083f, true);
        }
        return mesh.build();
    }

    private static void face(CardMesh.Builder mesh, Placement place, List<Artwork> layers, float depth, boolean flipped) {
        float mirror = flipped ? -1 : 1;
        for (int i = 0; i < layers.size(); i++) {
            Artwork layer = layers.get(i);
            if (layer.texture() == null) continue;
            VertexSink out = mesh.vertices(i, layer.texture());
            float z = depth + (flipped ? -.0002f : .0002f) * i;
            int color = 0xFF000000 | layer.tint();
            place.vertex(out, -.32f * mirror, .5f, z, 0, 0, color, 0, 0, mirror);
            place.vertex(out, -.32f * mirror, -.5f, z, 0, 1, color, 0, 0, mirror);
            place.vertex(out, .32f * mirror, -.5f, z, 1, 1, color, 0, 0, mirror);
            place.vertex(out, .32f * mirror, .5f, z, 1, 0, color, 0, 0, mirror);
        }
    }

    public static void extents(boolean left, PointSink out) {
        for (int count = 1; count <= TableHands.FAN_LIMIT; count++)
            for (int i = 0; i < count; i++) {
                Placement place = new Placement(i, count, left);
                for (int corner = 0; corner < 8; corner++)
                    place.vertex((x, y, z, u, v, color, nx, ny, nz) -> out.point(x, y, z),
                            (corner & 1) == 0 ? -.32f : .32f, (corner & 2) == 0 ? -.5f : .5f,
                            (corner & 4) == 0 ? -.0183f : .0103f, 0, 0, -1, 0, 0, 1);
            }
    }

    public static class Cache {
        private HandFanView view;
        private String theme;
        private boolean left;
        private long resources = -1, artwork = -1;
        private CardMesh mesh = CardMesh.EMPTY;

        public CardMesh update(HandFanView view, String theme, boolean left, Art art, long resources) {
            if (!view.equals(this.view) || !theme.equals(this.theme) || left != this.left || resources != this.resources || art.revision() != artwork) {
                mesh = build(view, theme, left, art);
                this.view = view;
                this.theme = theme;
                this.left = left;
                this.resources = resources;
                artwork = art.revision();
            }
            return mesh;
        }
    }

    private static class Placement {
        private final float cosine, sine, depth, yawCosine, yawSine;
        private static final float TILT_COSINE = (float) Math.cos(Math.toRadians(340));
        private static final float TILT_SINE = (float) Math.sin(Math.toRadians(340));

        private Placement(int index, int count, boolean left) {
            float spread = Math.min(110, (count - 1) * 13f);
            float angle = count == 1 ? 0 : spread * (index / (float) (count - 1) - .5f);
            cosine = (float) Math.cos(Math.toRadians(angle));
            sine = (float) Math.sin(Math.toRadians(angle));
            depth = (index - (count - 1) * .5f) * .011f;
            yawCosine = (float) Math.cos(Math.toRadians(left ? 25 : -25));
            yawSine = (float) Math.sin(Math.toRadians(left ? 25 : -25));
        }

        private void vertex(VertexSink out, float x, float y, float z, float u, float v, int color, float nx, float ny, float nz) {
            float rx = x * cosine - (y + .425f) * sine, ry = x * sine + (y + .425f) * cosine;
            float rz = z + depth;
            float px = rx * yawCosine + rz * yawSine, pz = -rx * yawSine + rz * yawCosine;
            float py = ry * TILT_COSINE - pz * TILT_SINE;
            pz = ry * TILT_SINE + pz * TILT_COSINE;
            float qx = nx * cosine - ny * sine, qy = nx * sine + ny * cosine;
            float qz = -qx * yawSine + nz * yawCosine;
            qx = qx * yawCosine + nz * yawSine;
            float ty = qy * TILT_COSINE - qz * TILT_SINE;
            qz = qy * TILT_SINE + qz * TILT_COSINE;
            out.vertex(.5f - px * .5625f, .53125f + py * .5625f, .5f - pz * .5625f, u, v, color, -qx, ty, -qz);
        }
    }
}
