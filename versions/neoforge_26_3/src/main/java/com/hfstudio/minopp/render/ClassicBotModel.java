package com.hfstudio.minopp.render;

import com.hfstudio.minopp.render.ClassicBotPose.Part;
import com.hfstudio.minopp.render.ClassicBotPose.Target;
import com.hfstudio.minopp.render.ClassicBotPose.Trig;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class ClassicBotModel extends HumanoidModel<BotRenderState> implements Target {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath("minopp", "bot"), "main");
    private static final Trig TRIG = new Trig() {
        public float sin(float value) {
            return Mth.sin(value);
        }

        public float cos(float value) {
            return Mth.cos(value);
        }
    };
    private final ModelPart[] parts;

    public ClassicBotModel(ModelPart root) {
        super(root);
        parts = new ModelPart[]{head, hat, body, rightArm, leftArm, rightLeg, leftLeg};
    }

    public static LayerDefinition layer() {
        return LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0), 64, 64);
    }

    @Override
    public void setupAnim(BotRenderState state) {
        ClassicBotPose.animate(this, TRIG, state.walkAnimationPos, state.walkAnimationSpeed, state.ageInTicks,
                state.yRot, state.xRot, state.swingAnimation, state.isPassenger, state.isCrouching,
                !state.rightHandItemStack.isEmpty(), !state.leftHandItemStack.isEmpty());
    }

    @Override
    public void part(Part part, float pitch, float yaw, float roll, float x, float y, float z) {
        ModelPart model = parts[part.ordinal()];
        if (part == Part.HAT) {
            // Native hats inherit the head transform in this model hierarchy.
            pitch = yaw = roll = x = y = z = 0;
        }
        model.xRot = pitch;
        model.yRot = yaw;
        model.zRot = roll;
        model.setPos(x, y, z);
    }
}
