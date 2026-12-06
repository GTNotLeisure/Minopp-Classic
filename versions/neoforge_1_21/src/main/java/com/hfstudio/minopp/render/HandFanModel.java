package com.hfstudio.minopp.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.BakedModelWrapper;

public class HandFanModel extends BakedModelWrapper<BakedModel> {
    private final Held held;

    public HandFanModel(BakedModel original) {
        super(original);
        held = new Held(original);
    }

    @Override
    public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) {
        return switch (context) {
            case THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> held;
            default -> originalModel.applyTransform(context, pose, left);
        };
    }

    private static class Held extends BakedModelWrapper<BakedModel> {
        private Held(BakedModel original) {
            super(original);
        }

        @Override
        public boolean isCustomRenderer() {
            return true;
        }
    }
}
