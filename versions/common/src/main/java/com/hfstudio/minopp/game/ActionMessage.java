package com.hfstudio.minopp.game;

import net.minecraft.network.chat.Component;

public record ActionMessage(Type type, Component message) {

    public enum Type {
        STATE, FAIL, MESSAGE_ALL
    }
}
