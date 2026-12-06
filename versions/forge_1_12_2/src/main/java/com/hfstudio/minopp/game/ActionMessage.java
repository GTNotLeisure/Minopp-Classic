package com.hfstudio.minopp.game;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;

import com.hfstudio.minopp.util.Chat;

public class ActionMessage {

    private final Type type;
    private final ITextComponent message;

    public ActionMessage(Type type, ITextComponent message) {
        this.type = type;
        this.message = message;
    }

    public Type type() {
        return type;
    }

    public ITextComponent message() {
        return message;
    }

    private String formatted;

    public String formattedText() {
        if (formatted == null) formatted = message.getFormattedText();
        return formatted;
    }

    public ActionMessage(NBTTagCompound tag) {
        this(Type.valueOf(tag.getString("type")), Chat.fromJson(tag.getString("message")));
    }

    public NBTTagCompound toTag() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("type", type.name());
        tag.setString("message", Chat.toJson(message));
        return tag;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ActionMessage that)) return false;
        return type == that.type && message.equals(that.message);
    }

    @Override
    public int hashCode() {
        // Text hashing remains consistent with component equality without depending on style internals.
        return type.hashCode() * 31 + message.getUnformattedText()
                .hashCode();
    }

    public enum Type {

        STATE,
        FAIL,
        MESSAGE_ALL;

        public boolean isEphemeral() {
            return this == FAIL || this == MESSAGE_ALL;
        }
    }

    public static final ActionMessage NO_GAME = new ActionMessage(
            Type.STATE,
            Chat.translatable("game.minopp.play.no_game"));
}
