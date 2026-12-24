package com.marrybye.skinrestorerretro.client;

import java.util.Arrays;
import java.util.List;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.OpenGlHelper;

import org.lwjgl.opengl.GL11;

import com.marrybye.skinrestorerretro.Config;

/**
 * A set of parts for one {@link ModelBiped}. The model object stays the same, so everything other mods do with it keeps
 * working; only the parts inside are swapped. Sizes and texture positions are those of PlayerModel in Minecraft 26.4.
 */
public final class PlayerParts {

    private static final float LAYER = 0.25F;

    private ModelRenderer head;
    private ModelRenderer headwear;
    private ModelRenderer body;
    private ModelRenderer rightArm;
    private ModelRenderer leftArm;
    private ModelRenderer rightLeg;
    private ModelRenderer leftLeg;
    private List<ModelRenderer> boxList;

    private Layer hat;
    private Layer jacket;
    private Layer rightSleeve;
    private Layer leftSleeve;
    private Layer rightPants;
    private Layer leftPants;

    private PlayerParts() {}

    /** The parts the model has now. */
    static PlayerParts of(ModelBiped model) {
        PlayerParts parts = new PlayerParts();
        parts.capture(model);
        return parts;
    }

    static PlayerParts modern(boolean slim) {
        ModelBase canvas = new ModelBase() {};
        canvas.textureWidth = 64;
        canvas.textureHeight = 64;
        int arm = slim ? 3 : 4;
        float rightArmX = slim ? -2.0F : -3.0F;

        PlayerParts parts = new PlayerParts();
        parts.head = box(new ModelRenderer(canvas, 0, 0), -4.0F, -8.0F, -4.0F, 8, 8, 8, 0.0F);
        parts.hat = box(new Layer(canvas, 32, 0), -4.0F, -8.0F, -4.0F, 8, 8, 8, 0.5F);
        parts.headwear = parts.hat;

        parts.body = box(new ModelRenderer(canvas, 16, 16), -4.0F, 0.0F, -2.0F, 8, 12, 4, 0.0F);
        parts.jacket = box(new Layer(canvas, 16, 32), -4.0F, 0.0F, -2.0F, 8, 12, 4, LAYER);
        parts.body.addChild(parts.jacket);

        parts.rightArm = box(new Arm(canvas, 40, 16, slim ? 0.5F : 0.0F), rightArmX, -2.0F, -2.0F, arm, 12, 4, 0.0F);
        parts.rightArm.setRotationPoint(-5.0F, 2.0F, 0.0F);
        parts.rightSleeve = box(new Layer(canvas, 40, 32), rightArmX, -2.0F, -2.0F, arm, 12, 4, LAYER);
        parts.rightArm.addChild(parts.rightSleeve);

        parts.leftArm = box(new Arm(canvas, 32, 48, slim ? -0.5F : 0.0F), -1.0F, -2.0F, -2.0F, arm, 12, 4, 0.0F);
        parts.leftArm.setRotationPoint(5.0F, 2.0F, 0.0F);
        parts.leftSleeve = box(new Layer(canvas, 48, 48), -1.0F, -2.0F, -2.0F, arm, 12, 4, LAYER);
        parts.leftArm.addChild(parts.leftSleeve);

        parts.rightLeg = box(new ModelRenderer(canvas, 0, 16), -2.0F, 0.0F, -2.0F, 4, 12, 4, 0.0F);
        parts.rightLeg.setRotationPoint(-1.9F, 12.0F, 0.0F);
        parts.rightPants = box(new Layer(canvas, 0, 32), -2.0F, 0.0F, -2.0F, 4, 12, 4, LAYER);
        parts.rightLeg.addChild(parts.rightPants);

        parts.leftLeg = box(new ModelRenderer(canvas, 16, 48), -2.0F, 0.0F, -2.0F, 4, 12, 4, 0.0F);
        parts.leftLeg.setRotationPoint(1.9F, 12.0F, 0.0F);
        parts.leftPants = box(new Layer(canvas, 0, 48), -2.0F, 0.0F, -2.0F, 4, 12, 4, LAYER);
        parts.leftLeg.addChild(parts.leftPants);

        // Arrows that hit the player stick out of a random part of this list.
        parts.boxList = Arrays
            .asList(parts.head, parts.body, parts.rightArm, parts.leftArm, parts.rightLeg, parts.leftLeg);
        return parts;
    }

    private static <T extends ModelRenderer> T box(T part, float x, float y, float z, int width, int height, int depth,
        float inflate) {
        part.addBox(x, y, z, width, height, depth, inflate);
        return part;
    }

    void capture(ModelBiped model) {
        head = model.bipedHead;
        headwear = model.bipedHeadwear;
        body = model.bipedBody;
        rightArm = model.bipedRightArm;
        leftArm = model.bipedLeftArm;
        rightLeg = model.bipedRightLeg;
        leftLeg = model.bipedLeftLeg;
        boxList = model.boxList;
    }

    void applyTo(ModelBiped model) {
        model.bipedHead = head;
        model.bipedHeadwear = headwear;
        model.bipedBody = body;
        model.bipedRightArm = rightArm;
        model.bipedLeftArm = leftArm;
        model.bipedRightLeg = rightLeg;
        model.bipedLeftLeg = leftLeg;
        model.boxList = boxList;
    }

    /** Shows the layers of the skin, and hides the parts that are hidden in {@code original}. */
    void prepare(PlayerSkin skin, PlayerParts original) {
        copyVisibility(original.head, head);
        copyVisibility(original.headwear, headwear);
        copyVisibility(original.body, body);
        copyVisibility(original.rightArm, rightArm);
        copyVisibility(original.leftArm, leftArm);
        copyVisibility(original.rightLeg, rightLeg);
        copyVisibility(original.leftLeg, leftLeg);

        hat.set(skin, SkinImage.HAT, Config.hat);
        jacket.set(skin, SkinImage.JACKET, Config.jacket);
        rightSleeve.set(skin, SkinImage.RIGHT_SLEEVE, Config.rightSleeve);
        leftSleeve.set(skin, SkinImage.LEFT_SLEEVE, Config.leftSleeve);
        rightPants.set(skin, SkinImage.RIGHT_PANTS, Config.rightPants);
        leftPants.set(skin, SkinImage.LEFT_PANTS, Config.leftPants);
    }

    private static void copyVisibility(ModelRenderer from, ModelRenderer to) {
        to.showModel = from.showModel;
        to.isHidden = from.isHidden;
    }

    /** A second layer part. Costs nothing when the skin has nothing there, and blends only when the skin needs it. */
    private static final class Layer extends ModelRenderer {

        private boolean visible;
        private boolean blend;

        Layer(ModelBase base, int textureX, int textureY) {
            super(base, textureX, textureY);
        }

        void set(PlayerSkin skin, int bit, boolean enabled) {
            visible = enabled && (skin.layers & bit) != 0;
            blend = skin.translucent;
        }

        /**
         * The inside of a layer shows through its transparent pixels. The game hides inner faces when it draws the arm
         * in first person, so they are turned on here.
         */
        @Override
        public void render(float size) {
            if (!visible) {
                return;
            }
            boolean culled = GL11.glIsEnabled(GL11.GL_CULL_FACE);
            if (blend) {
                renderBlended(size);
            } else {
                GL11.glDisable(GL11.GL_CULL_FACE);
                super.render(size);
            }
            if (culled) {
                GL11.glEnable(GL11.GL_CULL_FACE);
            } else {
                GL11.glDisable(GL11.GL_CULL_FACE);
            }
        }

        /** Draws the far side first, otherwise it would be missing behind half-transparent pixels. */
        private void renderBlended(float size) {
            boolean blended = GL11.glIsEnabled(GL11.GL_BLEND);
            if (!blended) {
                GL11.glEnable(GL11.GL_BLEND);
                OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
            }
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glCullFace(GL11.GL_FRONT);
            super.render(size);
            GL11.glCullFace(GL11.GL_BACK);
            super.render(size);
            if (!blended) {
                GL11.glDisable(GL11.GL_BLEND);
            }
        }
    }

    /** Held items are attached to the middle of the hand, which is half a pixel off in a slim arm. */
    private static final class Arm extends ModelRenderer {

        private final float handOffset;

        Arm(ModelBase base, int textureX, int textureY, float handOffset) {
            super(base, textureX, textureY);
            this.handOffset = handOffset;
        }

        @Override
        public void postRender(float size) {
            float x = rotationPointX;
            rotationPointX = x + handOffset;
            super.postRender(size);
            rotationPointX = x;
        }
    }
}
