package com.hfstudio.minopp.render;

import com.hfstudio.minopp.gui.CardThemes;

public class TableDecorationRenderer {
    private static final TableDecorationMesh.Cache CACHE = new TableDecorationMesh.Cache();

    private TableDecorationRenderer() {
    }

    public static CardMesh capture() {
        CardThemes themes = CardThemes.INSTANCE;
        return CACHE.update(themes.selected().id(), TableCardArt.INSTANCE, themes.resourceRevision());
    }
}
