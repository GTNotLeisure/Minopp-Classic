package com.hfstudio.minopp.render;

import javax.vecmath.Matrix4f;

import org.apache.commons.lang3.tuple.Pair;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraftforge.client.model.BakedModelWrapper;

public class HandFanModel extends BakedModelWrapper<IBakedModel> {
    private final boolean held;
    private final HandFanModel heldModel;

    public HandFanModel(IBakedModel original) {
        this(original, false);
    }

    private HandFanModel(IBakedModel original, boolean held) {
        super(original);
        this.held = held;
        heldModel = held ? null : new HandFanModel(original, true);
    }

    @Override
    public Pair<? extends IBakedModel, Matrix4f> handlePerspective(TransformType context) {
        if (context == TransformType.THIRD_PERSON_LEFT_HAND || context == TransformType.THIRD_PERSON_RIGHT_HAND) {
            HandFanItemRenderer.left(context == TransformType.THIRD_PERSON_LEFT_HAND);
            return Pair.of(heldModel, null);
        }
        return originalModel.handlePerspective(context);
    }

    @Override
    public boolean isBuiltInRenderer() {
        return held;
    }

}
