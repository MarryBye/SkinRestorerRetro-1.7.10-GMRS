package com.marrybye.skinrestorerretro.client;

import static org.junit.Assert.assertEquals;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;

import org.junit.Test;

/** Compares the pose with HumanoidModel#setupAnim of Minecraft 26.4. */
public class ModernPoseTest {

    private static final float DELTA = 1.0E-5F;

    private static ModelBiped pose(boolean sneak, boolean riding, boolean crouching) {
        ModelBiped model = new ModelBiped();
        model.isSneak = sneak;
        model.isRiding = riding;
        model.setRotationAngles(3.0F, 0.7F, 40.0F, 20.0F, 10.0F, 0.0625F, null);
        ModernPose.apply(model, crouching);
        return model;
    }

    private static void part(ModelRenderer part, float y, float z, float yaw, float roll) {
        assertEquals(y, part.rotationPointY, DELTA);
        assertEquals(z, part.rotationPointZ, DELTA);
        assertEquals(yaw, part.rotateAngleY, DELTA);
        assertEquals(roll, part.rotateAngleZ, DELTA);
    }

    @Test
    public void standing() {
        ModelBiped model = pose(false, false, true);
        part(model.bipedRightLeg, 12.0F, 0.0F, 0.005F, 0.005F);
        part(model.bipedLeftLeg, 12.0F, 0.0F, -0.005F, -0.005F);
        assertEquals((float) Math.cos(3.0F * 0.6662F) * 1.4F * 0.7F, model.bipedRightLeg.rotateAngleX, 1.0E-3F);
    }

    @Test
    public void capeLeanIsLimited() {
        assertEquals(0.0F, ModernPose.excessLean(-40.0F), DELTA);
        assertEquals(0.0F, ModernPose.excessLean(150.0F), DELTA);
        assertEquals(25.0F, ModernPose.excessLean(200.0F), DELTA);
        assertEquals(5.0F, ModernPose.limitSideLean(5.0F), DELTA);
        assertEquals(10.0F, ModernPose.limitSideLean(60.0F), DELTA);
        assertEquals(-10.0F, ModernPose.limitSideLean(-60.0F), DELTA);
    }

    @Test
    public void riding() {
        ModelBiped model = pose(false, true, true);
        part(model.bipedRightLeg, 12.0F, 0.0F, (float) (Math.PI / 10), 0.07853982F);
        part(model.bipedLeftLeg, 12.0F, 0.0F, (float) (-Math.PI / 10), -0.07853982F);
        assertEquals(-1.4137167F, model.bipedRightLeg.rotateAngleX, DELTA);
        assertEquals(-1.4137167F, model.bipedLeftLeg.rotateAngleX, DELTA);
    }

    /** 26.4 lowers the head by 4.2 and the body and arms by 3.2. Here the whole player is drawn 3.2 lower instead. */
    @Test
    public void crouching() {
        ModelBiped model = pose(true, false, true);
        float lowered = 3.2F;
        assertEquals(4.2F, model.bipedHead.rotationPointY + lowered, DELTA);
        assertEquals(4.2F, model.bipedHeadwear.rotationPointY + lowered, DELTA);
        assertEquals(3.2F, model.bipedBody.rotationPointY + lowered, DELTA);
        assertEquals(5.2F, model.bipedRightArm.rotationPointY + lowered, DELTA);
        assertEquals(5.2F, model.bipedLeftArm.rotationPointY + lowered, DELTA);
        assertEquals(0.5F, model.bipedBody.rotateAngleX, DELTA);
        part(model.bipedRightLeg, 12.0F - lowered, 4.0F, 0.005F, 0.005F);
        part(model.bipedLeftLeg, 12.0F - lowered, 4.0F, -0.005F, -0.005F);
    }

    @Test
    public void crouchingOfAnotherModIsKept() {
        assertEquals(9.0F, pose(true, false, false).bipedRightLeg.rotationPointY, DELTA);
    }
}
