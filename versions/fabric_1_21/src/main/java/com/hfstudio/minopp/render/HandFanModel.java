package com.hfstudio.minopp.render;

import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.block.model.ItemTransforms;

public class HandFanModel extends TableItemModel {
    public HandFanModel(BakedModel original) {
        super(original);
    }

    @Override
    public ItemTransforms getTransforms() {
        return ItemTransforms.NO_TRANSFORMS;
    }
}
