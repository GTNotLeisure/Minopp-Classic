package com.hfstudio.minopp.render;

import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.render.TableRollMotion.Sounds;

public record EffectFrame(TableCards table, long now, Camera camera, EffectPoint balloon, String theme, Art art,
                          Sounds sounds) {
    public record Camera(float yaw, float pitch, double x, double y, double z) {
    }

    public interface Art extends CardMesh.Art {
        String symbol(CardFace face, String theme);
    }
}
