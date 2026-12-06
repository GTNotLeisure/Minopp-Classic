package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.util.Chat;
import net.minecraft.util.text.ITextComponent;

public class PlatformText {
    private PlatformText() {
    }

    public static String encode(ITextComponent text) {
        return Chat.toJson(text);
    }

    public static String display(String json) {
        return Chat.fromJson(json).getFormattedText();
    }
}
