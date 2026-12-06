package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.game.TableConfig;
import com.hfstudio.minopp.game.CardPack;

public record SettingsEdit(Kind kind, String key, int value) {
    public enum Kind {
        APPLY, RULE, PACK, PRESET, COUNT
    }

    public static final SettingsEdit APPLY = new SettingsEdit(Kind.APPLY, "", 0);

    public void apply(TableConfig target, TableConfig replacement) {
        switch (kind) {
            case APPLY -> target.fromTag(replacement.toTag());
            case RULE -> target.set(key, value);
            case PACK -> target.setPackEnabled(key, value != 0);
            case PRESET -> {
                if (CardPack.get(key) != null) target.resetToPreset(key);
            }
            case COUNT -> target.setCount(key, value);
        }
    }
}
