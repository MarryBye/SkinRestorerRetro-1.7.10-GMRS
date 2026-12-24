package com.marrybye.skinrestorerretro.mixins;

import java.io.File;

import net.minecraft.client.resources.SkinManager;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.marrybye.skinrestorerretro.client.ClientSkins;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftSessionService;

@Mixin(SkinManager.class)
public class MixinSkinManager {

    @Shadow
    @Final
    private File field_152796_d;

    @Shadow
    @Final
    private MinecraftSessionService field_152797_e;

    @Inject(method = "func_152790_a", at = @At("HEAD"), cancellable = true)
    private void skinrestorerretro$load(GameProfile profile, SkinManager.SkinAvailableCallback callback,
        boolean requireSecure, CallbackInfo ci) {
        ClientSkins.load(
            (SkinManager) (Object) this,
            this.field_152797_e,
            this.field_152796_d,
            profile,
            callback,
            requireSecure);
        ci.cancel();
    }
}
