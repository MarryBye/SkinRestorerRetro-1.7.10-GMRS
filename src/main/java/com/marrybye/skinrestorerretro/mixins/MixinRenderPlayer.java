package com.marrybye.skinrestorerretro.mixins;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.marrybye.skinrestorerretro.client.ClientSkins;
import com.marrybye.skinrestorerretro.client.ModernPose;
import com.marrybye.skinrestorerretro.client.PlayerModelSwitcher;
import com.marrybye.skinrestorerretro.client.PlayerSkin;

/** The modern parts and texture are in use only while a player is being drawn. Outside, the renderer is vanilla. */
@Mixin(RenderPlayer.class)
public abstract class MixinRenderPlayer {

    @Shadow
    public ModelBiped modelBipedMain;

    @Unique
    private PlayerModelSwitcher skinrestorerretro$switcher;

    @WrapMethod(method = "doRender(Lnet/minecraft/client/entity/AbstractClientPlayer;DDDFF)V")
    private void skinrestorerretro$renderPlayer(AbstractClientPlayer player, double x, double y, double z, float yaw,
        float partialTicks, Operation<Void> original) {
        PlayerModelSwitcher switcher = skinrestorerretro$switcher();
        if (switcher == null) {
            original.call(player, x, y, z, yaw, partialTicks);
            return;
        }
        // Drawing one player can draw another one inside, so the previous state is restored, not the vanilla one.
        PlayerSkin previous = switcher.current();
        switcher.show(ClientSkins.skinOf(player));
        try {
            original.call(player, x, y + ModernPose.offsetY(player), z, yaw, partialTicks);
        } finally {
            switcher.show(previous);
        }
    }

    @WrapMethod(method = "renderFirstPersonArm")
    private void skinrestorerretro$renderArm(EntityPlayer player, Operation<Void> original) {
        PlayerModelSwitcher switcher = skinrestorerretro$switcher();
        PlayerSkin skin = switcher != null && player instanceof AbstractClientPlayer
            ? ClientSkins.skinOf((AbstractClientPlayer) player)
            : null;
        if (skin == null) {
            original.call(player);
            return;
        }
        PlayerSkin previous = switcher.current();
        switcher.show(skin);
        // Left over from the last player drawn. It would bend the arm.
        this.modelBipedMain.isRiding = false;
        // The caller has bound the 64x32 texture.
        skinrestorerretro$bind(skin.modern);
        try {
            original.call(player);
        } finally {
            switcher.show(previous);
            skinrestorerretro$bind(((AbstractClientPlayer) player).getLocationSkin());
        }
    }

    @Inject(
        method = "getEntityTexture(Lnet/minecraft/client/entity/AbstractClientPlayer;)Lnet/minecraft/util/ResourceLocation;",
        at = @At("HEAD"),
        cancellable = true)
    private void skinrestorerretro$modernTexture(AbstractClientPlayer player,
        CallbackInfoReturnable<ResourceLocation> cir) {
        PlayerSkin current = skinrestorerretro$switcher == null ? null : skinrestorerretro$switcher.current();
        if (current != null && current == ClientSkins.skinOf(player)) {
            cir.setReturnValue(current.modern);
        }
    }

    @Inject(
        method = "renderEquippedItems(Lnet/minecraft/client/entity/AbstractClientPlayer;F)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/entity/AbstractClientPlayer;getLocationCape()Lnet/minecraft/util/ResourceLocation;"))
    private void skinrestorerretro$attachCape(AbstractClientPlayer player, float partialTicks, CallbackInfo ci) {
        GL11.glPushMatrix();
        if (ModernPose.isActive()) {
            ModernPose.attachCape(this.modelBipedMain, player, partialTicks);
        }
    }

    @Inject(
        method = "renderEquippedItems(Lnet/minecraft/client/entity/AbstractClientPlayer;F)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/model/ModelBiped;renderCloak(F)V",
            shift = At.Shift.AFTER))
    private void skinrestorerretro$detachCape(AbstractClientPlayer player, float partialTicks, CallbackInfo ci) {
        GL11.glPopMatrix();
    }

    @ModifyArg(
        method = "renderEquippedItems(Lnet/minecraft/client/entity/AbstractClientPlayer;F)V",
        slice = @Slice(
            from = @At(
                value = "INVOKE",
                target = "Lnet/minecraft/client/entity/AbstractClientPlayer;getLocationCape()Lnet/minecraft/util/ResourceLocation;"),
            to = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/ModelBiped;renderCloak(F)V")),
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glRotatef(FFFF)V", ordinal = 1, remap = false),
        index = 0)
    private float skinrestorerretro$limitCapeRoll(float angle) {
        return ModernPose.isActive() ? ModernPose.limitSideLean(angle) : angle;
    }

    @ModifyArg(
        method = "renderEquippedItems(Lnet/minecraft/client/entity/AbstractClientPlayer;F)V",
        slice = @Slice(
            from = @At(
                value = "INVOKE",
                target = "Lnet/minecraft/client/entity/AbstractClientPlayer;getLocationCape()Lnet/minecraft/util/ResourceLocation;"),
            to = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/ModelBiped;renderCloak(F)V")),
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glRotatef(FFFF)V", ordinal = 2, remap = false),
        index = 0)
    private float skinrestorerretro$limitCapeYaw(float angle) {
        return ModernPose.isActive() ? ModernPose.limitSideLean(angle) : angle;
    }

    @Unique
    private static void skinrestorerretro$bind(ResourceLocation texture) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(texture);
    }

    /** Null when another mod draws players. */
    @Unique
    private PlayerModelSwitcher skinrestorerretro$switcher() {
        PlayerModelSwitcher switcher = this.skinrestorerretro$switcher;
        if (switcher == null || switcher.model != this.modelBipedMain) {
            boolean usable = ClientSkins.ownsRenderer() && PlayerModelSwitcher.supports(this.modelBipedMain);
            switcher = usable ? new PlayerModelSwitcher(this.modelBipedMain) : null;
            this.skinrestorerretro$switcher = switcher;
        }
        return switcher;
    }
}
