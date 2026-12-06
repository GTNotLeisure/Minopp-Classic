package com.hfstudio.minopp.render;

import java.util.function.Consumer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class HandFanItemRenderer implements SpecialModelRenderer<CardMesh> {
    private final boolean left;
    private final SubmitNodeStorage layers = new SubmitNodeStorage();

    public HandFanItemRenderer(boolean left) {
        this.left = left;
    }

    public record Unbaked(boolean left) implements SpecialModelRenderer.Unbaked<CardMesh> {
        public static final MapCodec<Unbaked> CODEC = Codec.BOOL.optionalFieldOf("left", false).xmap(Unbaked::new, Unbaked::left);

        @Override
        public SpecialModelRenderer<CardMesh> bake(BakingContext context) {
            return new HandFanItemRenderer(left);
        }

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }
    }

    @Override
    public CardMesh extractArgument(ItemStack stack) {
        return HandFanRenderer.capture(stack, left);
    }

    @Override
    public void submit(CardMesh mesh, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        if (mesh == null || mesh.batches().isEmpty()) return;
        TableCardGraphics.draw(mesh, pose, layers, light, overlay, 0);
        WorldFeatureRenderer.submit(layers, collector);
        if (outline != 0) TableCardGraphics.outline(mesh, pose, collector, outline);
    }

    @Override
    public void getExtents(Consumer<Vector3fc> out) {
        HandFanMesh.extents(left, (x, y, z) -> out.accept(new Vector3f(x, y, z)));
    }
}
