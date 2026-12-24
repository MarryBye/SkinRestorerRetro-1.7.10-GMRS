package com.marrybye.skinrestorerretro.client;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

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
    /** The limits of 26.4. The game has none, and turns the cape over the head of a fast player. */
    private static final float MAX_CAPE_LEAN = 150.0F;
    private static final float MAX_CAPE_SIDE_LEAN = 20.0F;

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
    public static void attachCape(ModelBiped model, EntityPlayer player, float partialTicks) {
        ItemStack chest = player.getCurrentArmor(2);
        if (chest != null && chest.getItem() instanceof ItemArmor) {
            GL11.glTranslatef(0.0F, -0.053125F, 0.06875F);
        }
        model.bipedBody.postRender(0.0625F);
        float excess = excessLean(capeLean(player, partialTicks));
        if (player.isSneaking()) {
            // The game adds a fixed angle, which the body already has.
            excess += VANILLA_CROUCHING_CAPE_ANGLE;
        }
        if (excess != 0.0F) {
            // The point around which the game turns the cape.
            GL11.glTranslatef(0.0F, 0.0F, 0.125F);
            GL11.glRotatef(-excess, 1.0F, 0.0F, 0.0F);
            GL11.glTranslatef(0.0F, 0.0F, -0.125F);
        }
    }

    /** How far the speed of the player lifts the cape, as in RenderPlayer#renderEquippedItems. */
    private static float capeLean(EntityPlayer player, float partialTicks) {
        double x = lerp(player.field_71091_bM, player.field_71094_bP, partialTicks)
            - lerp(player.prevPosX, player.posX, partialTicks);
        double z = lerp(player.field_71097_bO, player.field_71085_bR, partialTicks)
            - lerp(player.prevPosZ, player.posZ, partialTicks);
        float yaw = (float) lerp(player.prevRenderYawOffset, player.renderYawOffset, partialTicks);
        double sin = MathHelper.sin(yaw * (float) Math.PI / 180.0F);
        double cos = -MathHelper.cos(yaw * (float) Math.PI / 180.0F);
        return (float) (x * sin + z * cos) * 100.0F;
    }

    private static double lerp(double from, double to, float partialTicks) {
        return from + (to - from) * partialTicks;
    }

    /** The game turns the cape by half of the lean. */
    static float excessLean(float lean) {
        return Math.max(0.0F, lean - MAX_CAPE_LEAN) / 2.0F;
    }

    /** The angle is half of the lean to the side. */
    public static float limitSideLean(float angle) {
        float limit = MAX_CAPE_SIDE_LEAN / 2.0F;
        return Math.max(-limit, Math.min(limit, angle));
    }
}
