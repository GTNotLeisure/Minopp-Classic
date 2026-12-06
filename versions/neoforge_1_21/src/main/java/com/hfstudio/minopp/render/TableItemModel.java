package com.hfstudio.minopp.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.BakedModelWrapper;

public class TableItemModel extends BakedModelWrapper<BakedModel> {
    public TableItemModel(BakedModel original) {
        super(original);
    }

    public BakedModel original() {
        return originalModel;
    }

    @Override
    public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) {
        BakedModel transformed = originalModel.applyTransform(context, pose, left);
        return transformed == originalModel ? this : transformed;
    }

    @Override
    public boolean isCustomRenderer() {
        return true;
    }
}
