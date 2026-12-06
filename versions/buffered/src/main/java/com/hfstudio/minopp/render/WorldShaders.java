package com.hfstudio.minopp.render;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.hfstudio.minopp.gui.SettingsResources;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.server.packs.resources.ResourceProvider;

public class WorldShaders {
    private static ShaderInstance color;
    private static ShaderInstance texture;

    private WorldShaders() {
    }

    public static ShaderInstance color() {
        return color;
    }

    public static ShaderInstance texture() {
        return texture;
    }

    public static void register(ResourceProvider resources, VertexFormat textureFormat,
                                BiConsumer<ShaderInstance, Consumer<ShaderInstance>> register) {
        try {
            register.accept(new ShaderInstance(resources, SettingsResources.id("minopp:world_color"),
                    DefaultVertexFormat.POSITION_COLOR), shader -> color = shader);
            register.accept(new ShaderInstance(resources, SettingsResources.id("minopp:world_texture"),
                    textureFormat), shader -> texture = shader);
        } catch (IOException error) {
            throw new UncheckedIOException("Failed to load the Mino++ world shaders", error);
        }
    }
}
