package com.hfstudio.minopp.gui;

import net.minecraft.client.settings.KeyBinding;

public class ActionKeyBinding extends KeyBinding {
    public ActionKeyBinding(String description, int keyCode, String category) {
        super(description, keyCode, category);
    }

    @Override
    public boolean isActiveAndMatches(int keyCode) {
        // Raw hand input is dispatched separately; preserve queued vanilla key presses.
        return false;
    }
}
