package com.hfstudio.minopp.gui;

public record TextureRegion(int x, int y, int width, int height, int textureWidth, int textureHeight) {
    public static final TextureRegion FULL = new TextureRegion(0, 0, 1, 1, 1, 1);
}
