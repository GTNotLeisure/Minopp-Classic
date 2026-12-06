package com.hfstudio.minopp.gui;

public enum HandAction {
    PLAY("play"),
    SHOUT("shout"),
    DOUBT("doubt"),
    DRAW("draw"),
    PREVIOUS("previous"),
    NEXT("next"),
    CONFIRM("confirm"),
    STACK("stack"),
    HAND("hand"),
    SHOUT_MODIFIER("shout_modifier"),
    FLEX_MODIFIER("flex_modifier");

    public final String id;

    HandAction(String id) {
        this.id = id;
    }

    public boolean modifier() {
        return this == SHOUT_MODIFIER || this == FLEX_MODIFIER;
    }
}
