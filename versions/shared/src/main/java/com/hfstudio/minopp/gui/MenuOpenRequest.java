package com.hfstudio.minopp.gui;

public record MenuOpenRequest(long table, long game, long revision, View view, int card, boolean forceColor) {
    public enum View {
        LOBBY, HAND, CHOICE, ACTIVATE
    }
}
