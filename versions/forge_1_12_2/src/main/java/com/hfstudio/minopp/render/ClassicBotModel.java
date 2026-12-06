package com.hfstudio.minopp.render;

import com.hfstudio.minopp.render.ClassicBotPose.Part;
import com.hfstudio.minopp.render.ClassicBotPose.Target;
import com.hfstudio.minopp.render.ClassicBotPose.Trig;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;

public class ClassicBotModel extends ModelBiped implements Target {
    private static final Trig TRIG = new Trig() {
        public float sin(float value) {
            return MathHelper.sin(value);
        }

        public float cos(float value) {
            return MathHelper.cos(value);
        }
    };
    private final ModelRenderer[] parts;

    public ClassicBotModel() {
        super(0, 0, 64, 64);
        parts = new ModelRenderer[]{bipedHead, bipedHeadwear, bipedBody, bipedRightArm, bipedLeftArm, bipedRightLeg, bipedLeftLeg};
    }

    @Override
    public void setRotationAngles(float walk, float strength, float age, float headYaw, float headPitch, float scale, Entity entity) {
        isSneak = entity.isSneaking();
        ClassicBotPose.animate(this, TRIG, walk, strength, age, headYaw, headPitch, swingProgress,
                isRiding, isSneak, rightArmPose != ArmPose.EMPTY, leftArmPose != ArmPose.EMPTY);
    }

    @Override
    public void render(Entity entity, float walk, float strength, float age, float headYaw, float headPitch, float scale) {
        setRotationAngles(walk, strength, age, headYaw, headPitch, scale, entity);
        if (isChild) {
            GlStateManager.pushMatrix();
            GlStateManager.scale(.75f, .75f, .75f);
            GlStateManager.translate(0, 16 * scale, 0);
            bipedHead.render(scale);
            GlStateManager.popMatrix();
            GlStateManager.pushMatrix();
            GlStateManager.scale(.5f, .5f, .5f);
            GlStateManager.translate(0, 24 * scale, 0);
            renderBody(scale);
            GlStateManager.popMatrix();
        } else {
            bipedHead.render(scale);
            renderBody(scale);
        }
    }

    private void renderBody(float scale) {
        bipedBody.render(scale);
        bipedRightArm.render(scale);
        bipedLeftArm.render(scale);
        bipedRightLeg.render(scale);
        bipedLeftLeg.render(scale);
        bipedHeadwear.render(scale);
    }

    @Override
    public void part(Part part, float pitch, float yaw, float roll, float x, float y, float z) {
        ModelRenderer model = parts[part.ordinal()];
        model.rotateAngleX = pitch;
        model.rotateAngleY = yaw;
        model.rotateAngleZ = roll;
        model.setRotationPoint(x, y, z);
    }
}
