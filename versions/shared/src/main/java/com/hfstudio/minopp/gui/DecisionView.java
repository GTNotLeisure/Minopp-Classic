package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.PendingDecision;

public interface DecisionView {
    default void update(CardGame game, CardPlayer player, PendingDecision decision) {
    }

    default void resize(int width, int height) {
    }

    void draw(int width, int height, int mouseX, int mouseY);

    default void setActive(boolean active) {
    }

    default void key(char character, int key, int scanCode, int modifiers) {
    }

    default void key(int codepoint, int key, int scanCode, int modifiers) {
        for (char character : Character.toChars(codepoint)) key(character, key, scanCode, modifiers);
    }

    default void releaseKey(int key) {
    }

    default void click(int x, int y, int button, int modifiers) {
    }

    default void drag(int x, int y, int button) {
    }

    default void release(int button) {
    }

    default void scroll(double amount) {
    }

    default void scroll(int mouseX, int mouseY, double amount) {
        scroll(amount);
    }

    default void close() {
    }
}
