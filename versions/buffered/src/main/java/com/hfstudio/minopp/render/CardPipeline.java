package com.hfstudio.minopp.render;

import java.util.function.Function;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public class CardPipeline extends RenderType {
    private static final Function<ResourceLocation, RenderType> TYPES = Util.memoize(texture ->
            create("minopp_table_card", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, TRANSIENT_BUFFER_SIZE, false, true,
                    CompositeState.builder().setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                            .setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).createCompositeState(true)));

    private CardPipeline(String name, VertexFormat format, Mode mode, int size, boolean crumbling, boolean sort,
                         Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    public static RenderType type(ResourceLocation texture) {
        return TYPES.apply(texture);
    }
}
