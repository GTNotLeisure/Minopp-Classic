package com.hfstudio.minopp.render;

public class ClassicBotPose {
    public enum Part {
        HEAD, HAT, BODY, RIGHT_ARM, LEFT_ARM, RIGHT_LEG, LEFT_LEG
    }

    public interface Target {
        void part(Part part, float pitch, float yaw, float roll, float x, float y, float z);
    }

    public interface Trig {
        float sin(float value);

        float cos(float value);
    }

    private ClassicBotPose() {
    }

    public static void animate(Target target, Trig trig, float walk, float strength, float age,
                               float headYaw, float headPitch, float attack, boolean riding,
                               boolean sneaking, boolean rightHeld, boolean leftHeld) {
        float pi = (float) Math.PI;
        float headX = headPitch / (180f / pi), headY = headYaw / (180f / pi);
        float rightX = trig.cos(walk * .6662f + pi) * 2 * strength * .5f;
        float leftX = trig.cos(walk * .6662f) * 2 * strength * .5f;
        float rightLegX = trig.cos(walk * .6662f) * 1.4f * strength;
        float leftLegX = trig.cos(walk * .6662f + pi) * 1.4f * strength;
        float rightLegY = 0, leftLegY = 0;
        if (riding) {
            rightX -= pi / 5;
            leftX -= pi / 5;
            rightLegX = -pi * 2 / 5;
            leftLegX = -pi * 2 / 5;
            rightLegY = pi / 10;
            leftLegY = -pi / 10;
        }
        if (leftHeld) leftX = leftX * .5f - pi / 10;
        if (rightHeld) rightX = rightX * .5f - pi / 10;
        float bodyY = trig.sin((float) Math.sqrt(attack) * pi * 2) * .2f;
        float armZ = trig.sin(bodyY) * 5, armX = trig.cos(bodyY) * 5;
        float rightY = bodyY, leftY = bodyY;
        leftX += bodyY;
        float curve = 1 - attack;
        curve *= curve;
        curve *= curve;
        curve = 1 - curve;
        float swing = trig.sin(curve * pi);
        float bend = trig.sin(attack * pi) * -(headX - .7f) * .75f;
        rightX = (float) ((double) rightX - ((double) swing * 1.2D + (double) bend));
        rightY += bodyY * 2;
        float rightZ = trig.sin(attack * pi) * -.4f;
        if (sneaking) {
            rightX += .4f;
            leftX += .4f;
        }
        float idleRoll = trig.cos(age * .09f) * .05f + .05f;
        float idlePitch = trig.sin(age * .067f) * .05f;
        rightZ += idleRoll;
        rightX += idlePitch;
        leftX -= idlePitch;
        float headHeight = sneaking ? 1 : 0;
        float legHeight = sneaking ? 9 : 12;
        float legDepth = sneaking ? 4 : .1f;
        target.part(Part.HEAD, headX, headY, 0, 0, headHeight, 0);
        target.part(Part.HAT, headX, headY, 0, 0, headHeight, 0);
        target.part(Part.BODY, sneaking ? .5f : 0, bodyY, 0, 0, 0, 0);
        target.part(Part.RIGHT_ARM, rightX, rightY, rightZ, -armX, 2, armZ);
        target.part(Part.LEFT_ARM, leftX, leftY, -idleRoll, armX, 2, -armZ);
        target.part(Part.RIGHT_LEG, rightLegX, rightLegY, 0, -1.9f, legHeight, legDepth);
        target.part(Part.LEFT_LEG, leftLegX, leftLegY, 0, 1.9f, legHeight, legDepth);
    }
}
