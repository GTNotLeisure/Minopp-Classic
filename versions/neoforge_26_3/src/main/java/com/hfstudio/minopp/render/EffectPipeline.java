package com.hfstudio.minopp.render;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import com.hfstudio.minopp.gui.SettingsResources;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

public class EffectPipeline {
    private record Key(String texture, boolean depthWrite) {
    }

    private static final RenderPipeline TEXTURE = texturePipeline(true);
    private static final RenderPipeline TEXTURE_NO_WRITE = texturePipeline(false);
    public static final OitPipelineSet OIT_TEXTURE = OitPipelineSet.builder(
            Identifier.fromNamespaceAndPath("minopp", "effect_texture"),
            RenderPipeline.builder(RenderPipelines.OIT_DEBUG_FILLED_SNIPPET)
                    .withVertexShader(Identifier.withDefaultNamespace("core/position_tex_color"))
                    .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
                    .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                    .withFragmentShader(Identifier.fromNamespaceAndPath("minopp", "core/effect_texture_oit"))
                    .withCull(false)).build();
    private static final Map<Key, RenderType> TEXTURES = new HashMap<>();

    private EffectPipeline() {
    }

    private static RenderPipeline texturePipeline(boolean depthWrite) {
        return RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath("minopp", "pipeline/effect_texture" + (depthWrite ? "" : "_no_write")))
                .withFragmentShader(Identifier.fromNamespaceAndPath("minopp", "core/effect_texture_oit"))
                .withCull(false).withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, depthWrite)).build();
    }

    public static RenderType type(EffectMesh.Batch batch) {
        if (batch.texture() == null)
            return batch.depthWrite() ? ColorPickerPipeline.FILL : ColorPickerPipeline.PILE_FRAME;
        return TEXTURES.computeIfAbsent(new Key(batch.texture(), batch.depthWrite()), key ->
                RenderType.create("minopp_effect_texture", RenderSetup.builder(key.depthWrite() ? TEXTURE : TEXTURE_NO_WRITE)
                        .setOitPipelines(OIT_TEXTURE)
                        .withTexture("Sampler0", SettingsResources.id(key.texture()), () -> RenderSystem.getSamplerCache()
                                .getSampler(AddressMode.REPEAT, AddressMode.REPEAT, FilterMode.NEAREST, FilterMode.NEAREST, false))
                        .createRenderSetup()));
    }

    public static void registerPipelines(Consumer<RenderPipeline> register, Consumer<OitPipelineSet> registerOit) {
        register.accept(TEXTURE);
        register.accept(TEXTURE_NO_WRITE);
        registerOit.accept(OIT_TEXTURE);
    }
}
