package com.hfstudio.minopp.render;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import com.mojang.math.Transformation;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialInfo;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.quad.BakedNormals;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class FlatIconModel implements ItemModel {
    private final ItemModel normal;
    private final ItemQuads quads;
    private final ModelRenderProperties properties;
    private final List<ItemTintSource> tints;
    private final Supplier<Vector3fc[]> extents;
    private final Matrix4fc groundTransform;
    private final Matrix4fc frameTransform;
    private final boolean animated;

    public FlatIconModel(ItemModel normal, QuadCollection source, ModelRenderProperties properties,
                         List<ItemTintSource> tints, Matrix4fc transformation) {
        this.normal = normal;
        this.properties = properties;
        this.tints = tints;
        QuadCollection.Builder planes = new QuadCollection.Builder();
        for (BakedQuad quad : source.getAll()) {
            if (quad.direction() != Direction.SOUTH) continue;
            MaterialInfo material = quad.materialInfo();
            boolean blockAtlas = material.sprite().atlasLocation().equals(TextureAtlas.LOCATION_BLOCKS);
            MaterialInfo cutout = new MaterialInfo(material.sprite(), ChunkSectionLayer.CUTOUT,
                    blockAtlas ? Sheets.cutoutBlockItemSheet() : Sheets.cutoutItemSheet(),
                    material.itemGlintRenderType(), material.itemGlintSpecialRenderType(), material.tintIndex(),
                    Direction.UP, material.lightEmission(), false);
            planes.addUnculledFace(new BakedQuad(plane(quad.position0()), plane(quad.position1()),
                    plane(quad.position2()), plane(quad.position3()), quad.packedUV0(), quad.packedUV1(),
                    quad.packedUV2(), quad.packedUV3(), Direction.UP, cutout,
                    BakedNormals.UNSPECIFIED, quad.bakedColors()));
        }
        QuadCollection geometry = planes.build();
        quads = ItemQuads.split(geometry.getAll());
        Vector3fc[] bounds = CuboidItemModelWrapper.computeExtents(geometry.getAll());
        extents = () -> bounds;
        animated = geometry.hasMaterialFlag(BakedQuad.FLAG_ANIMATED);
        groundTransform = new Matrix4f(transformation).translate(1, .25f, 1.0109375f).rotateY((float) Math.PI);
        frameTransform = new Matrix4f(transformation).translate(0, 0, .0109375f);
    }

    private static Vector3fc plane(Vector3fc vertex) {
        return new Vector3f(vertex.x(), vertex.y(), .5f);
    }

    @Override
    public void update(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver,
                       ItemDisplayContext context, ClientLevel level, ItemOwner owner, int seed) {
        boolean fastContext = context == ItemDisplayContext.GROUND && owner instanceof ItemEntity
                || context == ItemDisplayContext.FIXED && owner instanceof ItemFrame;
        if (!fastContext || !FlatIconGraphics.isFast()) {
            normal.update(output, item, resolver, context, level, owner, seed);
            return;
        }
        output.appendModelIdentityElement(this);
        ItemStackRenderState.LayerRenderState layer = output.newLayer();
        if (!tints.isEmpty()) {
            var colors = layer.tintLayers();
            for (ItemTintSource tint : tints) {
                int color = tint.calculate(item, level, owner.asLivingEntity());
                colors.add(color);
                output.appendModelIdentityElement(color);
            }
        }
        layer.setExtents(extents);
        layer.setLocalTransform(context == ItemDisplayContext.GROUND ? groundTransform : frameTransform);
        properties.applyToLayer(layer, context);
        layer.setQuads(quads);
        if (animated) output.setAnimated();
    }

    public record Unbaked(Identifier model, Optional<Transformation> transformation,
                          List<ItemTintSource> tints) implements ItemModel.Unbaked {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("model").forGetter(Unbaked::model),
                Transformation.EXTENDED_CODEC.optionalFieldOf("transformation").forGetter(Unbaked::transformation),
                ItemTintSources.CODEC.listOf().optionalFieldOf("tints", List.of()).forGetter(Unbaked::tints)
        ).apply(instance, Unbaked::new));

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
            resolver.markDependency(model);
        }

        @Override
        public ItemModel bake(BakingContext context, Matrix4fc transformation) {
            ItemModel normal = new CuboidItemModelWrapper.Unbaked(model, this.transformation, tints).bake(context, transformation);
            ModelBaker baker = context.blockModelBaker();
            ResolvedModel resolved = baker.getModel(model);
            TextureSlots textures = resolved.getTopTextureSlots();
            QuadCollection geometry = resolved.bakeTopGeometry(textures, baker, BlockModelRotation.IDENTITY);
            return new FlatIconModel(normal, geometry, ModelRenderProperties.fromResolvedModel(baker, resolved, textures),
                    tints, Transformation.compose(transformation, this.transformation));
        }

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }
    }
}
