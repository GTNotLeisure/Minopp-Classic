package com.hfstudio.minopp.render;

import com.hfstudio.minopp.gui.SettingsThemes;

public class TableDecorationRenderer {
    private static final TableDecorationMesh.Cache CACHE = new TableDecorationMesh.Cache();

    private TableDecorationRenderer() {
    }

    public static CardMesh capture() {
        SettingsThemes themes = SettingsThemes.INSTANCE;
        return CACHE.update(themes.selected().id(), TableCardArt.INSTANCE, themes.resourceRevision());
    }
}
