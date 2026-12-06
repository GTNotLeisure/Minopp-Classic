package com.hfstudio.minopp.game;

import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.platform.TextComponents;

import net.minecraft.network.chat.Component;

public record ActionMessage(Type type, Component message) {

    public ActionMessage(GameData tag) {
        this(Type.valueOf(tag.getString("type")), TextComponents.decode(tag.getString("message")));
    }

    public String formattedText() {
        return TextComponents.formatted(message);
    }

    public GameData toTag() {
        GameData tag = new GameData();
        tag.putString("type", type.name());
        tag.putString("message", TextComponents.encode(message));
        return tag;
    }

    public enum Type {
        STATE, FAIL, MESSAGE_ALL;

        public boolean isEphemeral() {
            return this == FAIL || this == MESSAGE_ALL;
        }
    }

    public static final ActionMessage NO_GAME = new ActionMessage(
            Type.STATE, Component.translatable("game.minopp.play.no_game"));
}
