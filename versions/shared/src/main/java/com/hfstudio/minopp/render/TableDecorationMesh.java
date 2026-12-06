package com.hfstudio.minopp.render;

import java.util.List;

import com.hfstudio.minopp.game.CardColor;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.render.CardMesh.Art;
import com.hfstudio.minopp.render.CardMesh.Artwork;
import com.hfstudio.minopp.render.CardMesh.VertexSink;

public class TableDecorationMesh {
    private static final CardFace BLUE = new CardFace("number", CardColor.BLUE, 7);
    private static final CardFace RED = new CardFace("number", CardColor.RED, 5);
    private static final CardFace WILD = new CardFace("wild_draw4", CardColor.WILD, -1);

    private TableDecorationMesh() {
    }

    public static CardMesh build(String theme, Art art) {
        CardMesh.Builder mesh = new CardMesh.Builder();
        card(mesh, art.layers(BLUE, theme), -.12f, .02f, .002f, -14);
        card(mesh, art.layers(RED, theme), .1f, -.04f, .006f, 12);
        card(mesh, art.layers(WILD, theme), .02f, .12f, .01f, 3);
        return mesh.build();
    }

    private static void card(CardMesh.Builder mesh, List<Artwork> layers, float x, float y, float depth, float angle) {
        float cosine = (float) Math.cos(Math.toRadians(angle));
        float sine = (float) Math.sin(Math.toRadians(angle));
        for (int i = 0; i < layers.size(); i++) {
            Artwork layer = layers.get(i);
            if (layer.texture() == null) continue;
            VertexSink out = mesh.vertices(i, layer.texture());
            float height = .5f + .26f + depth + .002f * i;
            int color = 0xFF000000 | layer.tint();
            vertex(out, x, y, height, cosine, sine, -.13f, .2f, 0, 0, color);
            vertex(out, x, y, height, cosine, sine, -.13f, -.2f, 0, 1, color);
            vertex(out, x, y, height, cosine, sine, .13f, -.2f, 1, 1, color);
            vertex(out, x, y, height, cosine, sine, .13f, .2f, 1, 0, color);
        }
    }

    private static void vertex(VertexSink out, float x, float y, float height, float cosine, float sine,
                               float localX, float localY, float u, float v, int color) {
        out.vertex(.5f + x + localX * cosine - localY * sine, height,
                .5f - y - localX * sine - localY * cosine, u, v, color, 0, 1, 0);
    }

    public static class Cache {
        private String theme;
        private long resources = -1, artwork = -1;
        private CardMesh mesh = CardMesh.EMPTY;

        public CardMesh update(String theme, Art art, long resources) {
            if (!theme.equals(this.theme) || resources != this.resources || art.revision() != artwork) {
                mesh = build(theme, art);
                this.theme = theme;
                this.resources = resources;
                artwork = art.revision();
            }
            return mesh;
        }
    }
}
