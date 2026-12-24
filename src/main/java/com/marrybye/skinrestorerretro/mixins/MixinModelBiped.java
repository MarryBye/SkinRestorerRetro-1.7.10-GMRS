package com.marrybye.skinrestorerretro.mixins;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.marrybye.skinrestorerretro.client.ModernPose;

/** Applies to every model on a player, so that armor of this and other mods follows the body. */
@Mixin(ModelBiped.class)
public class MixinModelBiped {

    @Unique
    private boolean skinrestorerretro$posed;

    @Inject(method = "setRotationAngles", at = @At("RETURN"))
    private void skinrestorerretro$pose(float limbSwing, float limbSwingAmount, float age, float headYaw,
        float headPitch, float scale, Entity entity, CallbackInfo ci) {
        ModelBiped model = (ModelBiped) (Object) this;
        if (entity instanceof AbstractClientPlayer && ModernPose.isActive()) {
            ModernPose.apply(model);
            this.skinrestorerretro$posed = true;
        } else if (this.skinrestorerretro$posed) {
            ModernPose.reset(model);
            this.skinrestorerretro$posed = false;
        }
    }
}
