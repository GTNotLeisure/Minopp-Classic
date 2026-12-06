package com.hfstudio.minopp.render;

import java.util.HashMap;
import java.util.Map;

import com.hfstudio.minopp.gui.SettingsResources;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.renderer.RenderType;

public class EffectPipeline extends RenderType {
    private record Key(String texture, boolean depthWrite) {
    }

    private static final Map<Key, RenderType> TEXTURES = new HashMap<>();

    private EffectPipeline(String name, VertexFormat format, Mode mode, int size, boolean crumbling, boolean sort,
                           Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    public static RenderType type(EffectMesh.Batch batch) {
        if (batch.texture() == null)
            return batch.depthWrite() ? ColorPickerPipeline.FILL : ColorPickerPipeline.PILE_FRAME;
        return TEXTURES.computeIfAbsent(new Key(batch.texture(), batch.depthWrite()), key ->
                create("minopp_effect_texture", DefaultVertexFormat.POSITION_TEX_COLOR, Mode.QUADS, 32768, false, false,
                        CompositeState.builder().setShaderState(new ShaderStateShard(WorldShaders::texture))
                                .setTextureState(new TextureStateShard(SettingsResources.id(key.texture()), false, false))
                                .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                                .setWriteMaskState(key.depthWrite() ? COLOR_DEPTH_WRITE : COLOR_WRITE).createCompositeState(false)));
    }
}
