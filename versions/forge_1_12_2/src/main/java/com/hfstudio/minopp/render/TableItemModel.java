package com.hfstudio.minopp.render;

import javax.vecmath.Matrix4f;

import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraftforge.client.model.BakedModelWrapper;
import org.apache.commons.lang3.tuple.Pair;

public class TableItemModel extends BakedModelWrapper<IBakedModel> {
    public TableItemModel(IBakedModel original) {
        super(original);
    }

    public IBakedModel original() {
        return originalModel;
    }

    @Override
    public Pair<? extends IBakedModel, Matrix4f> handlePerspective(TransformType context) {
        Pair<? extends IBakedModel, Matrix4f> transformed = originalModel.handlePerspective(context);
        return Pair.of(transformed.getLeft() == originalModel ? this : transformed.getLeft(), transformed.getRight());
    }

    @Override
    public boolean isBuiltInRenderer() {
        return true;
    }

}
