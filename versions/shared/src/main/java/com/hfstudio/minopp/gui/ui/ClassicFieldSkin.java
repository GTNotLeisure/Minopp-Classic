package com.hfstudio.minopp.gui.ui;

import com.hfstudio.minopp.gui.SettingsCanvas;

public class ClassicFieldSkin {
    private ClassicFieldSkin() {
    }

    public static void draw(SettingsCanvas canvas, int x, int y, int width, int height, Runnable contents) {
        canvas.roundRect(x - 1, y - 1, x + width + 1, y + height + 1, 0, 0xFFA0A0A0, 0xFFA0A0A0);
        canvas.roundRect(x, y, x + width, y + height, 0, 0xFF000000, 0xFF000000);
        canvas.push();
        canvas.translate(4, (height - 8) / 2, 0);
        try {
            contents.run();
        } finally {
            canvas.pop();
        }
    }
}
