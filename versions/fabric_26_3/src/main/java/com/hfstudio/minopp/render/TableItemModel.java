package com.hfstudio.minopp.render;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Transformation;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.FoilType;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.client.rendering.v1.SubmitRenderPhases;
import net.fabricmc.fabric.api.client.rendering.v1.FabricOrderedSubmitNodeCollector;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class TableItemModel implements ItemModel {
    private final ItemQuads wood;
    private final ModelRenderProperties properties;
    private final Matrix4fc transformation;
    private final Vector3fc[] woodExtents;
    private final boolean animated;
    private final ItemTransform[] frameTransforms = new ItemTransform[8];
    private final Map<ItemDisplayContext, Renderer> renderers = new EnumMap<>(ItemDisplayContext.class);
    private CardMesh lastCards;
    private Supplier<Vector3fc[]> extents;

    public TableItemModel(QuadCollection wood, ModelRenderProperties properties, Matrix4fc transformation) {
        this.wood = ItemQuads.split(wood.getAll());
        this.properties = properties;
        this.transformation = transformation;
        woodExtents = CuboidItemModelWrapper.computeExtents(wood.getAll());
        animated = wood.hasMaterialFlag(2);
        ItemTransform fixed = properties.transforms().getTransform(ItemDisplayContext.FIXED);
        for (int rotation = 0; rotation < frameTransforms.length; rotation++) {
            Vector3f translation = new Vector3f(fixed.translation())
                    .add(2 * TableFramePose.x(rotation), 2 * TableFramePose.y(rotation), 0);
            frameTransforms[rotation] = new ItemTransform(fixed.rotation(), translation, fixed.scale());
        }
    }

    @Override
    public void update(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver,
                       ItemDisplayContext context, ClientLevel level, ItemOwner owner, int seed) {
        CardMesh cards = TableDecorationRenderer.capture();
        if (cards != lastCards) {
            Set<Vector3fc> points = new HashSet<>();
            for (Vector3fc point : woodExtents) points.add(point);
            addCardExtents(cards, points::add);
            Vector3fc[] snapshot = points.toArray(Vector3fc[]::new);
            extents = () -> snapshot;
            lastCards = cards;
        }
        output.appendModelIdentityElement(this);
        output.appendModelIdentityElement(cards);
        ItemStackRenderState.LayerRenderState layer = output.newLayer();
        if (item.hasFoil()) {
            layer.setFoilType(FoilType.STANDARD);
            output.setAnimated();
            output.appendModelIdentityElement(FoilType.STANDARD);
        }
        if (animated) output.setAnimated();
        layer.setExtents(extents);
        layer.setLocalTransform(transformation);
        properties.applyToLayer(layer, context);
        if (context == ItemDisplayContext.FIXED && owner instanceof ItemFrame frame)
            layer.setItemTransform(frameTransforms[frame.getRotation() & 7]);
        layer.setupSpecialModel(renderers.computeIfAbsent(context, value -> new Renderer(wood, value)), cards);
    }

    private static void addCardExtents(CardMesh cards, Consumer<Vector3fc> out) {
        for (CardMesh.Batch batch : cards.batches())
            batch.emit((x, y, z, u, v, color, nx, ny, nz) -> out.accept(new Vector3f(x, y, z)));
    }

    public record Unbaked(Identifier model, Optional<Transformation> transformation) implements ItemModel.Unbaked {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("model").forGetter(Unbaked::model),
                Transformation.EXTENDED_CODEC.optionalFieldOf("transformation").forGetter(Unbaked::transformation)
        ).apply(instance, Unbaked::new));

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
            resolver.markDependency(model);
        }

        @Override
        public ItemModel bake(BakingContext context, Matrix4fc transformation) {
            ModelBaker baker = context.blockModelBaker();
            ResolvedModel resolved = baker.getModel(model);
            TextureSlots textures = resolved.getTopTextureSlots();
            QuadCollection wood = resolved.bakeTopGeometry(textures, baker, BlockModelRotation.IDENTITY);
            return new TableItemModel(wood, ModelRenderProperties.fromResolvedModel(baker, resolved, textures),
                    Transformation.compose(transformation, this.transformation));
        }

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }
    }

    private static class Renderer implements SpecialModelRenderer<CardMesh> {
        private static final int[] NO_TINTS = new int[0];
        private final ItemQuads wood;
        private final ItemDisplayContext context;
        private final SubmitNodeStorage layers = new SubmitNodeStorage();

        private Renderer(ItemQuads wood, ItemDisplayContext context) {
            this.wood = wood;
            this.context = context;
        }

        @Override
        public CardMesh extractArgument(ItemStack stack) {
            return TableDecorationRenderer.capture();
        }

        @Override
        public void submit(CardMesh cards, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
            ((FabricOrderedSubmitNodeCollector) layers.order(0)).submitCustom(SubmitRenderPhases.SOLID,
                    new ItemFeatureRenderer.Submit(pose.last().copy(), context, light, overlay, 0, NO_TINTS,
                            wood.all(), foil ? FoilType.STANDARD : FoilType.NONE));
            TableCardGraphics.draw(cards, pose, layers, light, overlay, 1);
            WorldFeatureRenderer.submit(layers, collector);
            if (outline != 0) {
                ((FabricOrderedSubmitNodeCollector) collector.order(0)).submitCustom(SubmitRenderPhases.OUTLINE,
                        new ItemFeatureRenderer.Submit(pose.last().copy(), context, light, overlay, outline, NO_TINTS,
                                wood.all(), FoilType.NONE));
                TableCardGraphics.outline(cards, pose, collector, outline);
            }
        }

        @Override
        public void getExtents(Consumer<Vector3fc> out) {
            for (Vector3fc point : CuboidItemModelWrapper.computeExtents(wood.all())) out.accept(point);
            addCardExtents(TableDecorationRenderer.capture(), out);
        }
    }
}
