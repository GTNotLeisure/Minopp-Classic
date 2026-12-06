package com.hfstudio.minopp.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

import com.hfstudio.minopp.render.CardMesh.Art;
import com.hfstudio.minopp.render.CardMesh.Artwork;
import com.hfstudio.minopp.render.CardMesh.VertexSink;
import com.hfstudio.minopp.render.SpriteContour.Edge;
import com.hfstudio.minopp.render.TableCards.Played;
import com.hfstudio.minopp.render.TableHandMotion.Pose;

public class TableCardMesh {
    private static final float[] JITTER = new float[512 * 3];

    static {
        Random random = new Random(1);
        for (int i = 0; i < JITTER.length; i++) JITTER[i] = random.nextFloat();
    }

    public static CardMesh build(TableCards cards, String viewerTheme, Function<UUID, String> ownerTheme, Art art) {
        Builder mesh = new Builder(art);
        if (!cards.active()) return CardMesh.EMPTY;
        float thickness = 20f / 36;
        mesh.place(.5f, .94f, .5f, .5f, .4f, 0, 0, thickness, 0);
        List<Artwork> back = art.back(cards.drawBack(), false, viewerTheme);
        for (Artwork layer : back) {
            if (layer.texture() == null) continue;
            mesh.extrude(layer, .32f, .5f, -thickness, 0);
            break;
        }
        mesh.face(back, .32f, .5f, .001f, 0xFFFFFF);
        for (int i = 0; i < cards.played().size(); i++) {
            Played card = cards.played().get(i);
            mesh.pile(1.5f, 1.5f, card.index(), i);
            mesh.face(art.layers(card.face(), ownerTheme.apply(card.owner())), .52f, .8f, 0, 0xBBBBBB);
        }
        if (cards.top() != null) {
            mesh.place(1.5f, .94f, 1.5f, .3f, .3f, 0, 0, cards.played().size() / 56f + .01f, 0);
            mesh.face(art.layers(cards.top(), ownerTheme.apply(cards.owner())), .52f, .8f, 0, 0xFFFFFF);
        }
        for (int i = 0; i < cards.discarded().size(); i++) {
            Played card = cards.discarded().get(i);
            mesh.pile(2.25f, .75f, card.index(), i);
            mesh.face(art.layers(card.face(), viewerTheme), .52f, .8f, 0, 0xFFFFFF);
        }
        return mesh.build();
    }

    public static CardMesh flight(List<Pose> poses, String theme, Art art) {
        Builder mesh = new Builder(art);
        for (Pose pose : poses) {
            // The Classic Y rotation follows the flight direction before laying the card flat.
            mesh.place(pose.x(), pose.y(), pose.z(), .5f, .5f, 0, 0, pose.layer() / 48f,
                    -pose.angle() + (float) Math.PI / 2);
            mesh.face(art.back(pose.back(), pose.dark(), theme), .32f, .5f, 0, 0xFFFFFF);
        }
        return mesh.build();
    }

    public static class Cache {
        private TableCards cards;
        private List<String> themes = List.of();
        private long revision = -1;
        private long artRevision = -1;
        private CardMesh mesh;

        public CardMesh update(TableCards cards, String viewerTheme, Function<UUID, String> ownerTheme, Art art, long revision) {
            long nextArtRevision = art.revision();
            if (!sameGeometry(cards, this.cards) || this.revision != revision || artRevision != nextArtRevision
                    || !sameThemes(cards, viewerTheme, ownerTheme)) {
                List<String> themes = new ArrayList<>();
                themes.add(viewerTheme);
                themes.add(ownerTheme.apply(cards.owner()));
                for (Played card : cards.played()) themes.add(ownerTheme.apply(card.owner()));
                mesh = build(cards, viewerTheme, ownerTheme, art);
                this.cards = cards;
                this.themes = List.copyOf(themes);
                this.revision = revision;
                artRevision = nextArtRevision;
            }
            return mesh;
        }

        private boolean sameThemes(TableCards cards, String viewerTheme, Function<UUID, String> ownerTheme) {
            if (themes.size() != cards.played().size() + 2 || !themes.get(0).equals(viewerTheme)
                    || !themes.get(1).equals(ownerTheme.apply(cards.owner()))) return false;
            for (int i = 0; i < cards.played().size(); i++)
                if (!themes.get(i + 2).equals(ownerTheme.apply(cards.played().get(i).owner()))) return false;
            return true;
        }

        private static boolean sameGeometry(TableCards a, TableCards b) {
            return b != null && a.active() == b.active() && Objects.equals(a.drawBack(), b.drawBack())
                    && Objects.equals(a.top(), b.top()) && Objects.equals(a.owner(), b.owner())
                    && a.played().equals(b.played()) && a.discarded().equals(b.discarded());
        }
    }

    private static class Builder {
        private final Art art;
        private final CardMesh.Builder mesh = new CardMesh.Builder();
        private float cx, cy, cz, scale, vertical, ox, oy, oz, cosine, sine;
        private float nx, ny = 1, nz;

        private Builder(Art art) {
            this.art = art;
        }

        private CardMesh build() {
            return mesh.build();
        }

        private void place(float x, float y, float z, float scale, float vertical, float ox, float oy, float oz, float angle) {
            cx = x;
            cy = y;
            cz = z;
            this.scale = scale;
            this.vertical = vertical;
            this.ox = ox;
            this.oy = oy;
            this.oz = oz;
            cosine = (float) Math.cos(angle);
            sine = (float) Math.sin(angle);
        }

        private void pile(float x, float z, int index, int layer) {
            int offset = (index & 511) * 3;
            place(x, .94f, z, .3f, .3f, JITTER[offset] * .3f - .15f,
                    JITTER[offset + 1] * .3f - .15f, layer / 56f, JITTER[offset + 2] * .8f - .4f);
        }

        private void vertex(VertexSink batch, float x, float y, float z, float u, float v, int color) {
            batch.vertex(cx + (ox + x * cosine - y * sine) * scale,
                    cy + (oz + z) * vertical, cz - (oy + x * sine + y * cosine) * scale, u, v, color, nx, ny, nz);
        }

        private void face(List<Artwork> layers, float halfWidth, float halfHeight, float z, int color) {
            nx = nz = 0;
            ny = 1;
            for (int i = 0; i < layers.size(); i++) {
                Artwork layer = layers.get(i);
                if (layer.texture() == null) continue;
                VertexSink batch = mesh.vertices(i, layer.texture());
                int mixed = tint(color, layer.tint());
                float depth = z + .002f * i;
                vertex(batch, -halfWidth, halfHeight, depth, 0, 0, mixed);
                vertex(batch, -halfWidth, -halfHeight, depth, 0, 1, mixed);
                vertex(batch, halfWidth, -halfHeight, depth, 1, 1, mixed);
                vertex(batch, halfWidth, halfHeight, depth, 1, 0, mixed);
            }
        }

        private void extrude(Artwork layer, float halfWidth, float halfHeight, float z0, float z1) {
            VertexSink batch = mesh.vertices(0, layer.texture());
            for (Edge edge : art.contour(layer.texture()).edges()) {
                float x0 = (edge.x0() * 2 - 1) * halfWidth, y0 = (edge.y0() * 2 - 1) * halfHeight;
                float x1 = (edge.x1() * 2 - 1) * halfWidth, y1 = (edge.y1() * 2 - 1) * halfHeight;
                nx = edge.nx() * cosine - edge.ny() * sine;
                ny = 0;
                nz = -(edge.nx() * sine + edge.ny() * cosine);
                int color = tint(0xFFFFFF, layer.tint());
                vertex(batch, x0, y0, z0, edge.u0(), edge.v0(), color);
                vertex(batch, x1, y1, z0, edge.u1(), edge.v1(), color);
                vertex(batch, x1, y1, z1, edge.u1(), edge.v1(), color);
                vertex(batch, x0, y0, z1, edge.u0(), edge.v0(), color);
            }
        }

        private static int tint(int color, int tint) {
            return 0xFF000000 | ((color >> 16 & 255) * (tint >> 16 & 255) / 255) << 16
                    | ((color >> 8 & 255) * (tint >> 8 & 255) / 255) << 8 | (color & 255) * (tint & 255) / 255;
        }
    }
}
