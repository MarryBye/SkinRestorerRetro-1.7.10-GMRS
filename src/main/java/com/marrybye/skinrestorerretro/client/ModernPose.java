package com.marrybye.skinrestorerretro.client;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

import org.lwjgl.opengl.GL11;

import com.marrybye.skinrestorerretro.Config;

import cpw.mods.fml.common.Loader;

/**
 * The differences between the player pose of 1.7.10 and of Minecraft 26.4 (HumanoidModel, AvatarRenderer, CapeLayer).
 */
public final class ModernPose {

    /** This mod has the modern crouching pose itself, together with the matching hitbox. */
    private static final String CROUCHING_MOD = "oceansandcaves";

    private static final float LEG_ANGLE = 0.005F;
    private static final float RIDING_LEG_PITCH = -1.4137167F;
    private static final float RIDING_LEG_YAW = (float) (Math.PI / 10.0);
    private static final float RIDING_LEG_ROLL = 0.07853982F;

    /**
     * A modern crouching player has the head, body and arms 3.2 pixels lower and the legs in place. 1.7.10 raises the
     * legs instead. Many mods attach things to a body that stays in place, so here the legs are raised by those 3.2
     * pixels and the whole player is drawn lower. The result looks the same.
     */
    private static final float CROUCHING_LEG_Y = 12.0F - 3.2F;
    /** 2/16 of a block, and 3.2 pixels of a player that is drawn at the scale 0.9375. */
    private static final double CROUCHING_OFFSET = 0.125 + 3.2 / 16.0 * 0.9375;
    private static final double VANILLA_CROUCHING_OFFSET = 0.125;

    private static final float VANILLA_CROUCHING_CAPE_ANGLE = 25.0F;

    private ModernPose() {}

    public static boolean isActive() {
        return Config.modernModel && ClientSkins.ownsRenderer();
    }

    private static boolean ownsCrouching() {
        return !Loader.isModLoaded(CROUCHING_MOD);
    }

    public static void apply(ModelBiped model) {
        apply(model, ownsCrouching());
    }

    static void apply(ModelBiped model, boolean crouching) {
        boolean riding = model.isRiding;
        float yaw = riding ? RIDING_LEG_YAW : LEG_ANGLE;
        float roll = riding ? RIDING_LEG_ROLL : LEG_ANGLE;
        if (riding) {
            model.bipedRightLeg.rotateAngleX = RIDING_LEG_PITCH;
            model.bipedLeftLeg.rotateAngleX = RIDING_LEG_PITCH;
        }
        model.bipedRightLeg.rotateAngleY = yaw;
        model.bipedLeftLeg.rotateAngleY = -yaw;
        model.bipedRightLeg.rotateAngleZ = roll;
        model.bipedLeftLeg.rotateAngleZ = -roll;
        if (!model.isSneak) {
            model.bipedRightLeg.rotationPointZ = 0.0F;
            model.bipedLeftLeg.rotationPointZ = 0.0F;
        } else if (crouching) {
            model.bipedRightLeg.rotationPointY = CROUCHING_LEG_Y;
            model.bipedLeftLeg.rotationPointY = CROUCHING_LEG_Y;
        }
    }

    /** The game never resets the roll of the legs, and armor models are shared between players and mobs. */
    public static void reset(ModelBiped model) {
        model.bipedRightLeg.rotateAngleZ = 0.0F;
        model.bipedLeftLeg.rotateAngleZ = 0.0F;
    }

    /** How much higher to draw the player than the game does. */
    public static double offsetY(EntityPlayer player) {
        if (!player.isSneaking() || !isActive() || !ownsCrouching()) {
            return 0.0;
        }
        double vanilla = player instanceof EntityPlayerSP ? player.ySize : VANILLA_CROUCHING_OFFSET;
        return vanilla - CROUCHING_OFFSET;
    }

    /** Attaches the cape to the back. The game keeps it upright in the air behind a crouching player. */
    public static void attachCape(ModelBiped model, EntityPlayer player) {
        ItemStack chest = player.getCurrentArmor(2);
        if (chest != null && chest.getItem() instanceof ItemArmor) {
            GL11.glTranslatef(0.0F, -0.053125F, 0.06875F);
        }
        model.bipedBody.postRender(0.0625F);
        if (player.isSneaking()) {
            // The game turns the cape around this point by a fixed angle, which the body already has.
            GL11.glTranslatef(0.0F, 0.0F, 0.125F);
            GL11.glRotatef(-VANILLA_CROUCHING_CAPE_ANGLE, 1.0F, 0.0F, 0.0F);
            GL11.glTranslatef(0.0F, 0.0F, -0.125F);
        }
    }
}
