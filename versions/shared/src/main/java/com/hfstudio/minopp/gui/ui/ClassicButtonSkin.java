package com.hfstudio.minopp.gui.ui;

import com.hfstudio.minopp.gui.SettingsCanvas;
import com.hfstudio.minopp.gui.TextureRegion;

public class ClassicButtonSkin {
    private static final String TEXTURE = "minopp:textures/gui/ui/classic_buttons.png";

    private ClassicButtonSkin() {
    }

    public static void draw(SettingsCanvas canvas, int x, int y, int width, int height, int state) {
        int top = state * 20;
        int half = width / 2;
        canvas.texture(TEXTURE, x, y, half, height, new TextureRegion(0, top, half, height, 200, 60), -1);
        canvas.texture(TEXTURE, x + half, y, width - half, height,
                new TextureRegion(200 - width + half, top, width - half, height, 200, 60), -1);
    }
}
