package com.hfstudio.minopp.render;

import net.minecraft.client.renderer.ShaderInstance;

public class WorldShaders {
    private static ShaderInstance color;
    private static ShaderInstance texture;

    private WorldShaders() {
    }

    public static void setColor(ShaderInstance shader) {
        color = shader;
    }

    public static void setTexture(ShaderInstance shader) {
        texture = shader;
    }

    public static ShaderInstance color() {
        return color;
    }

    public static ShaderInstance texture() {
        return texture;
    }
}
