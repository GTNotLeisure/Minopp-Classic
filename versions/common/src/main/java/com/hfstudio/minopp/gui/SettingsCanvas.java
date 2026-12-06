package com.hfstudio.minopp.gui;

import java.util.UUID;

import com.hfstudio.minopp.gui.ui.ClassicButtonSkin;

public interface SettingsCanvas {
    void push();

    void pop();

    void translate(float x, float y, float z);

    /**
     * Draws above base content; positive elevations add when scopes are nested.
     */
    default void foreground(float elevation, Runnable contents) {
        push();
        translate(0, 0, elevation);
        try {
            contents.run();
        } finally {
            pop();
        }
    }

    void scale(float x, float y, float z);

    void rotate(float angle);

    void shearY(float amount);

    void ring(float x, float y, float inner, float outer, int color);

    void text(String text, int x, int y, int color, boolean shadow);

    void texture(String texture, float x, float y, float width, float height, int tint);

    void texture(String texture, float x, float y, float width, float height, TextureRegion region, int tint);

    void roundRect(int x, int y, int right, int bottom, int radius, int topColor, int bottomColor);

    void backdrop(int width, int height, int mouseX, int mouseY);

    void scissor(int x, int y, int right, int bottom);

    default void scissor(float x, float y, float right, float bottom) {
        scissor((int) Math.floor(x), (int) Math.floor(y), (int) Math.ceil(right), (int) Math.ceil(bottom));
    }

    void endScissor();

    void field(SettingsField field);

    void tickField(SettingsField field);

    default void button(int x, int y, int width, int height, int state) {
        ClassicButtonSkin.draw(this, x, y, width, height, state);
    }

    void actionBar(String key, Object... args);

    void sound(String name, float pitch, float volume);

    void previewSound(String name, float pitch, float volume);

    void head(UUID player, int x, int y, int size);
}
